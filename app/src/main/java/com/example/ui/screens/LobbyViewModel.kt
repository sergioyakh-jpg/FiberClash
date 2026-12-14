package com.example.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.battle.MatchOutcome
import com.example.battle.MatchSummary
import com.example.data.GameRepository
import com.example.model.AppLanguage
import com.example.model.BattleHistoryItem
import com.example.model.BattleMode
import com.example.model.BrigadierId
import com.example.model.CardCatalog
import com.example.model.CardId
import com.example.model.CardProgress
import com.example.model.ChestType
import com.example.model.DeckArchetype
import com.example.model.DeckBuilder
import com.example.model.L10n
import com.example.model.MissionCatalog
import com.example.model.MissionDefinition
import com.example.model.PlayerProgress
import com.example.model.TrophyMilestone
import com.example.social.FriendDuelDoc
import com.example.social.FriendEntryDoc
import com.example.social.FriendRequestDoc
import com.example.social.GroupClanDoc
import com.example.social.GroupMessageDoc
import com.example.social.LanFriendDiscovery
import com.example.social.LanPeer
import com.example.social.MissionLobbyDoc
import com.example.social.SocialRepository
import com.example.social.SocialUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class OpenedChestReward(
    val chestType: ChestType,
    val euroEarned: Int,
    val crystalsEarned: Int,
    val cardDrops: List<Pair<CardId, Int>>,
    val unlockedHero: BrigadierId? = null,
    val newlyUnlockedCards: Set<CardId> = emptySet()
)

data class BattleSessionConfig(
    val mode: BattleMode,
    val mission: MissionDefinition? = null,
    val coopLobbyId: String? = null,
    val coopTeammates: List<String> = emptyList(),
    val duelId: String? = null,
    val duelOpponentName: String? = null,
    val coopAllyName: String? = null,
    val isOnlineCoop: Boolean = false,
    val isCoopHost: Boolean = true
)

