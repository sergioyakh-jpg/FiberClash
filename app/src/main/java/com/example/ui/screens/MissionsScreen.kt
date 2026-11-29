package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.BattleMode
import com.example.model.L10n
import com.example.model.MissionCatalog
import com.example.model.MissionDefinition
import com.example.model.PlayerProgress
import com.example.social.MissionLobbyDoc
import com.example.social.SocialUiState
import com.example.ui.art.BrigadierAvatarCanvas
import com.example.ui.components.CartoonText
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.theme.BlueBright
import com.example.ui.theme.CrystalGreen
import com.example.ui.theme.EuroGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GreenBright
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.RedBright

@Composable
fun MissionsScreen(
    progress: PlayerProgress,
    myUid: String,
    openLobbiesState: SocialUiState<List<MissionLobbyDoc>>,
    activeLobby: MissionLobbyDoc?,
    onStartSoloMission: (MissionDefinition) -> Unit,
    onCreateCoopLobby: (MissionDefinition) -> Unit,
    onJoinCoopLobby: (String) -> Unit,
    onLeaveCoopLobby: (MissionLobbyDoc) -> Unit,
    onLaunchCoopMission: (MissionLobbyDoc) -> Unit,
    onStartMode: (BattleMode) -> Unit,
    onOpenSushiMultiplayer: () -> Unit = {},
    onUiClick: () -> Unit
) {
    val lang = progress.language
    var lobbyCodeInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CartoonText(
            text = L10n.t(lang, "Рейд-миссии и Кооп", "Missioni Raid & Co-op"),
            fontSize = 20.sp,
            color = GoldBright,
            strokeWidthPx = 5f
        )

        // Featured Japanese Sushi Mode ("Суши") — Solo & Multiplayer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF991B1B), Color(0xFF450A0A))),
                    RoundedCornerShape(18.dp)
                )
                .border(2.5.dp, GoldBright, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CartoonText(
                    text = L10n.t(lang, "РЕЖИМ «СУШИ» • ЗАМОК САМУРАЯ", "MODALITÀ «SUSHI» • SAMURAI"),
                    fontSize = 15.sp,
                    color = GoldBright,
                    strokeWidthPx = 4f
                )
                Box(
                    modifier = Modifier
                        .background(Color(0xFF15803D), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    CartoonText("+3 СУНДУКА", fontSize = 10.sp, color = GreenBright, strokeWidthPx = 2.5f)
                }
            }
            CartoonText(
                text = L10n.t(
                    lang,
                    "В центре стоит японский Самурай и 2 башни-урамаки, бесконечно спаунящие суши-тварей. Самурай восстанавливает башни до 3 раз — победите на 3-й раз ради харакири и 3 сундуков! Играет японская музыка.",
                    "Al centro il Samurai giapponese erige 2 torri Uramaki che evocano creature sushi. Le ricostruisce fino a 3 volte: vinci alla 3ª per l'Harakiri e 3 casse!"
                ),
                fontSize = 11.sp,
                color = Color(0xFFFDE68A),
                maxLines = 4,
                strokeWidthPx = 2.5f
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlossyButton(
                    text = L10n.t(lang, "Соло-Суши", "Sushi Solo"),
                    onClick = {
                        onUiClick()
                        onStartMode(BattleMode.SUSHI_RAID)
                    },
                    style = GlossyStyle.YELLOW,
                    height = 48.dp,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sushi_solo_button")
                )
                GlossyButton(
                    text = L10n.t(lang, "С другом (Кооп)", "Sushi Co-op"),
                    onClick = {
                        onUiClick()
                        onOpenSushiMultiplayer()
                    },
                    style = GlossyStyle.BLUE,
                    height = 48.dp,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sushi_coop_button")
                )
            }
        }

        // Active Multiplayer Lobby Waiting Room
        if (activeLobby != null) {
            ActiveCoopLobbyCard(
                lobby = activeLobby,
                myUid = myUid,
                lang = lang,
                onLaunch = {
                    onUiClick()
                    onLaunchCoopMission(activeLobby)
                },
                onLeave = {
                    onUiClick()
                    onLeaveCoopLobby(activeLobby)
                }
            )
        } else {
            // Join Co-op Lobby by Code & Open Waiting Rooms
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A214D), RoundedCornerShape(16.dp))
                    .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Groups, contentDescription = null, tint = BlueBright, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    CartoonText(
                        text = L10n.t(lang, "Подключиться к лобби (2–4 игрока)", "Unisciti a una Lobby Co-op (2–4)"),
                        fontSize = 14.sp,
                        color = GoldBright,
                        strokeWidthPx = 3.5f
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = lobbyCodeInput,
                        onValueChange = { lobbyCodeInput = it.uppercase().take(10) },
                        placeholder = { Text("MSXXXX", color = Color(0xFF64748B), fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF0F172A),
                            unfocusedContainerColor = Color(0xFF0F172A),
                            focusedBorderColor = GoldBright,
                            unfocusedBorderColor = Color(0xFF475569)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("join_mission_code_input")
                    )
                    GlossyButton(
                        text = L10n.t(lang, "Войти", "Entra"),
                        onClick = {
                            onUiClick()
                            onJoinCoopLobby(lobbyCodeInput)
                        },
                        style = GlossyStyle.BLUE,
                        height = 50.dp,
                        fontSize = 14.sp,
                        modifier = Modifier.width(104.dp)
                    )
                }

                when (openLobbiesState) {
                    is SocialUiState.Loading -> {
                        CartoonText(
                            L10n.t(lang, "Поиск открытых рейдов...", "Ricerca lobby aperte..."),
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            strokeWidthPx = 2f
                        )
                    }
                    is SocialUiState.Error -> {
                        CartoonText(
                            openLobbiesState.message,
                            fontSize = 11.sp,
                            color = RedBright,
                            maxLines = 2,
                            strokeWidthPx = 2f
                        )
                    }
                    is SocialUiState.Success -> {
                        if (openLobbiesState.data.isEmpty()) {
                            CartoonText(
                                L10n.t(
                                    lang,
                                    "Нет активных лобби. Нажмите «Кооп» на любой миссии ниже!",
                                    "Nessuna lobby aperta. Premi «Co-op» su una missione qui sotto!"
                                ),
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 2,
                                strokeWidthPx = 2f
                            )
                        } else {
                            openLobbiesState.data.take(4).forEach { lobby ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                                        .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        CartoonText(lobby.missionTitle, fontSize = 13.sp, color = GoldBright, strokeWidthPx = 3f)
                                        CartoonText(
                                            "${lobby.lobbyCode} • ${lobby.memberCount}/4",
                                            fontSize = 11.sp,
                                            color = BlueBright,
                                            strokeWidthPx = 2.5f
                                        )
                                    }
                                    GlossyButton(
                                        text = L10n.t(lang, "В отряд", "Unisciti"),
                                        onClick = {
                                            onUiClick()
                                            onJoinCoopLobby(lobby.lobbyCode)
                                        },
                                        style = GlossyStyle.GREEN,
                                        height = 36.dp,
                                        fontSize = 12.sp,
                                        modifier = Modifier.width(96.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // All 6 Campaign / Co-op Missions (featuring "Захват Сирти")
        MissionCatalog.allMissions.forEachIndexed { idx, mission ->
            val completed = progress.completedMissions.contains(mission.id)
            val powerAlreadyUnlocked = progress.unlockedSuperpowers.contains(mission.rewardSuperpowerHero)
            val isSirti = mission.id == "ASSAULT_SIRTI"

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            if (isSirti) listOf(Color(0xFF7F1D1D), Color(0xFF3B0764))
                            else listOf(Color(0xFF312E81), Color(0xFF1E1B4B))
                        ),
                        RoundedCornerShape(18.dp)
                    )
                    .border(
                        width = if (isSirti) 3.dp else 2.dp,
                        color = if (isSirti) GoldBright else Color(0xFF0A0D1C),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(2.dp, GoldBright, RoundedCornerShape(10.dp))
                        ) {
                            BrigadierAvatarCanvas(id = mission.rewardSuperpowerHero)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CartoonText(
                                    text = "${idx + 1}. ${mission.localizedTitle(lang)}",
                                    fontSize = 16.sp,
                                    color = GoldBright,
                                    strokeWidthPx = 4f
                                )
                                if (completed) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GreenBright, modifier = Modifier.size(16.dp))
                                }
                            }
                            CartoonText(
                                text = "${mission.contractorTag} • ${L10n.t(lang, "Рек. ур.", "Liv.")} ${mission.recommendedLevel}+",
                                fontSize = 11.sp,
                                color = BlueBright,
                                strokeWidthPx = 2.5f
                            )
                        }
                    }
                }

                CartoonText(
                    text = mission.localizedSubtitle(lang),
                    fontSize = 12.sp,
                    color = Color.White,
                    maxLines = 2,
                    strokeWidthPx = 2.5f
                )

                // Dark humor brief
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x660A0D1C), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    CartoonText(
                        text = mission.localizedBrief(lang),
                        fontSize = 11.sp,
                        color = Color(0xFFFDE68A),
                        maxLines = 2,
                        strokeWidthPx = 2f
                    )
                }

                // Boss + Rewards strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = RedBright, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        CartoonText(mission.localizedBoss(lang), fontSize = 11.sp, color = RedBright, strokeWidthPx = 2.5f)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CartoonText("+${mission.rewardEuro}€", fontSize = 12.sp, color = EuroGold, strokeWidthPx = 3f)
                        CartoonText("+${mission.rewardCrystals}◆", fontSize = 12.sp, color = CrystalGreen, strokeWidthPx = 3f)
                    }
                }

                // Superpower unlock reward badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x5515803D), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldBright, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    CartoonText(
                        text = if (powerAlreadyUnlocked) {
                            L10n.t(
                                lang,
                                "Суперсила открыта: ${mission.rewardSuperpowerHero.localizedPowerName(lang)}",
                                "Superpotere sbloccato: ${mission.rewardSuperpowerHero.localizedPowerName(lang)}"
                            )
                        } else {
                            L10n.t(
                                lang,
                                "Награда: сила «${mission.rewardSuperpowerHero.localizedPowerName(lang)}»",
                                "Premio: potere «${mission.rewardSuperpowerHero.localizedPowerName(lang)}»"
                            )
                        },
                        fontSize = 11.sp,
                        color = GreenBright,
                        strokeWidthPx = 2.5f
                    )
                }

                // Solo & Co-op Launch Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlossyButton(
                        text = L10n.t(lang, "Соло-штурм", "Assalto Solo"),
                        onClick = {
                            onUiClick()
                            onStartSoloMission(mission)
                        },
                        style = if (isSirti) GlossyStyle.YELLOW else GlossyStyle.GREEN,
                        height = 44.dp,
                        fontSize = 13.sp,
                        leadingContent = { Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mission_solo_${mission.id}")
                    )
                    GlossyButton(
                        text = L10n.t(lang, "Кооп (2–4)", "Co-op (2–4)"),
                        onClick = {
                            onUiClick()
                            onCreateCoopLobby(mission)
                        },
                        style = GlossyStyle.PURPLE,
                        height = 44.dp,
                        fontSize = 13.sp,
                        leadingContent = { Icon(Icons.Filled.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mission_coop_${mission.id}")
                    )
                }
            }
        }

        // Clash Royale Special & Event Modes (C.H.A.O.S., 2v2, x2/x3 dBm, Sudden Death, Rage, Mega Draft)
        CartoonText(
            text = L10n.t(lang, "События, ХАОС и 2v2", "Eventi, C.H.A.O.S. & 2v2"),
            fontSize = 18.sp,
            color = GoldBright,
            strokeWidthPx = 4.5f
        )

        val eventModes = listOf(
            BattleMode.SUSHI_RAID,
            BattleMode.CHAOS_MODE,
            BattleMode.TWO_V_TWO,
            BattleMode.AVRAL_24_7,
            BattleMode.TRIPLE_DBM,
            BattleMode.SPEED_SPLICE,
            BattleMode.RAGE_ARENA,
            BattleMode.DRAFT_CHAOS
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            eventModes.chunked(2).forEach { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    pair.forEach { modeItem ->
                        EventModeMiniCard(
                            mode = modeItem,
                            lang = lang,
                            onClick = {
                                onUiClick()
                                onStartMode(modeItem)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("event_mode_${modeItem.name}")
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ActiveCoopLobbyCard(
    lobby: MissionLobbyDoc,
    myUid: String,
    lang: AppLanguage,
    onLaunch: () -> Unit,
    onLeave: () -> Unit
) {
    val isHost = lobby.hostUid == myUid
    val members = lobby.parsedMembers()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF1E1B4B))),
                RoundedCornerShape(18.dp)
            )
            .border(3.dp, GoldBright, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                CartoonText(
                    text = L10n.t(lang, "КООП-ЛОББИ: ${lobby.lobbyCode}", "LOBBY CO-OP: ${lobby.lobbyCode}"),
                    fontSize = 16.sp,
                    color = GoldBright,
                    strokeWidthPx = 4f
                )
                CartoonText(lobby.missionTitle, fontSize = 13.sp, color = Color.White, strokeWidthPx = 3f)
            }
            Box(
                modifier = Modifier
                    .background(Color(0xFF15803D), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                CartoonText("${lobby.memberCount}/4", fontSize = 13.sp, color = GreenBright, strokeWidthPx = 3f)
            }
        }

        members.forEach { member ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(GreenBright, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    CartoonText(member.name, fontSize = 13.sp, strokeWidthPx = 3f)
                }
                CartoonText(
                    text = "${L10n.t(lang, "Ур.", "Liv.")} ${member.level} • ${member.heroId}",
                    fontSize = 11.sp,
                    color = BlueBright,
                    strokeWidthPx = 2.5f
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isHost || lobby.status == "IN_PROGRESS") {
                GlossyButton(
                    text = L10n.t(lang, "Начать штурм!", "Avvia Assalto!"),
                    onClick = onLaunch,
                    style = GlossyStyle.YELLOW,
                    height = 46.dp,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1.3f)
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(46.dp)
                        .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                        .border(1.5.dp, BlueBright, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CartoonText(
                        L10n.t(lang, "Ждем лидера...", "Attesa host..."),
                        fontSize = 12.sp,
                        color = BlueBright,
                        strokeWidthPx = 3f
                    )
                }
            }
            GlossyButton(
                text = L10n.t(lang, "Выйти", "Esci"),
                onClick = onLeave,
                style = GlossyStyle.RED,
                height = 46.dp,
                fontSize = 13.sp,
                modifier = Modifier.weight(0.7f)
            )
        }
    }
}

