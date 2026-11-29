package com.example.social

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

data class LanPeer(
    val uid: String,
    val displayName: String,
    val friendCode: String,
    val trophies: Int,
    val masterLevel: Int,
    val hostAddress: String,
    val port: Int
)

/**
 * Local Network (Wi-Fi / Hotspot) peer discovery via Android NsdManager + TCP handshake.
 * Allows adding nearby Google-authenticated players over LAN without internet lookup.
 */
class LanFriendDiscovery(context: Context) {

    companion object {
        private const val SERVICE_TYPE = "_fiberclash._tcp."
        private const val TAG = "LanFriendDiscovery"
    }

    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _peers = MutableStateFlow<List<LanPeer>>(emptyList())
    val peers: StateFlow<List<LanPeer>> = _peers.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _incomingLanAdds = MutableSharedFlow<LanPeer>(extraBufferCapacity = 16)
    val incomingLanAdds: SharedFlow<LanPeer> = _incomingLanAdds.asSharedFlow()

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    @Volatile
    private var currentProfile: LanPeer? = null

    fun start(
        myUid: String,
        displayName: String,
        friendCode: String,
        trophies: Int,
        masterLevel: Int
    ) {
        stop()
        if (myUid.isBlank()) return

        runCatching {
            val lock = wifiManager?.createMulticastLock("FiberClashLanLock")
            lock?.setReferenceCounted(true)
            lock?.acquire()
            multicastLock = lock
        }

        val server = runCatching { ServerSocket(0) }.getOrNull() ?: return
        serverSocket = server
        val localPort = server.localPort

        currentProfile = LanPeer(
            uid = myUid,
            displayName = displayName.ifBlank { "Игрок" },
            friendCode = friendCode,
            trophies = trophies,
            masterLevel = masterLevel,
            hostAddress = "",
            port = localPort
        )

        acceptJob = scope.launch {
            while (isActive && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                launch { handleIncomingClient(client) }
            }
        }

        registerNsdService(myUid, localPort)
        startDiscovery(myUid)
    }

    fun updateProfile(displayName: String, friendCode: String, trophies: Int, masterLevel: Int) {
        val prev = currentProfile ?: return
        currentProfile = prev.copy(
            displayName = displayName.ifBlank { "Игрок" },
            friendCode = friendCode,
            trophies = trophies,
            masterLevel = masterLevel
        )
    }

    fun stop() {
        _isScanning.value = false
        registrationListener?.let { listener ->
            runCatching { nsdManager?.unregisterService(listener) }
        }
        registrationListener = null

        discoveryListener?.let { listener ->
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        discoveryListener = null

        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null

        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
        _peers.value = emptyList()
    }

    private fun handleIncomingClient(socket: Socket) {
        runCatching {
            socket.use { s ->
                s.soTimeout = 3000
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
                val writer = OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8)
                val line = reader.readLine()?.trim()
                val me = currentProfile ?: return

                if (line != null && line.startsWith("ADD:")) {
                    val json = JSONObject(line.removePrefix("ADD:"))
                    val peer = LanPeer(
                        uid = json.optString("uid"),
                        displayName = json.optString("displayName", "Друг LAN"),
                        friendCode = json.optString("friendCode", ""),
                        trophies = json.optInt("trophies", 0),
                        masterLevel = json.optInt("masterLevel", 1),
                        hostAddress = s.inetAddress.hostAddress ?: "",
                        port = json.optInt("port", 0)
                    )
                    if (peer.uid.isNotBlank() && peer.uid != me.uid) {
                        _incomingLanAdds.tryEmit(peer)
                    }
                    writer.write("OK:${profileToJson(me)}\n")
                    writer.flush()
                } else {
                    writer.write("INFO:${profileToJson(me)}\n")
                    writer.flush()
                }
            }
        }
    }

    suspend fun sendLanFriendHandshake(peer: LanPeer): Result<Unit> = withContext(Dispatchers.IO) {
        val me = currentProfile ?: return@withContext Result.failure(IllegalStateException("Профиль LAN не запущен"))
        return@withContext runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(peer.hostAddress, peer.port), 2500)
                socket.soTimeout = 2500
                val writer = OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8)
                writer.write("ADD:${profileToJson(me)}\n")
                writer.flush()
            }
            Unit
        }
    }

    private fun registerNsdService(myUid: String, port: Int) {
        val nsd = nsdManager ?: return
        val info = NsdServiceInfo().apply {
            serviceName = "FiberClash_${myUid.take(8)}"
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                Log.d(TAG, "LAN service registered: ${serviceInfo.serviceName}")
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "LAN registration failed: $errorCode")
            }

            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = listener
        runCatching { nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private fun startDiscovery(myUid: String) {
        val nsd = nsdManager ?: return
        val myServiceName = "FiberClash_${myUid.take(8)}"
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _isScanning.value = true
            }

            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType != SERVICE_TYPE && !service.serviceType.contains("_fiberclash")) return
                if (service.serviceName == myServiceName) return
                resolvePeerService(service, myUid)
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                _peers.value = _peers.value.filterNot {
                    service.serviceName.contains(it.uid.take(8))
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                _isScanning.value = false
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _isScanning.value = false
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                _isScanning.value = false
            }
        }
        discoveryListener = listener
        runCatching { nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private fun resolvePeerService(service: NsdServiceInfo, myUid: String) {
        val nsd = nsdManager ?: return
        @Suppress("DEPRECATION")
        runCatching {
            nsd.resolveService(service, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    @Suppress("DEPRECATION")
                    val host = serviceInfo.host?.hostAddress ?: return
                    val port = serviceInfo.port
                    if (port <= 0) return

                    scope.launch {
                        fetchPeerInfo(host, port, myUid)
                    }
                }
            })
        }
    }

    private fun fetchPeerInfo(host: String, port: Int, myUid: String) {
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 2000)
                socket.soTimeout = 2000
                val writer = OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                writer.write("PING\n")
                writer.flush()
                val resp = reader.readLine()?.trim() ?: return
                if (!resp.startsWith("INFO:")) return
                val json = JSONObject(resp.removePrefix("INFO:"))
                val peerUid = json.optString("uid")
                if (peerUid.isBlank() || peerUid == myUid) return
                val peer = LanPeer(
                    uid = peerUid,
                    displayName = json.optString("displayName", "Игрок LAN"),
                    friendCode = json.optString("friendCode", ""),
                    trophies = json.optInt("trophies", 0),
                    masterLevel = json.optInt("masterLevel", 1),
                    hostAddress = host,
                    port = port
                )
                val current = _peers.value.toMutableList()
                val idx = current.indexOfFirst { it.uid == peer.uid }
                if (idx >= 0) current[idx] = peer else current.add(peer)
                _peers.value = current
            }
        }
    }

    private fun profileToJson(peer: LanPeer): String = JSONObject().apply {
        put("uid", peer.uid)
        put("displayName", peer.displayName)
        put("friendCode", peer.friendCode)
        put("trophies", peer.trophies)
        put("masterLevel", peer.masterLevel)
        put("port", peer.port)
    }.toString()
}
