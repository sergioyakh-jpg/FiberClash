package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.ArenaCatalog
import com.example.model.BattleMode
import com.example.model.ChestSlot
import com.example.model.HeroSynergyCatalog
import com.example.model.L10n
import com.example.model.MissionCatalog
import com.example.model.MissionDefinition
import com.example.model.PlayerProgress
import com.example.model.TrophyMilestone
import com.example.model.TrophyRoadCatalog
import com.example.social.FriendEntryDoc
import com.example.social.GroupClanDoc
import com.example.social.SocialUiState
import com.example.ui.art.ArenaPedestalCanvas
import com.example.ui.art.ChestArtworkCanvas
import com.example.ui.art.PlayerHeroAvatar
import com.example.ui.components.CartoonText
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.theme.BlueBright
import com.example.ui.theme.BlueMid
import com.example.ui.theme.CrystalGreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMid
import com.example.ui.theme.GreenBright
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.RedBright

enum class LobbyModal {
    NONE, HAMBURGER, HISTORY, LEADERBOARD, SETTINGS, TROPHY_ROAD, SECRET_MENU
}

@Composable
fun BattleLobbyScreen(
    progress: PlayerProgress,
    nowMs: Long,
    friendsState: SocialUiState<List<FriendEntryDoc>>,
    groupsState: SocialUiState<List<GroupClanDoc>>,
    onStartBattle: (BattleMode) -> Unit,
    onStartMission: (MissionDefinition) -> Unit,
    onOpenClanTab: () -> Unit,
    onOpenTournamentsTab: () -> Unit,
    onChestClick: (Int) -> Unit,
    onChestInstantOpen: (Int) -> Unit,
    onClaimMilestone: (TrophyMilestone) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onSetMusicVolume: (Float) -> Unit = {},
    onSetSfxVolume: (Float) -> Unit = {},
    onToggleVibration: (Boolean) -> Unit,
    onOpenCheatConsole: () -> Unit = {},
    onResetProgress: () -> Unit,
    onSignOut: () -> Unit,
    onUiClick: () -> Unit
) {
    val lang = progress.language
    val haptic = LocalHapticFeedback.current
    var activeModal by remember { mutableStateOf(LobbyModal.NONE) }

    val claimableMilestones = TrophyRoadCatalog.milestones.count {
        progress.trophies >= it.trophies && !progress.claimedMilestones.contains(it.trophies)
    }

    val sirtiMission = MissionCatalog.allMissions.first()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Player Profile Banner + Friends/Groups + Hamburger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF3E2B22), Color(0xFF231B45))),
                            RoundedCornerShape(14.dp)
                        )
                        .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    @OptIn(ExperimentalFoundationApi::class)
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.dp, GoldBright, RoundedCornerShape(10.dp))
                            .testTag("player_avatar_secret_trigger")
                            .combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onUiClick()
                                    activeModal = LobbyModal.SECRET_MENU
                                }
                            )
                    ) {
                        PlayerHeroAvatar(
                            photoUri = progress.heroPhotoUri,
                            fallbackBrigadier = progress.selectedBrigadier
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        CartoonText(progress.playerName.ifBlank { L10n.t(lang, "Стажер", "Tirocinante") }, fontSize = 15.sp, strokeWidthPx = 4.5f)
                        CartoonText(
                            progress.clanName.ifBlank { "${L10n.t(lang, "Код", "Cod")}: ${progress.friendCode}" },
                            fontSize = 11.sp,
                            color = Color(0xFF93C5FD),
                            strokeWidthPx = 3f
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color(0x880A0D1C), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        CartoonText("${progress.trophies}", fontSize = 14.sp, color = GoldBright, strokeWidthPx = 4f)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF4F46E5), Color(0xFF312E81))))
                        .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(12.dp))
                        .clickable {
                            onUiClick()
                            onOpenClanTab()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = "Friends", tint = BlueBright)
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF4F46E5), Color(0xFF312E81))))
                        .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(12.dp))
                        .testTag("hamburger_menu_button")
                        .clickable {
                            onUiClick()
                            activeModal = LobbyModal.HAMBURGER
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Menu, contentDescription = "Menu", tint = Color.White)
                }
            }

            Spacer(Modifier.height(6.dp))

            // Dark Humor Daily Quote + Synergy Chip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xAA111827), RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color(0xFF374151), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                CartoonText(
                    text = L10n.darkHumorTip(lang, progress.trophies + progress.masterLevel),
                    fontSize = 10.sp,
                    color = Color(0xFFFDE68A),
                    maxLines = 2,
                    strokeWidthPx = 2f
                )
            }

            Spacer(Modifier.height(8.dp))

            // Fiber Pass / Master Progress Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFF1D4ED8))),
                        RoundedCornerShape(14.dp)
                    )
                    .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(GoldBright, CircleShape)
                            .border(2.dp, Color(0xFF78350F), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CartoonText("${progress.masterLevel}", fontSize = 13.sp, color = Color(0xFF451A03), strokeWidthPx = 2f)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        CartoonText("Fiber Pass • ${HeroSynergyCatalog.comboTitle(progress.selectedBrigadier, progress.partnerBrigadier, lang)}", fontSize = 12.sp, color = Color.White, strokeWidthPx = 3.5f)
                        CartoonText("${L10n.t(lang, "Короны смен", "Corone turni")}: ${progress.passCrowns}/450", fontSize = 11.sp, color = Color(0xFFFEF3C7), strokeWidthPx = 2.5f)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 2.5D Arena Pedestal + Trophy Road Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x330B1024))
                    .border(1.5.dp, Color(0xFF3F3D8A), RoundedCornerShape(20.dp))
                    .clickable {
                        onUiClick()
                        activeModal = LobbyModal.TROPHY_ROAD
                    }
            ) {
                val currentArena = ArenaCatalog.forTrophies(progress.trophies)
                ArenaPedestalCanvas(arena = currentArena)

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .background(Color(0xBB0A0D1C), RoundedCornerShape(12.dp))
                        .border(1.5.dp, GoldMid, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    CartoonText(
                        "${L10n.t(lang, "Арена", "Arena")} ${currentArena.number}: ${currentArena.localizedName(lang)}",
                        fontSize = 13.sp,
                        color = GoldBright,
                        strokeWidthPx = 4f
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .background(Brush.horizontalGradient(listOf(PurpleBright, Color(0xFF7E22CE))), RoundedCornerShape(12.dp))
                        .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    CartoonText(L10n.t(lang, "Путь к славе", "Cammino Trofei"), fontSize = 13.sp, strokeWidthPx = 4f)
                    if (claimableMilestones > 0) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(GreenBright, CircleShape)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            CartoonText("+$claimableMilestones", fontSize = 11.sp, strokeWidthPx = 3f)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Battle + Featured Mission Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlossyButton(
                    text = L10n.t(lang, "В БОЙ 1v1", "BATTAGLIA 1v1"),
                    onClick = {
                        onUiClick()
                        onStartBattle(BattleMode.LADDER)
                    },
                    style = GlossyStyle.YELLOW,
                    fontSize = 18.sp,
                    height = 56.dp,
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("start_battle_button")
                )

                GlossyButton(
                    text = sirtiMission.localizedTitle(lang),
                    onClick = {
                        onUiClick()
                        onStartMission(sirtiMission)
                    },
                    style = GlossyStyle.RED,
                    fontSize = 13.sp,
                    height = 56.dp,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("quick_sirti_mission_button")
                )
            }

            Spacer(Modifier.height(8.dp))

            // Quick 2v2 & C.H.A.O.S. Mode Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlossyButton(
                    text = BattleMode.TWO_V_TWO.localizedTitle(lang),
                    onClick = {
                        onUiClick()
                        onStartBattle(BattleMode.TWO_V_TWO)
                    },
                    style = GlossyStyle.BLUE,
                    fontSize = 13.sp,
                    height = 44.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_2v2_button")
                )
                GlossyButton(
                    text = BattleMode.CHAOS_MODE.localizedTitle(lang),
                    onClick = {
                        onUiClick()
                        onStartBattle(BattleMode.CHAOS_MODE)
                    },
                    style = GlossyStyle.PURPLE,
                    fontSize = 13.sp,
                    height = 48.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_chaos_button")
                )
            }

            Spacer(Modifier.height(8.dp))

            GlossyButton(
                text = L10n.t(lang, "Режим СУШИ: Замок Самурая (+3 сундука)", "Modalità SUSHI: Castello Samurai (+3 casse)"),
                onClick = {
                    onUiClick()
                    onStartBattle(BattleMode.SUSHI_RAID)
                },
                style = GlossyStyle.RED,
                fontSize = 13.sp,
                height = 48.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_sushi_button")
            )

            Spacer(Modifier.height(10.dp))

            // 4 Chest / Case Slots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                progress.chestSlots.forEach { slot ->
                    ChestSlotCard(
                        slot = slot,
                        nowMs = nowMs,
                        lang = lang,
                        onTap = { onChestClick(slot.slotIndex) },
                        onInstant = { onChestInstantOpen(slot.slotIndex) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }

        // Modals
        when (activeModal) {
            LobbyModal.HAMBURGER -> HamburgerMenuModal(
                lang = lang,
                onDismiss = { activeModal = LobbyModal.NONE },
                onHistory = {
                    onUiClick()
                    activeModal = LobbyModal.HISTORY
                },
                onLeaderboard = {
                    onUiClick()
                    activeModal = LobbyModal.LEADERBOARD
                },
                onTournaments = {
                    onUiClick()
                    activeModal = LobbyModal.NONE
                    onOpenTournamentsTab()
                },
                onSettings = {
                    onUiClick()
                    activeModal = LobbyModal.SETTINGS
                }
            )
            LobbyModal.HISTORY -> BattleHistoryModal(
                progress = progress,
                onDismiss = { activeModal = LobbyModal.NONE }
            )
            LobbyModal.LEADERBOARD -> LeaderboardModal(
                progress = progress,
                friendsState = friendsState,
                groupsState = groupsState,
                onDismiss = { activeModal = LobbyModal.NONE }
            )
            LobbyModal.SETTINGS -> SettingsModal(
                progress = progress,
                onSetLanguage = onSetLanguage,
                onToggleSound = onToggleSound,
                onSetMusicVolume = onSetMusicVolume,
                onSetSfxVolume = onSetSfxVolume,
                onToggleVibration = onToggleVibration,
                onOpenSecretMenu = {
                    onUiClick()
                    activeModal = LobbyModal.SECRET_MENU
                },
                onResetProgress = {
                    onResetProgress()
                    activeModal = LobbyModal.NONE
                },
                onSignOut = {
                    activeModal = LobbyModal.NONE
                    onSignOut()
                },
                onDismiss = { activeModal = LobbyModal.NONE }
            )
            LobbyModal.TROPHY_ROAD -> TrophyRoadDialog(
                progress = progress,
                onClaimMilestone = onClaimMilestone,
                onDismiss = { activeModal = LobbyModal.NONE }
            )
            LobbyModal.SECRET_MENU -> SecretMenuModal(
                progress = progress,
                onOpenCheatConsole = {
                    activeModal = LobbyModal.NONE
                    onOpenCheatConsole()
                },
                onDismiss = { activeModal = LobbyModal.NONE }
            )
            LobbyModal.NONE -> Unit
        }
    }
}