@Composable
private fun EventModeMiniCard(
    mode: BattleMode,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradColors = when (mode) {
        BattleMode.CHAOS_MODE -> listOf(Color(0xFF9333EA), Color(0xFF4C1D95))
        BattleMode.TWO_V_TWO -> listOf(Color(0xFF2563EB), Color(0xFF1E3A8A))
        BattleMode.AVRAL_24_7, BattleMode.TRIPLE_DBM -> listOf(Color(0xFFEA580C), Color(0xFF7C2D12))
        BattleMode.SPEED_SPLICE -> listOf(Color(0xFFDC2626), Color(0xFF7F1D1D))
        BattleMode.RAGE_ARENA -> listOf(Color(0xFFC026D3), Color(0xFF701A75))
        else -> listOf(Color(0xFF0D9488), Color(0xFF115E59))
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(gradColors))
            .border(
                width = if (mode == BattleMode.CHAOS_MODE) 2.5.dp else 2.dp,
                color = if (mode == BattleMode.CHAOS_MODE) GoldBright else Color(0xFF0A0D1C),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = when (mode) {
                BattleMode.TWO_V_TWO -> Icons.Filled.Groups
                BattleMode.CHAOS_MODE -> Icons.Filled.Bolt
                BattleMode.SPEED_SPLICE -> Icons.Filled.Timer
                else -> Icons.Filled.FlashOn
            },
            contentDescription = null,
            tint = GoldBright,
            modifier = Modifier.size(26.dp)
        )
        CartoonText(mode.localizedTitle(lang), fontSize = 13.sp, maxLines = 2, strokeWidthPx = 4f)
        CartoonText(mode.localizedSubtitle(lang), fontSize = 10.sp, color = Color(0xFFE2E8F0), maxLines = 3, strokeWidthPx = 2f)
    }
}
