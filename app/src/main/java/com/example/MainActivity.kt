package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SoundEngine
import com.example.battle.BattleEngine
import com.example.battle.BattleScreen
import com.example.battle.MatchOutcome
import com.example.model.AppLanguage
import com.example.model.BattleMode
import com.example.model.BottomTab
import com.example.model.CardId
import com.example.model.L10n
import com.example.model.MissionCatalog
import com.example.social.FriendDuelDoc
import com.example.ui.components.BottomNavBar
import com.example.ui.components.CartoonText
import com.example.ui.components.CheatConsoleDialog
import com.example.ui.components.DiamondPatternBackground
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.components.TopResourceBar
import com.example.ui.screens.BattleLobbyScreen
import com.example.ui.screens.BattleSessionConfig
import com.example.ui.screens.CaseOpeningDialog
import com.example.ui.screens.ClanScreen
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.HeroSetupScreen
import com.example.ui.screens.IntroSplashScreen
import com.example.ui.screens.LobbyViewModel
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.WarehouseScreen
import com.example.ui.screens.MarketScreen
import com.example.ui.theme.BlueBright
import com.example.ui.theme.FiberClashTheme
import com.example.ui.theme.GoldBright
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as? FiberClashApplication)?.ensureFirebaseInitialized()
        enableEdgeToEdge()
        setContent {
            FiberClashTheme {
                FiberClashRoot()
            }
        }
    }
}

@Composable
fun FiberClashRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val introSoundEngine = remember { SoundEngine() }

    var showIntroSplash by remember { mutableStateOf(true) }
    var splashLanguage by remember { mutableStateOf(AppLanguage.RU) }
    var authUid by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }
    var authEmail by remember { mutableStateOf(Firebase.auth.currentUser?.email) }
    var authDisplayName by remember { mutableStateOf(Firebase.auth.currentUser?.displayName.orEmpty()) }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            authUid = firebaseAuth.currentUser?.uid
            authEmail = firebaseAuth.currentUser?.email
            authDisplayName = firebaseAuth.currentUser?.displayName.orEmpty()
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
            introSoundEngine.stopIntroMusic()
        }
    }

    if (showIntroSplash) {
        IntroSplashScreen(
            soundEngine = introSoundEngine,
            language = splashLanguage,
            onLanguageChange = { splashLanguage = it },
            onContinue = {
                introSoundEngine.stopIntroMusic()
                showIntroSplash = false
            }
        )
        return
    }

    val currentUid = authUid
    if (currentUid == null) {
        GoogleAuthScreen(
            soundEngine = introSoundEngine,
            language = splashLanguage,
            onLanguageChange = { splashLanguage = it }
        )
        return
    }

    key(currentUid) {
        val application = context.applicationContext as Application
        val vm: LobbyViewModel = viewModel(
            key = "LobbyVM_$currentUid",
            factory = LobbyViewModel.Factory(application, currentUid)
        )
        AuthenticatedAppShell(
            vm = vm,
            myEmail = authEmail,
            defaultGoogleName = authDisplayName,
            initialLanguage = splashLanguage,
            onSignOut = {
                scope.launch {
                    withContext(NonCancellable) {
                        runCatching {
                            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                        }
                        Firebase.auth.signOut()
                    }
                }
            }
        )
    }
}