@Composable
private fun ChestSlotCard(
    slot: ChestSlot,
    nowMs: Long,
    lang: AppLanguage,
    onTap: () -> Unit,
    onInstant: () -> Unit,
    modifier: Modifier = Modifier
) {
    val type = slot.chestType
    val isReady = slot.isReady(nowMs)
    val remSec = slot.remainingSeconds(nowMs)

    val bgBrush = when {
        type == null -> Brush.verticalGradient(listOf(Color(0x441E293B), Color(0x440F172A)))
        isReady -> Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF15803D)))
        slot.isUnlocking -> Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8)))
        else -> Brush.verticalGradient(listOf(Color(0xFF4F46E5), Color(0xFF2E1065)))
    }

    Column(
        modifier = modifier
            .height(100.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgBrush)
            .border(
                2.dp,
                if (isReady) GoldBright else Color(0xFF0A0D1C),
                RoundedCornerShape(12.dp)
            )
            .clickable(enabled = type != null, onClick = onTap)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (type == null) {
            Spacer(Modifier.height(12.dp))
            CartoonText(L10n.t(lang, "Пусто", "Vuoto"), fontSize = 11.sp, color = Color(0xFF64748B), strokeWidthPx = 3f)
            CartoonText(L10n.t(lang, "В бой!", "Gioca!"), fontSize = 9.sp, color = Color(0xFF475569), strokeWidthPx = 2f)
            Spacer(Modifier.height(10.dp))
        } else {
            Box(modifier = Modifier.size(44.dp)) {
                ChestArtworkCanvas(chestType = type)
            }
            when {
                isReady -> {
                    CartoonText(L10n.t(lang, "ОТКРЫТЬ!", "APRI!"), fontSize = 11.sp, color = GoldBright, strokeWidthPx = 3.5f)
                }
                slot.isUnlocking -> {
                    CartoonText("${remSec}s", fontSize = 12.sp, strokeWidthPx = 3.5f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF16A34A), RoundedCornerShape(6.dp))
                            .border(1.dp, Color.Black, RoundedCornerShape(6.dp))
                            .clickable(onClick = onInstant)
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CartoonText("${type.crystalInstantCost} ◆", fontSize = 10.sp, color = CrystalGreen, strokeWidthPx = 3f)
                    }
                }
                else -> {
                    CartoonText("${type.unlockSeconds}s", fontSize = 11.sp, color = Color(0xFFE2E8F0), strokeWidthPx = 3f)
                    CartoonText(L10n.t(lang, "Открыть", "Avvia"), fontSize = 10.sp, color = GoldBright, strokeWidthPx = 3f)
                }
            }
        }
    }
}

