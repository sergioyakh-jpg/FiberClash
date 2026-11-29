package com.example.social

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Locale

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    companion object {
        fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest(input.trim().lowercase(Locale.ROOT).toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun generateFriendCodeFromUid(uid: String): String {
            val clean = uid.replace(Regex("[^a-zA-Z0-9]"), "").uppercase(Locale.ROOT)
            val suffix = (clean + "FIBER8").take(6)
            return "FC$suffix"
        }

        fun sanitizeName(raw: String, fallback: String = "Техник"): String {
            val trimmed = raw.replace("|", " ").trim().take(36)
            return if (trimmed.isEmpty()) fallback else trimmed
        }
    }

    suspend fun syncMyProfile(
        uid: String,
        email: String?,
        displayName: String,
        friendCode: String,
        trophies: Int,
        masterLevel: Int,
        heroId: String
    ): Result<Unit> = runCatching {
        val safeName = sanitizeName(displayName)
        val safeCode = friendCode.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "").ifEmpty {
            generateFriendCodeFromUid(uid)
        }

        // 1. Upsert /players/{uid}
        val playerRef = db.collection("players").document(uid)
        val playerSnap = playerRef.get().await()
        if (!playerSnap.exists()) {
            playerRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "friendCode" to safeCode,
                    "trophies" to trophies.coerceAtLeast(0),
                    "masterLevel" to masterLevel.coerceIn(1, 50),
                    "heroId" to heroId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            playerRef.update(
                mapOf(
                    "displayName" to safeName,
                    "friendCode" to safeCode,
                    "trophies" to trophies.coerceAtLeast(0),
                    "masterLevel" to masterLevel.coerceIn(1, 50),
                    "heroId" to heroId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // 2. Upsert code lookup /playerLookups/code_{safeCode}
        upsertLookup("code_$safeCode", uid, safeName, safeCode, trophies, masterLevel)

        // 3. Upsert email lookup /playerLookups/email_{sha256}
        if (!email.isNullOrBlank()) {
            val emailHash = sha256Hex(email)
            upsertLookup("email_$emailHash", uid, safeName, safeCode, trophies, masterLevel)
        }
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "players/$uid", auth)
    }

    private suspend fun upsertLookup(
        lookupKey: String,
        uid: String,
        safeName: String,
        safeCode: String,
        trophies: Int,
        masterLevel: Int
    ) {
        val ref = db.collection("playerLookups").document(lookupKey)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "ownerUid" to uid,
                    "displayName" to safeName,
                    "friendCode" to safeCode,
                    "trophies" to trophies.coerceAtLeast(0),
                    "masterLevel" to masterLevel.coerceIn(1, 50),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else if (snap.getString("ownerUid") == uid) {
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "friendCode" to safeCode,
                    "trophies" to trophies.coerceAtLeast(0),
                    "masterLevel" to masterLevel.coerceIn(1, 50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observeFriends(uid: String): Flow<SocialUiState<List<FriendEntryDoc>>> =
        db.collection("users").document(uid).collection("friends")
            .snapshots()
            .map<_, SocialUiState<List<FriendEntryDoc>>> { snap ->
                val list = snap.documents.mapNotNull { it.toObject(FriendEntryDoc::class.java) }
                    .sortedByDescending { it.trophies }
                SocialUiState.Success(list)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                val msg = if (e is FirebaseFirestoreException) {
                    handleFirestoreError(e, OperationType.LIST, "users/$uid/friends", auth).message
                } else e.message
                emit(SocialUiState.Error(msg ?: "Ошибка загрузки друзей"))
            }

    fun observeIncomingRequests(uid: String): Flow<SocialUiState<List<FriendRequestDoc>>> =
        db.collection("friendRequests")
            .whereEqualTo("toUid", uid)
            .snapshots()
            .map<_, SocialUiState<List<FriendRequestDoc>>> { snap ->
                val list = snap.documents.mapNotNull { it.toObject(FriendRequestDoc::class.java) }
                    .filter { it.status == "PENDING" }
                SocialUiState.Success(list)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                if (e is FirebaseFirestoreException) {
                    handleFirestoreError(e, OperationType.LIST, "friendRequests", auth)
                }
                emit(SocialUiState.Error(e.message ?: "Ошибка входящих заявок"))
            }

    suspend fun sendFriendRequest(
        myUid: String,
        myName: String,
        myFriendCode: String,
        myTrophies: Int,
        query: String
    ): Result<String> {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Введите Google Email или код друга"))

        val lookupKey = if (cleaned.contains("@")) {
            "email_${sha256Hex(cleaned)}"
        } else {
            "code_${cleaned.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "")}"
        }

        return try {
            val snap = db.collection("playerLookups").document(lookupKey).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Игрок с таким Email или кодом не найден"))
            }
            val targetUid = snap.getString("ownerUid") ?: return Result.failure(IllegalStateException("Профиль поврежден"))
            val targetName = snap.getString("displayName") ?: "Игрок"
            if (targetUid == myUid) {
                return Result.failure(IllegalArgumentException("Нельзя добавить самого себя"))
            }

            val reqId = "${myUid}_${targetUid}".take(120).replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val reqRef = db.collection("friendRequests").document(reqId)
            val existingReq = reqRef.get().await()
            if (existingReq.exists() && existingReq.getString("status") == "PENDING") {
                return Result.success("Заявка для $targetName уже отправлена")
            }
            if (existingReq.exists()) {
                reqRef.delete().await()
            }

            reqRef.set(
                mapOf(
                    "fromUid" to myUid,
                    "fromName" to sanitizeName(myName),
                    "fromFriendCode" to myFriendCode,
                    "fromTrophies" to myTrophies.coerceAtLeast(0),
                    "toUid" to targetUid,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Заявка в друзья отправлена игроку $targetName!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friendRequests", auth)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(
        myUid: String,
        req: FriendRequestDoc
    ): Result<Unit> = try {
        db.collection("friendRequests").document(req.id).update(
            mapOf(
                "status" to "ACCEPTED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val friendDoc = db.collection("users").document(myUid).collection("friends").document(req.fromUid)
        val snap = friendDoc.get().await()
        if (!snap.exists()) {
            friendDoc.set(
                mapOf(
                    "friendUid" to req.fromUid,
                    "displayName" to sanitizeName(req.fromName),
                    "friendCode" to req.fromFriendCode,
                    "connectionType" to "INTERNET",
                    "trophies" to req.fromTrophies.coerceAtLeast(0),
                    "masterLevel" to 1,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$myUid/friends", auth)
        Result.failure(e)
    }

    suspend fun declineFriendRequest(req: FriendRequestDoc): Result<Unit> = try {
        db.collection("friendRequests").document(req.id).update(
            mapOf(
                "status" to "DECLINED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "friendRequests/${req.id}", auth)
        Result.failure(e)
    }

    suspend fun addFriendDirect(
        myUid: String,
        friendUid: String,
        friendName: String,
        friendCode: String,
        trophies: Int,
        masterLevel: Int,
        connectionType: String
    ): Result<Unit> {
        if (friendUid == myUid) return Result.failure(IllegalArgumentException("Нельзя добавить себя"))
        val safeConn = if (connectionType == "LAN") "LAN" else "INTERNET"
        return try {
            val docRef = db.collection("users").document(myUid).collection("friends").document(friendUid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "friendUid" to friendUid,
                        "displayName" to sanitizeName(friendName),
                        "friendCode" to friendCode.ifBlank { generateFriendCodeFromUid(friendUid) },
                        "connectionType" to safeConn,
                        "trophies" to trophies.coerceAtLeast(0),
                        "masterLevel" to masterLevel.coerceIn(1, 50),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to sanitizeName(friendName),
                        "friendCode" to friendCode.ifBlank { generateFriendCodeFromUid(friendUid) },
                        "connectionType" to safeConn,
                        "trophies" to trophies.coerceAtLeast(0),
                        "masterLevel" to masterLevel.coerceIn(1, 50),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$myUid/friends/$friendUid", auth)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(myUid: String, friendUid: String): Result<Unit> = try {
        db.collection("users").document(myUid).collection("friends").document(friendUid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$myUid/friends/$friendUid", auth)
        Result.failure(e)
    }

    fun observeMyGroups(uid: String): Flow<SocialUiState<List<GroupClanDoc>>> =
        db.collection("groups")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map<_, SocialUiState<List<GroupClanDoc>>> { snap ->
                val list = snap.documents.mapNotNull { it.toObject(GroupClanDoc::class.java) }
                SocialUiState.Success(list)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                if (e is FirebaseFirestoreException) {
                    handleFirestoreError(e, OperationType.LIST, "groups", auth)
                }
                emit(SocialUiState.Error(e.message ?: "Ошибка загрузки групп"))
            }

    suspend fun createGroup(
        myUid: String,
        myName: String,
        myTrophies: Int,
        groupName: String
    ): Result<GroupClanDoc> {
        val cleanName = sanitizeName(groupName, fallback = "Моя Бригада").take(36)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Название слишком короткое"))

        val codeChars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val randomCode = buildString {
            append("TLC")
            repeat(4) { append(codeChars.random()) }
        }
        val entry = "$myUid|${sanitizeName(myName)}|Глава|${myTrophies.coerceAtLeast(0)}"
        return try {
            val docRef = db.collection("groups").document(randomCode)
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "groupCode" to randomCode,
                    "ownerUid" to myUid,
                    "memberUids" to listOf(myUid),
                    "memberEntries" to listOf(entry),
                    "memberCount" to 1,
                    "warMedals" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val created = docRef.get().await().toObject(GroupClanDoc::class.java)
                ?: GroupClanDoc(
                    id = randomCode,
                    name = cleanName,
                    groupCode = randomCode,
                    ownerUid = myUid,
                    memberUids = listOf(myUid),
                    memberEntries = listOf(entry),
                    memberCount = 1,
                    warMedals = 0
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "groups/$randomCode", auth)
            Result.failure(e)
        }
    }

    suspend fun joinGroupByCode(
        myUid: String,
        myName: String,
        myTrophies: Int,
        rawCode: String
    ): Result<GroupClanDoc> {
        val code = rawCode.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9_\\-]"), "")
        if (code.length < 4) return Result.failure(IllegalArgumentException("Некорректный код группы"))

        return try {
            val docRef = db.collection("groups").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.failure(IllegalStateException("Группа с кодом $code не найдена"))
            val group = snap.toObject(GroupClanDoc::class.java)
                ?: return Result.failure(IllegalStateException("Ошибка данных группы"))

            if (group.memberUids.contains(myUid)) {
                return Result.success(group)
            }
            if (group.memberUids.size >= 30) {
                return Result.failure(IllegalStateException("Группа заполнена (макс. 30)"))
            }

            val updatedUids = group.memberUids + myUid
            val newEntry = "$myUid|${sanitizeName(myName)}|Участник|${myTrophies.coerceAtLeast(0)}"
            val updatedEntries = group.memberEntries + newEntry

            docRef.update(
                mapOf(
                    "memberUids" to updatedUids,
                    "memberEntries" to updatedEntries,
                    "memberCount" to updatedUids.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(group.copy(memberUids = updatedUids, memberEntries = updatedEntries, memberCount = updatedUids.size))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "groups/$code", auth)
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(myUid: String, group: GroupClanDoc): Result<Unit> = try {
        val docRef = db.collection("groups").document(group.id)
        if (group.ownerUid == myUid || group.memberUids.size <= 1) {
            docRef.delete().await()
        } else {
            val updatedUids = group.memberUids.filter { it != myUid }
            val updatedEntries = group.memberEntries.filterNot { it.startsWith("$myUid|") }
            docRef.update(
                mapOf(
                    "memberUids" to updatedUids,
                    "memberEntries" to updatedEntries,
                    "memberCount" to updatedUids.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "groups/${group.id}", auth)
        Result.failure(e)
    }

    suspend fun addWarMedalsToGroup(myUid: String, group: GroupClanDoc, deltaMedals: Int, myName: String, myTrophies: Int): Result<Unit> {
        if (deltaMedals <= 0) return Result.success(Unit)
        return try {
            val docRef = db.collection("groups").document(group.id)
            val updatedEntries = group.memberEntries.map { entry ->
                if (entry.startsWith("$myUid|")) {
                    val role = entry.split('|').getOrNull(2) ?: "Участник"
                    "$myUid|${sanitizeName(myName)}|$role|${myTrophies.coerceAtLeast(0)}"
                } else entry
            }
            docRef.update(
                mapOf(
                    "warMedals" to (group.warMedals + deltaMedals),
                    "memberEntries" to updatedEntries,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "groups/${group.id}", auth)
            Result.failure(e)
        }
    }

    fun observeGroupMessages(groupId: String, uid: String): Flow<SocialUiState<List<GroupMessageDoc>>> =
        db.collection("groups").document(groupId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map<_, SocialUiState<List<GroupMessageDoc>>> { snap ->
                val list = snap.documents.mapNotNull { it.toObject(GroupMessageDoc::class.java) }
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                SocialUiState.Success(list)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                if (e is FirebaseFirestoreException) {
                    handleFirestoreError(e, OperationType.LIST, "groups/$groupId/messages", auth)
                }
                emit(SocialUiState.Error(e.message ?: "Ошибка чата группы"))
            }

    suspend fun sendGroupMessage(
        myUid: String,
        myName: String,
        group: GroupClanDoc,
        text: String
    ): Result<Unit> {
        val clean = text.trim().take(280)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Пустое сообщение"))
        val msgId = "m_${System.currentTimeMillis()}_${(100..999).random()}"
        return try {
            db.collection("groups").document(group.id).collection("messages").document(msgId).set(
                mapOf(
                    "senderUid" to myUid,
                    "senderName" to sanitizeName(myName),
                    "text" to clean,
                    "memberUids" to group.memberUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "groups/${group.id}/messages/$msgId", auth)
            Result.failure(e)
        }
    }

    // --- Co-op Multiplayer Mission Lobbies ---

    fun observeOpenMissionLobbies(): Flow<SocialUiState<List<MissionLobbyDoc>>> =
        db.collection("missionLobbies")
            .whereEqualTo("status", "WAITING")
            .snapshots()
            .map<_, SocialUiState<List<MissionLobbyDoc>>> { snap ->
                val list = snap.documents.mapNotNull { it.toObject(MissionLobbyDoc::class.java) }
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                SocialUiState.Success(list)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                if (e is FirebaseFirestoreException) {
                    handleFirestoreError(e, OperationType.LIST, "missionLobbies", auth)
                }
                emit(SocialUiState.Error(e.message ?: "Ошибка списка миссий"))
            }

    fun observeMissionLobbyById(lobbyId: String): Flow<MissionLobbyDoc?> =
        db.collection("missionLobbies").document(lobbyId)
            .snapshots()
            .map { snap -> snap.toObject(MissionLobbyDoc::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(null)
            }

    suspend fun createMissionLobby(
        myUid: String,
        myName: String,
        heroId: String,
        masterLevel: Int,
        missionId: String,
        missionTitle: String,
        initialBossHp: Int
    ): Result<MissionLobbyDoc> {
        val codeChars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val code = buildString {
            append("MS")
            repeat(4) { append(codeChars.random()) }
        }
        val safeMissionId = missionId.take(40).ifEmpty { "ASSAULT_SIRTI" }
        val safeTitle = sanitizeName(missionTitle, fallback = "Захват Сирти").take(60)
        val entry = "$myUid|${sanitizeName(myName)}|$heroId|${masterLevel.coerceIn(1, 50)}"
        return try {
            val docRef = db.collection("missionLobbies").document(code)
            docRef.set(
                mapOf(
                    "lobbyCode" to code,
                    "missionId" to safeMissionId,
                    "missionTitle" to safeTitle,
                    "hostUid" to myUid,
                    "memberUids" to listOf(myUid),
                    "memberEntries" to listOf(entry),
                    "memberCount" to 1,
                    "status" to "WAITING",
                    "waveIndex" to 0,
                    "bossHp" to initialBossHp.coerceAtLeast(0),
                    "lastEvent" to "${sanitizeName(myName)} открыл рейд!",
                    "allyActionSeq" to 0,
                    "allyLastAction" to "",
                    "botActionSeq" to 0,
                    "botLastAction" to "",
                    "towersHp" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val created = docRef.get().await().toObject(MissionLobbyDoc::class.java)
                ?: MissionLobbyDoc(
                    id = code,
                    lobbyCode = code,
                    missionId = safeMissionId,
                    missionTitle = safeTitle,
                    hostUid = myUid,
                    memberUids = listOf(myUid),
                    memberEntries = listOf(entry),
                    memberCount = 1,
                    status = "WAITING",
                    waveIndex = 0,
                    bossHp = initialBossHp.coerceAtLeast(0),
                    lastEvent = "${sanitizeName(myName)} открыл рейд!"
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "missionLobbies/$code", auth)
            Result.failure(e)
        }
    }

    suspend fun joinMissionLobby(
        myUid: String,
        myName: String,
        heroId: String,
        masterLevel: Int,
        rawCode: String
    ): Result<MissionLobbyDoc> {
        val code = rawCode.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9_\\-]"), "")
        if (code.length < 4) return Result.failure(IllegalArgumentException("Некорректный код комнаты"))
        return try {
            val docRef = db.collection("missionLobbies").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.failure(IllegalStateException("Лобби $code не найдено"))
            val lobby = snap.toObject(MissionLobbyDoc::class.java)
                ?: return Result.failure(IllegalStateException("Ошибка данных лобби"))
            if (lobby.memberUids.contains(myUid)) {
                return Result.success(lobby)
            }
            if (lobby.status != "WAITING") {
                return Result.failure(IllegalStateException("Штурм уже начался"))
            }
            if (lobby.memberUids.size >= 4) {
                return Result.failure(IllegalStateException("Отряд полон (макс. 4)"))
            }
            val updatedUids = lobby.memberUids + myUid
            val entry = "$myUid|${sanitizeName(myName)}|$heroId|${masterLevel.coerceIn(1, 50)}"
            val updatedEntries = lobby.memberEntries + entry
            val eventText = "${sanitizeName(myName)} подключился к штурму!"
            docRef.update(
                mapOf(
                    "memberUids" to updatedUids,
                    "memberEntries" to updatedEntries,
                    "memberCount" to updatedUids.size,
                    "lastEvent" to eventText.take(140),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                lobby.copy(
                    memberUids = updatedUids,
                    memberEntries = updatedEntries,
                    memberCount = updatedUids.size,
                    lastEvent = eventText
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "missionLobbies/$code", auth)
            Result.failure(e)
        }
    }

    suspend fun leaveMissionLobby(myUid: String, lobby: MissionLobbyDoc): Result<Unit> = try {
        val docRef = db.collection("missionLobbies").document(lobby.id)
        if (lobby.hostUid == myUid || lobby.memberUids.size <= 1) {
            docRef.delete().await()
        } else {
            val updatedUids = lobby.memberUids.filter { it != myUid }
            val updatedEntries = lobby.memberEntries.filterNot { it.startsWith("$myUid|") }
            docRef.update(
                mapOf(
                    "memberUids" to updatedUids,
                    "memberEntries" to updatedEntries,
                    "memberCount" to updatedUids.size,
                    "lastEvent" to "Один из бойцов покинул рейд",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "missionLobbies/${lobby.id}", auth)
        Result.failure(e)
    }

    suspend fun syncMissionLobbyProgress(
        lobbyId: String,
        status: String,
        waveIndex: Int,
        bossHp: Int,
        lastEvent: String
    ): Result<Unit> = try {
        val safeStatus = when (status) {
            "IN_PROGRESS", "COMPLETED" -> status
            else -> "WAITING"
        }
        db.collection("missionLobbies").document(lobbyId).update(
            mapOf(
                "status" to safeStatus,
                "waveIndex" to waveIndex.coerceIn(0, 10),
                "bossHp" to bossHp.coerceAtLeast(0),
                "lastEvent" to lastEvent.take(140),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "missionLobbies/$lobbyId", auth)
        Result.failure(e)
    }

    suspend fun publishMissionAllyAction(
        lobbyId: String,
        actionSeq: Int,
        actionPayload: String
    ): Result<Unit> = try {
        db.collection("missionLobbies").document(lobbyId).update(
            mapOf(
                "allyActionSeq" to actionSeq.coerceAtLeast(0),
                "allyLastAction" to actionPayload.take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "missionLobbies/$lobbyId", auth)
        Result.failure(e)
    }

    suspend fun publishMissionHostSnapshot(
        lobbyId: String,
        waveIndex: Int,
        bossHp: Int,
        botActionSeq: Int? = null,
        botLastAction: String? = null,
        towersHp: String? = null,
        status: String = "IN_PROGRESS"
    ): Result<Unit> = try {
        val updates = mutableMapOf<String, Any>(
            "status" to if (status == "COMPLETED") "COMPLETED" else "IN_PROGRESS",
            "waveIndex" to waveIndex.coerceIn(0, 10),
            "bossHp" to bossHp.coerceAtLeast(0),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (botActionSeq != null && botLastAction != null) {
            updates["botActionSeq"] = botActionSeq.coerceAtLeast(0)
            updates["botLastAction"] = botLastAction.take(200)
        }
        if (towersHp != null) {
            updates["towersHp"] = towersHp.take(120)
        }
        db.collection("missionLobbies").document(lobbyId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "missionLobbies/$lobbyId", auth)
        Result.failure(e)
    }

    // --- Real-Time Friend Duels (1v1) & Co-op Matches (2v2 / Sushi Co-op) ---

    fun observeMyFriendDuels(uid: String): Flow<List<FriendDuelDoc>> =
        db.collection("friendDuels")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FriendDuelDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                if (e is FirebaseFirestoreException) {
                    handleFirestoreError(e, OperationType.LIST, "friendDuels", auth)
                }
                emit(emptyList())
            }

    fun observeFriendDuelById(duelId: String): Flow<FriendDuelDoc?> =
        db.collection("friendDuels").document(duelId)
            .snapshots()
            .map { snap -> snap.toObject(FriendDuelDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(null)
            }

    suspend fun createFriendDuelInvite(
        myUid: String,
        myName: String,
        myHero: String,
        myLevel: Int,
        friend: FriendEntryDoc,
        matchKind: String = "DUEL_1V1"
    ): Result<FriendDuelDoc> {
        if (friend.friendUid == myUid) return Result.failure(IllegalArgumentException("Нельзя пригласить себя"))
        val safeKind = when (matchKind) {
            "COOP_2V2", "SUSHI_COOP" -> matchKind
            else -> "DUEL_1V1"
        }
        val codeChars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val code = buildString {
            append(when (safeKind) {
                "COOP_2V2" -> "CP"
                "SUSHI_COOP" -> "SS"
                else -> "DL"
            })
            repeat(5) { append(codeChars.random()) }
        }
        val duelId = "${code}_${System.currentTimeMillis()}".take(40)
        return try {
            val payload = mapOf(
                "duelCode" to code,
                "matchKind" to safeKind,
                "hostUid" to myUid,
                "hostName" to sanitizeName(myName),
                "hostHero" to myHero.take(40),
                "hostLevel" to myLevel.coerceIn(1, 50),
                "guestUid" to friend.friendUid,
                "guestName" to sanitizeName(friend.displayName, "Друг"),
                "guestHero" to "NIKO",
                "guestLevel" to friend.masterLevel.coerceIn(1, 50),
                "participantUids" to listOf(myUid, friend.friendUid),
                "status" to "WAITING",
                "hostLastMove" to "",
                "hostMoveSeq" to 0,
                "guestLastMove" to "",
                "guestMoveSeq" to 0,
                "botLastMove" to "",
                "botMoveSeq" to 0,
                "towersHp" to "",
                "hostCrowns" to 0,
                "guestCrowns" to 0,
                "winnerUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("friendDuels").document(duelId).set(payload).await()
            val created = db.collection("friendDuels").document(duelId).get().await()
                .toObject(FriendDuelDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FriendDuelDoc(
                    id = duelId,
                    duelCode = code,
                    matchKind = safeKind,
                    hostUid = myUid,
                    hostName = sanitizeName(myName),
                    hostHero = myHero,
                    hostLevel = myLevel.coerceIn(1, 50),
                    guestUid = friend.friendUid,
                    guestName = sanitizeName(friend.displayName, "Друг"),
                    participantUids = listOf(myUid, friend.friendUid),
                    status = "WAITING"
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friendDuels/$duelId", auth)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendDuelInvite(duelId: String, myHero: String, myLevel: Int): Result<Unit> = try {
        db.collection("friendDuels").document(duelId).update(
            mapOf(
                "status" to "ACTIVE",
                "guestHero" to myHero.take(40),
                "guestLevel" to myLevel.coerceIn(1, 50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "friendDuels/$duelId", auth)
        Result.failure(e)
    }

    suspend fun declineOrCancelFriendDuel(duelId: String, isDecline: Boolean): Result<Unit> = try {
        db.collection("friendDuels").document(duelId).update(
            mapOf(
                "status" to if (isDecline) "DECLINED" else "CANCELLED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "friendDuels/$duelId", auth)
        Result.failure(e)
    }

    suspend fun publishDuelAction(
        duelId: String,
        isHost: Boolean,
        seq: Int,
        movePayload: String
    ): Result<Unit> = try {
        val updates = if (isHost) {
            mapOf(
                "hostLastMove" to movePayload.take(120),
                "hostMoveSeq" to seq.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        } else {
            mapOf(
                "guestLastMove" to movePayload.take(120),
                "guestMoveSeq" to seq.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
        db.collection("friendDuels").document(duelId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "friendDuels/$duelId", auth)
        Result.failure(e)
    }

    suspend fun publishDuelHostBotAndTowers(
        duelId: String,
        botSeq: Int?,
        botMovePayload: String?,
        towersHp: String
    ): Result<Unit> = try {
        val updates = mutableMapOf<String, Any>(
            "towersHp" to towersHp.take(120),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (botSeq != null && botMovePayload != null) {
            updates["botMoveSeq"] = botSeq.coerceAtLeast(0)
            updates["botLastMove"] = botMovePayload.take(120)
        }
        db.collection("friendDuels").document(duelId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "friendDuels/$duelId", auth)
        Result.failure(e)
    }

    suspend fun finishFriendDuel(
        duelId: String,
        hostCrowns: Int,
        guestCrowns: Int,
        winnerUid: String
    ): Result<Unit> = try {
        db.collection("friendDuels").document(duelId).update(
            mapOf(
                "status" to "FINISHED",
                "hostCrowns" to hostCrowns.coerceIn(0, 3),
                "guestCrowns" to guestCrowns.coerceIn(0, 3),
                "winnerUid" to winnerUid.take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "friendDuels/$duelId", auth)
        Result.failure(e)
    }
}