@Composable
private fun AuthenticatedAppShell(
    vm: LobbyViewModel,
    myEmail: String?,
    defaultGoogleName: String,
    initialLanguage: AppLanguage,
    onSignOut: () -> Unit
) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val nowMs by vm.nowMs.collectAsStateWithLifecycle()
    val openedChestReward by vm.openedChestReward.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    val friendsState by vm.friendsState.collectAsStateWithLifecycle()
    val incomingRequestsState by vm.incomingRequestsState.collectAsStateWithLifecycle()
    val lanPeers by vm.lanPeers.collectAsStateWithLifecycle()
    val lanScanning by vm.lanScanning.collectAsStateWithLifecycle()
    val groupsState by vm.groupsState.collectAsStateWithLifecycle()
    val selectedGroupId by vm.selectedGroupId.collectAsStateWithLifecycle()
    val groupMessagesState by vm.activeGroupMessagesState.collectAsStateWithLifecycle()
    val openMissionLobbiesState by vm.openMissionLobbiesState.collectAsStateWithLifecycle()
    val activeMissionLobby by vm.activeMissionLobby.collectAsStateWithLifecycle()
    val myFriendDuels by vm.myFriendDuels.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(BottomTab.BATTLE) }
    var activeBattleSession by remember { mutableStateOf<BattleSessionConfig?>(null) }
    var showLobbyCheatConsole by remember { mutableStateOf(false) }
    var launchedDuelIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val incomingDuelInvite = myFriendDuels.firstOrNull { it.status == "WAITING" && it.guestUid == vm.uid }
    val activeOutgoingDuel = myFriendDuels.firstOrNull { it.status == "WAITING" && it.hostUid == vm.uid }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2500L)
            vm.clearToast()
        }
    }

    // Auto-join co-op mission raid when host launches the lobby
    LaunchedEffect(activeMissionLobby?.status, activeMissionLobby?.id) {
        val lobby = activeMissionLobby
        if (lobby != null && lobby.status == "IN_PROGRESS" && activeBattleSession == null) {
            val mission = MissionCatalog.get(lobby.missionId)
            val teammates = lobby.parsedMembers().filter { it.uid != vm.uid }.map { it.name }
            activeBattleSession = BattleSessionConfig(
                mode = BattleMode.MISSION,
                mission = mission,
                coopLobbyId = lobby.id,
                coopTeammates = teammates,
                coopAllyName = teammates.firstOrNull(),
                isOnlineCoop = true,
                isCoopHost = (lobby.hostUid == vm.uid)
            )
        }
    }

    // Auto-launch Friend Duel (1v1) or Friend Shared Co-op (2v2 / Sushi Co-op) when both friends are ACTIVE
    LaunchedEffect(myFriendDuels) {
        val activeDuel = myFriendDuels.firstOrNull { it.status == "ACTIVE" && !launchedDuelIds.contains(it.id) }
        if (activeDuel != null && activeBattleSession == null) {
            launchedDuelIds = launchedDuelIds + activeDuel.id
            val isHost = activeDuel.hostUid == vm.uid
            val friendName = if (isHost) activeDuel.guestName else activeDuel.hostName
            when (activeDuel.matchKind) {
                "COOP_2V2" -> activeBattleSession = BattleSessionConfig(
                    mode = BattleMode.TWO_V_TWO,
                    duelId = activeDuel.id,
                    coopTeammates = listOf(friendName),
                    coopAllyName = friendName,
                    isOnlineCoop = true,
                    isCoopHost = isHost
                )
                "SUSHI_COOP" -> activeBattleSession = BattleSessionConfig(
                    mode = BattleMode.SUSHI_RAID,
                    duelId = activeDuel.id,
                    coopTeammates = listOf(friendName),
                    coopAllyName = friendName,
                    isOnlineCoop = true,
                    isCoopHost = isHost
                )
                else -> activeBattleSession = BattleSessionConfig(
                    mode = BattleMode.FRIEND_DUEL,
                    duelId = activeDuel.id,
                    duelOpponentName = friendName,
                    isOnlineCoop = false,
                    isCoopHost = isHost
                )
            }
        }
    }

    // Step 1 after Google Auth: Choose Hero Name & Photo
    if (!progress.onboardingCompleted) {
        HeroSetupScreen(
            initialName = progress.playerName.ifBlank { defaultGoogleName },
            initialPhotoUri = progress.heroPhotoUri,
            language = if (progress.playerName.isBlank()) initialLanguage else progress.language,
            onLanguageChange = { vm.setLanguage(it) },
            onCompleteSetup = { name, photoPath, lang ->
                vm.completeOnboarding(name, photoPath, lang)
            },
            onUiClick = { vm.playUiClick() }
        )
        return
    }

    // Step 2 after Hero Setup: Mandatory Tutorial Battle before main lobby
    if (!progress.tutorialCompleted) {
        BattleScreen(
            progress = progress,
            mode = BattleMode.TUTORIAL,
            soundEngine = vm.soundEngine,
            hapticHelper = vm.hapticHelper,
            onMatchFinished = { summary ->
                vm.recordBattleResult(summary)
            },
            onAbortExit = {
                // Tutorial cannot be skipped completely without recording completion or replaying
            }
        )
        return
    }

    val upgradeableCount = progress.cards.values.count {
        val req = it.requiredShardsForNext()
        it.unlocked && req > 0 && it.shards >= req
    }

    val battleConfig = activeBattleSession
    if (battleConfig != null) {
        var activeEngine by remember(battleConfig) { mutableStateOf<BattleEngine?>(null) }
        var localMoveSeq by remember(battleConfig) { mutableIntStateOf(0) }
        var botMoveSeq by remember(battleConfig) { mutableIntStateOf(0) }
        var lastRemotePlayerSeq by remember(battleConfig) { mutableIntStateOf(0) }
        var lastRemoteBotSeq by remember(battleConfig) { mutableIntStateOf(0) }

        val activeDuelId = battleConfig.duelId
        if (activeDuelId != null) {
            val liveDuel by vm.observeFriendDuelById(activeDuelId).collectAsStateWithLifecycle(initialValue = null)
            LaunchedEffect(liveDuel, activeEngine) {
                val eng = activeEngine ?: return@LaunchedEffect
                val duel = liveDuel ?: return@LaunchedEffect
                val isHost = duel.hostUid == vm.uid
                val remoteSeq = if (isHost) duel.guestMoveSeq else duel.hostMoveSeq
                val remotePayload = if (isHost) duel.guestLastMove else duel.hostLastMove
                val remoteName = if (isHost) duel.guestName else duel.hostName
                if (remoteSeq > lastRemotePlayerSeq && remotePayload.isNotBlank()) {
                    lastRemotePlayerSeq = remoteSeq
                    val parts = remotePayload.split('|')
                    when (parts.firstOrNull()) {
                        "ULT" -> if (battleConfig.isOnlineCoop) eng.applyRemoteAllySuperpower(remoteName)
                        "CARD" -> {
                            val cid = runCatching { CardId.valueOf(parts.getOrNull(1).orEmpty()) }.getOrNull()
                            val nx = parts.getOrNull(2)?.toFloatOrNull() ?: 0.5f
                            val ny = parts.getOrNull(3)?.toFloatOrNull() ?: 0.72f
                            if (cid != null) {
                                if (battleConfig.isOnlineCoop) {
                                    eng.applyRemoteAllyCardPlay(remoteName, cid, nx, ny)
                                } else {
                                    eng.applyRemoteDuelCardPlay(cid, nx, ny)
                                }
                            }
                        }
                    }
                }
                if (battleConfig.isOnlineCoop && !isHost) {
                    if (duel.botMoveSeq > lastRemoteBotSeq && duel.botLastMove.isNotBlank()) {
                        lastRemoteBotSeq = duel.botMoveSeq
                        val parts = duel.botLastMove.split('|')
                        if (parts.firstOrNull() == "BOT") {
                            val cid = runCatching { CardId.valueOf(parts.getOrNull(1).orEmpty()) }.getOrNull()
                            val nx = parts.getOrNull(2)?.toFloatOrNull() ?: 0.5f
                            val ny = parts.getOrNull(3)?.toFloatOrNull() ?: 0.25f
                            val lvl = parts.getOrNull(4)?.toIntOrNull() ?: 1
                            if (cid != null) eng.applyRemoteEnemyCardPlay(cid, nx, ny, lvl)
                        }
                    }
                    if (duel.towersHp.isNotBlank()) {
                        eng.reconcileTowersHp(duel.towersHp)
                    }
                }
            }
            if (battleConfig.isOnlineCoop && battleConfig.isCoopHost) {
                LaunchedEffect(activeDuelId, activeEngine) {
                    while (true) {
                        delay(700L)
                        val eng = activeEngine ?: continue
                        if (eng.state.value.matchSummary != null) break
                        vm.publishDuelHostBotAndTowers(activeDuelId, null, null, eng.towersHpSnapshotCsv())
                    }
                }
            }
        }

        val activeCoopLobbyId = battleConfig.coopLobbyId
        if (activeCoopLobbyId != null) {
            val liveLobby by vm.observeMissionLobbyById(activeCoopLobbyId).collectAsStateWithLifecycle(initialValue = null)
            LaunchedEffect(liveLobby, activeEngine) {
                val eng = activeEngine ?: return@LaunchedEffect
                val lobby = liveLobby ?: return@LaunchedEffect
                if (battleConfig.isCoopHost) {
                    if (lobby.allyActionSeq > lastRemotePlayerSeq && lobby.allyLastAction.isNotBlank()) {
                        lastRemotePlayerSeq = lobby.allyActionSeq
                        val parts = lobby.allyLastAction.split('|')
                        val allyName = parts.getOrNull(1) ?: (battleConfig.coopAllyName ?: "Ally")
                        when (parts.firstOrNull()) {
                            "ULT" -> eng.applyRemoteAllySuperpower(allyName)
                            "CARD" -> {
                                val cid = runCatching { CardId.valueOf(parts.getOrNull(2).orEmpty()) }.getOrNull()
                                val nx = parts.getOrNull(3)?.toFloatOrNull() ?: 0.5f
                                val ny = parts.getOrNull(4)?.toFloatOrNull() ?: 0.72f
                                if (cid != null) eng.applyRemoteAllyCardPlay(allyName, cid, nx, ny)
                            }
                        }
                    }
                } else {
                    if (lobby.botActionSeq > lastRemoteBotSeq && lobby.botLastAction.isNotBlank()) {
                        lastRemoteBotSeq = lobby.botActionSeq
                        val parts = lobby.botLastAction.split('|')
                        when (parts.firstOrNull()) {
                            "BOT" -> {
                                val cid = runCatching { CardId.valueOf(parts.getOrNull(1).orEmpty()) }.getOrNull()
                                val nx = parts.getOrNull(2)?.toFloatOrNull() ?: 0.5f
                                val ny = parts.getOrNull(3)?.toFloatOrNull() ?: 0.25f
                                val lvl = parts.getOrNull(4)?.toIntOrNull() ?: 1
                                if (cid != null) eng.applyRemoteEnemyCardPlay(cid, nx, ny, lvl)
                            }
                            "ALLY" -> {
                                val allyName = parts.getOrNull(1) ?: "Host"
                                val cid = runCatching { CardId.valueOf(parts.getOrNull(2).orEmpty()) }.getOrNull()
                                val nx = parts.getOrNull(3)?.toFloatOrNull() ?: 0.5f
                                val ny = parts.getOrNull(4)?.toFloatOrNull() ?: 0.72f
                                if (cid != null) eng.applyRemoteAllyCardPlay(allyName, cid, nx, ny)
                            }
                            "ALLY_ULT" -> eng.applyRemoteAllySuperpower(parts.getOrNull(1) ?: "Host")
                        }
                    }
                    if (lobby.towersHp.isNotBlank()) {
                        eng.reconcileTowersHp(lobby.towersHp)
                    }
                }
            }
        }

        BattleScreen(
            progress = progress,
            mode = battleConfig.mode,
            soundEngine = vm.soundEngine,
            hapticHelper = vm.hapticHelper,
            mission = battleConfig.mission,
            coopLobbyId = battleConfig.coopLobbyId,
            coopTeammates = battleConfig.coopTeammates,
            duelOpponentNameOverride = battleConfig.duelOpponentName,
            coopAllyNameOverride = battleConfig.coopAllyName,
            isOnlineCoop = battleConfig.isOnlineCoop,
            isCoopHost = battleConfig.isCoopHost,
            onExecuteCheatCode = { cmd -> vm.executeCheatCode(cmd) },
            onRegisterEngine = { eng -> activeEngine = eng },
            onLocalCardDeployed = { cardId, ax, ay ->
                val nx = (ax / BattleEngine.ARENA_WIDTH).coerceIn(0.05f, 0.95f)
                val ny = (ay / BattleEngine.ARENA_HEIGHT).coerceIn(0.05f, 0.95f)
                if (activeDuelId != null) {
                    localMoveSeq += 1
                    vm.publishDuelAction(activeDuelId, battleConfig.isCoopHost, localMoveSeq, "CARD|${cardId.name}|$nx|$ny")
                } else if (activeCoopLobbyId != null) {
                    if (battleConfig.isCoopHost) {
                        botMoveSeq += 1
                        val eng = activeEngine
                        val bossHp = eng?.state?.value?.towers?.firstOrNull { it.id == "b_arlo" }?.hp ?: 0
                        vm.publishMissionHostSnapshot(
                            lobbyId = activeCoopLobbyId,
                            waveIndex = eng?.state?.value?.currentWave ?: 1,
                            bossHp = bossHp,
                            botSeq = botMoveSeq,
                            botPayload = "ALLY|${progress.playerName}|${cardId.name}|$nx|$ny",
                            towersHp = eng?.towersHpSnapshotCsv()
                        )
                    } else {
                        localMoveSeq += 1
                        vm.publishMissionAllyAction(activeCoopLobbyId, localMoveSeq, "CARD|${progress.playerName}|${cardId.name}|$nx|$ny")
                    }
                }
            },
            onLocalSuperpowerActivated = {
                if (activeDuelId != null && battleConfig.isOnlineCoop) {
                    localMoveSeq += 1
                    vm.publishDuelAction(activeDuelId, battleConfig.isCoopHost, localMoveSeq, "ULT")
                } else if (activeCoopLobbyId != null) {
                    if (battleConfig.isCoopHost) {
                        botMoveSeq += 1
                        val eng = activeEngine
                        val bossHp = eng?.state?.value?.towers?.firstOrNull { it.id == "b_arlo" }?.hp ?: 0
                        vm.publishMissionHostSnapshot(
                            lobbyId = activeCoopLobbyId,
                            waveIndex = eng?.state?.value?.currentWave ?: 1,
                            bossHp = bossHp,
                            botSeq = botMoveSeq,
                            botPayload = "ALLY_ULT|${progress.playerName}"
                        )
                    } else {
                        localMoveSeq += 1
                        vm.publishMissionAllyAction(activeCoopLobbyId, localMoveSeq, "ULT|${progress.playerName}")
                    }
                }
            },
            onCoopHostBotDeployed = { cardId, bx, by, lvl ->
                val nx = (bx / BattleEngine.ARENA_WIDTH).coerceIn(0.05f, 0.95f)
                val ny = (by / BattleEngine.ARENA_HEIGHT).coerceIn(0.05f, 0.95f)
                if (activeDuelId != null && battleConfig.isOnlineCoop && battleConfig.isCoopHost) {
                    botMoveSeq += 1
                    val eng = activeEngine
                    vm.publishDuelHostBotAndTowers(
                        duelId = activeDuelId,
                        botSeq = botMoveSeq,
                        botPayload = "BOT|${cardId.name}|$nx|$ny|$lvl",
                        towersHp = eng?.towersHpSnapshotCsv().orEmpty()
                    )
                } else if (activeCoopLobbyId != null && battleConfig.isCoopHost) {
                    botMoveSeq += 1
                    val eng = activeEngine
                    val bossHp = eng?.state?.value?.towers?.firstOrNull { it.id == "b_arlo" }?.hp ?: 0
                    vm.publishMissionHostSnapshot(
                        lobbyId = activeCoopLobbyId,
                        waveIndex = eng?.state?.value?.currentWave ?: 1,
                        bossHp = bossHp,
                        botSeq = botMoveSeq,
                        botPayload = "BOT|${cardId.name}|$nx|$ny|$lvl",
                        towersHp = eng?.towersHpSnapshotCsv()
                    )
                }
            },
            onSyncCoopWave = { waveIdx, bossHp, eventText ->
                activeCoopLobbyId?.let { lid ->
                    if (battleConfig.isCoopHost) {
                        vm.syncCoopWave(lid, waveIdx, bossHp, eventText)
                    }
                }
            },
            onMatchFinished = { summary ->
                if (activeDuelId != null) {
                    val hostCrowns = if (battleConfig.isCoopHost) summary.playerCrowns else summary.botCrowns
                    val guestCrowns = if (battleConfig.isCoopHost) summary.botCrowns else summary.playerCrowns
                    val winnerUid = if (summary.outcome == MatchOutcome.VICTORY) vm.uid else ""
                    vm.finishFriendDuel(activeDuelId, hostCrowns, guestCrowns, winnerUid)
                }
                vm.recordBattleResult(summary)
                activeBattleSession = null
            },
            onAbortExit = {
                if (activeDuelId != null) {
                    vm.finishFriendDuel(activeDuelId, 0, 0, "")
                }
                activeBattleSession = null
            }
        )
    } else {
        BackHandler(enabled = selectedTab != BottomTab.BATTLE) {
            selectedTab = BottomTab.BATTLE
        }

        DiamondPatternBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                TopResourceBar(
                    progress = progress,
                    onResourceClick = {
                        vm.playUiClick()
                        selectedTab = BottomTab.WAREHOUSE
                    }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (selectedTab) {
                        BottomTab.SHOP -> MarketScreen(progress = progress, onAction = vm::applyMarket, onUpgrade = vm::upgradeCard)
                        BottomTab.WAREHOUSE -> WarehouseScreen(
                            progress = progress,
                            nowMs = nowMs,
                            onStartOrOpenSlot = { slotIdx -> vm.openChestNow(slotIdx, instantWithCrystals = false) },
                            onInstantOpenSlot = { slotIdx -> vm.openChestNow(slotIdx, instantWithCrystals = true) },
                            onBuyChest = { type -> vm.buyChestInWarehouse(type) },
                            onUiClick = { vm.playUiClick() }
                        )

                        BottomTab.COLLECTION -> CollectionScreen(
                            progress = progress,
                            onSelectBrigadier = { id -> vm.selectBrigadier(id) },
                            onSelectPartnerBrigadier = { id -> vm.selectPartnerBrigadier(id) },
                            onBuySuperpower = { id -> vm.buyOrUnlockSuperpower(id) },
                            onUpgradeCard = { id -> vm.upgradeCard(id) },
                            onSwapCardInDeck = { newId, slot -> vm.swapCardInDeck(newId, slot) },
                            onSelectDeckSlot = { slotIdx -> vm.selectDeckSlot(slotIdx) },
                            onApplyDeckArchetype = { arch -> vm.applyDeckArchetype(arch) },
                            onUiClick = { vm.playUiClick() }
                        )

                        BottomTab.BATTLE -> BattleLobbyScreen(
                            progress = progress,
                            nowMs = nowMs,
                            friendsState = friendsState,
                            groupsState = groupsState,
                            onStartBattle = { mode ->
                                activeBattleSession = BattleSessionConfig(mode = mode)
                            },
                            onStartMission = { mission ->
                                activeBattleSession = BattleSessionConfig(
                                    mode = BattleMode.MISSION,
                                    mission = mission
                                )
                            },
                            onOpenClanTab = { selectedTab = BottomTab.CLAN },
                            onOpenTournamentsTab = { selectedTab = BottomTab.TOURNAMENTS },
                            onChestClick = { slotIdx -> vm.openChestNow(slotIdx, instantWithCrystals = false) },
                            onChestInstantOpen = { slotIdx -> vm.openChestNow(slotIdx, instantWithCrystals = true) },
                            onClaimMilestone = { milestone -> vm.claimMilestone(milestone) },
                            onSetLanguage = { lang -> vm.setLanguage(lang) },
                            onToggleSound = { enabled -> vm.toggleSound(enabled) },
                            onSetMusicVolume = { vol -> vm.setMusicVolume(vol) },
                            onSetSfxVolume = { vol -> vm.setSfxVolume(vol) },
                            onToggleVibration = { enabled -> vm.toggleVibration(enabled) },
                            onOpenCheatConsole = { showLobbyCheatConsole = true },
                            onResetProgress = { vm.resetProgress() },
                            onSignOut = onSignOut,
                            onUiClick = { vm.playUiClick() }
                        )

                        BottomTab.CLAN -> ClanScreen(
                            progress = progress,
                            myUid = vm.uid,
                            myEmail = myEmail,
                            friendsState = friendsState,
                            incomingRequestsState = incomingRequestsState,
                            lanPeers = lanPeers,
                            lanScanning = lanScanning,
                            groupsState = groupsState,
                            selectedGroupId = selectedGroupId,
                            groupMessagesState = groupMessagesState,
                            onSendInternetFriendRequest = { q -> vm.sendInternetFriendRequest(q) },
                            onAcceptFriendRequest = { r -> vm.acceptFriendRequest(r) },
                            onDeclineFriendRequest = { r -> vm.declineFriendRequest(r) },
                            onAddLanPeer = { p -> vm.addLanPeerFriend(p) },
                            onRemoveFriend = { fid -> vm.removeFriend(fid) },
                            onSelectGroup = { gid -> vm.selectGroup(gid) },
                            onCreateGroup = { name -> vm.createGroup(name) },
                            onJoinGroupByCode = { code -> vm.joinGroupByCode(code) },
                            onLeaveGroup = { grp -> vm.leaveGroup(grp) },
                            onRequestCards = { grp, cid -> vm.requestGroupCards(grp, cid) },
                            onSendChat = { grp, msg -> vm.sendGroupChat(grp, msg) },
                            onStartClanWarBattle = {
                                activeBattleSession = BattleSessionConfig(mode = BattleMode.CLAN_WAR)
                            },
                            activeOutgoingDuel = activeOutgoingDuel,
                            onChallengeFriend = { friend, kind -> vm.challengeFriend(friend, kind) },
                            onCancelDuelInvite = { duel -> vm.declineOrCancelFriendDuel(duel, isDecline = false) },
                            onUiClick = { vm.playUiClick() }
                        )

                        BottomTab.TOURNAMENTS -> MissionsScreen(
                            progress = progress,
                            myUid = vm.uid,
                            openLobbiesState = openMissionLobbiesState,
                            activeLobby = activeMissionLobby,
                            onStartSoloMission = { mission ->
                                activeBattleSession = BattleSessionConfig(
                                    mode = BattleMode.MISSION,
                                    mission = mission
                                )
                            },
                            onCreateCoopLobby = { mission -> vm.createCoopLobby(mission) },
                            onJoinCoopLobby = { code -> vm.joinCoopLobby(code) },
                            onLeaveCoopLobby = { lobby -> vm.leaveCoopLobby(lobby) },
                            onLaunchCoopMission = { lobby ->
                                vm.markCoopLobbyStarted(lobby)
                                val mission = MissionCatalog.get(lobby.missionId)
                                val teammates = lobby.parsedMembers().filter { it.uid != vm.uid }.map { it.name }
                                activeBattleSession = BattleSessionConfig(
                                    mode = BattleMode.MISSION,
                                    mission = mission,
                                    coopLobbyId = lobby.id,
                                    coopTeammates = teammates,
                                    coopAllyName = teammates.firstOrNull(),
                                    isOnlineCoop = true,
                                    isCoopHost = (lobby.hostUid == vm.uid)
                                )
                            },
                            onStartMode = { mode ->
                                activeBattleSession = BattleSessionConfig(mode = mode)
                            },
                            onOpenSushiMultiplayer = {
                                selectedTab = BottomTab.CLAN
                            },
                            onUiClick = { vm.playUiClick() }
                        )
                    }
                }

                BottomNavBar(
                    selectedTab = selectedTab,
                    upgradeableCount = upgradeableCount,
                    language = progress.language,
                    onSelectTab = { tab ->
                        vm.playUiClick()
                        selectedTab = tab
                    }
                )
            }

            openedChestReward?.let { reward ->
                CaseOpeningDialog(
                    reward = reward,
                    language = progress.language,
                    onDismiss = { vm.dismissChestReward() }
                )
            }

            if (showLobbyCheatConsole) {
                CheatConsoleDialog(
                    lang = progress.language,
                    isSpeedActive = progress.cheatSpeedActive,
                    onExecuteCommand = { cmd -> vm.executeCheatCode(cmd) },
                    onDismiss = { showLobbyCheatConsole = false }
                )
            }

            if (incomingDuelInvite != null) {
                FriendDuelInviteModal(
                    duel = incomingDuelInvite,
                    lang = progress.language,
                    onAccept = { vm.acceptFriendDuel(incomingDuelInvite) },
                    onDecline = { vm.declineOrCancelFriendDuel(incomingDuelInvite, isDecline = true) }
                )
            }

            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 86.dp, start = 20.dp, end = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(Color(0xEE0B1024), RoundedCornerShape(14.dp))
                        .border(2.dp, GoldBright, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    CartoonText(
                        text = toastMessage.orEmpty(),
                        fontSize = 13.sp,
                        color = GoldBright,
                        maxLines = 2,
                        strokeWidthPx = 3.5f
                    )
                }
            }
        }
    }
}