@Composable
private fun HamburgerMenuModal(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onHistory: () -> Unit,
    onLeaderboard: () -> Unit,
    onTournaments: () -> Unit,
    onSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99050816))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.TopEnd
    ) {
        Column(
            modifier = Modifier
                .padding(top = 56.dp, end = 16.dp)
                .width(265.dp)
                .background(Color(0xFFF8FAFC), RoundedCornerShape(20.dp))
                .border(3.dp, Color(0xFF0A0D1C), RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlossyButton(
                text = L10n.t(lang, "История смен", "Storico Turni"),
                onClick = onHistory,
                style = GlossyStyle.BLUE,
                height = 46.dp,
                leadingContent = { Icon(Icons.Filled.History, contentDescription = null, tint = Color.White) },
                modifier = Modifier.fillMaxWidth()
            )
            GlossyButton(
                text = L10n.t(lang, "Список лидеров", "Classifica"),
                onClick = onLeaderboard,
                style = GlossyStyle.BLUE,
                height = 46.dp,
                leadingContent = { Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = GoldBright) },
                modifier = Modifier.fillMaxWidth()
            )
            GlossyButton(
                text = L10n.t(lang, "Миссии и Рейды", "Missioni & Raid"),
                onClick = onTournaments,
                style = GlossyStyle.BLUE,
                height = 46.dp,
                leadingContent = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GreenBright) },
                modifier = Modifier.fillMaxWidth()
            )
            GlossyButton(
                text = L10n.t(lang, "Настройки", "Impostazioni"),
                onClick = onSettings,
                style = GlossyStyle.YELLOW,
                height = 46.dp,
                leadingContent = { Icon(Icons.Filled.Settings, contentDescription = null, tint = Color.White) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BattleHistoryModal(
    progress: PlayerProgress,
    onDismiss: () -> Unit
) {
    val lang = progress.language
    ModalContainer(title = L10n.t(lang, "История смен", "Storico Turni"), onDismiss = onDismiss) {
        if (progress.battleHistory.isEmpty()) {
            CartoonText(
                L10n.t(lang, "Смен пока нет. Вступайте в бой!", "Nessuna battaglia ancora. Inizia un turno!"),
                fontSize = 13.sp,
                color = Color(0xFFCBD5E1),
                maxLines = 2,
                strokeWidthPx = 2.5f
            )
        } else {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(progress.battleHistory, key = { it.id }) { item ->
                    val win = item.trophyDelta >= 0 && item.playerCrowns >= item.botCrowns
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                            .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            CartoonText(item.modeName, fontSize = 13.sp, color = GoldBright, strokeWidthPx = 3.5f)
                            CartoonText("vs ${item.opponentName}", fontSize = 12.sp, strokeWidthPx = 3f)
                            CartoonText(item.timeLabel, fontSize = 10.sp, color = Color(0xFF94A3B8), strokeWidthPx = 2f)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CartoonText("${item.playerCrowns}:${item.botCrowns}", fontSize = 16.sp, strokeWidthPx = 4f)
                            val sign = if (item.trophyDelta >= 0) "+" else ""
                            CartoonText(
                                "$sign${item.trophyDelta}",
                                fontSize = 15.sp,
                                color = if (win) GreenBright else RedBright,
                                strokeWidthPx = 4f
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class LeaderboardRow(
    val name: String,
    val subtitle: String,
    val trophies: Int,
    val isPlayer: Boolean
)

@Composable
private fun LeaderboardModal(
    progress: PlayerProgress,
    friendsState: SocialUiState<List<FriendEntryDoc>>,
    groupsState: SocialUiState<List<GroupClanDoc>>,
    onDismiss: () -> Unit
) {
    val lang = progress.language
    val friends = (friendsState as? SocialUiState.Success)?.data.orEmpty()
    val groupMembers = (groupsState as? SocialUiState.Success)?.data.orEmpty()
        .flatMap { it.parsedMembers() }

    val rows = remember(progress, friends, groupMembers) {
        val map = linkedMapOf<String, LeaderboardRow>()
        val myName = progress.playerName.ifBlank { L10n.t(lang, "Вы", "Tu") }
        map["__me__"] = LeaderboardRow(myName, "${L10n.t(lang, "Ур.", "Liv.")} ${progress.masterLevel}", progress.trophies, true)
        friends.forEach { f ->
            map[f.friendUid] = LeaderboardRow(f.displayName, f.connectionType, f.trophies, false)
        }
        groupMembers.forEach { m ->
            if (!map.containsKey(m.uid) && m.name != myName) {
                map[m.uid] = LeaderboardRow(m.name, m.role, m.trophies, false)
            }
        }
        map.values.sortedByDescending { it.trophies }
    }

    ModalContainer(title = L10n.t(lang, "Рейтинг друзей и групп", "Classifica Amici"), onDismiss = onDismiss) {
        LazyColumn(
            modifier = Modifier.height(320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(rows.size) { index ->
                val row = rows[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (row.isPlayer) GoldMid else Color(0xFFE2E8F0),
                            RoundedCornerShape(12.dp)
                        )
                        .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CartoonText("#${index + 1}", fontSize = 15.sp, strokeWidthPx = 4f, modifier = Modifier.width(34.dp))
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = BlueMid, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        CartoonText(row.name, fontSize = 15.sp, strokeWidthPx = 4f)
                        CartoonText(row.subtitle, fontSize = 11.sp, color = Color(0xFF475569), strokeWidthPx = 2f)
                    }
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    CartoonText("${row.trophies}", fontSize = 15.sp, color = GoldBright, strokeWidthPx = 4f)
                }
            }
        }
    }
}

@Composable
private fun SettingsModal(
    progress: PlayerProgress,
    onSetLanguage: (AppLanguage) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetSfxVolume: (Float) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onOpenSecretMenu: () -> Unit,
    onResetProgress: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = progress.language
    var versionTaps by remember { mutableIntStateOf(0) }
    ModalContainer(title = L10n.t(lang, "Настройки", "Impostazioni"), onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Language selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CartoonText(L10n.t(lang, "Язык / Lingua", "Lingua / Язык"), fontSize = 14.sp, strokeWidthPx = 3.5f)
                LanguageSwitchPill(language = lang, onSelect = onSetLanguage)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = BlueBright)
                    Spacer(Modifier.width(10.dp))
                    CartoonText(L10n.t(lang, "Общий звук", "Audio globale"), fontSize = 14.sp, strokeWidthPx = 3.5f)
                }
                Switch(
                    checked = progress.soundEnabled,
                    onCheckedChange = onToggleSound,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GreenBright)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CartoonText(L10n.t(lang, "Громкость музыки", "Volume musica"), fontSize = 12.sp, color = GoldBright, strokeWidthPx = 3f)
                    CartoonText("${(progress.musicVolume * 100).toInt()}%", fontSize = 12.sp, color = Color.White, strokeWidthPx = 3f)
                }
                Slider(
                    value = progress.musicVolume,
                    onValueChange = onSetMusicVolume,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = GoldBright,
                        activeTrackColor = GoldBright,
                        inactiveTrackColor = Color(0xFF334155)
                    ),
                    modifier = Modifier.testTag("music_volume_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CartoonText(L10n.t(lang, "Громкость эффектов", "Volume effetti"), fontSize = 12.sp, color = BlueBright, strokeWidthPx = 3f)
                    CartoonText("${(progress.sfxVolume * 100).toInt()}%", fontSize = 12.sp, color = Color.White, strokeWidthPx = 3f)
                }
                Slider(
                    value = progress.sfxVolume,
                    onValueChange = onSetSfxVolume,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = BlueBright,
                        activeTrackColor = BlueBright,
                        inactiveTrackColor = Color(0xFF334155)
                    ),
                    modifier = Modifier.testTag("sfx_volume_slider")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Vibration, contentDescription = null, tint = GoldBright)
                    Spacer(Modifier.width(10.dp))
                    CartoonText(L10n.t(lang, "Вибрация", "Vibrazione"), fontSize = 14.sp, strokeWidthPx = 3.5f)
                }
                Switch(
                    checked = progress.vibrationEnabled,
                    onCheckedChange = onToggleVibration,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GreenBright)
                )
            }

            GlossyButton(
                text = L10n.t(lang, "Сбросить на 1-й уровень", "Reset al Livello 1"),
                onClick = onResetProgress,
                style = GlossyStyle.RED,
                height = 42.dp,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth()
            )

            GlossyButton(
                text = L10n.t(lang, "Выйти из Google аккаунта", "Esci da Google"),
                onClick = onSignOut,
                style = GlossyStyle.GRAY,
                height = 42.dp,
                fontSize = 13.sp,
                leadingContent = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.fillMaxWidth()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .testTag("secret_version_tap")
                    .clickable {
                        val next = versionTaps + 1
                        if (next >= 5) {
                            versionTaps = 0
                            onOpenSecretMenu()
                        } else {
                            versionTaps = next
                        }
                    }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                val verText = if (versionTaps >= 3) {
                    L10n.t(lang, "Fiber Clash v2.6.0 • Доступ: еще ${5 - versionTaps}...", "Fiber Clash v2.6.0 • Accesso: ancora ${5 - versionTaps}...")
                } else {
                    "Fiber Clash v2.6.0 • FTTH Build"
                }
                CartoonText(verText, fontSize = 11.sp, color = Color(0xFF94A3B8), strokeWidthPx = 2f)
            }
        }
    }
}

