package com.example.battle

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.model.AppLanguage
import com.example.model.ArenaId
import com.example.model.BattleMode
import com.example.model.CardCatalog
import com.example.model.CardId
import com.example.model.BattleEmote
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import kotlinx.coroutines.delay
import com.example.model.CardRarity
import com.example.model.CardType
import com.example.model.ChaosModifierId
import com.example.model.HeroSynergyCatalog
import com.example.model.L10n
import com.example.model.MissionDefinition
import com.example.model.PlayerProgress
import com.example.ui.art.CardArtworkCanvas
import com.example.ui.components.CartoonText
import com.example.ui.components.CheatConsoleDialog
import com.example.ui.components.DbmDroplet
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.theme.BlueBright
import com.example.ui.theme.CrystalGreen
import com.example.ui.theme.DbmGlow
import com.example.ui.theme.DbmPink
import com.example.ui.theme.EuroGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GreenBright
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.RarityCommonFrame
import com.example.ui.theme.RarityEpicFrame
import com.example.ui.theme.RarityLegendaryGold
import com.example.ui.theme.RarityRareFrame
import com.example.ui.theme.RedBright
import com.example.ui.theme.RedMid
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val GoldMidColor = Color(0xFFFFB200)

private data class PhaserAssetReport(
    val loadedAtlases: List<String> = emptyList(),
    val failedAssets: List<String> = emptyList(),
    val animationsRegistered: Int = 0,
    val missingEntities: List<String> = emptyList(),
    val partialEntities: List<String> = emptyList(),
    val runtimeMissingObserved: List<String> = emptyList(),
    val premiumCardArt: Int = 0,
    val completeRedrawLoaded: Int = 0,
    val completeRedrawMissing: List<String> = emptyList(),
    val environmentRedrawn: Boolean = false,
    val effectsRedrawn: Boolean = false,
    val renderer: String = "Phaser 3"
)