@Composable
private fun FriendDuelInviteModal(
    duel: FriendDuelDoc,
    lang: AppLanguage,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val modeTitle = when (duel.matchKind) {
        "COOP_2V2" -> L10n.t(lang, "Совместный Кооп 2v2", "Co-op 2v2 Insieme")
        "SUSHI_COOP" -> L10n.t(lang, "Кооп Рейд «Суши»", "Raid Co-op «Sushi»")
        else -> L10n.t(lang, "Дружеская Дуэль 1v1", "Duello Amichevole 1v1")
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA050714))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .background(Color(0xFF1E1B4B), RoundedCornerShape(20.dp))
                .border(3.dp, GoldBright, RoundedCornerShape(20.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CartoonText(modeTitle, fontSize = 18.sp, color = GoldBright, strokeWidthPx = 4.5f)
            Spacer(Modifier.height(8.dp))
            CartoonText(
                text = L10n.t(
                    lang,
                    "${duel.hostName} приглашает вас в бой! (${duel.duelCode})",
                    "${duel.hostName} ti invita in battaglia! (${duel.duelCode})"
                ),
                fontSize = 13.sp,
                color = BlueBright,
                maxLines = 2,
                strokeWidthPx = 3f
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlossyButton(
                    text = L10n.t(lang, "Отмена", "Rifiuta"),
                    onClick = onDecline,
                    style = GlossyStyle.RED,
                    height = 48.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("decline_duel_button")
                )
                GlossyButton(
                    text = L10n.t(lang, "В БОЙ!", "ACCETTA!"),
                    onClick = onAccept,
                    style = GlossyStyle.GREEN,
                    height = 48.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("accept_duel_button")
                )
            }
        }
    }
}
