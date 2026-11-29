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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.model.CardCatalog
import com.example.model.CardId
import com.example.model.L10n
import com.example.model.PlayerProgress
import com.example.social.FriendDuelDoc
import com.example.social.FriendEntryDoc
import com.example.social.FriendRequestDoc
import com.example.social.GroupClanDoc
import com.example.social.GroupMessageDoc
import com.example.social.LanPeer
import com.example.social.SocialUiState
import com.example.ui.art.CardArtworkCanvas
import com.example.ui.components.CartoonText
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.theme.BlueBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMid
import com.example.ui.theme.GreenBright
import com.example.ui.theme.RedBright

enum class ClanSubTab {
    FRIENDS,
    GROUPS,
    CHAT;

    fun localizedTitle(lang: AppLanguage): String = when (this) {
        FRIENDS -> L10n.t(lang, "Друзья", "Amici")
        GROUPS -> L10n.t(lang, "Группы", "Gruppi")
        CHAT -> L10n.t(lang, "Чат", "Chat")
    }
}

@Composable
fun ClanScreen(
    progress: PlayerProgress,
    myUid: String,
    myEmail: String?,
    friendsState: SocialUiState<List<FriendEntryDoc>>,
    incomingRequestsState: SocialUiState<List<FriendRequestDoc>>,
    lanPeers: List<LanPeer>,
    lanScanning: Boolean,
    groupsState: SocialUiState<List<GroupClanDoc>>,
    selectedGroupId: String?,
    groupMessagesState: SocialUiState<List<GroupMessageDoc>>,
    onSendInternetFriendRequest: (String) -> Unit,
    onAcceptFriendRequest: (FriendRequestDoc) -> Unit,
    onDeclineFriendRequest: (FriendRequestDoc) -> Unit,
    onAddLanPeer: (LanPeer) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onSelectGroup: (String) -> Unit,
    onCreateGroup: (String) -> Unit,
    onJoinGroupByCode: (String) -> Unit,
    onLeaveGroup: (GroupClanDoc) -> Unit,
    onRequestCards: (GroupClanDoc, CardId) -> Unit,
    onSendChat: (GroupClanDoc, String) -> Unit,
    onStartClanWarBattle: () -> Unit,
    activeOutgoingDuel: FriendDuelDoc? = null,
    onChallengeFriend: (FriendEntryDoc, String) -> Unit = { _, _ -> },
    onCancelDuelInvite: (FriendDuelDoc) -> Unit = {},
    onUiClick: () -> Unit
) {
    val lang = progress.language
    var subTab by remember { mutableStateOf(ClanSubTab.FRIENDS) }
    var showRequestDialogForGroup by remember { mutableStateOf<GroupClanDoc?>(null) }

    val groupsList = (groupsState as? SocialUiState.Success)?.data.orEmpty()
    val activeGroup = groupsList.firstOrNull { it.id == selectedGroupId } ?: groupsList.firstOrNull()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            // Wooden / Royal Top Subtab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFB46936), Color(0xFF783F1D))),
                        RoundedCornerShape(14.dp)
                    )
                    .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(14.dp))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ClanSubTab.entries.forEach { tab ->
                    val selected = subTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) Brush.verticalGradient(listOf(Color(0xFF6366F1), Color(0xFF4338CA)))
                                else Brush.verticalGradient(listOf(Color(0x44000000), Color(0x44000000)))
                            )
                            .border(1.5.dp, if (selected) GoldBright else Color(0x44FFFFFF), RoundedCornerShape(10.dp))
                            .clickable {
                                onUiClick()
                                subTab = tab
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CartoonText(tab.localizedTitle(lang), fontSize = 12.sp, strokeWidthPx = 3.5f)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            when (subTab) {
                ClanSubTab.FRIENDS -> FriendsTabView(
                    progress = progress,
                    myEmail = myEmail,
                    friendsState = friendsState,
                    incomingRequestsState = incomingRequestsState,
                    lanPeers = lanPeers,
                    lanScanning = lanScanning,
                    activeOutgoingDuel = activeOutgoingDuel,
                    onChallengeFriend = onChallengeFriend,
                    onCancelDuelInvite = onCancelDuelInvite,
                    onSendInternetFriendRequest = onSendInternetFriendRequest,
                    onAcceptFriendRequest = onAcceptFriendRequest,
                    onDeclineFriendRequest = onDeclineFriendRequest,
                    onAddLanPeer = onAddLanPeer,
                    onRemoveFriend = onRemoveFriend,
                    onUiClick = onUiClick
                )

                ClanSubTab.GROUPS -> GroupsTabView(
                    progress = progress,
                    groupsState = groupsState,
                    activeGroup = activeGroup,
                    onSelectGroup = onSelectGroup,
                    onCreateGroup = onCreateGroup,
                    onJoinGroupByCode = onJoinGroupByCode,
                    onLeaveGroup = onLeaveGroup,
                    onOpenRequestDialog = { showRequestDialogForGroup = it },
                    onStartClanWarBattle = onStartClanWarBattle,
                    onUiClick = onUiClick
                )

                ClanSubTab.CHAT -> GroupChatTabView(
                    myUid = myUid,
                    lang = lang,
                    activeGroup = activeGroup,
                    messagesState = groupMessagesState,
                    onSendChat = onSendChat,
                    onGoToGroups = { subTab = ClanSubTab.GROUPS }
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        // Card Request Modal
        showRequestDialogForGroup?.let { grp ->
            ModalContainer(title = L10n.t(lang, "Запрос карт", "Richiedi Carte"), onDismiss = { showRequestDialogForGroup = null }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CartoonText(
                        L10n.t(lang, "Выберите карту для запроса в группе «${grp.name}»:", "Scegli una carta per «${grp.name}»:"),
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1),
                        strokeWidthPx = 2.5f
                    )
                    progress.activeDeck.chunked(4).forEach { rowIds ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowIds.forEach { cid ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF1E293B))
                                        .border(2.dp, GoldBright, RoundedCornerShape(10.dp))
                                        .clickable {
                                            onRequestCards(grp, cid)
                                            showRequestDialogForGroup = null
                                        }
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(Modifier.size(56.dp, 66.dp).clip(RoundedCornerShape(6.dp))) {
                                        CardArtworkCanvas(cardId = cid)
                                    }
                                    CartoonText(CardCatalog.get(cid).shortName, fontSize = 10.sp, strokeWidthPx = 3f)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendsTabView(
    progress: PlayerProgress,
    myEmail: String?,
    friendsState: SocialUiState<List<FriendEntryDoc>>,
    incomingRequestsState: SocialUiState<List<FriendRequestDoc>>,
    lanPeers: List<LanPeer>,
    lanScanning: Boolean,
    activeOutgoingDuel: FriendDuelDoc?,
    onChallengeFriend: (FriendEntryDoc, String) -> Unit,
    onCancelDuelInvite: (FriendDuelDoc) -> Unit,
    onSendInternetFriendRequest: (String) -> Unit,
    onAcceptFriendRequest: (FriendRequestDoc) -> Unit,
    onDeclineFriendRequest: (FriendRequestDoc) -> Unit,
    onAddLanPeer: (LanPeer) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onUiClick: () -> Unit
) {
    val lang = progress.language
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // My Google ID + Friend Code Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E293B), RoundedCornerShape(14.dp))
                .border(2.dp, GoldBright, RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            CartoonText(
                "${L10n.t(lang, "Ваш код друга", "Tuo Codice Amico")}: ${progress.friendCode}",
                fontSize = 14.sp,
                color = GoldBright,
                strokeWidthPx = 3.5f
            )
            if (!myEmail.isNullOrBlank()) {
                CartoonText("Google: $myEmail", fontSize = 11.sp, color = BlueBright, strokeWidthPx = 2f)
            }
        }

        // Add Friend via Internet (Google Email or Friend Code)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A214D), RoundedCornerShape(16.dp))
                .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(16.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = GreenBright, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                CartoonText(
                    L10n.t(lang, "Добавить по Google / Коду", "Aggiungi via Google / Codice"),
                    fontSize = 14.sp,
                    strokeWidthPx = 3.5f
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(L10n.t(lang, "Email или код FC...", "Email o codice FC..."), color = Color(0xFF64748B), fontSize = 12.sp) },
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
                        .testTag("friend_lookup_input")
                )
                GlossyButton(
                    text = L10n.t(lang, "Найти", "Cerca"),
                    onClick = {
                        onUiClick()
                        onSendInternetFriendRequest(query)
                        query = ""
                    },
                    style = GlossyStyle.GREEN,
                    height = 50.dp,
                    fontSize = 13.sp,
                    modifier = Modifier.width(90.dp)
                )
            }
        }

        // Incoming Friend Requests
        val pendingReqs = (incomingRequestsState as? SocialUiState.Success)?.data.orEmpty()
        if (pendingReqs.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF312E81), RoundedCornerShape(14.dp))
                    .border(2.dp, GoldBright, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CartoonText(
                    L10n.t(lang, "Входящие заявки (${pendingReqs.size})", "Richieste (${pendingReqs.size})"),
                    fontSize = 13.sp,
                    color = GoldBright,
                    strokeWidthPx = 3f
                )
                pendingReqs.forEach { req ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            CartoonText(req.fromName, fontSize = 13.sp, strokeWidthPx = 3f)
                            CartoonText("${req.fromFriendCode} • ${req.fromTrophies}🏆", fontSize = 11.sp, color = BlueBright, strokeWidthPx = 2f)
                        }
                        Row {
                            IconButton(onClick = { onAcceptFriendRequest(req) }) {
                                Icon(Icons.Filled.Check, contentDescription = "Accept", tint = GreenBright)
                            }
                            IconButton(onClick = { onDeclineFriendRequest(req) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Decline", tint = RedBright)
                            }
                        }
                    }
                }
            }
        }

        // LAN Discovery Radar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF14283D), RoundedCornerShape(16.dp))
                .border(2.dp, BlueBright, RoundedCornerShape(16.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Wifi, contentDescription = null, tint = BlueBright, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                CartoonText(
                    if (lanScanning) L10n.t(lang, "Локальная сеть (LAN): Поиск...", "Rete Locale (LAN): Scansione...")
                    else L10n.t(lang, "Локальная сеть (LAN)", "Rete Locale (LAN)"),
                    fontSize = 13.sp,
                    color = BlueBright,
                    strokeWidthPx = 3f
                )
            }
            if (lanPeers.isEmpty()) {
                CartoonText(
                    L10n.t(
                        lang,
                        "Игроки рядом по Wi-Fi появятся здесь автоматически.",
                        "I giocatori sullo stesso Wi-Fi appariranno qui."
                    ),
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    maxLines = 2,
                    strokeWidthPx = 2f
                )
            } else {
                lanPeers.forEach { peer ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            CartoonText("${peer.displayName} (LAN)", fontSize = 13.sp, strokeWidthPx = 3f)
                            CartoonText("${peer.friendCode} • ${peer.trophies}🏆", fontSize = 11.sp, color = GreenBright, strokeWidthPx = 2f)
                        }
                        GlossyButton(
                            text = L10n.t(lang, "+ Друг", "+ Amico"),
                            onClick = { onAddLanPeer(peer) },
                            style = GlossyStyle.GREEN,
                            height = 34.dp,
                            fontSize = 11.sp,
                            modifier = Modifier.width(86.dp)
                        )
                    }
                }
            }
        }

        // Friends List (empty initially until user adds!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E2456), RoundedCornerShape(16.dp))
                .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(16.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CartoonText(L10n.t(lang, "Список друзей", "Lista Amici"), fontSize = 15.sp, color = GoldBright, strokeWidthPx = 4f)
            when (friendsState) {
                is SocialUiState.Loading -> {
                    CartoonText(L10n.t(lang, "Загрузка друзей...", "Caricamento amici..."), fontSize = 12.sp, color = Color(0xFF94A3B8), strokeWidthPx = 2f)
                }
                is SocialUiState.Error -> {
                    CartoonText(friendsState.message, fontSize = 12.sp, color = RedBright, maxLines = 2, strokeWidthPx = 2f)
                }
                is SocialUiState.Success -> {
                    if (friendsState.data.isEmpty()) {
                        CartoonText(
                            L10n.t(
                                lang,
                                "У вас пока нет друзей. Добавьте их через Google аккаунт выше или по LAN!",
                                "Non hai ancora amici. Aggiungili con Google o via LAN qui sopra!"
                            ),
                            fontSize = 12.sp,
                            color = Color(0xFFCBD5E1),
                            maxLines = 3,
                            strokeWidthPx = 2f
                        )
                    } else {
                        if (activeOutgoingDuel != null && activeOutgoingDuel.status == "WAITING") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF312E81), RoundedCornerShape(12.dp))
                                    .border(1.5.dp, GoldBright, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    CartoonText(
                                        L10n.t(
                                            lang,
                                            "Ожидание ответа: ${activeOutgoingDuel.guestName}",
                                            "In attesa di: ${activeOutgoingDuel.guestName}"
                                        ),
                                        fontSize = 12.sp,
                                        color = GoldBright,
                                        strokeWidthPx = 3f
                                    )
                                    CartoonText(
                                        "${activeOutgoingDuel.matchKind} • ${activeOutgoingDuel.duelCode}",
                                        fontSize = 10.sp,
                                        color = BlueBright,
                                        strokeWidthPx = 2f
                                    )
                                }
                                GlossyButton(
                                    text = L10n.t(lang, "Отмена", "Annulla"),
                                    onClick = { onCancelDuelInvite(activeOutgoingDuel) },
                                    style = GlossyStyle.RED,
                                    height = 36.dp,
                                    fontSize = 11.sp,
                                    modifier = Modifier.width(84.dp)
                                )
                            }
                        }
                        friendsState.data.forEach { friend ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                                    .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(10.dp).background(GreenBright, CircleShape))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        CartoonText(friend.displayName, fontSize = 14.sp, strokeWidthPx = 3.5f)
                                        CartoonText(
                                            "${friend.connectionType} • ${friend.friendCode} • ${L10n.t(lang, "Ур.", "Liv.")} ${friend.masterLevel}",
                                            fontSize = 10.sp,
                                            color = BlueBright,
                                            strokeWidthPx = 2f
                                        )
                                    }
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    CartoonText("${friend.trophies}", fontSize = 13.sp, color = GoldBright, strokeWidthPx = 3f)
                                    IconButton(onClick = { onRemoveFriend(friend.friendUid) }, modifier = Modifier.size(40.dp)) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = RedBright, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    GlossyButton(
                                        text = L10n.t(lang, "Дуэль 1v1", "Duello 1v1"),
                                        onClick = { onChallengeFriend(friend, "DUEL_1V1") },
                                        style = GlossyStyle.YELLOW,
                                        height = 36.dp,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("friend_duel_${friend.friendUid}")
                                    )
                                    GlossyButton(
                                        text = L10n.t(lang, "Кооп 2v2", "Co-op 2v2"),
                                        onClick = { onChallengeFriend(friend, "COOP_2V2") },
                                        style = GlossyStyle.BLUE,
                                        height = 36.dp,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("friend_coop_${friend.friendUid}")
                                    )
                                    GlossyButton(
                                        text = L10n.t(lang, "Суши", "Sushi"),
                                        onClick = { onChallengeFriend(friend, "SUSHI_COOP") },
                                        style = GlossyStyle.RED,
                                        height = 36.dp,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .weight(0.85f)
                                            .testTag("friend_sushi_${friend.friendUid}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupsTabView(
    progress: PlayerProgress,
    groupsState: SocialUiState<List<GroupClanDoc>>,
    activeGroup: GroupClanDoc?,
    onSelectGroup: (String) -> Unit,
    onCreateGroup: (String) -> Unit,
    onJoinGroupByCode: (String) -> Unit,
    onLeaveGroup: (GroupClanDoc) -> Unit,
    onOpenRequestDialog: (GroupClanDoc) -> Unit,
    onStartClanWarBattle: () -> Unit,
    onUiClick: () -> Unit
) {
    val lang = progress.language
    var newGroupName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }

    val groups = (groupsState as? SocialUiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Create or Join Group Card (Always available!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A214D), RoundedCornerShape(16.dp))
                .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = GoldBright, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                CartoonText(
                    L10n.t(lang, "Создать или вступить в группу", "Crea o unisciti a un Gruppo"),
                    fontSize = 14.sp,
                    color = GoldBright,
                    strokeWidthPx = 3.5f
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it.take(30) },
                    placeholder = { Text(L10n.t(lang, "Название группы...", "Nome gruppo..."), color = Color(0xFF64748B), fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF0F172A),
                        unfocusedContainerColor = Color(0xFF0F172A),
                        focusedBorderColor = GoldBright,
                        unfocusedBorderColor = Color(0xFF475569)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                GlossyButton(
                    text = L10n.t(lang, "Создать", "Crea"),
                    onClick = {
                        onUiClick()
                        onCreateGroup(newGroupName)
                        newGroupName = ""
                    },
                    style = GlossyStyle.GREEN,
                    height = 48.dp,
                    fontSize = 12.sp,
                    modifier = Modifier.width(96.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = joinCode,
                    onValueChange = { joinCode = it.uppercase().take(10) },
                    placeholder = { Text("TLCXXXX", color = Color(0xFF64748B), fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF0F172A),
                        unfocusedContainerColor = Color(0xFF0F172A),
                        focusedBorderColor = BlueBright,
                        unfocusedBorderColor = Color(0xFF475569)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                GlossyButton(
                    text = L10n.t(lang, "Войти", "Entra"),
                    onClick = {
                        onUiClick()
                        onJoinGroupByCode(joinCode)
                        joinCode = ""
                    },
                    style = GlossyStyle.BLUE,
                    height = 48.dp,
                    fontSize = 12.sp,
                    modifier = Modifier.width(96.dp)
                )
            }
        }

        if (groups.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                groups.forEach { grp ->
                    val sel = grp.id == activeGroup?.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) GoldBright else Color(0xFF334155))
                            .clickable { onSelectGroup(grp.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        CartoonText(
                            grp.name,
                            fontSize = 11.sp,
                            color = if (sel) Color(0xFF0A0D1C) else Color.White,
                            outlineColor = if (sel) Color.White else Color(0xFF0A0D1C),
                            strokeWidthPx = 2f
                        )
                    }
                }
            }
        }

        if (activeGroup == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF4C359B), RoundedCornerShape(18.dp))
                    .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = GoldBright, modifier = Modifier.size(36.dp))
                CartoonText(
                    L10n.t(lang, "Вы еще не состоите в группе", "Non fai parte di nessun gruppo"),
                    fontSize = 15.sp,
                    color = GoldBright,
                    strokeWidthPx = 4f
                )
                CartoonText(
                    L10n.t(
                        lang,
                        "Создайте свою бригаду сверху или введите код друга, чтобы открыть чат, обмен картами и Войну подрядчиков!",
                        "Crea la tua squadra sopra o inserisci il codice per sbloccare chat, donazioni e guerra!"
                    ),
                    fontSize = 12.sp,
                    color = Color(0xFFE2E8F0),
                    maxLines = 3,
                    strokeWidthPx = 2f
                )
            }
        } else {
            // Active Group Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF4C359B), RoundedCornerShape(18.dp))
                    .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = GoldBright, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            CartoonText(activeGroup.name, fontSize = 17.sp, strokeWidthPx = 4f)
                            CartoonText(
                                "${L10n.t(lang, "Код", "Codice")}: ${activeGroup.groupCode} • ${activeGroup.memberCount}/30",
                                fontSize = 11.sp,
                                color = GoldBright,
                                strokeWidthPx = 2.5f
                            )
                        }
                    }
                    IconButton(onClick = { onLeaveGroup(activeGroup) }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Leave", tint = RedBright)
                    }
                }

                activeGroup.parsedMembers().sortedByDescending { it.trophies }.forEach { member ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .border(1.5.dp, Color(0xFF0A0D1C), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            CartoonText(member.name, fontSize = 14.sp, strokeWidthPx = 3.5f)
                            CartoonText(member.role, fontSize = 10.sp, color = Color(0xFF334155), strokeWidthPx = 2f)
                        }
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldMid, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        CartoonText("${member.trophies}", fontSize = 14.sp, color = GoldBright, strokeWidthPx = 3.5f)
                    }
                }

                WarProgressRow(
                    label = "${activeGroup.name} (${L10n.t(lang, "Медали", "Medaglie")})",
                    score = activeGroup.warMedals,
                    goal = 2000,
                    color = GreenBright
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlossyButton(
                        text = L10n.t(lang, "Запрос карт", "Chiedi Carte"),
                        onClick = { onOpenRequestDialog(activeGroup) },
                        style = GlossyStyle.GREEN,
                        height = 44.dp,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    GlossyButton(
                        text = L10n.t(lang, "В БОЙ (Война)", "GUERRA"),
                        onClick = onStartClanWarBattle,
                        style = GlossyStyle.YELLOW,
                        height = 44.dp,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupChatTabView(
    myUid: String,
    lang: AppLanguage,
    activeGroup: GroupClanDoc?,
    messagesState: SocialUiState<List<GroupMessageDoc>>,
    onSendChat: (GroupClanDoc, String) -> Unit,
    onGoToGroups: () -> Unit
) {
    if (activeGroup == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1A214D), RoundedCornerShape(18.dp))
                .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(18.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CartoonText(
                L10n.t(lang, "Чат доступен участникам группы", "La chat richiede un gruppo"),
                fontSize = 16.sp,
                color = GoldBright,
                strokeWidthPx = 4f
            )
            Spacer(Modifier.height(10.dp))
            GlossyButton(
                text = L10n.t(lang, "Создать / Найти группу", "Crea / Trova Gruppo"),
                onClick = onGoToGroups,
                style = GlossyStyle.BLUE,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth(0.75f)
            )
        }
        return
    }

    var draft by remember { mutableStateOf("") }
    val msgs = (messagesState as? SocialUiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A214D), RoundedCornerShape(18.dp))
            .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(18.dp))
            .padding(10.dp)
    ) {
        CartoonText("${activeGroup.name} • ${L10n.t(lang, "Чат", "Chat")}", fontSize = 14.sp, color = GoldBright, strokeWidthPx = 3.5f)
        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(msgs, key = { it.id }) { msg ->
                val isMine = msg.senderUid == myUid
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isMine) Color(0xFF1E3A8A) else Color(0xFF312E81),
                            RoundedCornerShape(12.dp)
                        )
                        .border(1.5.dp, Color(0xFF0A0D1C), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    CartoonText(
                        msg.senderName,
                        fontSize = 12.sp,
                        color = if (isMine) GoldBright else BlueBright,
                        strokeWidthPx = 3f
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(msg.text, color = Color.White, fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(L10n.t(lang, "Написать в группу...", "Scrivi al gruppo..."), color = Color(0xFF94A3B8), fontSize = 13.sp) },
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
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GreenBright)
                    .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(12.dp))
                    .clickable {
                        if (draft.isNotBlank()) {
                            onSendChat(activeGroup, draft)
                            draft = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color(0xFF0A0D1C))
            }
        }
    }
}

@Composable
private fun WarProgressRow(label: String, score: Int, goal: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            CartoonText(label, fontSize = 13.sp, strokeWidthPx = 3.5f)
            CartoonText("$score / $goal", fontSize = 12.sp, color = color, strokeWidthPx = 3.5f)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .background(Color(0xFF0A0D1C), RoundedCornerShape(8.dp))
                .border(1.5.dp, Color(0xFF475569), RoundedCornerShape(8.dp))
                .padding(2.dp)
        ) {
            val frac = (score.toFloat() / goal).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(10.dp)
                    .background(color, RoundedCornerShape(6.dp))
            )
        }
    }
}