@Composable
fun BattleScreen(
    progress: PlayerProgress,
    mode: BattleMode,
    soundEngine: SoundEngine,
    hapticHelper: HapticHelper,
    mission: MissionDefinition? = null,
    coopLobbyId: String? = null,
    coopTeammates: List<String> = emptyList(),
    duelOpponentNameOverride: String? = null,
    coopAllyNameOverride: String? = null,
    isOnlineCoop: Boolean = false,
    isCoopHost: Boolean = true,
    onExecuteCheatCode: (String) -> String = { "" },
    onRegisterEngine: (BattleEngine) -> Unit = {},
    onLocalCardDeployed: ((CardId, Float, Float) -> Unit)? = null,
    onLocalSuperpowerActivated: (() -> Unit)? = null,
    onCoopHostBotDeployed: ((CardId, Float, Float, Int) -> Unit)? = null,
    onSyncCoopWave: (waveIndex: Int, bossHp: Int, eventText: String) -> Unit = { _, _, _ -> },
    onMatchFinished: (MatchSummary) -> Unit,
    onAbortExit: () -> Unit
) {
    val context = LocalContext.current
    val engine = remember(mode, mission?.id, coopLobbyId, duelOpponentNameOverride, coopAllyNameOverride, isOnlineCoop, isCoopHost) {
        BattleEngine(
            progress = progress,
            mode = mode,
            soundEngine = soundEngine,
            hapticHelper = hapticHelper,
            mission = mission,
            coopLobbyId = coopLobbyId,
            coopTeammates = coopTeammates,
            duelOpponentNameOverride = duelOpponentNameOverride,
            coopAllyNameOverride = coopAllyNameOverride,
            isOnlineCoop = isOnlineCoop,
            isCoopHost = isCoopHost,
            onLocalCardDeployed = onLocalCardDeployed,
            onLocalSuperpowerActivated = onLocalSuperpowerActivated,
            onCoopHostBotDeployed = onCoopHostBotDeployed
        )
    }
    LaunchedEffect(engine) {
        onRegisterEngine(engine)
    }
    val state by engine.state.collectAsStateWithLifecycle()
    val composeHaptics = LocalHapticFeedback.current
    val lang = state.language

    var showExitConfirm by remember { mutableStateOf(false) }
    var showDiagnosticsModal by remember { mutableStateOf(false) }
    var showCheatConsole by remember { mutableStateOf(false) }
    var phaserReady by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var assetReport by remember { mutableStateOf(PhaserAssetReport()) }
    var runtimeObservedMissing by remember { mutableStateOf<Set<String>>(emptySet()) }

    BackHandler(enabled = state.matchSummary == null) {
        if (showCheatConsole) {
            showCheatConsole = false
        } else if (mode != BattleMode.TUTORIAL) {
            showExitConfirm = true
        }
    }

    // Dynamic Battle March / Japanese Sushi Music (switches tempo on Overdrive / Overtime)
    val isJapaneseTrack = mode == BattleMode.SUSHI_RAID
    DisposableEffect(soundEngine, isJapaneseTrack) {
        soundEngine.startBattleMusic(
            overdrive = state.isOverdrive || state.isOvertime,
            isJapanese = isJapaneseTrack
        )
        onDispose {
            soundEngine.stopBattleMusic()
        }
    }
    LaunchedEffect(state.isOverdrive, state.isOvertime, state.matchSummary, isJapaneseTrack) {
        if (state.matchSummary != null) {
            soundEngine.stopBattleMusic()
        } else if (!isJapaneseTrack) {
            soundEngine.setBattleOverdrive(state.isOverdrive || state.isOvertime)
        }
    }

    // Main simulation loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    engine.step(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    // Periodically push wave & boss HP to Firestore when playing co-op
    var lastSyncedWave by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.currentWave, state.matchSummary) {
        if (coopLobbyId != null && state.currentWave != lastSyncedWave) {
            lastSyncedWave = state.currentWave
            val bossHp = state.towers.firstOrNull { it.id == "b_arlo" }?.hp ?: 0
            val event = state.bannerMessage ?: "Волна ${state.currentWave}/${state.totalWaves}"
            onSyncCoopWave(state.currentWave, bossHp, event)
        }
    }

    var arenaBounds by remember { mutableStateOf(Rect.Zero) }
    var draggedSlot by remember { mutableStateOf<Int?>(null) }
    var dragRootPos by remember { mutableStateOf<Offset?>(null) }

    fun rootToArena(rootOffset: Offset): Offset? {
        if (arenaBounds.isEmpty) return null
        val relX = (rootOffset.x - arenaBounds.left) / arenaBounds.width
        val relY = (rootOffset.y - arenaBounds.top) / arenaBounds.height
        return Offset(
            x = relX * BattleEngine.ARENA_WIDTH,
            y = relY * BattleEngine.ARENA_HEIGHT
        )
    }

    val activePreviewCardId: CardId? = when {
        draggedSlot != null -> state.hand.getOrNull(draggedSlot!!)
        state.selectedSlotIndex != null -> state.hand.getOrNull(state.selectedSlotIndex!!)
        else -> null
    }
    val dragArenaPos: Offset? = dragRootPos?.let { rootToArena(it) }

    // Send at most 30 snapshots per second. Phaser independently draws at display refresh rate.
    // Backpressure: don't enqueue a new WebView evaluation before the previous one completes.
    val latestPreview by rememberUpdatedState(activePreviewCardId)
    val latestDrag by rememberUpdatedState(dragArenaPos)
    LaunchedEffect(phaserReady, webViewRef, engine, progress) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!phaserReady) return@LaunchedEffect
        var waitingForJs = false
        var lastSentAt = 0L
        while (true) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (!waitingForJs && now - lastSentAt >= 33L) {
                val preview = latestPreview
                val drag = latestDrag
                val valid = preview != null && drag != null && engine.canPlayerDeployAt(preview, drag.x, drag.y)
                val jsonPayload = serializeBattleStateToPhaserJson(
                    state = engine.state.value, previewCardId = preview,
                    dragArenaPos = drag, dragValid = valid, progress = progress
                )
                val quoted = JSONObject.quote(jsonPayload)
                waitingForJs = true
                lastSentAt = now
                wv.evaluateJavascript("window.FiberArena && window.FiberArena.updateState($quoted);") {
                    waitingForJs = false
                }
            }
            delay(8L)
        }
    }

    // Do not move the entire Android UI or its drag coordinates on every explosion.

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1428))
            .graphicsLayer { clip = true }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BattleTopHud(
                state = state,
                canAbort = mode != BattleMode.TUTORIAL,
                onOpenCheatConsole = { showCheatConsole = true },
                onExitClick = { showExitConfirm = true }
            )

            // Mission Wave / Boss Bar
            if (mode == BattleMode.MISSION) {
                val bossTower = state.towers.firstOrNull { it.id == "b_arlo" }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E1B4B))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CartoonText(
                        "${state.missionTitle.orEmpty()} • ${L10n.t(lang, "Волна", "Ondata")} ${state.currentWave}/${state.totalWaves}",
                        fontSize = 11.sp,
                        color = GoldBright,
                        strokeWidthPx = 3.5f
                    )
                    if (bossTower != null) {
                        CartoonText(
                            "BOSS HP: ${bossTower.hp}",
                            fontSize = 11.sp,
                            color = RedBright,
                            strokeWidthPx = 3.5f
                        )
                    }
                }
            }

            // Sushi Raid Boss & Uramaki Restores Bar
            if (mode == BattleMode.SUSHI_RAID) {
                val samurai = state.towers.firstOrNull { it.id == "b_arlo" }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF7F1D1D))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val coopText = if (state.allyTeammateName != null) " • ${state.allyTeammateName}" else ""
                    CartoonText(
                        text = L10n.t(
                            lang,
                            "СУШИ • Урамаки: ${state.sushiRestoresUsed}/3$coopText",
                            "SUSHI • Uramaki: ${state.sushiRestoresUsed}/3$coopText"
                        ),
                        fontSize = 11.sp,
                        color = GoldBright,
                        strokeWidthPx = 3.5f
                    )
                    if (samurai != null) {
                        CartoonText(
                            text = "SAMURAI: ${samurai.hp}",
                            fontSize = 11.sp,
                            color = Color.White,
                            strokeWidthPx = 3.5f
                        )
                    }
                }
            }

            // Active C.H.A.O.S. Mode Modifiers Strip / 2v2 Ally Banner
            if (mode == BattleMode.CHAOS_MODE || mode == BattleMode.TWO_V_TWO) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF111827))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (mode == BattleMode.CHAOS_MODE) {
                        val variantTitle = state.chaosVariant?.localizedTitle(lang) ?: "C.H.A.O.S."
                        CartoonText(
                            text = variantTitle,
                            fontSize = 10.sp,
                            color = PurpleBright,
                            strokeWidthPx = 3f
                        )
                        val modsText = if (state.activeChaosModifiers.isEmpty()) {
                            L10n.t(lang, "Ожидание выбора...", "In attesa di scelta...")
                        } else {
                            state.activeChaosModifiers.joinToString(" • ") { it.badgeTag }
                        }
                        CartoonText(
                            text = modsText,
                            fontSize = 10.sp,
                            color = GoldBright,
                            maxLines = 1,
                            strokeWidthPx = 3f
                        )
                    } else {
                        CartoonText(
                            text = if (state.isOnlineCoop) {
                                "${L10n.t(lang, "Кооп с другом", "Co-op con amico")}: ${state.allyTeammateName.orEmpty()}"
                            } else {
                                "${L10n.t(lang, "Союзник 2v2", "Alleato 2v2")}: ${state.allyTeammateName.orEmpty()}"
                            },
                            fontSize = 11.sp,
                            color = BlueBright,
                            strokeWidthPx = 3f
                        )
                        CartoonText(
                            text = if (state.isOnlineCoop) "LIVE CO-OP" else "${state.allyDbm.toInt()}/10 dBm",
                            fontSize = 11.sp,
                            color = DbmGlow,
                            strokeWidthPx = 3f
                        )
                    }
                }
            }

            // Phaser 3 2.5D Isometric Battle Arena (WebView)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(3.dp, Color(0xFF0A0D1C), RoundedCornerShape(12.dp))
                    .onGloballyPositioned { coords ->
                        arenaBounds = coords.boundsInRoot()
                    }
            ) {
                PhaserArenaWebView(
                    context = context,
                    onWebViewCreated = { wv -> webViewRef = wv },
                    onPhaserReady = { phaserReady = true },
                    onAssetsVerified = { report -> assetReport = report },
                    onMissingAssetObserved = { cardId ->
                        runtimeObservedMissing = runtimeObservedMissing + cardId
                    },
                    onArenaTap = { ax, ay ->
                        if (engine.deploySelectedAt(ax, ay)) {
                            composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )

                BattleEmoteOverlay(progress, Modifier.align(Alignment.BottomStart).padding(8.dp))

                // Asset Verification / Missing Assets HUD Pill (Top-Right over Arena)
                val missingCount = assetReport.missingEntities.size + runtimeObservedMissing.size
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC0A0D1C))
                        .border(
                            1.dp,
                            if (assetReport.failedAssets.isNotEmpty()) RedBright else GoldBright,
                            RoundedCornerShape(10.dp)
                        )
                        .testTag("phaser_asset_diagnostics_button")
                        .clickable { showDiagnosticsModal = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (missingCount > 0) Icons.Filled.Warning else Icons.Filled.BugReport,
                        contentDescription = "Asset Diagnostics",
                        tint = if (assetReport.failedAssets.isNotEmpty()) RedBright else GoldBright,
                        modifier = Modifier.size(13.dp)
                    )
                    CartoonText(
                        text = if (phaserReady) {
                            "${if (assetReport.renderer.contains("Three")) "3D" else "2D"} • ${assetReport.loadedAtlases.size}"
                        } else {
                            "Loading..."
                        },
                        fontSize = 9.sp,
                        color = Color.White,
                        strokeWidthPx = 2.5f
                    )
                }

                // Tutorial Guided Banner
                if (mode == BattleMode.TUTORIAL) {
                    val tutText = when (state.tutorialStep) {
                        0 -> L10n.t(lang, "Шаг 1: Брось Пса Брюса в центр — он перепрыгнет траншею!", "Passo 1: Lancia Cane Bruce al centro — salterà lo scavo!")
                        1 -> L10n.t(lang, "Шаг 2: Ударь Импульсом OTDR или Сварщиком по дрону!", "Passo 2: Colpisci il drone con Impulso OTDR o Giuntista!")
                        else -> L10n.t(lang, "Шаг 3: Разнеси вражескую башню ROE до конца смены!", "Passo 3: Distruggi la torre ROE nemica!")
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 34.dp, start = 14.dp, end = 14.dp)
                            .background(Color(0xDD0F172A), RoundedCornerShape(12.dp))
                            .border(2.dp, GoldBright, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        CartoonText(tutText, fontSize = 12.sp, color = GoldBright, maxLines = 2, strokeWidthPx = 3f)
                    }
                }

                // Superpower Activation Button (floating bottom-right over player corner)
                if (state.isSuperpowerUnlocked) {
                    val ready = state.superpowerCooldownSec <= 0f
                    val powerLabel = if (state.partnerBrigadier != null) {
                        HeroSynergyCatalog.comboTitle(state.playerBrigadier, state.partnerBrigadier, lang).substringAfter(": ")
                    } else {
                        state.playerBrigadier.localizedPowerName(lang)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (ready) Brush.verticalGradient(listOf(GoldBright, Color(0xFFEA580C)))
                                else Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
                            )
                            .border(2.dp, if (ready) Color.White else Color(0xFF0A0D1C), RoundedCornerShape(14.dp))
                            .testTag("activate_superpower_button")
                            .clickable(enabled = ready) {
                                if (engine.activateSuperpower()) {
                                    composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = if (ready) Color(0xFF0A0D1C) else GoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            CartoonText(
                                text = if (ready) powerLabel else "${state.superpowerCooldownSec.toInt() + 1}s",
                                fontSize = 11.sp,
                                color = if (ready) Color.White else Color(0xFFCBD5E1),
                                strokeWidthPx = 3.5f
                            )
                        }
                    }
                }

                // Center floating Overdrive / Wave / Combo banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.bannerMessage != null,
                    enter = fadeIn() + scaleIn(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xCC0A0D1C), RoundedCornerShape(16.dp))
                            .border(2.dp, if (state.isOverdrive) RedBright else GoldBright, RoundedCornerShape(16.dp))
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        CartoonText(
                            text = state.bannerMessage.orEmpty(),
                            fontSize = 18.sp,
                            color = if (state.isOverdrive) RedBright else GoldBright,
                            maxLines = 2,
                            strokeWidthPx = 5.5f
                        )
                    }
                }
            }

            // Bottom dBm Bar + 4 Card Hand + Next Card
            BattleBottomDeckHud(
                state = state,
                draggedSlot = draggedSlot,
                onCardTap = { idx ->
                    engine.selectSlot(idx)
                    composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onDragStart = { idx, rootPos ->
                    draggedSlot = idx
                    dragRootPos = rootPos
                    engine.selectSlot(idx)
                },
                onDragMove = { rootPos ->
                    dragRootPos = rootPos
                },
                onDragEnd = {
                    val slot = draggedSlot
                    val pos = dragRootPos?.let { rootToArena(it) }
                    if (slot != null && pos != null && pos.y in 0f..BattleEngine.ARENA_HEIGHT) {
                        if (engine.deploySelectedAt(pos.x, pos.y, slotOverride = slot)) {
                            composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                    draggedSlot = null
                    dragRootPos = null
                }
            )
        }

        // Dragged floating card thumbnail under finger
        if (draggedSlot != null && dragRootPos != null) {
            val cId = state.hand.getOrNull(draggedSlot!!)
            if (cId != null) {
                val pos = dragRootPos!!
                Box(
                    modifier = Modifier
                        .offset { IntOffset((pos.x - 90).roundToInt(), (pos.y - 115).roundToInt()) }
                        .size(62.dp, 76.dp)
                        .alpha(0.85f)
                        .clip(RoundedCornerShape(8.dp))
                        .border(2.dp, GoldBright, RoundedCornerShape(8.dp))
                ) {
                    CardArtworkCanvas(cardId = cId)
                }
            }
        }

        // C.H.A.O.S. Mode Pause Modifier Selection Modal
        state.pendingChaosChoice?.let { offer ->
            ChaosModifierChoiceModal(
                lang = lang,
                offer = offer,
                onChoose = { modId ->
                    if (engine.pickChaosModifier(modId)) {
                        composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            )
        }

        // Phaser 3 Assets & Missing Manifest Modal
        if (showDiagnosticsModal) {
            AssetDiagnosticsModal(
                lang = lang,
                report = assetReport,
                runtimeMissingObserved = runtimeObservedMissing,
                onSwitchRenderer = {
                    val switchTo2D = assetReport.renderer.contains("Three")
                    phaserReady = false
                    showDiagnosticsModal = false
                    val query = if (switchTo2D) "?renderer=2d" else ""
                    webViewRef?.loadUrl("https://appassets.androidplatform.net/assets/phaser_arena/index.html$query")
                },
                onDismiss = { showDiagnosticsModal = false }
            )
        }

        // Cheat Console Modal
        if (showCheatConsole) {
            CheatConsoleDialog(
                lang = lang,
                isSpeedActive = state.isSpeedCheatActive,
                onExecuteCommand = { cmd ->
                    val upper = cmd.trim().uppercase()
                    val reply = onExecuteCheatCode(cmd)
                    when (upper) {
                        "SPEED" -> engine.setSpeedCheatEnabled(!state.isSpeedCheatActive)
                        "SPEED ON" -> engine.setSpeedCheatEnabled(true)
                        "SPEED OFF" -> engine.setSpeedCheatEnabled(false)
                    }
                    reply.ifBlank { "[OK]" }
                },
                onDismiss = { showCheatConsole = false }
            )
        }

        // Match Result Modal
        state.matchSummary?.let { summary ->
            MatchResultOverlay(
                lang = lang,
                summary = summary,
                onCollectAndExit = { onMatchFinished(summary) }
            )
        }

        // Exit Confirmation Modal
        if (showExitConfirm && state.matchSummary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA050714))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .background(Color(0xFF1E293B), RoundedCornerShape(20.dp))
                        .border(3.dp, GoldMidColor, RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CartoonText(L10n.t(lang, "Покинуть смену?", "Abbandonare il turno?"), fontSize = 22.sp)
                    Spacer(Modifier.height(10.dp))
                    CartoonText(
                        L10n.t(lang, "Если уйти до конца боя, смена не будет засчитана.", "Se esci ora, i danni non verranno pagati."),
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        strokeWidthPx = 3f
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlossyButton(
                            text = L10n.t(lang, "Остаться", "Resta"),
                            onClick = { showExitConfirm = false },
                            style = GlossyStyle.BLUE,
                            modifier = Modifier.weight(1f)
                        )
                        GlossyButton(
                            text = L10n.t(lang, "Выйти", "Esci"),
                            onClick = onAbortExit,
                            style = GlossyStyle.RED,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PhaserArenaWebView(
    context: Context,
    onWebViewCreated: (WebView) -> Unit,
    onPhaserReady: () -> Unit,
    onAssetsVerified: (PhaserAssetReport) -> Unit,
    onMissingAssetObserved: (String) -> Unit,
    onArenaTap: (Float, Float) -> Unit
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    DisposableEffect(Unit) {
        onDispose { }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(android.graphics.Color.parseColor("#0B1120"))
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = android.view.View.OVER_SCROLL_NEVER
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mediaPlaybackRequiresUserGesture = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val url = request?.url ?: return null
                        if (url.host == "appassets.androidplatform.net" &&
                            url.path?.startsWith("/assets/") == true
                        ) {
                            val assetPath = url.path!!.removePrefix("/assets/")
                            return runCatching {
                                val stream = context.assets.open(assetPath)
                                val mime = when {
                                    assetPath.endsWith(".html") -> "text/html"
                                    assetPath.endsWith(".js") -> "application/javascript"
                                    assetPath.endsWith(".json") -> "application/json"
                                    assetPath.endsWith(".svg") -> "image/svg+xml"
                                    assetPath.endsWith(".png") -> "image/png"
                                    assetPath.endsWith(".jpg") || assetPath.endsWith(".jpeg") -> "image/jpeg"
                                    else -> "application/octet-stream"
                                }
                                WebResourceResponse(
                                    mime,
                                    "UTF-8",
                                    200,
                                    "OK",
                                    mapOf("Access-Control-Allow-Origin" to "*"),
                                    stream
                                )
                            }.getOrNull()
                        }
                        return super.shouldInterceptRequest(view, request)
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onPhaserReady() {
                            mainHandler.post { onPhaserReady.invoke() }
                        }

                        @JavascriptInterface
                        fun onArenaTap(ax: Float, ay: Float) {
                            mainHandler.post { onArenaTap.invoke(ax, ay) }
                        }

                        @JavascriptInterface
                        fun onMissingAssetObserved(cardId: String) {
                            mainHandler.post { onMissingAssetObserved.invoke(cardId) }
                        }

                        @JavascriptInterface
                        fun onAssetsVerified(jsonStr: String) {
                            val parsed = parsePhaserReport(jsonStr)
                            mainHandler.post { onAssetsVerified.invoke(parsed) }
                        }
                    },
                    "AndroidBridge"
                )
                onWebViewCreated(this)
                loadUrl("https://appassets.androidplatform.net/assets/phaser_arena/index.html")
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("phaser_arena_webview")
    )
}

private fun parsePhaserReport(jsonStr: String): PhaserAssetReport {
    return runCatching {
        val obj = JSONObject(jsonStr)
        fun arrToList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return List(arr.length()) { i -> arr.optString(i) }
        }
        PhaserAssetReport(
            loadedAtlases = arrToList("loadedAtlases"),
            failedAssets = arrToList("failedAssets"),
            animationsRegistered = obj.optInt("animationsRegistered", 0),
            missingEntities = arrToList("missingEntities"),
            partialEntities = arrToList("partialEntities"),
            runtimeMissingObserved = arrToList("runtimeMissingObserved"),
            premiumCardArt = obj.optInt("premiumCardArt", 0),
            completeRedrawLoaded = obj.optInt("completeRedrawLoaded", 0),
            completeRedrawMissing = arrToList("completeRedrawMissing"),
            environmentRedrawn = obj.optBoolean("environmentRedrawn", false),
            effectsRedrawn = obj.optBoolean("effectsRedrawn", false),
            renderer = obj.optString("renderer", "Phaser 3")
        )
    }.getOrDefault(PhaserAssetReport())
}

private fun serializeBattleStateToPhaserJson(
    state: BattleState,
    previewCardId: CardId?,
    dragArenaPos: Offset?,
    dragValid: Boolean,
    progress: PlayerProgress
): String {
    val root = JSONObject()

    val (tintHex, tintAlpha) = when (state.arena.id) {
        ArenaId.TRAINING_TRENCH -> 0x000000 to 0.0
        ArenaId.MILAN_SUBURBS -> 0xF59E0B to 0.08
        ArenaId.UNDERGROUND_TUNNEL -> 0x0F172A to 0.18
        ArenaId.ALPINE_FROST -> 0x67E8F9 to 0.18
        ArenaId.NEON_DATACENTER -> 0x7E22CE to 0.20
        ArenaId.SIRTI_LEGEND_CASTLE -> 0x991B1B to 0.16
    }
    root.put("arenaTintHex", tintHex)
    root.put("arenaTintAlpha", tintAlpha)
    root.put("fiberPulsePhase", state.fiberPulsePhase.toDouble())
    root.put("battleMode", state.mode.name)
    root.put("lang", state.language.name)
    root.put("sushiRestoresUsed", state.sushiRestoresUsed)
    root.put("samuraiDefeatAnim", state.samuraiDefeatAnim.toDouble())

    if (previewCardId != null) {
        val def = CardCatalog.get(previewCardId)
        root.put("previewCardId", previewCardId.name)
        root.put("previewDeployAnywhere", def.type == CardType.SPELL || def.canDeployAnywhere)
        root.put("previewSplash", def.splashRadius.toDouble())
    }
    if (dragArenaPos != null) {
        val dp = JSONObject()
        dp.put("x", dragArenaPos.x.toDouble())
        dp.put("y", dragArenaPos.y.toDouble())
        root.put("dragPos", dp)
        root.put("dragValid", dragValid)
    }

    val towersArr = JSONArray()
    state.towers.forEach { t ->
        val obj = JSONObject()
        obj.put("id", t.id)
        obj.put("team", t.team.name)
        obj.put("kind", t.kind.name)
        obj.put("towerStyle", t.towerStyle)
        obj.put("x", t.x.toDouble())
        obj.put("y", t.y.toDouble())
        obj.put("hp", t.hp)
        obj.put("maxHp", t.maxHp)
        obj.put("destroyed", t.isDestroyed)
        obj.put("hitFlash", t.hitFlashSec.toDouble())
        obj.put("freeze", t.freezeTimerSec.toDouble())
        obj.put("label", t.customLabel ?: if (t.kind == TowerKind.ARLO) "ARLO" else "ROE")
        towersArr.put(obj)
    }
    root.put("towers", towersArr)

    val unitsArr = JSONArray()
    state.units.forEach { u ->
        val obj = JSONObject()
        obj.put("uid", u.uid)
        obj.put("cardId", u.cardId.name)
        if (u.team == Team.PLAYER) obj.put("premiumSkin", progress.cards[u.cardId]?.activeSkin?.name ?: "")
        obj.put("team", u.team.name)
        obj.put("x", u.x.toDouble())
        obj.put("y", u.y.toDouble())
        obj.put("hp", u.hp)
        obj.put("maxHp", u.maxHp)
        obj.put("jumpProgress", u.jumpProgress.toDouble())
        obj.put("isFlying", u.isFlying)
        obj.put("isBuilding", u.isBuilding)
        obj.put("heroWindup", u.heroWindupSec.toDouble())
        obj.put("facingUp", u.facingUp)
        obj.put("hitFlash", u.hitFlashSec.toDouble())
        obj.put("stun", u.stunTimerSec.toDouble())
        obj.put("haste", u.hasteTimerSec.toDouble())
        obj.put("freeze", u.freezeTimerSec.toDouble())
        obj.put("poison", u.poisonTimerSec.toDouble())
        obj.put("attackRecoil", u.attackRecoilSec.toDouble())
        obj.put("thinkingState", u.thinkingState.name)
        obj.put("isBoss", u.isBossUnit)
        obj.put("isClone", u.isClone)
        unitsArr.put(obj)
    }
    root.put("units", unitsArr)

    val projArr = JSONArray()
    state.projectiles.forEach { p ->
        val obj = JSONObject()
        obj.put("id", p.id)
        obj.put("kind", p.kind.name)
        obj.put("team", p.team.name)
        obj.put("x", p.x.toDouble())
        obj.put("y", p.y.toDouble())
        obj.put("z", p.z.toDouble())
        obj.put("fromX", p.fromX.toDouble())
        obj.put("fromY", p.fromY.toDouble())
        obj.put("targetX", p.targetX.toDouble())
        obj.put("targetY", p.targetY.toDouble())
        obj.put("progress", p.progress.toDouble())
        obj.put("isCrit", p.isCrit)
        projArr.put(obj)
    }
    root.put("projectiles", projArr)

    val zonesArr = JSONArray()
    state.spellZones.forEach { z ->
        val obj = JSONObject()
        obj.put("id", z.id)
        obj.put("cardId", z.cardId.name)
        obj.put("x", z.x.toDouble())
        obj.put("y", z.y.toDouble())
        obj.put("radius", z.radius.toDouble())
        zonesArr.put(obj)
    }
    root.put("spellZones", zonesArr)

    val vfxArr = JSONArray()
    state.vfxList.forEach { v ->
        val progress = (v.ageSec / v.durationSec).coerceIn(0f, 1f).toDouble()
        val obj = JSONObject()
        obj.put("id", v.id)
        obj.put("progress", progress)
        obj.put("duration", v.durationSec.toDouble())
        when (v) {
            is LaserBeamVfx -> {
                obj.put("kind", "LASER")
                obj.put("fromX", v.fromX.toDouble())
                obj.put("fromY", v.fromY.toDouble())
                obj.put("toX", v.toX.toDouble())
                obj.put("toY", v.toY.toDouble())
                obj.put("electric", v.isElectricArc)
                obj.put("isPlayer", v.isPlayer)
            }
            is RingExplosionVfx -> {
                obj.put("kind", "RING")
                obj.put("x", v.x.toDouble())
                obj.put("y", v.y.toDouble())
                obj.put("maxRadius", v.maxRadius.toDouble())
                obj.put("color", v.colorKind.name)
                if (v.labelText != null) obj.put("label", v.labelText)
            }
            is ParticleVfx -> {
                obj.put("kind", "PARTICLE")
                obj.put("x", v.x.toDouble())
                obj.put("y", v.y.toDouble())
                obj.put("z", v.z.toDouble())
                obj.put("size", v.sizeUnits.toDouble())
                obj.put("pKind", v.kind.name)
            }
            is FloatingNumberVfx -> {
                obj.put("kind", "TEXT")
                obj.put("x", v.x.toDouble())
                obj.put("y", v.y.toDouble())
                obj.put("text", v.text)
                obj.put("isCrit", v.isCrit)
            }
        }
        vfxArr.put(obj)
    }
    root.put("vfx", vfxArr)

    return root.toString()
}

@Composable
private fun ChaosModifierChoiceModal(
    lang: AppLanguage,
    offer: ChaosModifierOffer,
    onChoose: (ChaosModifierId) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC060919))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF4C1D95), Color(0xFF1E1B4B))),
                    RoundedCornerShape(24.dp)
                )
                .border(3.dp, GoldBright, RoundedCornerShape(24.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CartoonText(
                text = "C.H.A.O.S. • ${L10n.t(lang, "РАУНД", "ROUND")} ${offer.roundNumber}",
                fontSize = 22.sp,
                color = GoldBright,
                strokeWidthPx = 6f
            )
            CartoonText(
                text = L10n.t(
                    lang,
                    "Игра на паузе! Выберите постоянный модификатор до конца боя:",
                    "Partita in pausa! Scegli un modificatore permanente:"
                ),
                fontSize = 12.sp,
                color = Color(0xFFE2E8F0),
                maxLines = 2,
                strokeWidthPx = 3f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChaosOfferCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chaos_choice_a"),
                    modifierId = offer.optionA,
                    lang = lang,
                    onClick = { onChoose(offer.optionA) }
                )
                ChaosOfferCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chaos_choice_b"),
                    modifierId = offer.optionB,
                    lang = lang,
                    onClick = { onChoose(offer.optionB) }
                )
            }
        }
    }
}