@Composable
private fun SecretMenuModal(
    progress: PlayerProgress,
    onOpenCheatConsole: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = progress.language
    ModalContainer(
        title = L10n.t(lang, "Секретное меню сисадмина", "Menu Segreto Sysadmin"),
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0F1D), RoundedCornerShape(12.dp))
                    .border(1.5.dp, GreenBright, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    CartoonText(
                        L10n.t(lang, "ДОСТУП БРИГАДИРА РАЗБЛОКИРОВАН", "ACCESSO CAPOSQUADRA ATTIVO"),
                        fontSize = 12.sp,
                        color = GreenBright,
                        strokeWidthPx = 3f
                    )
                    Spacer(Modifier.height(4.dp))
                    CartoonText(
                        L10n.t(
                            lang,
                            "В бою: зажмите таймер или нажмите на него 5 раз, чтобы открыть консоль прямо во время матча.",
                            "In partita: tieni premuto il timer o toccalo 5 volte per aprire la console."
                        ),
                        fontSize = 11.sp,
                        color = Color(0xFFCBD5E1),
                        maxLines = 3,
                        strokeWidthPx = 2f
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CartoonText("SPEED x5:", fontSize = 13.sp, color = GoldBright, strokeWidthPx = 3f)
                CartoonText(
                    if (progress.cheatSpeedActive) "ON (5x)" else "OFF (1x)",
                    fontSize = 13.sp,
                    color = if (progress.cheatSpeedActive) GreenBright else Color(0xFF94A3B8),
                    strokeWidthPx = 3f
                )
            }

            GlossyButton(
                text = L10n.t(lang, "Открыть консоль чит-кодов", "Apri Console Trucchi"),
                onClick = onOpenCheatConsole,
                style = GlossyStyle.GREEN,
                height = 48.dp,
                fontSize = 14.sp,
                leadingContent = {
                    Icon(Icons.Filled.Terminal, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("secret_open_cheat_console_button")
            )
        }
    }
}

@Composable
fun ModalContainer(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA050714))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF332A7E), Color(0xFF1B1948))),
                    RoundedCornerShape(22.dp)
                )
                .border(3.dp, Color(0xFF0A0D1C), RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CartoonText(title, fontSize = 19.sp, color = GoldBright, strokeWidthPx = 5f)
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