class LobbyViewModel(
    application: Application,
    val uid: String
) : AndroidViewModel(application) {

    class Factory(
        private val application: Application,
        private val uid: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LobbyViewModel(application, uid) as T
        }
    }

    private val repository = GameRepository(application)
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance(application.getString(R.string.firestore_database_id))
    private val socialRepo = SocialRepository(db, auth)
    private val lanDiscovery = LanFriendDiscovery(application)

    val soundEngine = SoundEngine()
    val hapticHelper = HapticHelper(application)

    private val _progress = MutableStateFlow(
        PlayerProgress(friendCode = SocialRepository.generateFriendCodeFromUid(uid))
    )
    val progress: StateFlow<PlayerProgress> = _progress.asStateFlow()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _openedChestReward = MutableStateFlow<OpenedChestReward?>(null)
    val openedChestReward: StateFlow<OpenedChestReward?> = _openedChestReward.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _friendsState = MutableStateFlow<SocialUiState<List<FriendEntryDoc>>>(SocialUiState.Loading)
    val friendsState: StateFlow<SocialUiState<List<FriendEntryDoc>>> = _friendsState.asStateFlow()

    private val _incomingRequestsState = MutableStateFlow<SocialUiState<List<FriendRequestDoc>>>(SocialUiState.Loading)
    val incomingRequestsState: StateFlow<SocialUiState<List<FriendRequestDoc>>> = _incomingRequestsState.asStateFlow()

    private val _groupsState = MutableStateFlow<SocialUiState<List<GroupClanDoc>>>(SocialUiState.Loading)
    val groupsState: StateFlow<SocialUiState<List<GroupClanDoc>>> = _groupsState.asStateFlow()

    private val _selectedGroupId = MutableStateFlow<String?>(null)
    val selectedGroupId: StateFlow<String?> = _selectedGroupId.asStateFlow()

    private val _activeGroupMessagesState = MutableStateFlow<SocialUiState<List<GroupMessageDoc>>>(SocialUiState.Success(emptyList()))
    val activeGroupMessagesState: StateFlow<SocialUiState<List<GroupMessageDoc>>> = _activeGroupMessagesState.asStateFlow()

    private val _openMissionLobbiesState = MutableStateFlow<SocialUiState<List<MissionLobbyDoc>>>(SocialUiState.Loading)
    val openMissionLobbiesState: StateFlow<SocialUiState<List<MissionLobbyDoc>>> = _openMissionLobbiesState.asStateFlow()

    private val _activeMissionLobby = MutableStateFlow<MissionLobbyDoc?>(null)
    val activeMissionLobby: StateFlow<MissionLobbyDoc?> = _activeMissionLobby.asStateFlow()

    private val _myFriendDuels = MutableStateFlow<List<FriendDuelDoc>>(emptyList())
    val myFriendDuels: StateFlow<List<FriendDuelDoc>> = _myFriendDuels.asStateFlow()

    val lanPeers: StateFlow<List<LanPeer>> = lanDiscovery.peers
    val lanScanning: StateFlow<Boolean> = lanDiscovery.isScanning

    private val rng = Random(System.currentTimeMillis())
    private var groupMsgJob: Job? = null
    private var missionLobbyJob: Job? = null
    private var lanStarted = false

    init {
        viewModelScope.launch {
            repository.progressFlow(uid).collect { loaded ->
                val ensuredCode = loaded.friendCode.ifBlank { SocialRepository.generateFriendCodeFromUid(uid) }
                val normalized = if (loaded.friendCode.isBlank()) loaded.copy(friendCode = ensuredCode) else loaded
                _progress.value = normalized
                soundEngine.enabled = normalized.soundEnabled
                soundEngine.musicVolume = normalized.musicVolume
                soundEngine.sfxVolume = normalized.sfxVolume
                hapticHelper.enabled = normalized.vibrationEnabled

                if (!lanStarted && normalized.onboardingCompleted) {
                    lanStarted = true
                    lanDiscovery.start(
                        myUid = uid,
                        displayName = normalized.playerName,
                        friendCode = ensuredCode,
                        trophies = normalized.trophies,
                        masterLevel = normalized.masterLevel
                    )
                    syncDirectoryToCloud(normalized)
                } else if (lanStarted) {
                    lanDiscovery.updateProfile(
                        displayName = normalized.playerName,
                        friendCode = ensuredCode,
                        trophies = normalized.trophies,
                        masterLevel = normalized.masterLevel
                    )
                }
            }
        }

        viewModelScope.launch {
            while (true) {
                _nowMs.value = System.currentTimeMillis()
                delay(1000L)
            }
        }

        viewModelScope.launch {
            socialRepo.observeFriends(uid).collect { _friendsState.value = it }
        }
        viewModelScope.launch {
            socialRepo.observeIncomingRequests(uid).collect { _incomingRequestsState.value = it }
        }
        viewModelScope.launch {
            socialRepo.observeMyGroups(uid).collect { state ->
                _groupsState.value = state
                if (state is SocialUiState.Success) {
                    val groups = state.data
                    val curSel = _selectedGroupId.value
                    val resolvedId = when {
                        groups.isEmpty() -> null
                        curSel != null && groups.any { it.id == curSel } -> curSel
                        else -> groups.first().id
                    }
                    if (resolvedId != curSel) {
                        selectGroup(resolvedId)
                    }
                    val activeClanTitle = groups.firstOrNull { it.id == resolvedId }?.name ?: ""
                    if (activeClanTitle != _progress.value.clanName) {
                        updateAndSave { it.copy(clanName = activeClanTitle) }
                    }
                }
            }
        }
        viewModelScope.launch {
            socialRepo.observeOpenMissionLobbies().collect { _openMissionLobbiesState.value = it }
        }
        viewModelScope.launch {
            socialRepo.observeMyFriendDuels(uid).collect { _myFriendDuels.value = it }
        }
        viewModelScope.launch {
            lanDiscovery.incomingLanAdds.collect { peer ->
                socialRepo.addFriendDirect(
                    myUid = uid,
                    friendUid = peer.uid,
                    friendName = peer.displayName,
                    friendCode = peer.friendCode,
                    trophies = peer.trophies,
                    masterLevel = peer.masterLevel,
                    connectionType = "LAN"
                )
                val lang = _progress.value.language
                _toastMessage.value = L10n.t(
                    lang,
                    "${peer.displayName} добавлен в друзья по LAN!",
                    "${peer.displayName} aggiunto agli amici via LAN!"
                )
            }
        }
    }

    override fun onCleared() {
        lanDiscovery.stop()
        soundEngine.stopIntroMusic()
        super.onCleared()
    }

    private fun syncDirectoryToCloud(p: PlayerProgress) {
        if (p.playerName.isBlank()) return
        viewModelScope.launch {
            socialRepo.syncMyProfile(
                uid = uid,
                email = auth.currentUser?.email,
                displayName = p.playerName,
                friendCode = p.friendCode.ifBlank { SocialRepository.generateFriendCodeFromUid(uid) },
                trophies = p.trophies,
                masterLevel = p.masterLevel,
                heroId = p.selectedBrigadier.name
            )
        }
    }

    fun selectGroup(groupId: String?) {
        _selectedGroupId.value = groupId
        groupMsgJob?.cancel()
        if (groupId == null) {
            _activeGroupMessagesState.value = SocialUiState.Success(emptyList())
            return
        }
        groupMsgJob = viewModelScope.launch {
            socialRepo.observeGroupMessages(groupId, uid).collect {
                _activeGroupMessagesState.value = it
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun dismissChestReward() {
        _openedChestReward.value = null
    }

    fun playUiClick() {
        soundEngine.play(SoundId.UI_CLICK)
        hapticHelper.lightTap()
    }

    private fun updateAndSave(transform: (PlayerProgress) -> PlayerProgress) {
        val next = transform(_progress.value)
        _progress.value = next
        soundEngine.enabled = next.soundEnabled
        hapticHelper.enabled = next.vibrationEnabled
        viewModelScope.launch {
            repository.saveProgress(uid, next)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        playUiClick()
        updateAndSave { it.copy(language = lang) }
    }

    fun completeOnboarding(heroName: String, photoPath: String, lang: AppLanguage) {
        val cleanName = SocialRepository.sanitizeName(heroName, fallback = "Техник").take(22)
        val code = _progress.value.friendCode.ifBlank { SocialRepository.generateFriendCodeFromUid(uid) }
        updateAndSave { cur ->
            cur.copy(
                playerName = cleanName,
                heroPhotoUri = photoPath,
                friendCode = code,
                language = lang,
                onboardingCompleted = true
            )
        }
        syncDirectoryToCloud(_progress.value)
    }

    fun selectBrigadier(id: BrigadierId) {
        val cur = _progress.value
        val lang = cur.language
        if (!cur.unlockedHeroes.contains(id)) {
            _toastMessage.value = L10n.t(
                lang,
                "Герой закрыт! Откройте его в кейсах.",
                "Eroe bloccato! Trovalo nelle casse."
            )
            return
        }
        playUiClick()
        updateAndSave { p ->
            val updatedPartner = if (p.partnerBrigadier == id) null else p.partnerBrigadier
            p.copy(selectedBrigadier = id, partnerBrigadier = updatedPartner)
        }
        syncDirectoryToCloud(_progress.value)
    }

    fun selectPartnerBrigadier(id: BrigadierId?) {
        val cur = _progress.value
        val lang = cur.language
        if (id != null && !cur.unlockedHeroes.contains(id)) {
            _toastMessage.value = L10n.t(lang, "Напарник еще не открыт в кейсах!", "Partner non ancora sbloccato!")
            return
        }
        if (id != null && id == cur.selectedBrigadier) {
            _toastMessage.value = L10n.t(lang, "Выберите второго героя для комбо!", "Scegli un secondo eroe per la combo!")
            return
        }
        playUiClick()
        updateAndSave { it.copy(partnerBrigadier = id) }
    }

    fun buyOrUnlockSuperpower(hero: BrigadierId) {
        val cur = _progress.value
        val lang = cur.language
        if (cur.unlockedSuperpowers.contains(hero)) return
        if (!cur.unlockedHeroes.contains(hero)) {
            _toastMessage.value = L10n.t(
                lang,
                "Сначала откройте героя «${hero.localizedTitle(lang)}» из кейса!",
                "Sblocca prima l'eroe «${hero.localizedTitle(lang)}» da una cassa!"
            )
            return
        }
        val euroPrice = hero.superpowerPriceEuro
        val crystalPrice = hero.superpowerPriceCrystals
        if (euroPrice > 0 && cur.euroBudget < euroPrice) {
            _toastMessage.value = L10n.t(lang, "Недостаточно бюджета ($euroPrice €)!", "Budget insufficiente ($euroPrice €)!")
            return
        }
        if (crystalPrice > 0 && cur.crystals < crystalPrice) {
            _toastMessage.value = L10n.t(lang, "Недостаточно диодов ($crystalPrice ◆)!", "Diodi insufficienti ($crystalPrice ◆)!")
            return
        }
        soundEngine.play(SoundId.HERO_UNLOCK)
        hapticHelper.doublePulse()
        updateAndSave { p ->
            p.copy(
                euroBudget = p.euroBudget - euroPrice,
                crystals = p.crystals - crystalPrice,
                unlockedSuperpowers = p.unlockedSuperpowers + hero
            )
        }
        _toastMessage.value = L10n.t(
            lang,
            "Суперсила «${hero.localizedPowerName(lang)}» куплена!",
            "Superpotere «${hero.localizedPowerName(lang)}» acquistato!"
        )
    }

    fun applyMarket(action: (PlayerProgress) -> com.example.model.MarketResult) {
        val result = action(_progress.value)
        if (result.ok) {
            updateAndSave { result.progress }
            playUiClick()
            syncDirectoryToCloud(_progress.value)
        }
        _toastMessage.value = result.reason
    }

    fun upgradeCard(cardId: CardId) {
        val p = _progress.value
        val lang = p.language
        val cp = p.cards[cardId] ?: return
        if (!cp.unlocked) {
            _toastMessage.value = L10n.t(lang, "Сначала найдите карту в кейсе!", "Trova prima la carta nelle casse!")
            return
        }
        val req = cp.requiredShardsForNext()
        val cost = cp.upgradeCostEuro()
        if (req <= 0 || cp.shards < req) {
            _toastMessage.value = L10n.t(lang, "Недостаточно карточек для прокачки!", "Carte insufficienti!")
            return
        }
        if (p.euroBudget < cost) {
            _toastMessage.value = L10n.t(lang, "Недостаточно бюджета €!", "Euro insufficienti!")
            return
        }
        soundEngine.play(SoundId.CHEST_OPEN)
        hapticHelper.doublePulse()
        updateAndSave { cur ->
            val updatedCard = cp.copy(level = cp.level + 1, shards = cp.shards - req)
            val xpState = addMasterXp(cur.masterLevel, cur.xp, cur.xpMax, gainXp = 90)
            cur.copy(
                euroBudget = cur.euroBudget - cost,
                masterLevel = xpState.first,
                xp = xpState.second,
                xpMax = xpState.third,
                cards = cur.cards + (cardId to updatedCard)
            )
        }
        _toastMessage.value = "${CardCatalog.get(cardId).localizedName(lang)} -> ${cp.level + 1} ${L10n.t(lang, "ур.", "liv.")}!"
        syncDirectoryToCloud(_progress.value)
    }

    fun swapCardInDeck(newCardId: CardId, replaceSlotIndex: Int) {
        if (replaceSlotIndex !in 0..7) return
        val cur = _progress.value
        val lang = cur.language
        if (cur.cards[newCardId]?.unlocked != true) {
            _toastMessage.value = L10n.t(lang, "Карта закрыта — выбейте ее в кейсе!", "Carta bloccata — trovala nelle casse!")
            return
        }
        if (cur.activeDeck.contains(newCardId)) return
        playUiClick()
        val updatedDeck = cur.activeDeck.toMutableList()
        updatedDeck[replaceSlotIndex] = newCardId
        updateAndSave { p ->
            val updatedSaved = p.savedDecks.toMutableList().also { list ->
                val idx = p.selectedDeckIndex.coerceIn(0, 3)
                while (list.size < 4) list.add(updatedDeck)
                list[idx] = updatedDeck
            }
            p.copy(activeDeck = updatedDeck, savedDecks = updatedSaved)
        }
        _toastMessage.value = "${CardCatalog.get(newCardId).localizedName(lang)} ${L10n.t(lang, "в колоде!", "nel mazzo!")}"
    }

    fun selectDeckSlot(slotIndex: Int) {
        val idx = slotIndex.coerceIn(0, 3)
        val cur = _progress.value
        if (cur.selectedDeckIndex == idx) return
        playUiClick()
        val targetDeck = cur.savedDecks.getOrNull(idx)?.takeIf { it.size == 8 } ?: cur.activeDeck
        updateAndSave { p ->
            p.copy(selectedDeckIndex = idx, activeDeck = targetDeck)
        }
    }

    fun applyDeckArchetype(archetype: DeckArchetype) {
        val cur = _progress.value
        val lang = cur.language
        val unlockedIds = cur.cards.filterValues { it.unlocked }.keys
        val built = DeckBuilder.buildRecommendedDeck(unlockedIds, archetype)
        soundEngine.play(SoundId.CARD_SELECT)
        hapticHelper.lightTap()
        updateAndSave { p ->
            val idx = p.selectedDeckIndex.coerceIn(0, 3)
            val updatedSaved = p.savedDecks.toMutableList().also { list ->
                while (list.size < 4) list.add(p.activeDeck)
                list[idx] = built
            }
            p.copy(activeDeck = built, savedDecks = updatedSaved)
        }
        _toastMessage.value = L10n.t(
            lang,
            "Собрана колода: ${archetype.localizedTitle(lang)}",
            "Mazzo pronto: ${archetype.localizedTitle(lang)}"
        )
    }

    fun startUnlockChest(slotIndex: Int) {
        val cur = _progress.value
        val lang = cur.language
        val slot = cur.chestSlots.getOrNull(slotIndex) ?: return
        val type = slot.chestType ?: return
        if (slot.isUnlocking) return
        val alreadyUnlocking = cur.chestSlots.any { it.isUnlocking && it.chestType != null && !it.isReady(System.currentTimeMillis()) }
        if (alreadyUnlocking) {
            _toastMessage.value = L10n.t(
                lang,
                "Другой кейс уже открывается!",
                "Un'altra cassa si sta già aprendo!"
            )
            return
        }
        playUiClick()
        val endMs = System.currentTimeMillis() + type.unlockSeconds * 1000L
        updateAndSave { p ->
            val newSlots = p.chestSlots.map {
                if (it.slotIndex == slotIndex) it.copy(isUnlocking = true, unlockEndEpochMs = endMs) else it
            }
            p.copy(chestSlots = newSlots)
        }
    }

    fun openChestNow(slotIndex: Int, instantWithCrystals: Boolean = false) {
        val cur = _progress.value
        val lang = cur.language
        val slot = cur.chestSlots.getOrNull(slotIndex) ?: return
        val type = slot.chestType ?: return
        val now = System.currentTimeMillis()

        if (!slot.isReady(now)) {
            if (!instantWithCrystals) {
                startUnlockChest(slotIndex)
                return
            }
            if (cur.crystals < type.crystalInstantCost) {
                _toastMessage.value = L10n.t(
                    lang,
                    "Недостаточно диодов (${type.crystalInstantCost} ◆)!",
                    "Diodi insufficienti (${type.crystalInstantCost} ◆)!"
                )
                return
            }
        }

        val crystalCost = if (slot.isReady(now)) 0 else type.crystalInstantCost
        val reward = generateChestReward(type, cur)
        soundEngine.play(if (reward.unlockedHero != null) SoundId.HERO_UNLOCK else SoundId.CHEST_OPEN)
        hapticHelper.doublePulse()

        updateAndSave { p ->
            val updatedCards = applyCardDrops(p.cards, reward.cardDrops)
            val newSlots = p.chestSlots.map {
                if (it.slotIndex == slotIndex) it.copy(chestType = null, isUnlocking = false, unlockEndEpochMs = 0L) else it
            }
            val updatedHeroes = if (reward.unlockedHero != null) p.unlockedHeroes + reward.unlockedHero else p.unlockedHeroes
            p.copy(
                crystals = (p.crystals - crystalCost + reward.crystalsEarned).coerceAtLeast(0),
                euroBudget = p.euroBudget + reward.euroEarned,
                cards = updatedCards,
                unlockedHeroes = updatedHeroes,
                chestSlots = newSlots
            )
        }
        _openedChestReward.value = reward
    }

    fun buyChestInWarehouse(type: ChestType) {
        val cur = _progress.value
        val lang = cur.language
        if (type.shopPriceEuro > 0 && cur.euroBudget < type.shopPriceEuro) {
            _toastMessage.value = L10n.t(lang, "Недостаточно бюджета €!", "Euro insufficienti!")
            return
        }
        if (type.shopPriceCrystals > 0 && cur.crystals < type.shopPriceCrystals) {
            _toastMessage.value = L10n.t(lang, "Недостаточно диодов ◆!", "Diodi insufficienti!")
            return
        }
        val reward = generateChestReward(type, cur)
        soundEngine.play(if (reward.unlockedHero != null) SoundId.HERO_UNLOCK else SoundId.CHEST_OPEN)
        hapticHelper.doublePulse()

        updateAndSave { p ->
            val updatedCards = applyCardDrops(p.cards, reward.cardDrops)
            val updatedHeroes = if (reward.unlockedHero != null) p.unlockedHeroes + reward.unlockedHero else p.unlockedHeroes
            p.copy(
                euroBudget = p.euroBudget - type.shopPriceEuro + reward.euroEarned,
                crystals = p.crystals - type.shopPriceCrystals + reward.crystalsEarned,
                unlockedHeroes = updatedHeroes,
                cards = updatedCards
            )
        }
        _openedChestReward.value = reward
    }

    private fun generateChestReward(type: ChestType, cur: PlayerProgress): OpenedChestReward {
        val euro = rng.nextInt(type.euroMin, type.euroMax + 1)
        val crystals = when (type) {
            ChestType.WOODEN_BOX -> 2
            ChestType.KNIPEX_CASE -> 6
            ChestType.SUMITOMO_CASE -> 14
        }
        val lockedHeroes = BrigadierId.entries.filterNot { cur.unlockedHeroes.contains(it) }
        val unlockedHero = if (lockedHeroes.isNotEmpty() && rng.nextFloat() <= type.heroUnlockChance) {
            lockedHeroes.random(rng)
        } else null

        val distinctIds = CardId.entries.shuffled(rng).take(3)
        val perStack = (type.cardCount / 3).coerceAtLeast(3)
        val drops = distinctIds.mapIndexed { idx, id ->
            val amt = if (idx == 0) type.cardCount - perStack * 2 else perStack
            id to amt
        }
        val newlyUnlocked = drops.map { it.first }.filter { cur.cards[it]?.unlocked == false }.toSet()
        return OpenedChestReward(type, euro, crystals, drops, unlockedHero, newlyUnlocked)
    }

    private fun applyCardDrops(
        existing: Map<CardId, CardProgress>,
        drops: List<Pair<CardId, Int>>
    ): Map<CardId, CardProgress> {
        val mut = existing.toMutableMap()
        for ((id, count) in drops) {
            val prev = mut[id] ?: CardProgress(id, 1, 0, true)
            mut[id] = prev.copy(shards = prev.shards + count, unlocked = true)
        }
        return mut
    }

    fun claimMilestone(milestone: TrophyMilestone) {
        val cur = _progress.value
        val lang = cur.language
        if (cur.trophies < milestone.trophies || cur.claimedMilestones.contains(milestone.trophies)) return
        soundEngine.play(SoundId.CHEST_OPEN)
        hapticHelper.doublePulse()
        updateAndSave { p ->
            val updatedCards = if (milestone.rewardCardId != null && milestone.rewardCardsCount > 0) {
                applyCardDrops(p.cards, listOf(milestone.rewardCardId to milestone.rewardCardsCount))
            } else p.cards
            p.copy(
                euroBudget = p.euroBudget + milestone.rewardEuro,
                crystals = p.crystals + milestone.rewardCrystals,
                cards = updatedCards,
                claimedMilestones = p.claimedMilestones + milestone.trophies
            )
        }
        _toastMessage.value = "${L10n.t(lang, "Получено", "Ottenuto")}: ${milestone.rewardTitle}!"
    }

    // --- Social: Friends over Internet & LAN ---

    fun sendInternetFriendRequest(query: String) {
        val cur = _progress.value
        val lang = cur.language
        playUiClick()
        viewModelScope.launch {
            val res = socialRepo.sendFriendRequest(
                myUid = uid,
                myName = cur.playerName,
                myFriendCode = cur.friendCode,
                myTrophies = cur.trophies,
                query = query
            )
            _toastMessage.value = res.getOrElse {
                it.message ?: L10n.t(lang, "Не удалось отправить заявку", "Invio richiesta fallito")
            }
        }
    }

    fun acceptFriendRequest(req: FriendRequestDoc) {
        playUiClick()
        val lang = _progress.value.language
        viewModelScope.launch {
            val res = socialRepo.acceptFriendRequest(uid, req)
            _toastMessage.value = if (res.isSuccess) {
                L10n.t(lang, "${req.fromName} добавлен в друзья!", "${req.fromName} aggiunto agli amici!")
            } else {
                L10n.t(lang, "Ошибка принятия заявки", "Errore richiesta")
            }
        }
    }

    fun declineFriendRequest(req: FriendRequestDoc) {
        playUiClick()
        viewModelScope.launch { socialRepo.declineFriendRequest(req) }
    }

    fun addLanPeerFriend(peer: LanPeer) {
        playUiClick()
        val lang = _progress.value.language
        viewModelScope.launch {
            lanDiscovery.sendLanFriendHandshake(peer)
            val res = socialRepo.addFriendDirect(
                myUid = uid,
                friendUid = peer.uid,
                friendName = peer.displayName,
                friendCode = peer.friendCode,
                trophies = peer.trophies,
                masterLevel = peer.masterLevel,
                connectionType = "LAN"
            )
            _toastMessage.value = if (res.isSuccess) {
                L10n.t(lang, "${peer.displayName} добавлен по LAN!", "${peer.displayName} aggiunto via LAN!")
            } else {
                L10n.t(lang, "Ошибка LAN добавления", "Errore aggiunta LAN")
            }
        }
    }

    fun removeFriend(friendUid: String) {
        playUiClick()
        viewModelScope.launch { socialRepo.removeFriend(uid, friendUid) }
    }

    // --- Social: Groups & Group Chat ---

    fun createGroup(name: String) {
        val cur = _progress.value
        val lang = cur.language
        playUiClick()
        viewModelScope.launch {
            val res = socialRepo.createGroup(uid, cur.playerName, cur.trophies, name)
            res.onSuccess { grp ->
                selectGroup(grp.id)
                _toastMessage.value = L10n.t(
                    lang,
                    "Группа «${grp.name}» создана! Код: ${grp.groupCode}",
                    "Gruppo «${grp.name}» creato! Codice: ${grp.groupCode}"
                )
            }.onFailure { err ->
                _toastMessage.value = err.message ?: L10n.t(lang, "Ошибка создания группы", "Errore creazione gruppo")
            }
        }
    }

    fun joinGroupByCode(code: String) {
        val cur = _progress.value
        val lang = cur.language
        playUiClick()
        viewModelScope.launch {
            val res = socialRepo.joinGroupByCode(uid, cur.playerName, cur.trophies, code)
            res.onSuccess { grp ->
                selectGroup(grp.id)
                _toastMessage.value = L10n.t(lang, "Вы вступили в «${grp.name}»!", "Entrato in «${grp.name}»!")
            }.onFailure { err ->
                _toastMessage.value = err.message ?: L10n.t(lang, "Группа не найдена", "Gruppo non trovato")
            }
        }
    }

    fun leaveGroup(group: GroupClanDoc) {
        playUiClick()
        val lang = _progress.value.language
        viewModelScope.launch {
            socialRepo.leaveGroup(uid, group)
            _toastMessage.value = L10n.t(lang, "Вы покинули «${group.name}»", "Hai lasciato «${group.name}»")
        }
    }

    fun sendGroupChat(group: GroupClanDoc, text: String) {
        val cur = _progress.value
        playUiClick()
        viewModelScope.launch {
            socialRepo.sendGroupMessage(uid, cur.playerName, group, text)
        }
    }

    fun requestGroupCards(group: GroupClanDoc, cardId: CardId) {
        val cur = _progress.value
        val lang = cur.language
        soundEngine.play(SoundId.CHEST_OPEN)
        hapticHelper.lightTap()
        val cardName = CardCatalog.get(cardId).localizedName(lang)
        viewModelScope.launch {
            socialRepo.sendGroupMessage(
                uid,
                cur.playerName,
                group,
                L10n.t(lang, "[Запрос карт]: нужна карта «$cardName»!", "[Richiesta carte]: serve «$cardName»!")
            )
        }
        _toastMessage.value = L10n.t(lang, "Запрос «$cardName» отправлен в чат группы!", "Richiesta «$cardName» inviata in chat!")
    }

    // --- Co-op Mission Lobbies ---

    fun createCoopLobby(mission: MissionDefinition) {
        val cur = _progress.value
        val lang = cur.language
        playUiClick()
        viewModelScope.launch {
            val res = socialRepo.createMissionLobby(
                myUid = uid,
                myName = cur.playerName,
                heroId = cur.selectedBrigadier.name,
                masterLevel = cur.masterLevel,
                missionId = mission.id,
                missionTitle = mission.localizedTitle(lang),
                initialBossHp = (3400 * mission.enemyScale).toInt()
            )
            res.onSuccess { lobby ->
                observeActiveLobby(lobby.id)
                _toastMessage.value = L10n.t(
                    lang,
                    "Кооп-лобби ${lobby.lobbyCode} открыто!",
                    "Lobby co-op ${lobby.lobbyCode} creata!"
                )
            }.onFailure { err ->
                _toastMessage.value = err.message ?: L10n.t(lang, "Ошибка создания лобби", "Errore creazione lobby")
            }
        }
    }

    fun joinCoopLobby(rawCode: String) {
        val cur = _progress.value
        val lang = cur.language
        playUiClick()
        viewModelScope.launch {
            val res = socialRepo.joinMissionLobby(
                myUid = uid,
                myName = cur.playerName,
                heroId = cur.selectedBrigadier.name,
                masterLevel = cur.masterLevel,
                rawCode = rawCode
            )
            res.onSuccess { lobby ->
                observeActiveLobby(lobby.id)
                _toastMessage.value = L10n.t(
                    lang,
                    "Вы в отряде ${lobby.lobbyCode}!",
                    "Sei nella squadra ${lobby.lobbyCode}!"
                )
            }.onFailure { err ->
                _toastMessage.value = err.message ?: L10n.t(lang, "Не удалось войти в лобби", "Accesso lobby fallito")
            }
        }
    }

    private fun observeActiveLobby(lobbyId: String) {
        missionLobbyJob?.cancel()
        missionLobbyJob = viewModelScope.launch {
            socialRepo.observeMissionLobbyById(lobbyId).collect { lobby ->
                _activeMissionLobby.value = lobby
            }
        }
    }

    fun leaveCoopLobby(lobby: MissionLobbyDoc) {
        playUiClick()
        viewModelScope.launch {
            socialRepo.leaveMissionLobby(uid, lobby)
            missionLobbyJob?.cancel()
            _activeMissionLobby.value = null
        }
    }

    fun markCoopLobbyStarted(lobby: MissionLobbyDoc) {
        viewModelScope.launch {
            socialRepo.syncMissionLobbyProgress(
                lobbyId = lobby.id,
                status = "IN_PROGRESS",
                waveIndex = 1,
                bossHp = lobby.bossHp,
                lastEvent = "Штурм начался!"
            )
        }
    }

    fun syncCoopWave(lobbyId: String, waveIndex: Int, bossHp: Int, eventText: String) {
        viewModelScope.launch {
            socialRepo.syncMissionLobbyProgress(
                lobbyId = lobbyId,
                status = "IN_PROGRESS",
                waveIndex = waveIndex,
                bossHp = bossHp,
                lastEvent = eventText
            )
        }
    }

    fun toggleSound(enabled: Boolean) {
        updateAndSave { it.copy(soundEnabled = enabled) }
        if (enabled) soundEngine.play(SoundId.UI_CLICK)
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundEngine.musicVolume = clamped
        updateAndSave { it.copy(musicVolume = clamped) }
    }

    fun setSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundEngine.sfxVolume = clamped
        updateAndSave { it.copy(sfxVolume = clamped) }
    }

    fun executeCheatCode(rawCmd: String): String {
        val cmd = rawCmd.trim().uppercase(Locale.ROOT)
        val lang = _progress.value.language
        return when (cmd) {
            "MONEY" -> {
                updateAndSave { p ->
                    p.copy(
                        euroBudget = (p.euroBudget + 1_000_000).coerceAtMost(999_999_999),
                        crystals = (p.crystals + 1_000_000).coerceAtMost(999_999_999)
                    )
                }
                soundEngine.play(SoundId.CHEST_OPEN)
                val msg = L10n.t(lang, "[OK] +1 000 000 € и +1 000 000 ◆ начислено!", "[OK] +1.000.000 € e +1.000.000 ◆ aggiunti!")
                _toastMessage.value = msg
                msg
            }
            "SPEED", "SPEED ON", "SPEED OFF" -> {
                val nextSpeed = when (cmd) {
                    "SPEED ON" -> true
                    "SPEED OFF" -> false
                    else -> !_progress.value.cheatSpeedActive
                }
                updateAndSave { it.copy(cheatSpeedActive = nextSpeed) }
                soundEngine.play(SoundId.SPELL_RAGE)
                val msg = if (nextSpeed) {
                    L10n.t(lang, "[OK] SPEED ON: эликсир (dBm) ускорен x5!", "[OK] SPEED ON: elisir x5!")
                } else {
                    L10n.t(lang, "[OK] SPEED OFF: обычная скорость эликсира.", "[OK] SPEED OFF: velocità normale.")
                }
                _toastMessage.value = msg
                msg
            }
            "HELP" -> L10n.t(
                lang,
                "Коды: MONEY (+1 000 000 € и кристаллов), SPEED (x5 эликсир), SPEED ON / OFF",
                "Codici: MONEY (+1.000.000 € e gemme), SPEED (elisir x5), SPEED ON / OFF"
            )
            else -> L10n.t(lang, "[ERR] Неизвестная команда: $cmd (введите HELP)", "[ERR] Comando sconosciuto: $cmd (digita HELP)")
        }
    }

    // --- Real-Time Friend Duels & Co-op Matches ---

    fun challengeFriend(friend: FriendEntryDoc, matchKind: String = "DUEL_1V1") {
        val cur = _progress.value
        val lang = cur.language
        playUiClick()
        viewModelScope.launch {
            val res = socialRepo.createFriendDuelInvite(
                myUid = uid,
                myName = cur.playerName,
                myHero = cur.selectedBrigadier.name,
                myLevel = cur.masterLevel,
                friend = friend,
                matchKind = matchKind
            )
            res.onSuccess { duel ->
                val label = when (matchKind) {
                    "COOP_2V2" -> L10n.t(lang, "Кооп 2v2", "Co-op 2v2")
                    "SUSHI_COOP" -> L10n.t(lang, "Суши Кооп", "Sushi Co-op")
                    else -> L10n.t(lang, "Дуэль 1v1", "Duello 1v1")
                }
                _toastMessage.value = "$label -> ${friend.displayName} (${duel.duelCode})"
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Ошибка приглашения"
            }
        }
    }

    fun acceptFriendDuel(duel: FriendDuelDoc) {
        val cur = _progress.value
        playUiClick()
        viewModelScope.launch {
            socialRepo.acceptFriendDuelInvite(duel.id, cur.selectedBrigadier.name, cur.masterLevel)
        }
    }

    fun declineOrCancelFriendDuel(duel: FriendDuelDoc, isDecline: Boolean) {
        playUiClick()
        viewModelScope.launch {
            socialRepo.declineOrCancelFriendDuel(duel.id, isDecline)
        }
    }

    fun observeFriendDuelById(duelId: String): Flow<FriendDuelDoc?> =
        socialRepo.observeFriendDuelById(duelId)

    fun observeMissionLobbyById(lobbyId: String): Flow<MissionLobbyDoc?> =
        socialRepo.observeMissionLobbyById(lobbyId)

    fun publishDuelAction(duelId: String, isHost: Boolean, seq: Int, payload: String) {
        viewModelScope.launch {
            socialRepo.publishDuelAction(duelId, isHost, seq, payload)
        }
    }

    fun publishDuelHostBotAndTowers(duelId: String, botSeq: Int?, botPayload: String?, towersHp: String) {
        viewModelScope.launch {
            socialRepo.publishDuelHostBotAndTowers(duelId, botSeq, botPayload, towersHp)
        }
    }

    fun publishMissionAllyAction(lobbyId: String, seq: Int, payload: String) {
        viewModelScope.launch {
            socialRepo.publishMissionAllyAction(lobbyId, seq, payload)
        }
    }

    fun publishMissionHostSnapshot(
        lobbyId: String,
        waveIndex: Int,
        bossHp: Int,
        botSeq: Int? = null,
        botPayload: String? = null,
        towersHp: String? = null,
        status: String = "IN_PROGRESS"
    ) {
        viewModelScope.launch {
            socialRepo.publishMissionHostSnapshot(lobbyId, waveIndex, bossHp, botSeq, botPayload, towersHp, status)
        }
    }

    fun finishFriendDuel(duelId: String, hostCrowns: Int, guestCrowns: Int, winnerUid: String) {
        viewModelScope.launch {
            socialRepo.finishFriendDuel(duelId, hostCrowns, guestCrowns, winnerUid)
        }
    }

    fun toggleVibration(enabled: Boolean) {
        updateAndSave { it.copy(vibrationEnabled = enabled) }
        if (enabled) hapticHelper.lightTap()
    }

    fun resetProgress() {
        playUiClick()
        val lang = _progress.value.language
        viewModelScope.launch {
            repository.resetProgress(uid)
        }
        _toastMessage.value = L10n.t(lang, "Прогресс обнулен до 1-го уровня!", "Progresso resettato al livello 1!")
    }

    fun recordBattleResult(summary: MatchSummary) {
        val cur = _progress.value
        val lang = cur.language
        val newTrophies = (cur.trophies + summary.trophyDelta).coerceAtLeast(0)
        val newCrowns = cur.passCrowns + summary.playerCrowns
        val warBonus = if (summary.mode == BattleMode.CLAN_WAR && summary.outcome == MatchOutcome.VICTORY) 120 else 0

        var newSlots = cur.chestSlots
        var overflowEuro = 0
        var updatedCards = cur.cards
        val chestGrantCount = when {
            summary.bonusChestsEarned > 0 -> summary.bonusChestsEarned
            summary.outcome == MatchOutcome.VICTORY -> 1
            else -> 0
        }
        if (chestGrantCount > 0) {
            repeat(chestGrantCount) {
                val emptyIdx = newSlots.indexOfFirst { it.chestType == null }
                if (emptyIdx >= 0) {
                    val rolledChest = when {
                        summary.mode == BattleMode.SUSHI_RAID || summary.mode == BattleMode.MISSION || summary.playerCrowns >= 3 -> ChestType.SUMITOMO_CASE
                        summary.mode == BattleMode.TUTORIAL || rng.nextFloat() < 0.50f -> ChestType.KNIPEX_CASE
                        else -> ChestType.WOODEN_BOX
                    }
                    newSlots = newSlots.map {
                        if (it.slotIndex == emptyIdx) it.copy(chestType = rolledChest, isUnlocking = false, unlockEndEpochMs = 0L)
                        else it
                    }
                } else {
                    overflowEuro += 150
                    val cardPool = CardCatalog.allCards.map { it.id }
                    val pickedCard = cardPool[rng.nextInt(cardPool.size)]
                    val prev = updatedCards[pickedCard] ?: CardProgress(pickedCard, 1, 0, false)
                    updatedCards = updatedCards + (pickedCard to prev.copy(unlocked = true, shards = prev.shards + 10))
                }
            }
        }

        val xpGain = when (summary.outcome) {
            MatchOutcome.VICTORY -> if (summary.mode == BattleMode.MISSION) 130 else 80
            MatchOutcome.DRAW -> 35
            MatchOutcome.DEFEAT -> 20
        }
        val xpState = addMasterXp(cur.masterLevel, cur.xp, cur.xpMax, xpGain)

        var updatedMissions = cur.completedMissions
        var updatedSuperpowers = cur.unlockedSuperpowers
        var newlyUnlockedHeroPower: BrigadierId? = null

        val mId = summary.missionId
        if (mId != null && summary.outcome == MatchOutcome.VICTORY) {
            updatedMissions = updatedMissions + mId
            val mDef = MissionCatalog.get(mId)
            if (!updatedSuperpowers.contains(mDef.rewardSuperpowerHero)) {
                updatedSuperpowers = updatedSuperpowers + mDef.rewardSuperpowerHero
                newlyUnlockedHeroPower = mDef.rewardSuperpowerHero
            }
        }

        val histEntry = BattleHistoryItem(
            id = "b_${System.currentTimeMillis()}",
            modeName = summary.mode.localizedTitle(lang),
            opponentName = summary.opponentName,
            playerCrowns = summary.playerCrowns,
            botCrowns = summary.botCrowns,
            trophyDelta = summary.trophyDelta,
            timeLabel = L10n.t(lang, "Только что", "Adesso")
        )

        val currentLobby = _activeMissionLobby.value
        if (summary.mode == BattleMode.MISSION && currentLobby != null) {
            viewModelScope.launch {
                socialRepo.syncMissionLobbyProgress(
                    lobbyId = currentLobby.id,
                    status = "COMPLETED",
                    waveIndex = 4,
                    bossHp = 0,
                    lastEvent = if (summary.outcome == MatchOutcome.VICTORY) "Замок пал!" else "Рейд завершен"
                )
            }
            missionLobbyJob?.cancel()
            _activeMissionLobby.value = null
        }

        updateAndSave { p ->
            p.copy(
                tutorialCompleted = p.tutorialCompleted || summary.mode == BattleMode.TUTORIAL,
                masterLevel = xpState.first,
                xp = xpState.second,
                xpMax = xpState.third,
                trophies = newTrophies,
                euroBudget = p.euroBudget + summary.euroEarned + overflowEuro,
                crystals = p.crystals + summary.crystalsEarned,
                passCrowns = newCrowns,
                warMedals = p.warMedals + warBonus,
                cards = updatedCards,
                completedMissions = updatedMissions,
                unlockedSuperpowers = updatedSuperpowers,
                chestSlots = newSlots,
                battleHistory = (listOf(histEntry) + p.battleHistory).take(20)
            )
        }

        if (newlyUnlockedHeroPower != null) {
            soundEngine.play(SoundId.HERO_UNLOCK)
            _toastMessage.value = L10n.t(
                lang,
                "ОТКРЫТА СУПЕРСИЛА: ${newlyUnlockedHeroPower.localizedPowerName(lang)}!",
                "SUPERPOTERE SBLOCCATO: ${newlyUnlockedHeroPower.localizedPowerName(lang)}!"
            )
        }

        if (warBonus > 0) {
            val activeGroup = (_groupsState.value as? SocialUiState.Success)?.data
                ?.firstOrNull { it.id == _selectedGroupId.value }
            if (activeGroup != null) {
                viewModelScope.launch {
                    socialRepo.addWarMedalsToGroup(uid, activeGroup, warBonus, cur.playerName, newTrophies)
                }
            }
        }
        syncDirectoryToCloud(_progress.value)
    }

    private fun addMasterXp(level: Int, xp: Int, xpMax: Int, gainXp: Int): Triple<Int, Int, Int> {
        var curLvl = level.coerceIn(1, 50)
        var curXp = xp + gainXp
        var curMax = xpMax.coerceAtLeast(100)
        while (curXp >= curMax && curLvl < 50) {
            curXp -= curMax
            curLvl += 1
            curMax += 60
        }
        return Triple(curLvl, curXp, curMax)
    }
}