@Composable
private fun ChaosOfferCard(
    modifier: Modifier,
    modifierId: ChaosModifierId,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0F172A))
            .border(2.5.dp, PurpleBright, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (modifierId.targetCard != null) {
            Box(
                modifier = Modifier
                    .size(58.dp, 72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(2.dp, GoldBright, RoundedCornerShape(8.dp))
            ) {
                CardArtworkCanvas(cardId = modifierId.targetCard)
            }
        } else {
            Box(
                modifier = Modifier
                    .size(58.dp, 72.dp)
                    .background(Color(0xFF3B0764), RoundedCornerShape(8.dp))
                    .border(2.dp, GoldBright, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldBright, modifier = Modifier.size(34.dp))
            }
        }
        Box(
            modifier = Modifier
                .background(PurpleBright, RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            CartoonText(modifierId.badgeTag, fontSize = 10.sp, color = Color.White, strokeWidthPx = 3f)
        }
        CartoonText(
            text = modifierId.localizedTitle(lang),
            fontSize = 13.sp,
            color = GoldBright,
            maxLines = 2,
            strokeWidthPx = 3.5f
        )
        CartoonText(
            text = modifierId.localizedDesc(lang),
            fontSize = 10.sp,
            color = Color(0xFFCBD5E1),
            maxLines = 4,
            strokeWidthPx = 2f
        )
    }
}

@Composable
private fun AssetDiagnosticsModal(
    lang: AppLanguage,
    report: PhaserAssetReport,
    runtimeMissingObserved: Set<String>,
    onSwitchRenderer: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB050714))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .background(Color(0xFF0F172A), RoundedCornerShape(20.dp))
                .border(2.5.dp, GoldBright, RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CartoonText(
                    text = L10n.t(lang, "Графический движок", "Motore grafico"),
                    fontSize = 16.sp,
                    color = GoldBright,
                    strokeWidthPx = 4f
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }
            CartoonText(
                text = "${report.renderer}: ${report.loadedAtlases.joinToString(", ")}",
                fontSize = 11.sp,
                color = GreenBright,
                maxLines = 3,
                strokeWidthPx = 2.5f
            )
            CartoonText(
                text = "Registered Animations: ${report.animationsRegistered}",
                fontSize = 11.sp,
                color = BlueBright,
                strokeWidthPx = 2.5f
            )
            if (!report.renderer.contains("Three")) CartoonText(
                text = L10n.t(lang, "Новый арт", "Nuova grafica") + ": ${report.premiumCardArt}/${CardCatalog.allCards.size} • " +
                    L10n.t(lang, "Арена", "Arena") + ": " + (if (report.environmentRedrawn) "OK" else "LEGACY") + " • VFX: " +
                    (if (report.effectsRedrawn) "OK" else "LEGACY"),
                fontSize = 11.sp,
                color = if (report.premiumCardArt == CardCatalog.allCards.size && report.environmentRedrawn && report.effectsRedrawn) GreenBright else GoldBright,
                maxLines = 3,
                strokeWidthPx = 2.5f
            )
            if (report.renderer.contains("Three")) {
                CartoonText(text = L10n.t(lang, "Тестовый 3D-режим", "Modalità 3D sperimentale"), fontSize = 11.sp, color = GoldBright)
            }
            androidx.compose.material3.OutlinedButton(onClick = onSwitchRenderer, modifier = Modifier.fillMaxWidth()) {
                Text(if (report.renderer.contains("Three")) L10n.t(lang, "Вернуться к 2D", "Torna al 2D") else L10n.t(lang, "Попробовать 3D", "Prova il 3D"))
            }
            if (report.completeRedrawMissing.isNotEmpty()) {
                CartoonText(
                    text = L10n.t(lang, "Дополнительный арт не установлен", "Grafica aggiuntiva non installata") +
                        ": ${report.completeRedrawMissing.size}/96",
                    fontSize = 10.sp, color = GoldBright, strokeWidthPx = 2f
                )
            }
            if (report.failedAssets.isNotEmpty()) {
                CartoonText(
                    text = "Load Failures: ${report.failedAssets.joinToString(", ")}",
                    fontSize = 11.sp,
                    color = RedBright,
                    maxLines = 4,
                    strokeWidthPx = 2.5f
                )
            }
            if (runtimeMissingObserved.isNotEmpty()) {
                CartoonText(
                    text = "Observed [MISSING] In Match: ${runtimeMissingObserved.joinToString(", ")}",
                    fontSize = 11.sp,
                    color = RedBright,
                    maxLines = 4,
                    strokeWidthPx = 2.5f
                )
            }
            CartoonText(
                text = "Partial Atlases (${report.partialEntities.size}): ${report.partialEntities.joinToString(", ")}",
                fontSize = 10.sp,
                color = Color(0xFFFDE68A),
                maxLines = 5,
                strokeWidthPx = 2f
            )
            CartoonText(
                text = "Missing assets (${report.missingEntities.size}): ${report.missingEntities.joinToString(", ")}",
                fontSize = 10.sp,
                color = Color(0xFFFCA5A5),
                maxLines = 8,
                strokeWidthPx = 2f
            )
        }
    }
}

@Composable
private fun BattleTopHud(
    state: BattleState,
    canAbort: Boolean,
    onOpenCheatConsole: () -> Unit,
    onExitClick: () -> Unit
) {
    val lang = state.language
    val haptic = LocalHapticFeedback.current
    var timerSecretTaps by remember { mutableIntStateOf(0) }
    val totalSec = state.timeRemainingSec.toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val timeStr = String.format("%02d:%02d", mins, secs)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0E1428))
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canAbort) {
                IconButton(
                    onClick = onExitClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = L10n.t(lang, "Выйти", "Esci"),
                        tint = Color(0xFF94A3B8)
                    )
                }
            }
            Column {
                CartoonText(
                    text = state.opponentName,
                    fontSize = 13.sp,
                    color = Color(0xFFFCA5A5),
                    strokeWidthPx = 4f
                )
                CartoonText(
                    text = "${state.mode.localizedTitle(lang)} • ${state.arena.localizedName(lang)}",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                    strokeWidthPx = 3f
                )
            }
        }

        Row(
            modifier = Modifier
                .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                .border(1.5.dp, Color(0xFF475569), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CartoonText("${state.playerCrowns}", fontSize = 17.sp, color = BlueBright, strokeWidthPx = 4.5f)
            Icon(Icons.Filled.Star, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
            CartoonText("${state.botCrowns}", fontSize = 17.sp, color = RedBright, strokeWidthPx = 4.5f)
        }

        Column(horizontalAlignment = Alignment.End) {
            @OptIn(ExperimentalFoundationApi::class)
            Box(
                modifier = Modifier
                    .background(
                        if (state.isOvertime || state.isOverdrive) RedMid else Color(0xFF1E293B),
                        RoundedCornerShape(10.dp)
                    )
                    .border(
                        1.5.dp,
                        if (state.isOvertime || state.isOverdrive) GoldBright else Color(0xFF475569),
                        RoundedCornerShape(10.dp)
                    )
                    .clip(RoundedCornerShape(10.dp))
                    .testTag("battle_timer_secret_trigger")
                    .combinedClickable(
                        onClick = {
                            val next = timerSecretTaps + 1
                            if (next >= 5) {
                                timerSecretTaps = 0
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenCheatConsole()
                            } else {
                                timerSecretTaps = next
                            }
                        },
                        onLongClick = {
                            timerSecretTaps = 0
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenCheatConsole()
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                CartoonText(
                    text = timeStr,
                    fontSize = 16.sp,
                    color = if (state.isOverdrive || state.isOvertime) Color.White else GoldBright,
                    strokeWidthPx = 4.5f
                )
            }
            if (state.isSpeedCheatActive) {
                CartoonText(
                    text = "SPEED x5",
                    fontSize = 10.sp,
                    color = GreenBright,
                    strokeWidthPx = 3.5f
                )
            } else if (state.isOvertime || state.isOverdrive) {
                CartoonText(
                    text = if (state.isOvertime) {
                        "${L10n.t(lang, "ОВЕРТАЙМ", "EXTRA")} x${state.overdriveMultiplier}"
                    } else {
                        "${L10n.t(lang, "АВРАЛ", "TURBO")} x${state.overdriveMultiplier}"
                    },
                    fontSize = 10.sp,
                    color = RedBright,
                    strokeWidthPx = 3.5f
                )
            }
        }
    }
}

@Composable
private fun BattleBottomDeckHud(
    state: BattleState,
    draggedSlot: Int?,
    onCardTap: (Int) -> Unit,
    onDragStart: (Int, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val lang = state.language
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF151C36))
            .border(2.dp, Color(0xFF0A0D1C))
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DbmDroplet(cost = state.playerDbm.toInt(), size = 30.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(18.dp)
                    .background(Color(0xFF0A0D1C), RoundedCornerShape(9.dp))
                    .border(1.5.dp, Color(0xFF475569), RoundedCornerShape(9.dp))
                    .padding(2.dp)
            ) {
                val frac = (state.playerDbm / 10f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac)
                        .background(
                            Brush.horizontalGradient(listOf(DbmPink, DbmGlow)),
                            RoundedCornerShape(7.dp)
                        )
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    for (t in 1..9) {
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0x66000000)))
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            CartoonText(
                text = "${state.playerDbm.toInt()}/10 dBm",
                fontSize = 12.sp,
                color = DbmGlow,
                strokeWidthPx = 3.5f
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(50.dp)
            ) {
                CartoonText(L10n.t(lang, "След.", "Pross."), fontSize = 10.sp, color = Color(0xFFCBD5E1), strokeWidthPx = 3f)
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp, 54.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .border(1.5.dp, Color(0xFF64748B), RoundedCornerShape(7.dp))
                ) {
                    CardArtworkCanvas(cardId = state.nextCard)
                }
            }

            state.hand.forEachIndexed { idx, cardId ->
                val def = CardCatalog.get(cardId)
                val affordable = state.playerDbm >= def.costDbm
                val isSelected = state.selectedSlotIndex == idx
                val isBeingDragged = draggedSlot == idx

                val frameColor = when (def.rarity) {
                    CardRarity.COMMON -> RarityCommonFrame
                    CardRarity.RARE -> RarityRareFrame
                    CardRarity.EPIC -> RarityEpicFrame
                    CardRarity.LEGENDARY -> RarityLegendaryGold
                }

                var cardOrigin by remember { mutableStateOf(Offset.Zero) }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(0.80f)
                        .offset(y = if (isSelected) (-7).dp else 0.dp)
                        .alpha(if (isBeingDragged) 0.35f else if (affordable) 1f else 0.52f)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInRoot()
                            cardOrigin = b.topLeft
                        }
                        .pointerInput(idx, cardId) {
                            detectTapGestures {
                                onCardTap(idx)
                            }
                        }
                        .pointerInput(idx, cardId) {
                            detectDragGestures(
                                onDragStart = { localOffset ->
                                    onDragStart(idx, cardOrigin + localOffset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    onDragMove(cardOrigin + change.position)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(frameColor, RoundedCornerShape(9.dp))
                            .border(
                                width = if (isSelected) 3.dp else 2.dp,
                                color = if (isSelected) GoldBright else Color(0xFF0A0D1C),
                                shape = RoundedCornerShape(9.dp)
                            )
                            .padding(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            CardArtworkCanvas(cardId = cardId)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color(0xAA0A0D1C))
                                    .padding(vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CartoonText(def.shortName, fontSize = 9.sp, strokeWidthPx = 3f)
                            }
                        }
                        DbmDroplet(
                            cost = def.costDbm,
                            size = 22.dp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = (-3).dp, y = (-3).dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchResultOverlay(
    lang: AppLanguage,
    summary: MatchSummary,
    onCollectAndExit: () -> Unit
) {
    val (title, titleColor) = when (summary.outcome) {
        MatchOutcome.VICTORY -> L10n.t(lang, "ПОБЕДА!", "VITTORIA!") to GoldBright
        MatchOutcome.DEFEAT -> L10n.t(lang, "ПОРАЖЕНИЕ", "SCONFITTA") to RedBright
        MatchOutcome.DRAW -> L10n.t(lang, "НИЧЬЯ", "PAREGGIO") to BlueBright
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8070B1D)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF2E3A70), Color(0xFF171E3E))),
                    RoundedCornerShape(24.dp)
                )
                .border(3.dp, titleColor, RoundedCornerShape(24.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CartoonText(title, fontSize = 32.sp, color = titleColor, strokeWidthPx = 7f)
            Spacer(Modifier.height(6.dp))
            CartoonText(
                text = "${L10n.t(lang, "Противник:", "Avversario:")} ${summary.opponentName}",
                fontSize = 14.sp,
                color = Color(0xFFCBD5E1),
                strokeWidthPx = 3.5f
            )
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (i in 1..3) {
                    val lit = i <= summary.playerCrowns
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(
                                if (lit) GoldBright else Color(0xFF0F172A),
                                CircleShape
                            )
                            .border(2.5.dp, Color(0xFF0A0D1C), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (lit) Color(0xFF78350F) else Color(0xFF334155),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1428), RoundedCornerShape(14.dp))
                    .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CartoonText(L10n.t(lang, "Счет башен:", "Torri:"), fontSize = 14.sp, color = Color(0xFFCBD5E1), strokeWidthPx = 3.5f)
                    CartoonText("${summary.playerCrowns} : ${summary.botCrowns}", fontSize = 15.sp, strokeWidthPx = 4f)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CartoonText(L10n.t(lang, "Кубки / Муфты:", "Trofei:"), fontSize = 14.sp, color = Color(0xFFCBD5E1), strokeWidthPx = 3.5f)
                    val sign = if (summary.trophyDelta >= 0) "+" else ""
                    CartoonText(
                        "$sign${summary.trophyDelta}",
                        fontSize = 16.sp,
                        color = if (summary.trophyDelta >= 0) GreenBright else RedBright,
                        strokeWidthPx = 4f
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CartoonText(L10n.t(lang, "Бюджет €:", "Budget €:"), fontSize = 14.sp, color = Color(0xFFCBD5E1), strokeWidthPx = 3.5f)
                    CartoonText("+${summary.euroEarned} €", fontSize = 16.sp, color = EuroGold, strokeWidthPx = 4f)
                }
                if (summary.crystalsEarned > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        CartoonText(L10n.t(lang, "Диоды ◆:", "Diodi ◆:"), fontSize = 14.sp, color = Color(0xFFCBD5E1), strokeWidthPx = 3.5f)
                        CartoonText("+${summary.crystalsEarned} ◆", fontSize = 16.sp, color = CrystalGreen, strokeWidthPx = 4f)
                    }
                }
                if (summary.outcome == MatchOutcome.VICTORY) {
                    CartoonText(
                        when {
                            summary.bonusChestsEarned > 1 -> L10n.t(
                                lang,
                                "Награда босса: +${summary.bonusChestsEarned} сундука в слоты!",
                                "Premio boss: +${summary.bonusChestsEarned} casse aggiunte!"
                            )
                            summary.missionId != null -> L10n.t(lang, "Награда миссии: Разблокирована Суперсила героя!", "Premio missione: Superpotere sbloccato!")
                            else -> L10n.t(lang, "Награда: Кейс выдан в свободный слот!", "Premio: Cassa aggiunta allo slot!")
                        },
                        fontSize = 13.sp,
                        color = if (summary.missionId != null) PurpleBright else BlueBright,
                        maxLines = 2,
                        strokeWidthPx = 3.5f
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            GlossyButton(
                text = L10n.t(lang, "В ЛОББИ", "AL MENU"),
                onClick = onCollectAndExit,
                style = GlossyStyle.BLUE,
                fontSize = 18.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


@Composable
private fun BattleEmoteOverlay(progress: PlayerProgress, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<BattleEmote?>(null) }
    var nonce by remember { mutableIntStateOf(0) }
    var lastSent by remember { mutableStateOf(0L) }
    val scale = remember { Animatable(0f) }
    val opacity = remember { Animatable(0f) }
    LaunchedEffect(nonce) {
        if (selected == null) return@LaunchedEffect
        scale.snapTo(.2f); opacity.snapTo(1f)
        scale.animateTo(1f, spring(dampingRatio=.48f, stiffness=500f))
        delay(1400)
        opacity.animateTo(0f,tween(220))
        selected=null
    }
    Column(modifier,horizontalAlignment=Alignment.Start) {
        selected?.let { emote ->
            Box(Modifier.graphicsLayer { scaleX=scale.value;scaleY=scale.value;alpha=opacity.value }
                .background(Color(0xF0172942),RoundedCornerShape(18.dp))
                .border(2.dp,Color(0xFF76DAFF),RoundedCornerShape(18.dp)).padding(12.dp)) {
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(emote.glyph,fontSize=44.sp)
                    CartoonText(emote.title(progress.language),fontSize=12.sp,color=Color.White,strokeWidthPx=2f)
                }
            }
        }
        Box {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xED152A41)).border(1.dp,Color(0xFF76DAFF),CircleShape)
                .clickable { menu=true },contentAlignment=Alignment.Center){Text("☺",fontSize=25.sp,color=Color.White)}
            DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
                BattleEmote.entries.filter{it.price==0||it in progress.ownedEmotes}.forEach { emote ->
                    DropdownMenuItem(text={Text(emote.glyph+"  "+emote.title(progress.language))},onClick={
                        menu=false
                        val now=android.os.SystemClock.elapsedRealtime()
                        if(now-lastSent>=1800L){lastSent=now;selected=emote;nonce++}
                    })
                }
            }
        }
    }
}
