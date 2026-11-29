package com.example.battle

import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.ArenaCatalog
import com.example.model.ArenaId
import com.example.model.BattleMode
import com.example.model.BrigadierId
import com.example.model.CardCatalog
import com.example.model.CardDefinition
import com.example.model.CardId
import com.example.model.CardType
import com.example.model.CardMod
import com.example.model.ChaosModifierCatalog
import com.example.model.ChaosModifierId
import com.example.model.ChaosRuleVariant
import com.example.model.HeroSynergyCatalog
import com.example.model.L10n
import com.example.model.MissionDefinition
import com.example.model.PlayerProgress
import com.example.model.TargetRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class BattleEngine(
    private val progress: PlayerProgress,
    private val mode: BattleMode,
    private val soundEngine: SoundEngine,
    private val hapticHelper: HapticHelper,
    private val mission: MissionDefinition? = null,
    private val coopLobbyId: String? = null,
    private val coopTeammates: List<String> = emptyList(),
    private val chaosVariantOverride: ChaosRuleVariant? = null,
    private val duelOpponentNameOverride: String? = null,
    private val coopAllyNameOverride: String? = null,
    private val isOnlineCoop: Boolean = false,
    private val isCoopHost: Boolean = true,
    private val onLocalCardDeployed: ((CardId, Float, Float) -> Unit)? = null,
    private val onLocalSuperpowerActivated: (() -> Unit)? = null,
    private val onCoopHostBotDeployed: ((CardId, Float, Float, Int) -> Unit)? = null
) {
    companion object {
        const val ARENA_WIDTH = 18f
        const val ARENA_HEIGHT = 30f
        const val TRENCH_TOP = 14.3f
        const val TRENCH_BOTTOM = 15.7f
        const val TRENCH_CENTER = 15.0f
        const val LEFT_BRIDGE_X = 4.4f
        const val RIGHT_BRIDGE_X = 13.6f
    }

    private var nextUid = 1
    private var nextVfxId = 1
    private val rng = Random(System.currentTimeMillis())

    private val deckQueue: ArrayDeque<CardId> = ArrayDeque()
    private val botQueue: ArrayDeque<CardId> = ArrayDeque()
    private val allyQueue: ArrayDeque<CardId> = ArrayDeque()

    private var botDecisionTimer = if (mode == BattleMode.TUTORIAL) 3.0f else 1.4f
    private var allyDecisionTimer = 2.4f
    private var missionWaveTimer = 18.0f
    private var coopAssistTimer = 11.0f
    private var sushiSpawnTimer = 3.2f
    private var samuraiHarakiriTimer = -1f

    // C.H.A.O.S. Mode state
    private var chaosChoiceTimerSec = 2.2f
    private var chaosRoundsCompleted = 0
    private var chaosBarrageTimerSec = 9.0f

    private val botDeck = listOf(
        CardId.BRUCE,
        CardId.UZK_CREW,
        CardId.SHOVEL_KNIGHT,
        CardId.ARCHER_LASER,
        CardId.SUMITOMO_WELDER,
        CardId.VALKYRIE_SAW,
        CardId.BOSCH_HAMMER,
        CardId.AIR_DRONES_PACK,
        CardId.LASER_DRAGON,
        CardId.OTDR_PULSE,
        CardId.ATTENUATION_SPELL,
        CardId.NAIL_VOLLEY_ARROWS,
        CardId.NITROGEN_FREEZE,
        CardId.CABLE_DRUM_LOG,
        CardId.COIL_192,
        CardId.FIRECRACKER_FLARE,
        CardId.MEGA_EXCAVATOR,
        CardId.BALLOON_ZEPPELIN
    )

    private val opponentPool = listOf(
        "FibraMaster_RM", "Splicer_MI", "OTDR_Hunter", "CableKing_TO", "Marco_FTTH", "NodeRunner99"
    )

    private val _state = MutableStateFlow(createInitialState())
    val state: StateFlow<BattleState> = _state.asStateFlow()

    private fun createInitialState(): BattleState {
        deckQueue.clear()
        val initialHand: List<CardId>
        val next: CardId
        when (mode) {
            BattleMode.TUTORIAL -> {
                initialHand = listOf(CardId.BRUCE, CardId.OTDR_PULSE, CardId.UZK_CREW, CardId.SUMITOMO_WELDER)
                deckQueue.addAll(listOf(CardId.BOSCH_HAMMER, CardId.DRONE_MINI, CardId.DEAD_END_CLOSURE, CardId.ATTENUATION_SPELL))
                next = deckQueue.removeFirst()
            }
            BattleMode.DRAFT_CHAOS -> {
                val troops = CardCatalog.allCards.filter { it.type == CardType.TROOP }.shuffled(rng).take(5)
                val spells = CardCatalog.allCards.filter { it.type == CardType.SPELL }.shuffled(rng).take(2)
                val bld = CardCatalog.allCards.filter { it.type == CardType.BUILDING }.shuffled(rng).take(1)
                val draftDeck = (troops + spells + bld).map { it.id }.shuffled(rng)
                deckQueue.addAll(draftDeck)
                initialHand = List(4) { deckQueue.removeFirst() }
                next = deckQueue.removeFirst()
            }
            else -> {
                val shuffledPlayer = progress.activeDeck.shuffled(rng)
                deckQueue.addAll(shuffledPlayer)
                initialHand = List(4) { deckQueue.removeFirst() }
                next = deckQueue.removeFirst()
            }
        }

        botQueue.clear()
        botQueue.addAll(botDeck.shuffled(rng))
        allyQueue.clear()
        allyQueue.addAll(botDeck.shuffled(rng).take(8))

        val lang = progress.language
        val arena = if (mission != null) {
            ArenaCatalog.byId(ArenaId.SIRTI_LEGEND_CASTLE)
        } else {
            ArenaCatalog.forTrophies(progress.trophies)
        }

        val chaosVariant = if (mode == BattleMode.CHAOS_MODE) {
            chaosVariantOverride ?: ChaosRuleVariant.entries.random(rng)
        } else null

        val levelBonus = 1f + (progress.masterLevel - 1) * 0.05f
        val hero = progress.selectedBrigadier
        val partner = progress.partnerBrigadier
        val hasSuperpower = progress.unlockedSuperpowers.contains(hero) ||
            mode == BattleMode.TUTORIAL ||
            mission != null
        val maxCooldown = (15f - HeroSynergyCatalog.comboCooldownReductionSec(partner)).coerceAtLeast(9f)

        val twoVTwoTowerScale = if (mode == BattleMode.TWO_V_TWO || mode == BattleMode.SUSHI_RAID) 1.25f else 1f
        val roeHeroMult = if (hero == BrigadierId.ALEX || partner == BrigadierId.ALEX) 1.12f else 1f
        val arloHeroMult = 1f + (hero.towerHpBonusPct + (partner?.towerHpBonusPct ?: 0) / 2) / 100f
        val towerRangeBonus = if (hero == BrigadierId.VIKTOR || partner == BrigadierId.VIKTOR) 1.0f else 0f

        val missionScale = mission?.enemyScale ?: 1f
        val coopEnemyScale = if (coopTeammates.size > 1 || isOnlineCoop) 1.30f else 1f

        val roeHp = if (mode == BattleMode.TUTORIAL) 620 else (1450 * levelBonus * roeHeroMult * twoVTwoTowerScale).toInt()
        val arloHp = if (mode == BattleMode.TUTORIAL) 1100 else (2550 * levelBonus * arloHeroMult * twoVTwoTowerScale).toInt()
        val botRoeHp = when {
            mode == BattleMode.TUTORIAL -> 420
            mode == BattleMode.SUSHI_RAID -> (920 * coopEnemyScale).toInt()
            mission != null -> (1650 * missionScale * coopEnemyScale).toInt()
            else -> (1450 * levelBonus * twoVTwoTowerScale).toInt()
        }
        val botArloHp = when {
            mode == BattleMode.TUTORIAL -> 880
            mode == BattleMode.SUSHI_RAID -> (2800 * coopEnemyScale).toInt()
            mission != null -> (3400 * missionScale * coopEnemyScale).toInt()
            else -> (2550 * levelBonus * twoVTwoTowerScale).toInt()
        }

        val initialStartDbm = when {
            mode == BattleMode.TUTORIAL -> 7.0f
            chaosVariant == ChaosRuleVariant.INFINITE_ELIXIR_CHAOS -> 8.0f
            hero == BrigadierId.GIUSEPPE || partner == BrigadierId.GIUSEPPE -> 6.5f
            else -> 5.0f
        }

        val oppName = when {
            duelOpponentNameOverride != null -> duelOpponentNameOverride
            mode == BattleMode.TUTORIAL -> L10n.t(lang, "Учебный узел #01", "Nodo Scuola #01")
            mode == BattleMode.SUSHI_RAID -> L10n.t(lang, "Сёгун Самурай (Суши)", "Shogun Samurai (Sushi)")
            mode == BattleMode.TWO_V_TWO -> "${opponentPool.random(rng)} & ${opponentPool.random(rng)}"
            mission != null -> mission.localizedBoss(lang)
            else -> opponentPool.random(rng)
        }
        val allyName = when {
            coopAllyNameOverride != null -> coopAllyNameOverride
            mode == BattleMode.TWO_V_TWO -> listOf("Luca_TLC", "Marco_Fibra", "Alex_Splicer").random(rng)
            else -> null
        }

        val botLeftLabel = when {
            mode == BattleMode.SUSHI_RAID -> "URAMAKI-L"
            mission != null -> "SIRTI-L"
            else -> null
        }
        val botRightLabel = when {
            mode == BattleMode.SUSHI_RAID -> "URAMAKI-R"
            mission != null -> "SIRTI-R"
            else -> null
        }
        val botCastleLabel = when {
            mode == BattleMode.SUSHI_RAID -> "SAMURAI"
            mission != null -> "CASTELLO"
            else -> null
        }

        val initialBanner = when {
            mode == BattleMode.TUTORIAL -> L10n.t(lang, "СТАЖИРОВКА: Учись и побеждай!", "TIROCINIO: Impara e vinci!")
            mode == BattleMode.FRIEND_DUEL -> L10n.t(lang, "ДУЭЛЬ 1v1: ${oppName}!", "DUELLO 1v1: ${oppName}!")
            mode == BattleMode.SUSHI_RAID -> L10n.t(lang, "СУШИ-БОСС: Разрушь 2 Урамаки (3 восстановления)!", "BOSS SUSHI: Distruggi le 2 Uramaki (3 ripristini)!")
            mission != null -> "${mission.localizedTitle(lang)} — ${L10n.t(lang, "Волна 1/${mission.wavesCount}", "Ondata 1/${mission.wavesCount}")}"
            mode == BattleMode.CHAOS_MODE -> "${chaosVariant?.localizedTitle(lang)}!"
            mode == BattleMode.AVRAL_24_7 -> L10n.t(lang, "ДВОЙНОЙ dBm x2!", "DOPPIO dBm x2!")
            mode == BattleMode.TRIPLE_DBM -> L10n.t(lang, "ТРОЙНОЙ dBm x3!", "TRIPLO dBm x3!")
            mode == BattleMode.SPEED_SPLICE -> L10n.t(lang, "ВНЕЗАПНАЯ СМЕРТЬ!", "MORTE IMPROVVISA!")
            mode == BattleMode.RAGE_ARENA -> L10n.t(lang, "АРЕНА ЯРОСТИ +35%!", "ARENA FURIA +35%!")
            mode == BattleMode.DRAFT_CHAOS -> L10n.t(lang, "МЕГА-ДРАФТ 121 КАРТА!", "MEGA DRAFT 121 CARTE!")
            mode == BattleMode.TWO_V_TWO -> if (isOnlineCoop) {
                L10n.t(lang, "КООП 2v2 С ${allyName ?: "ДРУГОМ"}!", "CO-OP 2v2 CON ${allyName ?: "AMICO"}!")
            } else {
                L10n.t(lang, "КОМАНДНЫЙ БОЙ 2v2!", "BATTAGLIA 2v2!")
            }
            else -> "${arena.localizedName(lang)} • ${L10n.t(lang, "В БОЙ!", "IN BATTAGLIA!")}"
        }

        val initialUnits = when {
            mode == BattleMode.SUSHI_RAID -> listOf(
                buildUnit(CardCatalog.get(CardId.SUSHI_MAKI_IMP), Team.BOT, progress.masterLevel, LEFT_BRIDGE_X, 9.4f, emptySet()),
                buildUnit(CardCatalog.get(CardId.WASABI_SAMURAI), Team.BOT, progress.masterLevel, RIGHT_BRIDGE_X, 9.4f, emptySet())
            )
            mission != null -> listOf(
                buildUnit(CardCatalog.get(CardId.UZK_CREW), Team.BOT, progress.masterLevel, LEFT_BRIDGE_X, 9.2f, emptySet()),
                buildUnit(CardCatalog.get(CardId.UZK_CREW), Team.BOT, progress.masterLevel, RIGHT_BRIDGE_X, 9.2f, emptySet())
            )
            else -> emptyList()
        }

        val startsOverdrive = mode.alwaysDoubleDbm ||
            chaosVariant == ChaosRuleVariant.SUDDEN_DEATH_CHAOS ||
            chaosVariant == ChaosRuleVariant.INFINITE_ELIXIR_CHAOS
        val initMult = when {
            chaosVariant == ChaosRuleVariant.INFINITE_ELIXIR_CHAOS -> 5
            mode == BattleMode.TRIPLE_DBM -> 3
            startsOverdrive -> 2
            else -> 1
        }

        val uramakiStyle = if (mode == BattleMode.SUSHI_RAID) "URAMAKI" else "STANDARD"
        val samuraiStyle = if (mode == BattleMode.SUSHI_RAID) "SAMURAI_CASTLE" else "STANDARD"

        return BattleState(
            language = lang,
            mode = mode,
            arena = arena,
            opponentName = oppName,
            playerBrigadier = hero,
            partnerBrigadier = partner,
            isSuperpowerUnlocked = hasSuperpower,
            superpowerCooldownSec = if (hasSuperpower) 0f else 999f,
            superpowerMaxCooldownSec = maxCooldown,
            missionId = mission?.id,
            missionTitle = mission?.localizedTitle(lang),
            currentWave = 1,
            totalWaves = if (mode == BattleMode.SUSHI_RAID) 4 else (mission?.wavesCount ?: 1),
            bossName = if (mode == BattleMode.SUSHI_RAID) oppName else mission?.localizedBoss(lang),
            coopLobbyId = coopLobbyId,
            coopTeammateNames = coopTeammates,
            allyTeammateName = allyName,
            allyDbm = 5.0f,
            timeRemainingSec = mode.durationSec.toFloat(),
            isOverdrive = startsOverdrive,
            overdriveMultiplier = initMult,
            playerDbm = initialStartDbm,
            botDbm = if (mode == BattleMode.TUTORIAL) 2.5f else initialStartDbm,
            hand = initialHand,
            nextCard = next,
            chaosVariant = chaosVariant,
            isSpeedCheatActive = progress.cheatSpeedActive,
            isOnlineCoop = isOnlineCoop,
            tutorialStep = 0,
            units = initialUnits,
            towers = listOf(
                ArenaTower("p_roe_l", Team.PLAYER, TowerKind.ROE_LEFT, LEFT_BRIDGE_X, 23.0f, roeHp, roeHp, true, 78, 6.8f + towerRangeBonus),
                ArenaTower("p_roe_r", Team.PLAYER, TowerKind.ROE_RIGHT, RIGHT_BRIDGE_X, 23.0f, roeHp, roeHp, true, 78, 6.8f + towerRangeBonus),
                ArenaTower("p_arlo", Team.PLAYER, TowerKind.ARLO, 9.0f, 26.4f, arloHp, arloHp, false, 96, 7.2f + towerRangeBonus),
                ArenaTower("b_roe_l", Team.BOT, TowerKind.ROE_LEFT, LEFT_BRIDGE_X, 7.6f, botRoeHp, botRoeHp, true, if (mode == BattleMode.TUTORIAL) 38 else (78 * missionScale).toInt(), 6.8f, customLabel = botLeftLabel, towerStyle = uramakiStyle),
                ArenaTower("b_roe_r", Team.BOT, TowerKind.ROE_RIGHT, RIGHT_BRIDGE_X, 7.6f, botRoeHp, botRoeHp, true, if (mode == BattleMode.TUTORIAL) 38 else (78 * missionScale).toInt(), 6.8f, customLabel = botRightLabel, towerStyle = uramakiStyle),
                ArenaTower("b_arlo", Team.BOT, TowerKind.ARLO, 9.0f, 4.2f, botArloHp, botArloHp, mission != null || mode == BattleMode.SUSHI_RAID, if (mode == BattleMode.TUTORIAL) 50 else (96 * missionScale).toInt(), 7.2f, customLabel = botCastleLabel, towerStyle = samuraiStyle)
            ),
            bannerMessage = initialBanner,
            bannerTimerSec = 2.8f
        )
    }

    fun setSpeedCheatEnabled(enabled: Boolean) {
        val cur = _state.value
        _state.value = cur.copy(
            isSpeedCheatActive = enabled,
            bannerMessage = if (enabled) L10n.t(cur.language, "ЧИТ SPEED x5 АКТИВЕН!", "CHEAT SPEED x5 ATTIVO!") else L10n.t(cur.language, "ЧИТ SPEED ВЫКЛЮЧЕН", "CHEAT SPEED DISATTIVATO"),
            bannerTimerSec = 2.0f
        )
    }

    /**
     * PvP Friend Duel: applies opponent's card mirrored across arena center onto Team.BOT.
     */
    fun applyRemoteDuelCardPlay(cardId: CardId, normX: Float, normY: Float) {
        val cur = _state.value
        if (cur.matchSummary != null) return
        val mirroredX = ((1f - normX.coerceIn(0.05f, 0.95f)) * ARENA_WIDTH).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
        val mirroredY = ((1f - normY.coerceIn(0.05f, 0.95f)) * ARENA_HEIGHT).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
        val def = CardCatalog.get(cardId)
        val updated = spawnCardEffect(cur, cardId, Team.BOT, progress.masterLevel, mirroredX, mirroredY, playAudio = true)
        _state.value = updated.copy(
            bannerMessage = "${cur.opponentName}: ${def.shortName}",
            bannerTimerSec = 1.4f
        )
    }

    /**
     * Online Co-op (2v2 / Mission / Sushi Co-op): places friend's exact card onto shared Team.PLAYER side!
     */
    fun applyRemoteAllyCardPlay(allyName: String, cardId: CardId, normX: Float, normY: Float) {
        val cur = _state.value
        if (cur.matchSummary != null) return
        val sx = (normX.coerceIn(0.05f, 0.95f) * ARENA_WIDTH).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
        val sy = (normY.coerceIn(0.05f, 0.95f) * ARENA_HEIGHT).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
        val def = CardCatalog.get(cardId)
        val updated = spawnCardEffect(cur, cardId, Team.PLAYER, progress.masterLevel, sx, sy, playAudio = true)
        _state.value = updated.copy(
            bannerMessage = "$allyName: ${def.shortName}",
            bannerTimerSec = 1.4f
        )
    }

    fun applyRemoteAllySuperpower(allyName: String) {
        val cur = _state.value
        if (cur.matchSummary != null) return
        val newUnits = cur.units.map { u ->
            if (u.team == Team.PLAYER) u.copy(shieldHp = u.shieldHp + 180, hasteTimerSec = max(u.hasteTimerSec, 3.0f)) else u
        }
        val newVfx = cur.vfxList.toMutableList()
        newVfx.add(RingExplosionVfx(nextVfxId++, 9.0f, 18.0f, 4.2f, RingColorKind.OTDR_CYAN, "$allyName УЛЬТА!"))
        soundEngine.play(SoundId.EXPLOSION_BLAST)
        _state.value = cur.copy(
            units = newUnits,
            vfxList = newVfx,
            bannerMessage = L10n.t(cur.language, "$allyName применил суперспособность!", "$allyName attiva superpotere!"),
            bannerTimerSec = 1.8f
        )
    }

    /**
     * Non-host Co-op client receives authoritative enemy spawns from the host.
     */
    fun applyRemoteEnemyCardPlay(cardId: CardId, normX: Float, normY: Float, level: Int) {
        val cur = _state.value
        if (cur.matchSummary != null) return
        val sx = (normX.coerceIn(0.05f, 0.95f) * ARENA_WIDTH).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
        val sy = (normY.coerceIn(0.05f, 0.95f) * ARENA_HEIGHT).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
        val updated = spawnCardEffect(cur, cardId, Team.BOT, level.coerceIn(1, 16), sx, sy, playAudio = false)
        _state.value = updated
    }

    fun towersHpSnapshotCsv(): String {
        val cur = _state.value
        val orderedIds = listOf("p_roe_l", "p_roe_r", "p_arlo", "b_roe_l", "b_roe_r", "b_arlo")
        val hps = orderedIds.map { id -> cur.towers.firstOrNull { it.id == id }?.hp ?: 0 }
        return (hps + cur.sushiRestoresUsed).joinToString(",")
    }

    fun reconcileTowersHp(csv: String) {
        if (csv.isBlank()) return
        val parts = csv.split(',').mapNotNull { it.trim().toIntOrNull() }
        if (parts.size < 6) return
        val cur = _state.value
        if (cur.matchSummary != null) return
        val ids = listOf("p_roe_l", "p_roe_r", "p_arlo", "b_roe_l", "b_roe_r", "b_arlo")
        val updatedTowers = cur.towers.map { t ->
            val idx = ids.indexOf(t.id)
            if (idx >= 0) {
                val syncedHp = parts[idx].coerceIn(0, max(t.maxHp, parts[idx]))
                t.copy(hp = syncedHp, maxHp = max(t.maxHp, syncedHp))
            } else t
        }
        val restores = parts.getOrNull(6)?.coerceIn(0, 3) ?: cur.sushiRestoresUsed
        _state.value = cur.copy(
            towers = updatedTowers,
            sushiRestoresUsed = restores,
            currentWave = if (mode == BattleMode.SUSHI_RAID) restores + 1 else cur.currentWave
        )
    }

    fun selectSlot(index: Int?) {
        val cur = _state.value
        if (cur.matchSummary != null || cur.pendingChaosChoice != null) return
        val newIdx = if (cur.selectedSlotIndex == index) null else index
        if (newIdx != null) soundEngine.play(SoundId.CARD_SELECT)
        _state.value = cur.copy(selectedSlotIndex = newIdx)
    }

    fun pickChaosModifier(chosen: ChaosModifierId): Boolean {
        val cur = _state.value
        val offer = cur.pendingChaosChoice ?: return false
        if (chosen != offer.optionA && chosen != offer.optionB) return false

        val newMods = cur.activeChaosModifiers + chosen
        val newUnits = cur.units.toMutableList()
        val newVfx = cur.vfxList.toMutableList()

        // Apply retroactive buffs to existing player units for instant gratification
        for (i in newUnits.indices) {
            val u = newUnits[i]
            if (u.team != Team.PLAYER) continue
            newUnits[i] = when (chosen) {
                ChaosModifierId.GLOBAL_SHIELD_WALL -> u.copy(shieldHp = u.shieldHp + 220)
                ChaosModifierId.HERO_OVERCHARGE -> if (CardCatalog.get(u.cardId).linkedHero != null) {
                    u.copy(shieldHp = u.shieldHp + 320, damage = (u.damage * 1.30f).toInt())
                } else u
                ChaosModifierId.BOSCH_TITAN -> if (u.cardId == CardId.BOSCH_HAMMER || u.cardId == CardId.MEGA_EXCAVATOR || u.cardId == CardId.EXCAVATOR_GOLEM) {
                    u.copy(hp = (u.hp * 1.55f).toInt(), maxHp = (u.maxHp * 1.55f).toInt(), speedUnitsPerSec = u.speedUnitsPerSec * 1.35f)
                } else u
                else -> u
            }
        }

        newVfx.add(RingExplosionVfx(nextVfxId++, 9.0f, 15.0f, 5.5f, RingColorKind.CHAOS_VIOLET, chosen.badgeTag))
        soundEngine.play(SoundId.CHAOS_PICK)
        hapticHelper.heavyImpact()

        _state.value = cur.copy(
            activeChaosModifiers = newMods,
            pendingChaosChoice = null,
            units = newUnits,
            vfxList = newVfx,
            bannerMessage = "C.H.A.O.S: ${chosen.localizedTitle(cur.language)}",
            bannerTimerSec = 2.4f,
            screenShakeIntensity = 0.65f
        )
        return true
    }

    fun activateSuperpower(): Boolean {
        val cur = _state.value
        if (cur.matchSummary != null || cur.pendingChaosChoice != null || !cur.isSuperpowerUnlocked || cur.superpowerCooldownSec > 0f) return false

        val lang = cur.language
        val hero = cur.playerBrigadier
        val partner = cur.partnerBrigadier
        val newUnits = cur.units.toMutableList()
        val newTowers = cur.towers.toMutableList()
        val newVfx = cur.vfxList.toMutableList()
        val newDecals = cur.bloodDecals.toMutableList()
        var extraDbm = 0f

        fun applyHeroPower(b: BrigadierId, powerScale: Float) {
            when (b) {
                BrigadierId.NIKO -> {
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == Team.PLAYER) {
                            newUnits[i] = u.copy(shieldHp = u.shieldHp + (240 * powerScale).toInt())
                        }
                    }
                    newVfx.add(RingExplosionVfx(nextVfxId++, 9.0f, 20.0f, 4.5f, RingColorKind.OTDR_CYAN, b.localizedPowerName(lang)))
                }
                BrigadierId.MARCO -> {
                    val targets = newUnits.filter { it.team == Team.BOT && it.hp > 0 }.take(3)
                    val dmg = (340 * powerScale).toInt()
                    for (t in targets) {
                        val idx = newUnits.indexOfFirst { it.uid == t.uid }
                        if (idx >= 0) {
                            newUnits[idx] = t.copy(hp = (t.hp - dmg).coerceAtLeast(0), hitFlashSec = 0.25f)
                            newVfx.add(LaserBeamVfx(nextVfxId++, 9.0f, 25.0f, t.x, t.y, isElectricArc = false, isPlayer = true, durationSec = 0.35f))
                            spawnHitFeedback(t.x, t.y, t.isBiological, dmg, true, newVfx, newDecals)
                        }
                    }
                    if (targets.isEmpty()) {
                        val bt = newTowers.indexOfFirst { it.team == Team.BOT && !it.isDestroyed }
                        if (bt >= 0) {
                            val tw = newTowers[bt]
                            newTowers[bt] = tw.copy(hp = (tw.hp - dmg).coerceAtLeast(0), hitFlashSec = 0.25f, isActive = true)
                            newVfx.add(LaserBeamVfx(nextVfxId++, 9.0f, 25.0f, tw.x, tw.y, isElectricArc = false, isPlayer = true, durationSec = 0.35f))
                        }
                    }
                }
                BrigadierId.GIUSEPPE -> {
                    extraDbm += 4.0f * powerScale
                    val uzkDef = CardCatalog.get(CardId.UZK_CREW)
                    repeat(3) { k ->
                        newUnits.add(buildUnit(uzkDef, Team.PLAYER, progress.masterLevel, 7.2f + k * 1.8f, 18.5f, cur.activeChaosModifiers))
                    }
                    newVfx.add(RingExplosionVfx(nextVfxId++, 9.0f, 18.5f, 2.5f, RingColorKind.BRUCE_BARK_GOLD, "+4 dBm!"))
                }
                BrigadierId.ELENA -> {
                    val dmg = (420 * powerScale).toInt()
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == Team.BOT && u.y <= 15.5f) {
                            newUnits[i] = u.copy(hp = (u.hp - dmg).coerceAtLeast(0), stunTimerSec = max(u.stunTimerSec, 1.4f), hitFlashSec = 0.25f)
                            spawnHitFeedback(u.x, u.y, u.isBiological, dmg, true, newVfx, newDecals)
                        }
                    }
                    newVfx.add(RingExplosionVfx(nextVfxId++, 9.0f, 9.0f, 5.5f, RingColorKind.OTDR_CYAN, "OTDR MAX!"))
                    emitExplosionBurst(newVfx, 9.0f, 9.0f, small = false, countScale = 2)
                }
                BrigadierId.ALEX -> {
                    for (i in newTowers.indices) {
                        val tw = newTowers[i]
                        if (tw.team == Team.PLAYER && !tw.isDestroyed) {
                            newTowers[i] = tw.copy(hp = (tw.hp + (320 * powerScale).toInt()).coerceAtMost(tw.maxHp))
                        }
                    }
                    newUnits.add(buildUnit(CardCatalog.get(CardId.DEAD_END_CLOSURE), Team.PLAYER, progress.masterLevel, 9.0f, 18.5f, cur.activeChaosModifiers))
                    newVfx.add(RingExplosionVfx(nextVfxId++, 9.0f, 22.0f, 3.2f, RingColorKind.BOSCH_SHOCK, "+HP!"))
                }
                BrigadierId.TONY -> {
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == Team.PLAYER) {
                            newUnits[i] = u.copy(hasteTimerSec = 5.5f)
                        }
                    }
                    newVfx.add(RingExplosionVfx(nextVfxId++, 9.0f, 16.0f, 4.2f, RingColorKind.OTDR_CYAN, "380V!"))
                    emitParticles(newVfx, 9.0f, 16.0f, ParticleKind.ELECTRIC_SPARK, 18, 5.0f)
                }
                BrigadierId.VIKTOR -> {
                    val targetIdx = newUnits.indices
                        .filter { newUnits[it].team == Team.BOT && newUnits[it].hp > 0 }
                        .maxByOrNull { newUnits[it].hp }
                    val dmg = (680 * powerScale).toInt()
                    if (targetIdx != null) {
                        val u = newUnits[targetIdx]
                        newUnits[targetIdx] = u.copy(hp = (u.hp - dmg).coerceAtLeast(0), hitFlashSec = 0.25f)
                        newVfx.add(LaserBeamVfx(nextVfxId++, 9.0f, 26.0f, u.x, u.y, isElectricArc = true, isPlayer = true, durationSec = 0.36f))
                        spawnHitFeedback(u.x, u.y, u.isBiological, dmg, true, newVfx, newDecals)
                    } else {
                        val bt = newTowers.indexOfFirst { it.team == Team.BOT && !it.isDestroyed }
                        if (bt >= 0) {
                            val tw = newTowers[bt]
                            newTowers[bt] = tw.copy(hp = (tw.hp - dmg / 2).coerceAtLeast(0), hitFlashSec = 0.25f, isActive = true)
                            newVfx.add(LaserBeamVfx(nextVfxId++, 9.0f, 26.0f, tw.x, tw.y, isElectricArc = true, isPlayer = true, durationSec = 0.36f))
                        }
                    }
                }
                BrigadierId.BRUCE_PRO -> {
                    val bruceDef = CardCatalog.get(CardId.BRUCE)
                    val b1 = buildUnit(bruceDef, Team.PLAYER, progress.masterLevel, LEFT_BRIDGE_X, 16.2f, cur.activeChaosModifiers).copy(shieldHp = 180)
                    val b2 = buildUnit(bruceDef, Team.PLAYER, progress.masterLevel, RIGHT_BRIDGE_X, 16.2f, cur.activeChaosModifiers).copy(shieldHp = 180)
                    newUnits.add(b1)
                    newUnits.add(b2)
                    newVfx.add(RingExplosionVfx(nextVfxId++, LEFT_BRIDGE_X, 16.2f, 2.0f, RingColorKind.BRUCE_BARK_GOLD, "ГАВ!"))
                    newVfx.add(RingExplosionVfx(nextVfxId++, RIGHT_BRIDGE_X, 16.2f, 2.0f, RingColorKind.BRUCE_BARK_GOLD, "ГАВ!"))
                }
            }
        }

        applyHeroPower(hero, 1.0f)
        if (partner != null) {
            applyHeroPower(partner, 0.65f)
        }

        soundEngine.play(SoundId.EXPLOSION_BLAST)
        hapticHelper.heavyImpact()

        val comboBanner = if (partner != null) {
            HeroSynergyCatalog.comboTitle(hero, partner, lang)
        } else {
            hero.localizedPowerName(lang)
        }

        _state.value = cur.copy(
            playerDbm = (cur.playerDbm + extraDbm).coerceAtMost(10f),
            superpowerCooldownSec = cur.superpowerMaxCooldownSec,
            units = newUnits,
            towers = newTowers,
            vfxList = newVfx,
            bloodDecals = newDecals,
            screenShakeIntensity = 0.85f,
            bannerMessage = comboBanner,
            bannerTimerSec = 2.0f
        )
        onLocalSuperpowerActivated?.invoke()
        return true
    }

    fun canPlayerDeployAt(cardId: CardId, x: Float, y: Float): Boolean {
        val card = CardCatalog.get(cardId)
        if (x < 0.8f || x > ARENA_WIDTH - 0.8f || y < 1.2f || y > ARENA_HEIGHT - 1.2f) return false
        if (card.type == CardType.SPELL || card.canDeployAnywhere) return true

        if (y >= TRENCH_BOTTOM + 0.3f) return true

        val towers = _state.value.towers
        val leftBotRoeDown = towers.firstOrNull { it.id == "b_roe_l" }?.isDestroyed == true
        val rightBotRoeDown = towers.firstOrNull { it.id == "b_roe_r" }?.isDestroyed == true
        if (leftBotRoeDown && x <= ARENA_WIDTH / 2f && y >= 8.5f && y <= TRENCH_TOP - 0.4f) return true
        if (rightBotRoeDown && x >= ARENA_WIDTH / 2f && y >= 8.5f && y <= TRENCH_TOP - 0.4f) return true
        return false
    }

    fun deploySelectedAt(x: Float, y: Float, slotOverride: Int? = null): Boolean {
        val cur = _state.value
        if (cur.matchSummary != null || cur.pendingChaosChoice != null) return false
        val slotIdx = slotOverride ?: cur.selectedSlotIndex ?: return false
        val cardId = cur.hand.getOrNull(slotIdx) ?: return false
        val def = CardCatalog.get(cardId)
        if (cur.playerDbm < def.costDbm) return false

        val clampedX = x.coerceIn(1.0f, ARENA_WIDTH - 1.0f)
        val clampedY = y.coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
        if (!canPlayerDeployAt(cardId, clampedX, clampedY)) return false

        val newHand = cur.hand.toMutableList()
        newHand[slotIdx] = cur.nextCard
        deckQueue.addLast(cardId)
        val nextCard = deckQueue.removeFirst()

        val baseCardLevel = progress.cards[cardId]?.level ?: 1
        var resolvedCardId = cardId
        var resolvedLevel = baseCardLevel
        if (cardId == CardId.MIRROR_PATCH) {
            resolvedCardId = cur.lastPlayedNonMirrorCard ?: CardId.BRUCE
            val mirrorBase = progress.cards[resolvedCardId]?.level ?: baseCardLevel
            resolvedLevel = (mirrorBase + 2).coerceAtMost(16)
        }

        var updated = cur.copy(
            playerDbm = (cur.playerDbm - def.costDbm).coerceAtLeast(0f),
            hand = newHand,
            nextCard = nextCard,
            selectedSlotIndex = null,
            lastPlayedNonMirrorCard = if (cardId != CardId.MIRROR_PATCH) cardId else cur.lastPlayedNonMirrorCard
        )

        if (mode == BattleMode.TUTORIAL) {
            if (cur.tutorialStep == 0 && cardId == CardId.BRUCE) {
                val droneDef = CardCatalog.get(CardId.DRONE_MINI)
                val drone = buildUnit(droneDef, Team.BOT, 1, LEFT_BRIDGE_X, 9.8f, emptySet())
                updated = updated.copy(
                    tutorialStep = 1,
                    units = updated.units + drone
                )
            } else if (cur.tutorialStep == 1 && (cardId == CardId.OTDR_PULSE || cardId == CardId.SUMITOMO_WELDER)) {
                updated = updated.copy(tutorialStep = 2)
            }
        }

        updated = spawnCardEffect(updated, resolvedCardId, Team.PLAYER, resolvedLevel, clampedX, clampedY, playAudio = true)
        _state.value = updated
        onLocalCardDeployed?.invoke(resolvedCardId, clampedX, clampedY)
        return true
    }

    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0f, 0.05f)
        var cur = _state.value
        if (cur.matchSummary != null) return

        // C.H.A.O.S. Mode pauses simulation while player picks a permanent modifier
        if (cur.pendingChaosChoice != null) {
            return
        }

        val lang = cur.language

        // Samurai Ceremonial Defeat Animation (2.0s before Victory summary + 3 chests!)
        if (samuraiHarakiriTimer >= 0f) {
            samuraiHarakiriTimer = (samuraiHarakiriTimer - dt).coerceAtLeast(0f)
            val animProg = ((2.0f - samuraiHarakiriTimer) / 2.0f).coerceIn(0f, 1f)
            val remainingVfx = cur.vfxList.mapNotNull { v ->
                val na = v.ageSec + dt
                if (na >= v.durationSec) null
                else when (v) {
                    is RingExplosionVfx -> v.copy(ageSec = na)
                    is FloatingNumberVfx -> v.copy(ageSec = na, y = v.y - dt * 1.15f)
                    is LaserBeamVfx -> v.copy(ageSec = na)
                    is ParticleVfx -> v.copy(ageSec = na, x = v.x + v.vx * dt, y = v.y + v.vy * dt)
                }
            }
            if (samuraiHarakiriTimer <= 0f) {
                samuraiHarakiriTimer = -1f
                val doneTowers = cur.towers.map { t ->
                    if (t.team == Team.BOT && t.kind == TowerKind.ARLO) t.copy(hp = 0) else t
                }
                soundEngine.play(SoundId.VICTORY)
                soundEngine.play(SoundId.CHEST_OPEN)
                hapticHelper.heavyImpact()
                val summary = MatchSummary(
                    outcome = MatchOutcome.VICTORY,
                    playerCrowns = 3,
                    botCrowns = cur.botCrowns,
                    trophyDelta = 35,
                    euroEarned = 900,
                    crystalsEarned = 30,
                    bonusChestsEarned = 3,
                    opponentName = cur.opponentName,
                    mode = mode,
                    missionId = mission?.id
                )
                _state.value = cur.copy(
                    towers = doneTowers,
                    samuraiDefeatAnim = 1f,
                    vfxList = remainingVfx,
                    playerCrowns = 3,
                    matchSummary = summary
                )
            } else {
                _state.value = cur.copy(
                    samuraiDefeatAnim = animProg,
                    vfxList = remainingVfx,
                    screenShakeIntensity = (cur.screenShakeIntensity - dt * 1.5f).coerceAtLeast(0f)
                )
            }
            return
        }

        // Check if C.H.A.O.S. Mode should pause and present a 2-card modifier choice
        if (mode == BattleMode.CHAOS_MODE && chaosRoundsCompleted < 5) {
            chaosChoiceTimerSec -= dt
            if (chaosChoiceTimerSec <= 0f) {
                chaosRoundsCompleted++
                chaosChoiceTimerSec = 22.0f
                val deckCards = (cur.hand + cur.nextCard).distinct()
                val (optA, optB) = ChaosModifierCatalog.rollTwoChoices(deckCards, cur.activeChaosModifiers, rng)
                _state.value = cur.copy(
                    pendingChaosChoice = ChaosModifierOffer(optA, optB, chaosRoundsCompleted)
                )
                return
            }
        }

        // Periodic Chaos Global Mega Barrage modifier
        if (cur.activeChaosModifiers.contains(ChaosModifierId.GLOBAL_MEGA_BARRAGE)) {
            chaosBarrageTimerSec -= dt
            if (chaosBarrageTimerSec <= 0f) {
                chaosBarrageTimerSec = 9.0f
                val enemyTarget = cur.units.firstOrNull { it.team == Team.BOT && it.hp > 0 }
                    ?: cur.towers.firstOrNull { it.team == Team.BOT && !it.isDestroyed }?.let { null }
                val bx = enemyTarget?.x ?: if (rng.nextBoolean()) LEFT_BRIDGE_X else RIGHT_BRIDGE_X
                val by = enemyTarget?.y ?: 7.0f
                cur = spawnCardEffect(cur, CardId.NAIL_VOLLEY_ARROWS, Team.PLAYER, progress.masterLevel, bx, by, playAudio = true)
            }
        }

        val wasOvertime = cur.isOvertime
        var isOvertime = cur.isOvertime
        var overtimeSec = cur.overtimeSec
        var newTime = (cur.timeRemainingSec - dt).coerceAtLeast(0f)

        val supportsOvertime = mode == BattleMode.LADDER ||
            mode == BattleMode.TWO_V_TWO ||
            mode == BattleMode.CLAN_WAR ||
            mode == BattleMode.DRAFT_CHAOS ||
            mode == BattleMode.CHAOS_MODE ||
            mode == BattleMode.FRIEND_DUEL
        val tiedCrowns = cur.playerCrowns == cur.botCrowns

        if (!isOvertime && newTime <= 0f && supportsOvertime && tiedCrowns) {
            isOvertime = true
            newTime = 60f
            overtimeSec = 60f
            soundEngine.play(SoundId.OVERTIME_HORN)
            soundEngine.setBattleOverdrive(true)
        } else if (isOvertime) {
            overtimeSec = newTime
        }

        val inFinalMinute = newTime <= 60f || isOvertime
        val mult = when {
            cur.chaosVariant == ChaosRuleVariant.INFINITE_ELIXIR_CHAOS -> 5
            mode == BattleMode.TRIPLE_DBM -> 3
            mode == BattleMode.AVRAL_24_7 && inFinalMinute -> 3
            mode == BattleMode.AVRAL_24_7 -> 2
            mode.alwaysDoubleDbm -> 2
            isOvertime -> 2
            mode != BattleMode.TUTORIAL && inFinalMinute -> 2
            else -> 1
        }
        val wasOverdrive = cur.isOverdrive
        val isOverdrive = mult >= 2
        var bannerMsg = cur.bannerMessage
        var bannerTimer = (cur.bannerTimerSec - dt).coerceAtLeast(0f)
        if (!wasOvertime && isOvertime) {
            bannerMsg = L10n.t(lang, "ОВЕРТАЙМ! x$mult dBm!", "TEMPI SUPPLEMENTARI! x$mult")
            bannerTimer = 2.8f
        } else if (!wasOverdrive && isOverdrive) {
            bannerMsg = L10n.t(lang, "ДВОЙНОЙ dBm x$mult!", "DOPPIO dBm x$mult!")
            bannerTimer = 2.6f
            soundEngine.setBattleOverdrive(true)
        } else if (bannerTimer <= 0f) {
            bannerMsg = null
        }

        // Exact Clash Royale Elixir rate: 1 elixir every 2.8s (~0.357/s), scaled for 2x/3x/5x & 2v2 (0.85x) + SPEED cheat (5x)
        val heroRegenMult = if (progress.selectedBrigadier == BrigadierId.TONY || progress.partnerBrigadier == BrigadierId.TONY) 1.10f else 1f
        val cheatSpeedMult = if (cur.isSpeedCheatActive) 5.0f else 1.0f
        val modeElixirFactor = when {
            mode == BattleMode.TUTORIAL -> 0.55f
            mode == BattleMode.TWO_V_TWO -> 0.305f
            mission != null || mode == BattleMode.SUSHI_RAID -> 0.44f
            else -> 0.357f
        }
        val baseRegenPerSec = modeElixirFactor * mult
        val playerGenCount = cur.units.count { it.team == Team.PLAYER && it.dbmBoostFactor > 0f }
        val botGenCount = cur.units.count { it.team == Team.BOT && it.dbmBoostFactor > 0f }
        val pRegen = baseRegenPerSec * heroRegenMult * (1f + playerGenCount * 0.35f) * cheatSpeedMult
        val bRegen = baseRegenPerSec * (1f + botGenCount * 0.35f) * if (mode == BattleMode.TWO_V_TWO) 1.55f else 1f
        val newPlayerDbm = (cur.playerDbm + pRegen * dt).coerceAtMost(10f)
        val newBotDbm = (cur.botDbm + bRegen * dt).coerceAtMost(10f)
        val newAllyDbm = if (mode == BattleMode.TWO_V_TWO && !isOnlineCoop) (cur.allyDbm + baseRegenPerSec * dt).coerceAtMost(10f) else cur.allyDbm
        var nextShake = (cur.screenShakeIntensity - dt * 2.8f).coerceAtLeast(0f)
        val nextCooldown = if (cur.isSuperpowerUnlocked) (cur.superpowerCooldownSec - dt).coerceAtLeast(0f) else cur.superpowerCooldownSec

        cur = cur.copy(
            timeRemainingSec = newTime,
            isOverdrive = isOverdrive,
            overdriveMultiplier = mult,
            isOvertime = isOvertime,
            overtimeSec = overtimeSec,
            playerDbm = newPlayerDbm,
            botDbm = newBotDbm,
            allyDbm = newAllyDbm,
            superpowerCooldownSec = nextCooldown,
            bannerMessage = bannerMsg,
            bannerTimerSec = bannerTimer,
            fiberPulsePhase = (cur.fiberPulsePhase + dt * 0.65f) % 1f,
            screenShakeIntensity = nextShake
        )

        // 2v2 Allied Teammate AI (offline 2v2 only; online co-op friend deploys real cards)
        if (mode == BattleMode.TWO_V_TWO && !isOnlineCoop) {
            allyDecisionTimer -= dt
            if (allyDecisionTimer <= 0f) {
                cur = runAllyAi(cur)
                allyDecisionTimer = if (isOverdrive) 1.5f else 2.2f
            }
        }

        // Offline Co-op Teammate Support Wave
        if (!isOnlineCoop && coopTeammates.size > 1 && mission != null) {
            coopAssistTimer -= dt
            if (coopAssistTimer <= 0f) {
                coopAssistTimer = 10.5f
                val mateName = coopTeammates.drop(1).random(rng)
                val assistCard = listOf(CardId.BRUCE, CardId.SUMITOMO_WELDER, CardId.DRONE_MINI, CardId.UZK_CREW).random(rng)
                val spawnX = if (rng.nextBoolean()) LEFT_BRIDGE_X else RIGHT_BRIDGE_X
                cur = spawnCardEffect(cur, assistCard, Team.PLAYER, progress.masterLevel, spawnX, 17.5f, playAudio = false)
                cur = cur.copy(
                    bannerMessage = L10n.t(lang, "$mateName прислал подмогу!", "$mateName manda rinforzi!"),
                    bannerTimerSec = 1.8f
                )
            }
        }

        // SUSHI MODE: Both Uramaki towers continuously spawn sushi creatures while standing!
        if (mode == BattleMode.SUSHI_RAID && (!isOnlineCoop || isCoopHost)) {
            val activeUramakis = cur.towers.filter {
                it.team == Team.BOT && it.kind != TowerKind.ARLO && !it.isDestroyed
            }
            if (activeUramakis.isNotEmpty()) {
                sushiSpawnTimer -= dt
                if (sushiSpawnTimer <= 0f) {
                    sushiSpawnTimer = when (cur.sushiRestoresUsed) {
                        0 -> 4.1f
                        1 -> 3.6f
                        2 -> 3.2f
                        else -> 2.8f
                    }
                    val sushiPool = when {
                        cur.sushiRestoresUsed == 0 -> listOf(CardId.SUSHI_MAKI_IMP, CardId.WASABI_SAMURAI, CardId.NIGIRI_CRAB)
                        cur.sushiRestoresUsed == 1 -> listOf(CardId.SUSHI_MAKI_IMP, CardId.WASABI_SAMURAI, CardId.TEMPURA_KNIGHT, CardId.SOY_BOMBER, CardId.NIGIRI_CRAB)
                        else -> listOf(CardId.WASABI_SAMURAI, CardId.TEMPURA_KNIGHT, CardId.SOY_BOMBER, CardId.ONIGIRI_GOLEM, CardId.MATCHA_SPIRIT, CardId.FIBER_KATANA)
                    }
                    val sLvl = (progress.masterLevel + cur.sushiRestoresUsed).coerceIn(1, 16)
                    for (ut in activeUramakis) {
                        val sCard = sushiPool.random(rng)
                        val sx = (ut.x + (rng.nextFloat() - 0.5f) * 1.1f).coerceIn(1.5f, ARENA_WIDTH - 1.5f)
                        val sy = (ut.y + 1.35f).coerceIn(2.0f, TRENCH_TOP - 0.5f)
                        if (isOnlineCoop && isCoopHost) {
                            onCoopHostBotDeployed?.invoke(sCard, sx, sy, sLvl)
                        }
                        cur = spawnCardEffect(cur, sCard, Team.BOT, sLvl, sx, sy, playAudio = false)
                    }
                }
            }
        }

        // Mission Multi-Wave Progression (host-authoritative in co-op)
        if ((!isOnlineCoop || isCoopHost) && mission != null && cur.currentWave < cur.totalWaves) {
            missionWaveTimer -= dt
            if (missionWaveTimer <= 0f) {
                val nextWave = cur.currentWave + 1
                missionWaveTimer = 22.0f
                val waveUnits = mutableListOf<ActiveUnit>()
                val waveVfx = cur.vfxList.toMutableList()
                val level = (progress.masterLevel + nextWave - 1).coerceIn(1, 16)
                when (nextWave) {
                    2 -> {
                        val spawns = listOf(
                            Triple(CardId.SHOVEL_KNIGHT, LEFT_BRIDGE_X, 9.0f),
                            Triple(CardId.ARCHER_LASER, LEFT_BRIDGE_X - 0.8f, 8.1f),
                            Triple(CardId.SUMITOMO_WELDER, RIGHT_BRIDGE_X, 8.2f)
                        )
                        for ((cid, sx, sy) in spawns) {
                            waveUnits.add(buildUnit(CardCatalog.get(cid), Team.BOT, level, sx, sy, emptySet()))
                            if (isOnlineCoop && isCoopHost) onCoopHostBotDeployed?.invoke(cid, sx, sy, level)
                        }
                    }
                    3 -> {
                        val spawns = listOf(
                            Triple(CardId.VALKYRIE_SAW, LEFT_BRIDGE_X, 8.6f),
                            Triple(CardId.LASER_DRAGON, RIGHT_BRIDGE_X, 7.8f),
                            Triple(CardId.CABLE_SWARM, RIGHT_BRIDGE_X, 8.8f)
                        )
                        for ((cid, sx, sy) in spawns) {
                            waveUnits.add(buildUnit(CardCatalog.get(cid), Team.BOT, level, sx, sy, emptySet()))
                            if (isOnlineCoop && isCoopHost) onCoopHostBotDeployed?.invoke(cid, sx, sy, level)
                        }
                    }
                    else -> {
                        val bossUnit = buildUnit(CardCatalog.get(CardId.EXCAVATOR_GOLEM), Team.BOT, (level + 2).coerceAtMost(16), 9.0f, 6.0f, emptySet()).copy(
                            isBossUnit = true,
                            hp = (2100 * mission.enemyScale).toInt(),
                            maxHp = (2100 * mission.enemyScale).toInt(),
                            damage = (175 * mission.enemyScale).toInt()
                        )
                        waveUnits.add(bossUnit)
                        waveUnits.add(buildUnit(CardCatalog.get(CardId.PNEUMATIC_PRINCE), Team.BOT, level, RIGHT_BRIDGE_X, 7.6f, emptySet()))
                        if (isOnlineCoop && isCoopHost) {
                            onCoopHostBotDeployed?.invoke(CardId.EXCAVATOR_GOLEM, 9.0f, 6.0f, (level + 2).coerceAtMost(16))
                            onCoopHostBotDeployed?.invoke(CardId.PNEUMATIC_PRINCE, RIGHT_BRIDGE_X, 7.6f, level)
                        }
                    }
                }
                val waveLabel = if (nextWave == cur.totalWaves) {
                    L10n.t(lang, "БОСС: ${mission.localizedBoss(lang)}!", "BOSS: ${mission.localizedBoss(lang)}!")
                } else {
                    val contractor = when (nextWave) {
                        2 -> "Cantiere Nero S.r.l."
                        3 -> "Fibra Blindata"
                        else -> "Guardia Sirti"
                    }
                    L10n.t(lang, "ВОЛНА $nextWave/${cur.totalWaves}: $contractor", "ONDATA $nextWave/${cur.totalWaves}: $contractor")
                }
                waveVfx.add(RingExplosionVfx(nextVfxId++, 9.0f, 7.0f, 4.0f, RingColorKind.TOWER_BOOM, waveLabel))
                soundEngine.play(SoundId.EXPLOSION_BLAST)
                cur = cur.copy(
                    currentWave = nextWave,
                    units = cur.units + waveUnits,
                    vfxList = waveVfx,
                    bannerMessage = waveLabel,
                    bannerTimerSec = 2.6f,
                    screenShakeIntensity = 0.7f
                )
            }
        }

        // Bot AI decision (suppressed in PvP Friend Duel, Sushi Raid, and non-host Online Co-op)
        if (mode != BattleMode.FRIEND_DUEL && mode != BattleMode.SUSHI_RAID && (!isOnlineCoop || isCoopHost)) {
            botDecisionTimer -= dt
            if (botDecisionTimer <= 0f) {
                cur = runBotAi(cur)
                botDecisionTimer = when {
                    mode == BattleMode.TUTORIAL -> 4.5f
                    mode == BattleMode.TWO_V_TWO -> if (isOverdrive) 0.85f else 1.25f
                    mission != null -> 2.1f
                    isOverdrive -> 0.95f
                    else -> 1.50f
                }
            }
        }

        val unitsList = cur.units.toMutableList()
        val towersList = cur.towers.toMutableList()
        val decalsList = cur.bloodDecals.mapNotNull { d ->
            val nextAge = d.ageSec + dt
            if (nextAge >= d.maxAgeSec) null else d.copy(ageSec = nextAge)
        }.toMutableList()

        val vfxList = cur.vfxList.mapNotNull { v ->
            val nextAge = v.ageSec + dt
            if (nextAge >= v.durationSec) null
            else when (v) {
                is LaserBeamVfx -> v.copy(ageSec = nextAge)
                is RingExplosionVfx -> v.copy(ageSec = nextAge)
                is FloatingNumberVfx -> v.copy(ageSec = nextAge, y = v.y - dt * 1.15f)
                is ParticleVfx -> {
                    val gravity = when (v.kind) {
                        ParticleKind.BLOOD_DROP, ParticleKind.METAL_SHARD, ParticleKind.ICE_SHARD -> -12.5f
                        ParticleKind.EXPLOSION_FIRE, ParticleKind.EXPLOSION_SMOKE, ParticleKind.POISON_BUBBLE, ParticleKind.HEAL_SPARK -> 2.8f
                        ParticleKind.ELECTRIC_SPARK -> -4.0f
                    }
                    val nextVz = v.vz + gravity * dt
                    val nextZ = (v.z + nextVz * dt).coerceAtLeast(0f)
                    val drag = if (nextZ <= 0.02f) 0.55f else 0.96f
                    v.copy(
                        ageSec = nextAge,
                        x = v.x + v.vx * dt,
                        y = v.y + v.vy * dt,
                        z = nextZ,
                        vx = v.vx * drag,
                        vy = v.vy * drag,
                        vz = if (nextZ <= 0.02f && nextVz < 0f) -nextVz * 0.25f else nextVz
                    )
                }
            }
        }.toMutableList()

        val newlySpawnedUnits = mutableListOf<ActiveUnit>()
        val chaosMods = cur.activeChaosModifiers
        val towerDmgMultPlayer = if (chaosMods.contains(ChaosModifierId.GLOBAL_TOWER_SHREDDER)) 1.45f else 1f

        // Update Persistent Active Spell Zones (Freeze, Rage, Poison, Tornado, Log, Graveyard, Earthquake, Heal)
        val activeZones = mutableListOf<ActiveSpellZone>()
        for (rawZone in cur.spellZones) {
            var z = rawZone.copy(
                ageSec = rawZone.ageSec + dt,
                y = (rawZone.y + rawZone.velocityY * dt).coerceIn(1.2f, ARENA_HEIGHT - 1.2f),
                tickAccumSec = rawZone.tickAccumSec + dt,
                spawnTimerSec = rawZone.spawnTimerSec - dt
            )
            if (z.ageSec >= z.durationSec) continue
            val enemyTeam = if (z.team == Team.PLAYER) Team.BOT else Team.PLAYER
            val isPlayerZone = z.team == Team.PLAYER
            val twBonus = if (isPlayerZone) towerDmgMultPlayer else 1f

            when (z.cardId) {
                CardId.ESPRESSO_RAGE -> {
                    for (ui in unitsList.indices) {
                        val u = unitsList[ui]
                        if (u.team == z.team && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                            unitsList[ui] = u.copy(hasteTimerSec = max(u.hasteTimerSec, 0.35f))
                        }
                    }
                }
                CardId.HEAL_THERMOS -> {
                    if (z.tickAccumSec >= 0.45f) {
                        z = z.copy(tickAccumSec = 0f)
                        val healAmt = (z.damagePerTick).coerceAtLeast(18)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == z.team && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                unitsList[ui] = u.copy(
                                    hp = (u.hp + healAmt).coerceAtMost(u.maxHp),
                                    poisonTimerSec = 0f
                                )
                            }
                        }
                        emitParticles(vfxList, z.x, z.y, ParticleKind.HEAL_SPARK, 4, 1.8f)
                    }
                }
                CardId.EPOXY_POISON -> {
                    if (z.tickAccumSec >= 0.5f) {
                        z = z.copy(tickAccumSec = 0f)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == enemyTeam && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                unitsList[ui] = applyDamageToUnit(u, z.damagePerTick).copy(
                                    poisonTimerSec = max(u.poisonTimerSec, 0.7f),
                                    hitFlashSec = 0.08f
                                )
                            }
                        }
                        val tDmg = (z.damagePerTick * 0.35f * twBonus).toInt()
                        for (ti in towersList.indices) {
                            val tw = towersList[ti]
                            if (tw.team == enemyTeam && !tw.isDestroyed && hypot(tw.x - z.x, tw.y - z.y) <= z.radius + 0.8f) {
                                towersList[ti] = tw.copy(hp = (tw.hp - tDmg).coerceAtLeast(0), isActive = true)
                            }
                        }
                        emitParticles(vfxList, z.x + (rng.nextFloat() - 0.5f) * 2f, z.y + (rng.nextFloat() - 0.5f) * 2f, ParticleKind.POISON_BUBBLE, 3, 1.4f)
                    }
                }
                CardId.EARTHQUAKE_TRENCH -> {
                    if (z.tickAccumSec >= 0.45f) {
                        z = z.copy(tickAccumSec = 0f)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == enemyTeam && !u.isFlying && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                val dmg = if (u.isBuilding) (z.damagePerTick * 2.5f).toInt() else z.damagePerTick
                                unitsList[ui] = applyDamageToUnit(u, dmg).copy(
                                    poisonTimerSec = max(u.poisonTimerSec, 0.65f),
                                    hitFlashSec = 0.08f
                                )
                            }
                        }
                        val tDmg = (z.damagePerTick * 1.45f * twBonus).toInt()
                        for (ti in towersList.indices) {
                            val tw = towersList[ti]
                            if (tw.team == enemyTeam && !tw.isDestroyed && hypot(tw.x - z.x, tw.y - z.y) <= z.radius + 0.9f) {
                                towersList[ti] = tw.copy(hp = (tw.hp - tDmg).coerceAtLeast(0), isActive = true, hitFlashSec = 0.1f)
                            }
                        }
                        nextShake = max(nextShake, 0.25f)
                    }
                }
                CardId.VACUUM_TORNADO -> {
                    for (ui in unitsList.indices) {
                        val u = unitsList[ui]
                        if (u.team == enemyTeam && !u.isBuilding && u.hp > 0) {
                            val dx = z.x - u.x
                            val dy = z.y - u.y
                            val dist = hypot(dx, dy)
                            if (dist <= z.radius && dist > 0.2f) {
                                val pullSpeed = 4.6f
                                unitsList[ui] = u.copy(
                                    x = (u.x + (dx / dist) * pullSpeed * dt).coerceIn(0.9f, ARENA_WIDTH - 0.9f),
                                    y = (u.y + (dy / dist) * pullSpeed * dt).coerceIn(1.3f, ARENA_HEIGHT - 1.3f)
                                )
                            }
                        }
                    }
                    if (z.tickAccumSec >= 0.35f) {
                        z = z.copy(tickAccumSec = 0f)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == enemyTeam && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                unitsList[ui] = applyDamageToUnit(u, z.damagePerTick).copy(hitFlashSec = 0.08f)
                            }
                        }
                    }
                }
                CardId.CABLE_DRUM_LOG -> {
                    val newHitUnits = z.hitUnitIds.toMutableSet()
                    val newHitTowers = z.hitTowerIds.toMutableSet()
                    val logStun = if (isPlayerZone && chaosMods.contains(ChaosModifierId.LOG_BOOMERANG)) 1.2f else 0.35f
                    for (ui in unitsList.indices) {
                        val u = unitsList[ui]
                        if (u.team == enemyTeam && !u.isFlying && u.hp > 0 && !newHitUnits.contains(u.uid)) {
                            if (hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                newHitUnits.add(u.uid)
                                val pushDir = if (z.team == Team.PLAYER) -2.1f else 2.1f
                                val ny = if (u.isBuilding) u.y else (u.y + pushDir).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
                                unitsList[ui] = applyDamageToUnit(u, z.damagePerTick).copy(
                                    y = ny,
                                    stunTimerSec = max(u.stunTimerSec, logStun),
                                    hitFlashSec = 0.2f
                                )
                                spawnHitFeedback(u.x, ny, u.isBiological, z.damagePerTick, true, vfxList, decalsList)
                            }
                        }
                    }
                    for (ti in towersList.indices) {
                        val tw = towersList[ti]
                        if (tw.team == enemyTeam && !tw.isDestroyed && !newHitTowers.contains(tw.id)) {
                            if (hypot(tw.x - z.x, tw.y - z.y) <= z.radius + 0.9f) {
                                newHitTowers.add(tw.id)
                                val td = (z.damagePerTick * 0.45f * twBonus).toInt()
                                towersList[ti] = tw.copy(hp = (tw.hp - td).coerceAtLeast(0), hitFlashSec = 0.2f, isActive = true)
                            }
                        }
                    }
                    z = z.copy(hitUnitIds = newHitUnits, hitTowerIds = newHitTowers)
                }
                CardId.TRENCH_GRAVEYARD, CardId.GOBLIN_CURSE_BUG -> {
                    val spawnInt = if (isPlayerZone && chaosMods.contains(ChaosModifierId.GRAVEYARD_SWARM)) 0.36f else z.spawnIntervalSec.coerceAtLeast(0.45f)
                    if (z.spawnTimerSec <= 0f) {
                        val angle = rng.nextFloat() * 2f * PI.toFloat()
                        val r = z.radius * (0.45f + rng.nextFloat() * 0.45f)
                        val sx = (z.x + cos(angle) * r).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
                        val sy = (z.y + sin(angle) * r).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
                        newlySpawnedUnits.add(buildUnit(CardCatalog.get(CardId.UZK_CREW), z.team, z.targetLevel, sx, sy, if (isPlayerZone) chaosMods else emptySet()))
                        vfxList.add(RingExplosionVfx(nextVfxId++, sx, sy, 0.85f, RingColorKind.ATTENUATION_PURPLE))
                        z = z.copy(spawnTimerSec = spawnInt)
                    }
                }
                CardId.BARBARIAN_BARREL_VAN -> {
                    val newHitUnits = z.hitUnitIds.toMutableSet()
                    for (ui in unitsList.indices) {
                        val u = unitsList[ui]
                        if (u.team == enemyTeam && !u.isFlying && u.hp > 0 && !newHitUnits.contains(u.uid) && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                            newHitUnits.add(u.uid)
                            unitsList[ui] = applyDamageToUnit(u, z.damagePerTick).copy(hitFlashSec = 0.2f)
                        }
                    }
                    z = z.copy(hitUnitIds = newHitUnits)
                    if (z.ageSec + dt >= z.durationSec) {
                        newlySpawnedUnits.add(buildUnit(CardCatalog.get(CardId.SHOVEL_KNIGHT), z.team, z.targetLevel, z.x, z.y, if (isPlayerZone) chaosMods else emptySet()))
                    }
                }
                CardId.THERMAL_SMOKE, CardId.VOID_ATTENUATOR -> {
                    if (z.tickAccumSec >= 0.5f) {
                        z = z.copy(tickAccumSec = 0f)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == enemyTeam && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                unitsList[ui] = applyDamageToUnit(u, z.damagePerTick).copy(poisonTimerSec = max(u.poisonTimerSec, 0.7f), hitFlashSec = 0.1f)
                            }
                        }
                    }
                }
                CardId.OPTIC_PRISM -> {
                    for (ui in unitsList.indices) {
                        val u = unitsList[ui]
                        if (u.team == z.team && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                            unitsList[ui] = u.copy(hasteTimerSec = max(u.hasteTimerSec, 0.35f))
                        }
                    }
                    if (z.tickAccumSec >= 0.5f) {
                        z = z.copy(tickAccumSec = 0f)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == z.team && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                unitsList[ui] = u.copy(hp = (u.hp + 18).coerceAtMost(u.maxHp))
                            }
                        }
                    }
                }
                else -> Unit
            }
            activeZones.add(z)
        }

        val speedScale = if (mode == BattleMode.SPEED_SPLICE) 1.18f else if (mode == BattleMode.RAGE_ARENA) 1.35f else 1.0f

        for (i in unitsList.indices) {
            var u = unitsList[i]
            if (u.hp <= 0) continue

            val isPlayerUnit = u.team == Team.PLAYER
            val hasGlobalHaste = isPlayerUnit && chaosMods.contains(ChaosModifierId.GLOBAL_HYPER_HASTE)
            val chaosRateBonus = if (hasGlobalHaste) 1.30f else 1f
            val welderChaosBonus = if (isPlayerUnit && chaosMods.contains(ChaosModifierId.WELDER_CHAIN_ARC) &&
                (u.cardId == CardId.SUMITOMO_WELDER || u.cardId == CardId.ELECTRO_WIZARD_TECH)
            ) 1.45f else 1f

            val frozen = u.freezeTimerSec > 0f
            val slowMult = if (u.poisonTimerSec > 0f) 0.72f else 1f
            val rageMult = if (mode == BattleMode.RAGE_ARENA) 1.35f else 1f
            val hasteMult = (if (u.hasteTimerSec > 0f) 1.45f else 1f) * rageMult * slowMult * chaosRateBonus * welderChaosBonus

            u = u.copy(
                animPhase = if (frozen) u.animPhase else u.animPhase + dt * 9f * hasteMult,
                hitFlashSec = (u.hitFlashSec - dt).coerceAtLeast(0f),
                attackTimerSec = if (frozen) u.attackTimerSec else (u.attackTimerSec - dt * hasteMult).coerceAtLeast(0f),
                attackRecoilSec = (u.attackRecoilSec - dt).coerceAtLeast(0f),
                stunTimerSec = (u.stunTimerSec - dt).coerceAtLeast(0f),
                hasteTimerSec = (u.hasteTimerSec - dt).coerceAtLeast(0f),
                freezeTimerSec = (u.freezeTimerSec - dt).coerceAtLeast(0f),
                poisonTimerSec = (u.poisonTimerSec - dt).coerceAtLeast(0f)
            )

            if (u.maxLifetimeSec > 0f) {
                val rem = u.lifetimeRemainingSec - dt
                if (rem <= 0f) {
                    u = u.copy(hp = 0)
                    unitsList[i] = u
                    continue
                }
                u = u.copy(lifetimeRemainingSec = rem)
            }

            if (frozen || u.stunTimerSec > 0f) {
                unitsList[i] = u
                continue
            }

            if (u.jumpProgress >= 0f) {
                val nextProg = (u.jumpProgress + dt * 2.4f).coerceAtMost(1f)
                val curY = u.jumpStartY + (u.jumpTargetY - u.jumpStartY) * nextProg
                if (nextProg >= 1f) {
                    u = u.copy(y = u.jumpTargetY, jumpProgress = -1f)
                } else {
                    u = u.copy(y = curY, jumpProgress = nextProg)
                    unitsList[i] = u
                    continue
                }
            }

            if (u.periodicSpawnId != null && u.periodicSpawnIntervalSec > 0f) {
                val spawnRateMult = if (isPlayerUnit && chaosMods.contains(ChaosModifierId.GRAVEYARD_SWARM)) 2f else 1f
                val nextSpawnT = u.periodicSpawnTimerSec - dt * spawnRateMult
                if (nextSpawnT <= 0f) {
                    val spawnDef = CardCatalog.get(u.periodicSpawnId)
                    val offsetDir = if (u.team == Team.PLAYER) -0.9f else 0.9f
                    val count = if (u.cardId == CardId.RICK_MORTY) 3 else 2
                    repeat(count) { k ->
                        val sx = (u.x + (k - (count - 1) / 2f) * 1.1f).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
                        val sy = (u.y + offsetDir).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
                        newlySpawnedUnits.add(buildUnit(spawnDef, u.team, u.level, sx, sy, if (isPlayerUnit) chaosMods else emptySet()))
                    }
                    vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, 1.8f, if (u.cardId == CardId.RICK_MORTY) RingColorKind.POISON_GREEN else RingColorKind.ATTENUATION_PURPLE, if (u.cardId == CardId.RICK_MORTY) "BRUCE PORTAL!" else L10n.t(lang, "ПРИЗЫВ!", "RINFORZI!")))
                    u = u.copy(periodicSpawnTimerSec = u.periodicSpawnIntervalSec)
                } else {
                    u = u.copy(periodicSpawnTimerSec = nextSpawnT)
                }
            }

            if (u.damage <= 0 && u.isBuilding) {
                unitsList[i] = u
                continue
            }

            val enemyTeam = if (u.team == Team.PLAYER) Team.BOT else Team.PLAYER
            val enemyUnitIdx = findBestEnemyUnitIndex(u, unitsList, enemyTeam)
            val enemyTowerIdx = findBestEnemyTowerIndex(u, towersList, enemyTeam)

            val unitDist = if (enemyUnitIdx != null) {
                val eu = unitsList[enemyUnitIdx]
                hypot(eu.x - u.x, eu.y - u.y)
            } else Float.MAX_VALUE

            val towerDist = if (enemyTowerIdx != null) {
                val et = towersList[enemyTowerIdx]
                hypot(et.x - u.x, et.y - u.y)
            } else Float.MAX_VALUE

            val aggroRange = if (u.isBuilding) u.rangeUnits else 5.8f
            val targetIsUnit = !u.buildingsOnly && enemyUnitIdx != null && (unitDist <= towerDist || unitDist <= aggroRange)
            val targetDist = if (targetIsUnit) unitDist else towerDist
            val targetX = when {
                targetIsUnit && enemyUnitIdx != null -> unitsList[enemyUnitIdx].x
                enemyTowerIdx != null -> towersList[enemyTowerIdx].x
                else -> u.x
            }
            val targetY = when {
                targetIsUnit && enemyUnitIdx != null -> unitsList[enemyUnitIdx].y
                enemyTowerIdx != null -> towersList[enemyTowerIdx].y
                else -> u.y
            }

            val effectiveRange = if (!targetIsUnit && enemyTowerIdx != null) u.rangeUnits + 0.9f else u.rangeUnits
            if (targetDist <= effectiveRange) {
                if (u.attackTimerSec <= 0f) {
                    if (u.cardId == CardId.ROMA_DEATH_SPLICER && u.heroWindupSec < 0f) {
                        u = u.copy(heroWindupSec = 1.0f, attackRecoilSec = 1.0f)
                        vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, 3.8f, RingColorKind.OTDR_CYAN, "FUSION!", durationSec = 1f))
                        unitsList[i] = u
                        continue
                    }
                    if (u.cardId == CardId.ROMA_DEATH_SPLICER && u.heroWindupSec > 0f) {
                        val remaining = (u.heroWindupSec - dt).coerceAtLeast(0f)
                        unitsList[i] = u.copy(heroWindupSec = remaining, attackRecoilSec = 0.20f)
                        if (remaining > 0f) continue
                        u = unitsList[i]
                    }
                    val dmgMult = if (!u.hasChargedHit && u.chargeMultiplier > 1f) {
                        u = u.copy(hasChargedHit = true)
                        u.chargeMultiplier
                    } else 1f
                    val dealt = (u.damage * dmgMult).toInt()
                    val isCrit = dmgMult > 1f

                    if ((u.cardId == CardId.BRUCE || u.cardId == CardId.VADIK_THUNDER_RIDER) && dmgMult > 1f && u.stunDurationOnDashSec > 0f) {
                        vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, 1.9f, RingColorKind.BRUCE_BARK_GOLD, L10n.t(lang, "ГАВ!", "BAU!")))
                        if (u.team == Team.PLAYER) {
                            soundEngine.play(SoundId.BRUCE_BARK)
                            hapticHelper.doublePulse()
                        }
                    }

                    when (u.cardId) {
                        CardId.RICK_MORTY -> {
                            vfxList.add(LaserBeamVfx(nextVfxId++, u.x-0.18f, u.y, targetX, targetY, isElectricArc = true, isPlayer = u.team == Team.PLAYER))
                            vfxList.add(RingExplosionVfx(nextVfxId++, targetX, targetY, u.splashRadius, RingColorKind.POISON_GREEN, "PORTAL!"))
                            emitParticles(vfxList, targetX, targetY, ParticleKind.ELECTRIC_SPARK, 8, 3f)
                            nextShake = max(nextShake, 0.42f)
                            soundEngine.play(SoundId.WELDER_ARC)
                        }
                        CardId.ROMA_DEATH_SPLICER -> {
                            vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, u.splashRadius, RingColorKind.OTDR_CYAN, "DEATH SPLICE!", durationSec = 0.85f))
                            emitExplosionBurst(vfxList, u.x, u.y, small = false)
                            nextShake = max(nextShake, 0.72f)
                            soundEngine.play(SoundId.WELDER_ARC)
                        }
                        CardId.VADIK_THUNDER_RIDER, CardId.VADIK_CRIMSON_PANDA -> {
                            vfxList.add(RingExplosionVfx(nextVfxId++, targetX, targetY, 1.6f, RingColorKind.BRUCE_BARK_GOLD, if (isCrit) "CHARGE!" else null))
                            emitExplosionBurst(vfxList, targetX, targetY, small = true)
                            nextShake = max(nextShake, 0.35f)
                            soundEngine.play(if (u.cardId == CardId.VADIK_THUNDER_RIDER) SoundId.BRUCE_BARK else SoundId.BOSCH_IMPACT)
                        }
                        CardId.LESHA_PINK_PHANTOM -> {
                            vfxList.add(LaserBeamVfx(nextVfxId++, u.x, u.y, targetX, targetY, isElectricArc = false, isPlayer = false))
                            vfxList.add(RingExplosionVfx(nextVfxId++, targetX, targetY, 0.8f, RingColorKind.CHAOS_VIOLET))
                            soundEngine.play(SoundId.PHANTOM_SHOT)
                        }
                        CardId.SUMITOMO_WELDER, CardId.FOREMAN_WITCH, CardId.ELECTRO_WIZARD_TECH, CardId.INFERNO_LASER_TOWER -> {
                            vfxList.add(LaserBeamVfx(nextVfxId++, u.x, u.y, targetX, targetY, isElectricArc = true, isPlayer = u.team == Team.PLAYER))
                            emitParticles(vfxList, targetX, targetY, ParticleKind.ELECTRIC_SPARK, 6, 3.2f)
                            if (u.team == Team.PLAYER) soundEngine.play(SoundId.WELDER_ARC)
                        }
                        CardId.BOSCH_HAMMER, CardId.COIL_192, CardId.EXCAVATOR_GOLEM, CardId.MEGA_EXCAVATOR, CardId.BALLOON_ZEPPELIN -> {
                            vfxList.add(RingExplosionVfx(nextVfxId++, targetX, targetY, 1.45f, RingColorKind.BOSCH_SHOCK))
                            emitExplosionBurst(vfxList, targetX, targetY, small = true)
                            nextShake = max(nextShake, 0.38f)
                            if (u.team == Team.PLAYER) {
                                soundEngine.play(SoundId.BOSCH_IMPACT)
                                hapticHelper.doublePulse()
                            }
                        }
                        CardId.SPARKY_GEN -> {
                            vfxList.add(RingExplosionVfx(nextVfxId++, targetX, targetY, u.splashRadius, RingColorKind.OTDR_CYAN, "10 kV!"))
                            emitExplosionBurst(vfxList, targetX, targetY, small = false)
                            nextShake = max(nextShake, 0.65f)
                            if (u.team == Team.PLAYER) {
                                soundEngine.play(SoundId.SPELL_LIGHTNING)
                                hapticHelper.heavyImpact()
                            }
                        }
                        CardId.VALKYRIE_SAW -> {
                            vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, u.splashRadius, RingColorKind.BRUCE_BARK_GOLD, "360°"))
                            emitParticles(vfxList, u.x, u.y, ParticleKind.ELECTRIC_SPARK, 8, 4.0f)
                            if (u.team == Team.PLAYER) soundEngine.play(SoundId.BOSCH_IMPACT)
                        }
                        CardId.LASER_DRAGON, CardId.FIRECRACKER_FLARE -> {
                            vfxList.add(LaserBeamVfx(nextVfxId++, u.x, u.y, targetX, targetY, isElectricArc = true, isPlayer = u.team == Team.PLAYER))
                            emitExplosionBurst(vfxList, targetX, targetY, small = true)
                        }
                        CardId.DEAD_END_CLOSURE, CardId.DRONE_MINI, CardId.ARCHER_LASER,
                        CardId.MUSKETEER_OTDR, CardId.SNIPER_VIKTOR, CardId.AIR_DRONES_PACK -> {
                            vfxList.add(LaserBeamVfx(nextVfxId++, u.x, u.y, targetX, targetY, isElectricArc = false, isPlayer = u.team == Team.PLAYER))
                            emitParticles(vfxList, targetX, targetY, ParticleKind.ELECTRIC_SPARK, 4, 2.2f)
                        }
                        CardId.PNEUMATIC_PRINCE, CardId.SHIELD_NIKO -> {
                            if (dmgMult > 1f) {
                                vfxList.add(RingExplosionVfx(nextVfxId++, targetX, targetY, 1.55f, RingColorKind.BRUCE_BARK_GOLD, "x${dmgMult.toInt()}!"))
                                if (u.team == Team.PLAYER) soundEngine.play(SoundId.BOSCH_IMPACT)
                            }
                        }
                        else -> Unit
                    }

                    var totalDealtThisStrike = 0
                    if (targetIsUnit && enemyUnitIdx != null) {
                        if (u.splashRadius > 0f) {
                            val splashCenterX = if (u.cardId == CardId.VALKYRIE_SAW || u.cardId == CardId.ROMA_DEATH_SPLICER) u.x else targetX
                            val splashCenterY = if (u.cardId == CardId.VALKYRIE_SAW || u.cardId == CardId.ROMA_DEATH_SPLICER) u.y else targetY
                            for (j in unitsList.indices) {
                                val cand = unitsList[j]
                                if (cand.team == enemyTeam && cand.hp > 0 && (!cand.isFlying || u.canHitAir)) {
                                    if (hypot(cand.x - splashCenterX, cand.y - splashCenterY) <= u.splashRadius) {
                                        val extraStun = if (u.cardId == CardId.ELECTRO_WIZARD_TECH || u.cardId == CardId.SPARKY_GEN) u.stunDurationOnDashSec else 0f
                                        unitsList[j] = applyDamageToUnit(cand, dealt).copy(
                                            stunTimerSec = max(cand.stunTimerSec, extraStun),
                                            hitFlashSec = 0.14f
                                        )
                                        totalDealtThisStrike += dealt
                                        spawnHitFeedback(cand.x, cand.y, cand.isBiological, dealt, isCrit, vfxList, decalsList)
                                    }
                                }
                            }
                        } else {
                            val victim = unitsList[enemyUnitIdx]
                            val stunExtra = if ((u.cardId == CardId.BRUCE || u.cardId == CardId.VADIK_THUNDER_RIDER || u.cardId == CardId.SHIELD_NIKO || u.cardId == CardId.ELECTRO_WIZARD_TECH) &&
                                (dmgMult > 1f || u.cardId == CardId.ELECTRO_WIZARD_TECH)
                            ) u.stunDurationOnDashSec else 0f
                            unitsList[enemyUnitIdx] = applyDamageToUnit(victim, dealt).copy(
                                stunTimerSec = max(victim.stunTimerSec, stunExtra),
                                hitFlashSec = 0.14f
                            )
                            totalDealtThisStrike += dealt
                            spawnHitFeedback(victim.x, victim.y, victim.isBiological, dealt, isCrit, vfxList, decalsList)
                        }
                    } else if (enemyTowerIdx != null) {
                        if (u.cardId == CardId.ROMA_DEATH_SPLICER) {
                            for (j in unitsList.indices) {
                                val cand = unitsList[j]
                                if (cand.team == enemyTeam && cand.hp > 0 && hypot(cand.x-u.x, cand.y-u.y) <= u.splashRadius) {
                                    unitsList[j] = applyDamageToUnit(cand, dealt).copy(hitFlashSec = 0.14f)
                                    totalDealtThisStrike += dealt
                                    spawnHitFeedback(cand.x, cand.y, cand.isBiological, dealt, isCrit, vfxList, decalsList)
                                }
                            }
                        }
                        val tower = towersList[enemyTowerIdx]
                        val towerDealt = if (isPlayerUnit) (dealt * towerDmgMultPlayer).toInt() else dealt
                        val newHp = (tower.hp - towerDealt).coerceAtLeast(0)
                        towersList[enemyTowerIdx] = tower.copy(hp = newHp, hitFlashSec = 0.14f, isActive = true)
                        totalDealtThisStrike += towerDealt
                        emitParticles(vfxList, tower.x, tower.y, ParticleKind.METAL_SHARD, 5, 3.0f)
                        if (isCrit) {
                            vfxList.add(FloatingNumberVfx(nextVfxId++, tower.x, tower.y - 0.8f, "-$towerDealt!", isCrit = true))
                        }
                        if (tower.kind != TowerKind.ARLO && newHp <= 0) {
                            val arloIdx = towersList.indexOfFirst { it.team == enemyTeam && it.kind == TowerKind.ARLO }
                            if (arloIdx >= 0) {
                                towersList[arloIdx] = towersList[arloIdx].copy(isActive = true)
                            }
                        }
                    }

                    // Vampirism Chaos Modifier: heal 30% of damage dealt
                    if (isPlayerUnit && chaosMods.contains(ChaosModifierId.GLOBAL_VAMPIRISM) && totalDealtThisStrike > 0 && !u.isClone) {
                        val vampHeal = (totalDealtThisStrike * 0.30f).toInt().coerceAtLeast(8)
                        u = u.copy(hp = (u.hp + vampHeal).coerceAtMost(u.maxHp))
                    }

                    u = u.copy(attackTimerSec = u.attackSpeedSec, attackRecoilSec = 0.18f, heroWindupSec = -1f)
                }
                unitsList[i] = u
                continue
            }

            if (u.heroWindupSec >= 0f) u = u.copy(heroWindupSec = -1f)
            if (!u.isBuilding && u.speedUnitsPerSec > 0f) {
                var navX = targetX
                var navY = targetY

                val crossingToTop = u.y >= TRENCH_BOTTOM && navY <= TRENCH_TOP
                val crossingToBottom = u.y <= TRENCH_TOP && navY >= TRENCH_BOTTOM
                val needsTrenchCross = crossingToTop || crossingToBottom

                if (needsTrenchCross && !u.isFlying) {
                    if (u.canJumpTrench) {
                        val nearBottomEdge = crossingToTop && u.y <= TRENCH_BOTTOM + 0.55f
                        val nearTopEdge = crossingToBottom && u.y >= TRENCH_TOP - 0.55f
                        if (nearBottomEdge || nearTopEdge) {
                            val landingY = if (crossingToTop) TRENCH_TOP - 0.45f else TRENCH_BOTTOM + 0.45f
                            vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, 1.3f, RingColorKind.BRUCE_BARK_GOLD, L10n.t(lang, "ПРЫГ!", "SALTO!")))
                            if (u.team == Team.PLAYER) {
                                soundEngine.play(SoundId.BRUCE_BARK)
                                hapticHelper.doublePulse()
                            }
                            u = u.copy(
                                jumpProgress = 0f,
                                jumpStartY = u.y,
                                jumpTargetY = landingY
                            )
                            unitsList[i] = u
                            continue
                        }
                    } else {
                        val bridgeX = if (abs(u.x - LEFT_BRIDGE_X) <= abs(u.x - RIGHT_BRIDGE_X)) LEFT_BRIDGE_X else RIGHT_BRIDGE_X
                        if (abs(u.x - bridgeX) > 0.7f) {
                            navX = bridgeX
                            navY = if (crossingToTop) TRENCH_BOTTOM + 0.1f else TRENCH_TOP - 0.1f
                        }
                    }
                }

                val dx = navX - u.x
                val dy = navY - u.y
                val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                val bruceHeroSpeed = if (u.team == Team.PLAYER && u.cardId == CardId.BRUCE &&
                    (progress.selectedBrigadier == BrigadierId.BRUCE_PRO || progress.partnerBrigadier == BrigadierId.BRUCE_PRO)
                ) 1.15f else 1f
                val stepDist = u.speedUnitsPerSec * speedScale * bruceHeroSpeed * hasteMult * dt
                val nx = (u.x + (dx / dist) * stepDist).coerceIn(0.8f, ARENA_WIDTH - 0.8f)
                val ny = (u.y + (dy / dist) * stepDist).coerceIn(1.2f, ARENA_HEIGHT - 1.2f)
                u = u.copy(x = nx, y = ny, facingUp = dy < 0f)
            }

            unitsList[i] = u
        }

        // Handle unit deaths: Blood/Explosion bursts + Death Explosion + Death-Spawn + Chaos Rebirth
        val processedDeaths = mutableSetOf<Int>()
        while (true) {
            val deathIndex = unitsList.indexOfFirst { it.hp <= 0 && it.uid !in processedDeaths }
            if (deathIndex < 0) break
            val u = unitsList[deathIndex]
            processedDeaths.add(u.uid)
            run {
                if (u.isBiological) {
                    emitParticles(vfxList, u.x, u.y, ParticleKind.BLOOD_DROP, 14, 4.5f)
                    if (decalsList.size < 45) {
                        decalsList.add(BloodDecal(nextVfxId++, u.x, u.y, radiusUnits = 0.55f + rng.nextFloat() * 0.35f))
                    }
                } else {
                    emitExplosionBurst(vfxList, u.x, u.y, small = false, countScale = if (u.isBossUnit) 2 else 1)
                    soundEngine.play(SoundId.EXPLOSION_BLAST)
                    nextShake = max(nextShake, if (u.isBossUnit) 0.9f else 0.55f)
                }

                if (u.deathExplosionDamage > 0 && u.deathExplosionRadius > 0f) {
                    val enemyTeam = if (u.team == Team.PLAYER) Team.BOT else Team.PLAYER
                    for (j in unitsList.indices) {
                        val cand = unitsList[j]
                        if (cand.team == enemyTeam && cand.hp > 0 && hypot(cand.x - u.x, cand.y - u.y) <= u.deathExplosionRadius) {
                            unitsList[j] = applyDamageToUnit(cand, u.deathExplosionDamage).copy(hitFlashSec = 0.2f)
                        }
                    }
                    for (j in towersList.indices) {
                        val tw = towersList[j]
                        if (tw.team == enemyTeam && !tw.isDestroyed && hypot(tw.x - u.x, tw.y - u.y) <= u.deathExplosionRadius + 0.8f) {
                            towersList[j] = tw.copy(hp = (tw.hp - u.deathExplosionDamage).coerceAtLeast(0), hitFlashSec = 0.2f, isActive = true)
                        }
                    }
                    if (u.cardId == CardId.LESHA_PINK_PHANTOM) {
                        vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, u.deathExplosionRadius, RingColorKind.POISON_GREEN, "PRRRT!", durationSec = 1.2f))
                        emitParticles(vfxList, u.x, u.y, ParticleKind.POISON_BUBBLE, 18, 3f)
                        soundEngine.play(SoundId.PHANTOM_FART)
                    } else {
                        vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, u.deathExplosionRadius, RingColorKind.TOWER_BOOM, "BOOM!"))
                        emitExplosionBurst(vfxList, u.x, u.y, small = false, countScale = 2)
                    }
                    nextShake = max(nextShake, 0.85f)
                }

                if (u.deathSpawnId != null && u.deathSpawnCount > 0) {
                    val spawnDef = CardCatalog.get(u.deathSpawnId)
                    for (k in 0 until u.deathSpawnCount) {
                        val offsetX = (k - (u.deathSpawnCount - 1) / 2f) * 1.15f
                        newlySpawnedUnits.add(
                            buildUnit(spawnDef, u.team, u.level, (u.x + offsetX).coerceIn(1f, ARENA_WIDTH - 1f), u.y, if (u.team == Team.PLAYER) chaosMods else emptySet())
                        )
                    }
                    vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, 1.9f, RingColorKind.BOSCH_SHOCK, L10n.t(lang, "ДЕСАНТ!", "RINFORZI!")))
                } else if (u.team == Team.PLAYER && !u.isClone && u.cardId != CardId.UZK_CREW && u.cardId != CardId.CABLE_SWARM &&
                    chaosMods.contains(ChaosModifierId.GLOBAL_CLONE_ON_DEATH)
                ) {
                    newlySpawnedUnits.add(
                        buildUnit(CardCatalog.get(CardId.UZK_CREW), Team.PLAYER, u.level, u.x, u.y, chaosMods).copy(isClone = true)
                    )
                    vfxList.add(RingExplosionVfx(nextVfxId++, u.x, u.y, 1.3f, RingColorKind.CHAOS_VIOLET, "REBIRTH!"))
                }
            }
        }
        val survivingUnits = unitsList.filter { it.hp > 0 }.toMutableList()
        survivingUnits.addAll(newlySpawnedUnits)

        // Tower Attacks (skip if frozen!)
        for (i in towersList.indices) {
            var t = towersList[i]
            if (t.isDestroyed) continue
            val towerFrozen = t.freezeTimerSec > 0f
            t = t.copy(
                attackCooldownSec = if (towerFrozen) t.attackCooldownSec else (t.attackCooldownSec - dt).coerceAtLeast(0f),
                hitFlashSec = (t.hitFlashSec - dt).coerceAtLeast(0f),
                freezeTimerSec = (t.freezeTimerSec - dt).coerceAtLeast(0f)
            )
            if (!towerFrozen && t.isActive && t.attackCooldownSec <= 0f) {
                val enemyTeam = if (t.team == Team.PLAYER) Team.BOT else Team.PLAYER
                var bestIdx: Int? = null
                var bestDist = Float.MAX_VALUE
                for (j in survivingUnits.indices) {
                    val eu = survivingUnits[j]
                    if (eu.team == enemyTeam && eu.hp > 0) {
                        val d = hypot(eu.x - t.x, eu.y - t.y)
                        if (d <= t.range && d < bestDist) {
                            bestDist = d
                            bestIdx = j
                        }
                    }
                }
                if (bestIdx != null) {
                    val victim = survivingUnits[bestIdx]
                    val laserDmg = if (t.team == Team.PLAYER &&
                        (progress.selectedBrigadier == BrigadierId.MARCO || progress.partnerBrigadier == BrigadierId.MARCO)
                    ) (t.damage * 1.10f).toInt() else t.damage
                    survivingUnits[bestIdx] = applyDamageToUnit(victim, laserDmg).copy(hitFlashSec = 0.12f)
                    if (victim.isBiological) {
                        emitParticles(vfxList, victim.x, victim.y, ParticleKind.BLOOD_DROP, 4, 2.8f)
                    } else {
                        emitParticles(vfxList, victim.x, victim.y, ParticleKind.ELECTRIC_SPARK, 4, 2.8f)
                    }
                    vfxList.add(
                        LaserBeamVfx(
                            id = nextVfxId++,
                            fromX = t.x,
                            fromY = t.y - 0.5f,
                            toX = victim.x,
                            toY = victim.y,
                            isElectricArc = false,
                            isPlayer = t.team == Team.PLAYER,
                            durationSec = 0.16f
                        )
                    )
                    if (t.team == Team.PLAYER) {
                        soundEngine.play(SoundId.CANNON_SHOT)
                    }
                    t = t.copy(attackCooldownSec = 0.85f)
                }
            }
            towersList[i] = t
        }

        // Massive 3D Explosion & Screen Shake when Tower collapses!
        for (i in towersList.indices) {
            val prevTower = cur.towers[i]
            val nowTower = towersList[i]
            if (!prevTower.isDestroyed && nowTower.isDestroyed) {
                vfxList.add(RingExplosionVfx(nextVfxId++, nowTower.x, nowTower.y, 3.6f, RingColorKind.TOWER_BOOM, L10n.t(lang, "БУМ!", "BOOM!")))
                emitExplosionBurst(vfxList, nowTower.x, nowTower.y, small = false, countScale = 2)
                nextShake = 1.0f
                soundEngine.play(SoundId.TOWER_DESTROY)
                hapticHelper.heavyImpact()
            }
        }

        // SUSHI MODE: Shield Samurai Castle while Uramaki stand; handle 3 restorations & Harakiri victory!
        var nextSushiRestores = cur.sushiRestoresUsed
        var nextWaveVal = cur.currentWave
        var nextBannerMsg = cur.bannerMessage
        var nextBannerSec = cur.bannerTimerSec
        if (mode == BattleMode.SUSHI_RAID) {
            val uLeftIdx = towersList.indexOfFirst { it.id == "b_roe_l" }
            val uRightIdx = towersList.indexOfFirst { it.id == "b_roe_r" }
            val sCastleIdx = towersList.indexOfFirst { it.id == "b_arlo" }
            val uLeftDown = uLeftIdx >= 0 && towersList[uLeftIdx].isDestroyed
            val uRightDown = uRightIdx >= 0 && towersList[uRightIdx].isDestroyed
            if ((!uLeftDown || !uRightDown) && sCastleIdx >= 0) {
                // Samurai Castle is shielded while at least one Uramaki tower stands!
                val castle = towersList[sCastleIdx]
                if (castle.hp < castle.maxHp) {
                    towersList[sCastleIdx] = castle.copy(hp = castle.maxHp)
                }
            }
            if (uLeftDown && uRightDown) {
                if (nextSushiRestores < 3) {
                    nextSushiRestores += 1
                    nextWaveVal = nextSushiRestores + 1
                    val coopScale = if (isOnlineCoop) 1.30f else 1f
                    val newUramakiHp = ((920 + nextSushiRestores * 180) * coopScale).toInt()
                    towersList[uLeftIdx] = towersList[uLeftIdx].copy(hp = newUramakiHp, maxHp = newUramakiHp, hitFlashSec = 0.25f)
                    towersList[uRightIdx] = towersList[uRightIdx].copy(hp = newUramakiHp, maxHp = newUramakiHp, hitFlashSec = 0.25f)
                    vfxList.add(RingExplosionVfx(nextVfxId++, towersList[uLeftIdx].x, towersList[uLeftIdx].y, 2.8f, RingColorKind.BRUCE_BARK_GOLD, "УРАМАКИ!"))
                    vfxList.add(RingExplosionVfx(nextVfxId++, towersList[uRightIdx].x, towersList[uRightIdx].y, 2.8f, RingColorKind.BRUCE_BARK_GOLD, "УРАМАКИ!"))
                    nextBannerMsg = L10n.t(
                        lang,
                        "САМУРАЙ ВОССТАНОВИЛ УРАМАКИ ($nextSushiRestores/3)!",
                        "SAMURAI RIPRISTINA URAMAKI ($nextSushiRestores/3)!"
                    )
                    nextBannerSec = 2.8f
                    nextShake = 0.9f
                    soundEngine.play(SoundId.SAMURAI_GONG)
                    hapticHelper.heavyImpact()
                } else if (samuraiHarakiriTimer < 0f) {
                    // 3rd restoration defeated! Samurai performs ritual defeat & drops 3 chests!
                    samuraiHarakiriTimer = 2.0f
                    val castleX = if (sCastleIdx >= 0) towersList[sCastleIdx].x else 9.0f
                    val castleY = if (sCastleIdx >= 0) towersList[sCastleIdx].y else 4.2f
                    vfxList.add(
                        RingExplosionVfx(
                            nextVfxId++,
                            castleX,
                            castleY,
                            4.5f,
                            RingColorKind.BRUCE_BARK_GOLD,
                            L10n.t(lang, "ХАРАКИРИ! +3 СУНДУКА!", "HARAKIRI! +3 FORZIERI!")
                        )
                    )
                    emitParticles(vfxList, castleX, castleY, ParticleKind.EXPLOSION_FIRE, 18, 4.5f)
                    soundEngine.play(SoundId.SAMURAI_GONG)
                    hapticHelper.heavyImpact()
                    nextBannerMsg = L10n.t(lang, "ЧЕСТЬ САМУРАЯ! +3 СУНДУКА!", "ONORE DEL SAMURAI! +3 FORZIERI!")
                    nextBannerSec = 2.5f
                    nextShake = 1.0f
                }
            }
        }

        val botRoeDown = towersList.count { it.team == Team.BOT && it.kind != TowerKind.ARLO && it.isDestroyed }
        val botArloDown = towersList.first { it.team == Team.BOT && it.kind == TowerKind.ARLO }.isDestroyed
        val playerCrowns = if (botArloDown) 3 else botRoeDown

        val playerRoeDown = towersList.count { it.team == Team.PLAYER && it.kind != TowerKind.ARLO && it.isDestroyed }
        val playerArloDown = towersList.first { it.team == Team.PLAYER && it.kind == TowerKind.ARLO }.isDestroyed
        val botCrowns = if (playerArloDown) 3 else playerRoeDown

        var summary: MatchSummary? = null
        val isSuddenDeathRule = mode.suddenDeath ||
            isOvertime ||
            cur.chaosVariant == ChaosRuleVariant.SUDDEN_DEATH_CHAOS
        val suddenDeathWin = isSuddenDeathRule && (playerCrowns != botCrowns)
        val tutorialDone = mode == BattleMode.TUTORIAL && (botArloDown || botRoeDown >= 1)

        if (samuraiHarakiriTimer < 0f && (botArloDown || playerArloDown || newTime <= 0f || suddenDeathWin || tutorialDone)) {
            val outcome = when {
                tutorialDone -> MatchOutcome.VICTORY
                playerCrowns > botCrowns -> MatchOutcome.VICTORY
                botCrowns > playerCrowns -> MatchOutcome.DEFEAT
                else -> {
                    val pTotal = towersList.filter { it.team == Team.PLAYER }.sumOf { it.hp }
                    val bTotal = towersList.filter { it.team == Team.BOT }.sumOf { it.hp }
                    when {
                        pTotal > bTotal -> MatchOutcome.VICTORY
                        bTotal > pTotal -> MatchOutcome.DEFEAT
                        else -> MatchOutcome.DRAW
                    }
                }
            }
            val trophyDelta = when {
                mode == BattleMode.TUTORIAL -> 15
                mode == BattleMode.FRIEND_DUEL -> 0
                mode == BattleMode.TWO_V_TWO -> if (outcome == MatchOutcome.VICTORY) 20 else 0
                mode == BattleMode.SUSHI_RAID -> if (outcome == MatchOutcome.VICTORY) 35 else 0
                mission != null && outcome == MatchOutcome.VICTORY -> 25
                outcome == MatchOutcome.VICTORY -> when (mode) {
                    BattleMode.AVRAL_24_7, BattleMode.TRIPLE_DBM, BattleMode.CHAOS_MODE -> 34
                    else -> 30
                }
                outcome == MatchOutcome.DEFEAT && mission == null -> (-12).takeIf { progress.trophies > 0 } ?: 0
                else -> 0
            }
            val euro = when {
                mode == BattleMode.TUTORIAL -> 200
                mode == BattleMode.FRIEND_DUEL -> if (outcome == MatchOutcome.VICTORY) 120 else 45
                mission != null && outcome == MatchOutcome.VICTORY -> mission.rewardEuro
                mission != null -> 80
                outcome == MatchOutcome.VICTORY -> 140 + playerCrowns * 45 + (if (mode == BattleMode.CHAOS_MODE) 55 else 0)
                outcome == MatchOutcome.DEFEAT -> 40 + playerCrowns * 20
                else -> 80
            }
            val crystalsEarned = when {
                mission != null && outcome == MatchOutcome.VICTORY -> mission.rewardCrystals
                mode == BattleMode.CHAOS_MODE && outcome == MatchOutcome.VICTORY -> 8
                else -> 0
            }

            if (outcome == MatchOutcome.VICTORY) {
                soundEngine.play(SoundId.VICTORY)
                hapticHelper.heavyImpact()
            } else {
                soundEngine.play(SoundId.DEFEAT)
            }
            summary = MatchSummary(
                outcome = outcome,
                playerCrowns = max(playerCrowns, if (tutorialDone) 1 else 0),
                botCrowns = botCrowns,
                trophyDelta = trophyDelta,
                euroEarned = euro,
                crystalsEarned = crystalsEarned,
                bonusChestsEarned = if (outcome == MatchOutcome.VICTORY) 1 else 0,
                opponentName = cur.opponentName,
                mode = mode,
                missionId = mission?.id
            )
        }

        _state.value = cur.copy(
            towers = towersList,
            units = survivingUnits.filter { it.hp > 0 },
            spellZones = activeZones,
            vfxList = vfxList.takeLast(180),
            bloodDecals = decalsList,
            screenShakeIntensity = nextShake,
            playerCrowns = playerCrowns,
            botCrowns = botCrowns,
            sushiRestoresUsed = nextSushiRestores,
            currentWave = nextWaveVal,
            bannerMessage = nextBannerMsg,
            bannerTimerSec = nextBannerSec,
            samuraiDefeatAnim = if (samuraiHarakiriTimer >= 0f) ((2.0f - samuraiHarakiriTimer) / 2.0f).coerceIn(0f, 1f) else cur.samuraiDefeatAnim,
            matchSummary = summary
        )
    }

    private fun applyDamageToUnit(unit: ActiveUnit, dmg: Int): ActiveUnit {
        if (unit.shieldHp <= 0) {
            return unit.copy(hp = (unit.hp - dmg).coerceAtLeast(0))
        }
        val absorbed = minOf(unit.shieldHp, dmg)
        val leftover = dmg - absorbed
        return unit.copy(
            shieldHp = unit.shieldHp - absorbed,
            hp = (unit.hp - leftover).coerceAtLeast(0)
        )
    }

    private fun spawnHitFeedback(
        x: Float,
        y: Float,
        isBiological: Boolean,
        dmg: Int,
        isCrit: Boolean,
        vfxList: MutableList<BattleVfx>,
        decalsList: MutableList<BloodDecal>
    ) {
        if (isBiological) {
            emitParticles(vfxList, x, y, ParticleKind.BLOOD_DROP, if (isCrit) 10 else 5, 3.6f)
            if (isCrit && decalsList.size < 45) {
                decalsList.add(BloodDecal(nextVfxId++, x, y, 0.48f))
            }
        } else {
            emitParticles(vfxList, x, y, ParticleKind.ELECTRIC_SPARK, 5, 3.4f)
        }
        if (isCrit || dmg >= 85) {
            vfxList.add(FloatingNumberVfx(nextVfxId++, x, y - 0.5f, if (isCrit) "КРИТ -$dmg!" else "-$dmg", isCrit = isCrit))
        }
    }

    private fun emitParticles(
        vfxList: MutableList<BattleVfx>,
        x: Float,
        y: Float,
        kind: ParticleKind,
        count: Int,
        speed: Float
    ) {
        repeat(count) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val mag = speed * (0.45f + rng.nextFloat() * 0.75f)
            vfxList.add(
                ParticleVfx(
                    id = nextVfxId++,
                    x = x,
                    y = y,
                    z = 0.25f,
                    vx = cos(angle) * mag,
                    vy = sin(angle) * mag * 0.75f,
                    vz = 2.4f + rng.nextFloat() * 3.5f,
                    sizeUnits = if (kind == ParticleKind.BLOOD_DROP) 0.14f + rng.nextFloat() * 0.14f else 0.16f + rng.nextFloat() * 0.18f,
                    kind = kind,
                    durationSec = 0.45f + rng.nextFloat() * 0.35f
                )
            )
        }
    }

    private fun emitExplosionBurst(
        vfxList: MutableList<BattleVfx>,
        x: Float,
        y: Float,
        small: Boolean,
        countScale: Int = 1
    ) {
        val fireCount = (if (small) 6 else 12) * countScale
        val smokeCount = (if (small) 4 else 8) * countScale
        val sparkCount = (if (small) 5 else 10) * countScale
        emitParticles(vfxList, x, y, ParticleKind.EXPLOSION_FIRE, fireCount, if (small) 2.5f else 4.5f)
        emitParticles(vfxList, x, y, ParticleKind.EXPLOSION_SMOKE, smokeCount, if (small) 1.6f else 2.8f)
        emitParticles(vfxList, x, y, ParticleKind.METAL_SHARD, sparkCount, if (small) 3.0f else 5.2f)
    }

    private fun runAllyAi(cur: BattleState): BattleState {
        val nextAllyCard = allyQueue.firstOrNull() ?: return cur
        val def = CardCatalog.get(nextAllyCard)
        if (cur.allyDbm < def.costDbm) return cur

        allyQueue.removeFirst()
        allyQueue.addLast(nextAllyCard)

        val enemyThreat = cur.units.firstOrNull { it.team == Team.BOT && it.y >= 13f }
        val spawnX = when {
            def.type == CardType.SPELL && enemyThreat != null -> enemyThreat.x
            enemyThreat != null -> enemyThreat.x.coerceIn(2.5f, ARENA_WIDTH - 2.5f)
            else -> if (rng.nextBoolean()) LEFT_BRIDGE_X else RIGHT_BRIDGE_X
        }
        val spawnY = when {
            def.type == CardType.SPELL && enemyThreat != null -> enemyThreat.y
            def.type == CardType.BUILDING -> 20.5f
            enemyThreat != null -> 19.2f
            else -> 21.5f
        }
        return spawnCardEffect(
            cur.copy(allyDbm = (cur.allyDbm - def.costDbm).coerceAtLeast(0f)),
            nextAllyCard,
            Team.PLAYER,
            progress.masterLevel.coerceIn(1, 16),
            spawnX,
            spawnY,
            playAudio = false
        )
    }

    private fun runBotAi(cur: BattleState): BattleState {
        if (mode == BattleMode.TUTORIAL) {
            if (cur.units.count { it.team == Team.BOT } >= 2 || cur.botDbm < 3.0f) return cur
            val tutCard = if (rng.nextBoolean()) CardId.UZK_CREW else CardId.DRONE_MINI
            return spawnCardEffect(
                cur.copy(botDbm = cur.botDbm - 2.5f),
                tutCard,
                Team.BOT,
                1,
                LEFT_BRIDGE_X,
                8.2f,
                playAudio = false
            )
        }

        val playerUnitsOnBotSide = cur.units.filter { it.team == Team.PLAYER && it.y <= TRENCH_TOP + 1.5f }
        if (playerUnitsOnBotSide.size >= 2 && cur.botDbm >= 4f && botQueue.contains(CardId.OTDR_PULSE)) {
            val avgX = playerUnitsOnBotSide.map { it.x }.average().toFloat()
            val avgY = playerUnitsOnBotSide.map { it.y }.average().toFloat()
            botQueue.remove(CardId.OTDR_PULSE)
            botQueue.addLast(CardId.OTDR_PULSE)
            val botLvl = progress.masterLevel.coerceIn(1, 16)
            return spawnCardEffect(cur.copy(botDbm = cur.botDbm - 4f), CardId.OTDR_PULSE, Team.BOT, botLvl, avgX, avgY, playAudio = false)
        }

        val nextBotCard = botQueue.firstOrNull() ?: return cur
        val def = CardCatalog.get(nextBotCard)
        val threshold = if (playerUnitsOnBotSide.isNotEmpty()) def.costDbm.toFloat() else (def.costDbm + 1.5f).coerceAtMost(9.5f)
        if (cur.botDbm < threshold) return cur

        botQueue.removeFirst()
        botQueue.addLast(nextBotCard)

        val threat = cur.units.firstOrNull { it.team == Team.PLAYER && it.y < 16f }
        val spawnX = when {
            def.type == CardType.SPELL && threat != null -> threat.x
            threat != null -> threat.x.coerceIn(2.5f, ARENA_WIDTH - 2.5f)
            else -> if (rng.nextBoolean()) LEFT_BRIDGE_X + rng.nextFloat() - 0.5f else RIGHT_BRIDGE_X + rng.nextFloat() - 0.5f
        }
        val spawnY = when {
            def.type == CardType.SPELL && threat != null -> threat.y
            def.type == CardType.BUILDING -> 9.2f
            threat != null -> 9.5f
            else -> 6.8f + rng.nextFloat() * 3.0f
        }
        val botLvl = (progress.masterLevel + (mission?.recommendedLevel ?: 1) - 1).coerceIn(1, 16)
        if (isOnlineCoop && isCoopHost) {
            onCoopHostBotDeployed?.invoke(nextBotCard, spawnX, spawnY, botLvl)
        }
        return spawnCardEffect(
            cur.copy(botDbm = (cur.botDbm - def.costDbm).coerceAtLeast(0f)),
            nextBotCard,
            Team.BOT,
            botLvl,
            spawnX,
            spawnY,
            playAudio = false
        )
    }

    private fun spawnCardEffect(
        state: BattleState,
        cardId: CardId,
        team: Team,
        level: Int,
        x: Float,
        y: Float,
        playAudio: Boolean
    ): BattleState {
        val def = CardCatalog.get(cardId)
        val newUnits = state.units.toMutableList()
        val newTowers = state.towers.toMutableList()
        val newZones = state.spellZones.toMutableList()
        val newVfx = state.vfxList.toMutableList()
        val newDecals = state.bloodDecals.toMutableList()
        var shake = state.screenShakeIntensity
        var bonusDbm = 0f

        val isPlayerTeam = team == Team.PLAYER
        val chaosMods = if (isPlayerTeam) state.activeChaosModifiers else emptySet()
        val towerDmgMult = if (isPlayerTeam && chaosMods.contains(ChaosModifierId.GLOBAL_TOWER_SHREDDER)) 1.45f else 1f

        if (def.type == CardType.SPELL) {
            val otdrBonus = if (isPlayerTeam && cardId == CardId.OTDR_PULSE &&
                (progress.selectedBrigadier == BrigadierId.ELENA || progress.partnerBrigadier == BrigadierId.ELENA)
            ) 1.15f else 1f
            val chaosSpellMult = when {
                isPlayerTeam && chaosMods.contains(ChaosModifierId.OTDR_TOXIC_BLAST) && (cardId == CardId.OTDR_PULSE || cardId == CardId.ROCKET_SPLICE) -> 1.45f
                isPlayerTeam && chaosMods.contains(ChaosModifierId.LOG_BOOMERANG) && cardId == CardId.CABLE_DRUM_LOG -> 1.70f
                else -> 1f
            }
            val dmg = (def.scaledDamage(level) * otdrBonus * chaosSpellMult).toInt()
            val enemyTeam = if (isPlayerTeam) Team.BOT else Team.PLAYER
            val effectiveRadius = if (isPlayerTeam && chaosMods.contains(ChaosModifierId.ESPRESSO_OVERDOSE) &&
                (cardId == CardId.ESPRESSO_RAGE || cardId == CardId.HEAL_THERMOS)
            ) def.splashRadius * 1.5f else def.splashRadius

            when (cardId) {
                CardId.CLONE_SPLITTER -> {
                    val clones = mutableListOf<ActiveUnit>()
                    for (u in newUnits) {
                        if (u.team == team && !u.isBuilding && !u.isClone && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            clones.add(
                                u.copy(
                                    uid = nextUid++,
                                    x = (u.x + 0.65f).coerceIn(1.0f, ARENA_WIDTH - 1.0f),
                                    hp = 1,
                                    maxHp = 1,
                                    shieldHp = 120,
                                    isClone = true
                                )
                            )
                        }
                    }
                    newUnits.addAll(clones)
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.OTDR_CYAN, "CLONE x${clones.size}!"))
                    if (playAudio) soundEngine.play(SoundId.CHAOS_PICK)
                }

                CardId.BARREL_GOBLINS -> {
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            newUnits[i] = applyDamageToUnit(u, dmg).copy(hitFlashSec = 0.2f)
                        }
                    }
                    val count = 3
                    for (k in 0 until count) {
                        val angle = k * (2f * PI.toFloat() / count)
                        val sx = (x + cos(angle) * 0.9f).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
                        val sy = (y + sin(angle) * 0.9f).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
                        newUnits.add(buildUnit(CardCatalog.get(CardId.UZK_CREW), team, level, sx, sy, chaosMods))
                    }
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "БОЧКА!"))
                    emitExplosionBurst(newVfx, x, y, small = true)
                    if (playAudio) soundEngine.play(SoundId.CARD_DEPLOY)
                }

                CardId.ROYAL_DELIVERY_DROP -> {
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            newUnits[i] = applyDamageToUnit(u, dmg).copy(hitFlashSec = 0.2f)
                            spawnHitFeedback(u.x, u.y, u.isBiological, dmg, true, newVfx, newDecals)
                        }
                    }
                    newUnits.add(buildUnit(CardCatalog.get(CardId.SHOVEL_KNIGHT), team, level, x, y, chaosMods))
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "EXPRESS!"))
                    emitExplosionBurst(newVfx, x, y, small = false)
                    shake = max(shake, 0.55f)
                    if (playAudio) soundEngine.play(SoundId.BOSCH_IMPACT)
                }

                CardId.NITROGEN_FREEZE -> {
                    val freezeDur = def.stunDurationSec + if (isPlayerTeam && chaosMods.contains(ChaosModifierId.FREEZE_PERMAFROST)) 2.5f else 0f
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            newUnits[i] = applyDamageToUnit(u, dmg).copy(
                                freezeTimerSec = max(u.freezeTimerSec, freezeDur),
                                hitFlashSec = 0.2f
                            )
                        }
                    }
                    for (i in newTowers.indices) {
                        val t = newTowers[i]
                        if (t.team == enemyTeam && !t.isDestroyed && hypot(t.x - x, t.y - y) <= effectiveRadius + 1.0f) {
                            newTowers[i] = t.copy(
                                hp = (t.hp - (dmg * 0.35f * towerDmgMult).toInt()).coerceAtLeast(0),
                                freezeTimerSec = max(t.freezeTimerSec, freezeDur),
                                isActive = true
                            )
                        }
                    }
                    if (isPlayerTeam && chaosMods.contains(ChaosModifierId.FREEZE_PERMAFROST)) {
                        newUnits.add(buildUnit(CardCatalog.get(CardId.DRONE_MINI), team, level, x, y, chaosMods))
                    }
                    newZones.add(ActiveSpellZone(nextVfxId++, cardId, team, x, y, effectiveRadius, durationSec = freezeDur))
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.ICE_BLUE, "FREEZE!"))
                    emitParticles(newVfx, x, y, ParticleKind.ICE_SHARD, 16, 4.2f)
                    if (playAudio) {
                        soundEngine.play(SoundId.SPELL_FREEZE)
                        hapticHelper.doublePulse()
                    }
                }

                CardId.ESPRESSO_RAGE -> {
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            newUnits[i] = applyDamageToUnit(u, dmg).copy(hitFlashSec = 0.16f)
                        } else if (u.team == team && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            newUnits[i] = u.copy(hasteTimerSec = max(u.hasteTimerSec, 2.0f))
                        }
                    }
                    if (isPlayerTeam && chaosMods.contains(ChaosModifierId.ESPRESSO_OVERDOSE)) {
                        bonusDbm += 1.5f
                    }
                    newZones.add(ActiveSpellZone(nextVfxId++, cardId, team, x, y, effectiveRadius, durationSec = def.lifetimeSec))
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.RAGE_PURPLE, "ESPRESSO!"))
                    if (playAudio) soundEngine.play(SoundId.SPELL_RAGE)
                }

                CardId.HEAL_THERMOS -> {
                    if (isPlayerTeam && chaosMods.contains(ChaosModifierId.ESPRESSO_OVERDOSE)) {
                        bonusDbm += 1.5f
                    }
                    newZones.add(
                        ActiveSpellZone(
                            id = nextVfxId++,
                            cardId = cardId,
                            team = team,
                            x = x,
                            y = y,
                            radius = effectiveRadius,
                            durationSec = def.lifetimeSec,
                            damagePerTick = (dmg / 6).coerceAtLeast(24)
                        )
                    )
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.HEAL_GREEN, "+HEAL!"))
                    emitParticles(newVfx, x, y, ParticleKind.HEAL_SPARK, 12, 3.0f)
                    if (playAudio) soundEngine.play(SoundId.SPELL_HEAL)
                }

                CardId.EPOXY_POISON -> {
                    newZones.add(
                        ActiveSpellZone(
                            id = nextVfxId++,
                            cardId = cardId,
                            team = team,
                            x = x,
                            y = y,
                            radius = effectiveRadius,
                            durationSec = def.lifetimeSec,
                            damagePerTick = (dmg / 12).coerceAtLeast(14)
                        )
                    )
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.POISON_GREEN, "POISON!"))
                    emitParticles(newVfx, x, y, ParticleKind.POISON_BUBBLE, 14, 3.0f)
                    if (playAudio) soundEngine.play(SoundId.OTDR_BEEP)
                }

                CardId.EARTHQUAKE_TRENCH -> {
                    newZones.add(
                        ActiveSpellZone(
                            id = nextVfxId++,
                            cardId = cardId,
                            team = team,
                            x = x,
                            y = y,
                            radius = effectiveRadius,
                            durationSec = def.lifetimeSec,
                            damagePerTick = (dmg / 7).coerceAtLeast(18)
                        )
                    )
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "900 Hz!"))
                    shake = max(shake, 0.55f)
                    if (playAudio) soundEngine.play(SoundId.BOSCH_IMPACT)
                }

                CardId.VACUUM_TORNADO -> {
                    newZones.add(
                        ActiveSpellZone(
                            id = nextVfxId++,
                            cardId = cardId,
                            team = team,
                            x = x,
                            y = y,
                            radius = effectiveRadius,
                            durationSec = def.lifetimeSec,
                            damagePerTick = (dmg / 4).coerceAtLeast(16)
                        )
                    )
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.TORNADO_SLATE, "TORNADO!"))
                    if (playAudio) soundEngine.play(SoundId.SPELL_TORNADO)
                }

                CardId.CABLE_DRUM_LOG -> {
                    val rollSpeed = def.speedUnitsPerSec * if (isPlayerTeam && chaosMods.contains(ChaosModifierId.LOG_BOOMERANG)) 1.6f else 1.0f
                    val velY = if (isPlayerTeam) -rollSpeed else rollSpeed
                    newZones.add(
                        ActiveSpellZone(
                            id = nextVfxId++,
                            cardId = cardId,
                            team = team,
                            x = x,
                            y = y,
                            radius = effectiveRadius,
                            durationSec = def.lifetimeSec,
                            velocityY = velY,
                            damagePerTick = dmg
                        )
                    )
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "LOG!"))
                    if (playAudio) {
                        soundEngine.play(SoundId.SPELL_LOG)
                        hapticHelper.doublePulse()
                    }
                }

                CardId.ARC_LIGHTNING -> {
                    val unitCandidates = newUnits.indices
                        .filter { newUnits[it].team == enemyTeam && newUnits[it].hp > 0 && hypot(newUnits[it].x - x, newUnits[it].y - y) <= effectiveRadius }
                        .map { Triple(true, it, newUnits[it].hp) }
                    val towerCandidates = newTowers.indices
                        .filter { newTowers[it].team == enemyTeam && !newTowers[it].isDestroyed && hypot(newTowers[it].x - x, newTowers[it].y - y) <= effectiveRadius + 1.0f }
                        .map { Triple(false, it, newTowers[it].hp) }
                    val top3 = (unitCandidates + towerCandidates).sortedByDescending { it.third }.take(3)
                    for ((isUnit, idx, _) in top3) {
                        if (isUnit) {
                            val u = newUnits[idx]
                            newUnits[idx] = applyDamageToUnit(u, dmg).copy(
                                stunTimerSec = max(u.stunTimerSec, def.stunDurationSec),
                                hitFlashSec = 0.25f
                            )
                            newVfx.add(LaserBeamVfx(nextVfxId++, u.x, (u.y - 5f).coerceAtLeast(0.5f), u.x, u.y, isElectricArc = true, isPlayer = isPlayerTeam, durationSec = 0.34f))
                            spawnHitFeedback(u.x, u.y, u.isBiological, dmg, true, newVfx, newDecals)
                        } else {
                            val tw = newTowers[idx]
                            val td = (dmg * 0.4f * towerDmgMult).toInt()
                            newTowers[idx] = tw.copy(hp = (tw.hp - td).coerceAtLeast(0), isActive = true, hitFlashSec = 0.25f)
                            newVfx.add(LaserBeamVfx(nextVfxId++, tw.x, (tw.y - 5f).coerceAtLeast(0.5f), tw.x, tw.y, isElectricArc = true, isPlayer = isPlayerTeam, durationSec = 0.34f))
                        }
                    }
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.OTDR_CYAN, "10 kV!"))
                    shake = max(shake, 0.65f)
                    if (playAudio) {
                        soundEngine.play(SoundId.SPELL_LIGHTNING)
                        hapticHelper.heavyImpact()
                    }
                }

                CardId.TRENCH_GRAVEYARD -> {
                    val spawnInt = if (isPlayerTeam && chaosMods.contains(ChaosModifierId.GRAVEYARD_SWARM)) 0.36f else def.periodicSpawnIntervalSec
                    newZones.add(
                        ActiveSpellZone(
                            id = nextVfxId++,
                            cardId = cardId,
                            team = team,
                            x = x,
                            y = y,
                            radius = effectiveRadius,
                            durationSec = def.lifetimeSec,
                            spawnIntervalSec = spawnInt,
                            spawnTimerSec = 0.2f,
                            targetLevel = level
                        )
                    )
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.ATTENUATION_PURPLE, "УЗК-ЗОВ!"))
                    if (playAudio) soundEngine.play(SoundId.CARD_DEPLOY)
                }

                CardId.BARBARIAN_BARREL_VAN -> {
                    val rollSpeed = def.speedUnitsPerSec.coerceAtLeast(4.2f)
                    val velY = if (isPlayerTeam) -rollSpeed else rollSpeed
                    newZones.add(
                        ActiveSpellZone(
                            id = nextVfxId++,
                            cardId = cardId,
                            team = team,
                            x = x,
                            y = y,
                            radius = effectiveRadius,
                            durationSec = 1.6f,
                            velocityY = velY,
                            damagePerTick = dmg,
                            targetLevel = level
                        )
                    )
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "БОЧКА-ЛОМ!"))
                    if (playAudio) soundEngine.play(SoundId.SPELL_LOG)
                }

                CardId.ROYAL_SHIELD_DOME -> {
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == team && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            newUnits[i] = u.copy(shieldHp = u.shieldHp + 180)
                        }
                    }
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.OTDR_CYAN, "ЩИТ +180!"))
                    if (playAudio) soundEngine.play(SoundId.SPELL_HEAL)
                }

                CardId.VOID_ATTENUATOR -> {
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            newUnits[i] = applyDamageToUnit(u, dmg).copy(stunTimerSec = max(u.stunTimerSec, 0.45f), hitFlashSec = 0.25f)
                        }
                    }
                    for (i in newTowers.indices) {
                        val t = newTowers[i]
                        if (t.team == enemyTeam && !t.isDestroyed && hypot(t.x - x, t.y - y) <= effectiveRadius + 0.9f) {
                            newTowers[i] = t.copy(hp = (t.hp - (dmg * 0.45f * towerDmgMult).toInt()).coerceAtLeast(0), isActive = true, hitFlashSec = 0.2f)
                        }
                    }
                    newZones.add(ActiveSpellZone(nextVfxId++, cardId, team, x, y, effectiveRadius, durationSec = 2.0f, damagePerTick = 42))
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.ATTENUATION_PURPLE, "VOID!"))
                    if (playAudio) soundEngine.play(SoundId.SPELL_LIGHTNING)
                }

                CardId.GOBLIN_CURSE_BUG -> {
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            newUnits[i] = applyDamageToUnit(u, dmg).copy(poisonTimerSec = max(u.poisonTimerSec, 3.0f), hitFlashSec = 0.16f)
                        }
                    }
                    newZones.add(ActiveSpellZone(nextVfxId++, cardId, team, x, y, effectiveRadius, durationSec = 4.2f, spawnIntervalSec = 1.4f, spawnTimerSec = 0.4f, targetLevel = level))
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.POISON_GREEN, "ВИРУС!"))
                    if (playAudio) soundEngine.play(SoundId.OTDR_BEEP)
                }

                CardId.THERMAL_SMOKE -> {
                    newZones.add(ActiveSpellZone(nextVfxId++, cardId, team, x, y, effectiveRadius, durationSec = 4.5f, damagePerTick = 22))
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.TORNADO_SLATE, "ДЫМ!"))
                    if (playAudio) soundEngine.play(SoundId.SPELL_TORNADO)
                }

                CardId.OPTIC_PRISM -> {
                    newZones.add(ActiveSpellZone(nextVfxId++, cardId, team, x, y, effectiveRadius, durationSec = 5.0f))
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, RingColorKind.CHAOS_VIOLET, "ПРИЗМА!"))
                    if (playAudio) soundEngine.play(SoundId.SPELL_RAGE)
                }

                else -> {
                    // Instant AoE damage spells: OTDR_PULSE, ATTENUATION_SPELL, NAIL_VOLLEY_ARROWS, ROCKET_SPLICE, SNOWBALL_FOAM
                    val freezeExtras = if (cardId == CardId.SNOWBALL_FOAM) {
                        1.6f + if (isPlayerTeam && chaosMods.contains(ChaosModifierId.FREEZE_PERMAFROST)) 2.0f else 0f
                    } else 0f
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                            var pushedX = u.x
                            var pushedY = u.y
                            if (def.knockbackUnits > 0f && !u.isBuilding) {
                                val dx = u.x - x
                                val dy = u.y - y
                                val d = hypot(dx, dy).coerceAtLeast(0.1f)
                                pushedX = (u.x + (dx / d) * def.knockbackUnits).coerceIn(1f, ARENA_WIDTH - 1f)
                                pushedY = (u.y + (dy / d) * def.knockbackUnits).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
                            }
                            newUnits[i] = applyDamageToUnit(u, dmg).copy(
                                x = pushedX,
                                y = pushedY,
                                stunTimerSec = max(u.stunTimerSec, def.stunDurationSec),
                                freezeTimerSec = max(u.freezeTimerSec, freezeExtras),
                                hitFlashSec = 0.22f
                            )
                            spawnHitFeedback(pushedX, pushedY, u.isBiological, dmg, isCrit = true, newVfx, newDecals)
                        }
                    }
                    val towerMult = if (cardId == CardId.ROCKET_SPLICE) 0.45f else 0.35f
                    val towerDmg = (dmg * towerMult * towerDmgMult).toInt()
                    for (i in newTowers.indices) {
                        val t = newTowers[i]
                        if (t.team == enemyTeam && !t.isDestroyed && hypot(t.x - x, t.y - y) <= effectiveRadius + 1.0f) {
                            newTowers[i] = t.copy(
                                hp = (t.hp - towerDmg).coerceAtLeast(0),
                                isActive = true,
                                hitFlashSec = 0.2f
                            )
                        }
                    }

                    // OTDR_TOXIC_BLAST Chaos modifier drops persistent poison zone!
                    if (isPlayerTeam && chaosMods.contains(ChaosModifierId.OTDR_TOXIC_BLAST) &&
                        (cardId == CardId.OTDR_PULSE || cardId == CardId.ROCKET_SPLICE)
                    ) {
                        newZones.add(
                            ActiveSpellZone(
                                id = nextVfxId++,
                                cardId = CardId.EPOXY_POISON,
                                team = team,
                                x = x,
                                y = y,
                                radius = effectiveRadius,
                                durationSec = 4.5f,
                                damagePerTick = 28
                            )
                        )
                    }

                    val colorKind = when (cardId) {
                        CardId.OTDR_PULSE -> RingColorKind.OTDR_CYAN
                        CardId.NAIL_VOLLEY_ARROWS -> RingColorKind.BRUCE_BARK_GOLD
                        CardId.ROCKET_SPLICE -> RingColorKind.TOWER_BOOM
                        CardId.SNOWBALL_FOAM -> RingColorKind.ICE_BLUE
                        else -> RingColorKind.ATTENUATION_PURPLE
                    }
                    val label = when (cardId) {
                        CardId.OTDR_PULSE -> "OTDR!"
                        CardId.NAIL_VOLLEY_ARROWS -> "ДЮБЕЛИ!"
                        CardId.ROCKET_SPLICE -> "РАКЕТА!"
                        CardId.SNOWBALL_FOAM -> "ПЕНА!"
                        else -> "-30 dB"
                    }
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, effectiveRadius, colorKind, label))
                    emitExplosionBurst(newVfx, x, y, small = cardId == CardId.ATTENUATION_SPELL || cardId == CardId.SNOWBALL_FOAM)
                    shake = max(shake, if (cardId == CardId.ROCKET_SPLICE) 0.95f else if (cardId == CardId.OTDR_PULSE) 0.72f else 0.38f)
                    if (playAudio) {
                        val sfx = when (cardId) {
                            CardId.ROCKET_SPLICE -> SoundId.SPELL_ROCKET
                            CardId.NAIL_VOLLEY_ARROWS -> SoundId.SPELL_ARROWS
                            CardId.OTDR_PULSE -> SoundId.EXPLOSION_BLAST
                            else -> SoundId.OTDR_BEEP
                        }
                        soundEngine.play(sfx)
                        hapticHelper.doublePulse()
                    }
                }
            }
        } else {
            // TROOP or BUILDING Deployment
            var count = def.spawnCount.coerceAtLeast(1)
            if (isPlayerTeam && cardId == CardId.BRUCE && chaosMods.contains(ChaosModifierId.BRUCE_DOUBLE_PACK)) {
                count *= 2
            }
            if (isPlayerTeam && (cardId == CardId.DRONE_MINI || cardId == CardId.AIR_DRONES_PACK) &&
                chaosMods.contains(ChaosModifierId.DRONE_KAMIKAZE)
            ) {
                count += 1
            }

            for (k in 0 until count) {
                val angleOffsetX = when (count) {
                    1 -> 0f
                    else -> (k - (count - 1) / 2f) * 1.1f
                }
                val angleOffsetY = if (count > 1 && k % 2 == 1) 0.55f else 0f
                val sx = (x + angleOffsetX).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
                val sy = (y + angleOffsetY).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
                newUnits.add(buildUnit(def, team, level, sx, sy, chaosMods))
            }

            // Mega Excavator / Electro Wizard / Chaos Global Spawn Zap AoE impact on deploy!
            val hasSpawnImpact = cardId == CardId.MEGA_EXCAVATOR ||
                cardId == CardId.ELECTRO_WIZARD_TECH ||
                (isPlayerTeam && chaosMods.contains(ChaosModifierId.GLOBAL_SPAWN_ZAP))
            if (hasSpawnImpact) {
                val enemyTeam = if (isPlayerTeam) Team.BOT else Team.PLAYER
                val impactDmg = if (cardId == CardId.MEGA_EXCAVATOR) (def.scaledDamage(level) * 1.4f).toInt() else 115
                val impactRad = 2.4f
                for (i in newUnits.indices) {
                    val eu = newUnits[i]
                    if (eu.team == enemyTeam && hypot(eu.x - x, eu.y - y) <= impactRad) {
                        newUnits[i] = applyDamageToUnit(eu, impactDmg).copy(
                            stunTimerSec = max(eu.stunTimerSec, 0.5f),
                            hitFlashSec = 0.2f
                        )
                    }
                }
                newVfx.add(RingExplosionVfx(nextVfxId++, x, y, impactRad, RingColorKind.OTDR_CYAN, if (cardId == CardId.MEGA_EXCAVATOR) "SLAM!" else "ZAP!"))
            }

            if (playAudio) {
                if (cardId == CardId.BRUCE) {
                    soundEngine.play(SoundId.BRUCE_BARK)
                    hapticHelper.doublePulse()
                    newVfx.add(RingExplosionVfx(nextVfxId++, x, y, 1.5f, RingColorKind.BRUCE_BARK_GOLD, L10n.t(state.language, "ГАВ-ГАВ!", "BAU-BAU!")))
                } else {
                    soundEngine.play(SoundId.CARD_DEPLOY)
                    hapticHelper.lightTap()
                }
            }
        }

        return state.copy(
            playerDbm = (state.playerDbm + bonusDbm).coerceAtMost(10f),
            units = newUnits,
            towers = newTowers,
            spellZones = newZones,
            vfxList = newVfx,
            bloodDecals = newDecals,
            screenShakeIntensity = shake
        )
    }

    private fun buildUnit(
        def: CardDefinition,
        team: Team,
        level: Int,
        x: Float,
        y: Float,
        chaosMods: Set<ChaosModifierId>
    ): ActiveUnit {
        val isPlayer = team == Team.PLAYER
        val heroSynergyMult = if (
            isPlayer &&
            def.linkedHero != null &&
            (progress.selectedBrigadier == def.linkedHero || progress.partnerBrigadier == def.linkedHero)
        ) 1.12f else 1f

        var hpMult = heroSynergyMult
        var dmgMult = heroSynergyMult
        var speedMult = 1f
        var splashMult = 1f
        var extraShield = 0
        var deathExpDmg = if (def.deathExplosionDamage > 0) {
            (def.scaledDamage(level) * (def.deathExplosionDamage.toFloat() / def.baseDamage.coerceAtLeast(1))).toInt()
        } else 0
        var deathExpRad = def.deathExplosionRadius

        if (isPlayer && chaosMods.isNotEmpty()) {
            if (chaosMods.contains(ChaosModifierId.BRUCE_DOUBLE_PACK) && def.id == CardId.BRUCE) {
                dmgMult *= 1.40f
            }
            if (chaosMods.contains(ChaosModifierId.UZK_BOMB_VEST) && (def.id == CardId.UZK_CREW || def.id == CardId.CABLE_SWARM)) {
                deathExpDmg = max(deathExpDmg, 150)
                deathExpRad = max(deathExpRad, 2.1f)
            }
            if (chaosMods.contains(ChaosModifierId.WELDER_CHAIN_ARC) && (def.id == CardId.SUMITOMO_WELDER || def.id == CardId.ELECTRO_WIZARD_TECH)) {
                splashMult = 1.8f
            }
            if (chaosMods.contains(ChaosModifierId.BOSCH_TITAN) && (def.id == CardId.BOSCH_HAMMER || def.id == CardId.MEGA_EXCAVATOR || def.id == CardId.EXCAVATOR_GOLEM)) {
                hpMult *= 1.55f
                speedMult *= 1.35f
            }
            if (chaosMods.contains(ChaosModifierId.DRONE_KAMIKAZE) && (def.id == CardId.DRONE_MINI || def.id == CardId.AIR_DRONES_PACK)) {
                deathExpDmg = max(deathExpDmg, 145)
                deathExpRad = max(deathExpRad, 2.0f)
            }
            if (chaosMods.contains(ChaosModifierId.HERO_OVERCHARGE) && def.linkedHero != null) {
                dmgMult *= 1.30f
                extraShield += 320
            }
            if (chaosMods.contains(ChaosModifierId.GLOBAL_SHIELD_WALL)) {
                extraShield += 220
            }
        }

        // Purchased gameplay mods are limited to solo missions; multiplayer remains deterministic.
        if (isPlayer && mode == BattleMode.MISSION && !isOnlineCoop && coopLobbyId == null && duelOpponentNameOverride == null) {
            when (progress.cards[def.id]?.activeMod) {
                CardMod.ARMOR -> hpMult *= 1.12f
                CardMod.TURBO -> speedMult *= 1.10f
                CardMod.POWER -> dmgMult *= 1.08f
                null -> Unit
            }
        }
        val hp = (def.scaledHp(level) * hpMult).toInt()
        val dmg = (def.scaledDamage(level) * dmgMult).toInt()
        val shield = (def.scaledShieldHp(level) * heroSynergyMult).toInt() + extraShield

        return ActiveUnit(
            uid = nextUid++,
            cardId = def.id,
            team = team,
            level = level,
            x = x,
            y = y,
            hp = hp,
            maxHp = hp,
            damage = dmg,
            attackSpeedSec = def.attackSpeedSec,
            speedUnitsPerSec = def.speedUnitsPerSec * speedMult,
            rangeUnits = def.rangeUnits,
            splashRadius = def.splashRadius * splashMult,
            isFlying = def.isFlying,
            canJumpTrench = def.canJumpTrench,
            isBuilding = def.type == CardType.BUILDING,
            buildingsOnly = def.targetRule == TargetRule.BUILDINGS_ONLY,
            canHitAir = def.targetRule == TargetRule.AIR_AND_GROUND,
            isBiological = def.isBiological,
            stunDurationOnDashSec = def.stunDurationSec,
            chargeMultiplier = def.chargeMultiplier,
            dbmBoostFactor = def.dbmBoostFactor,
            deathSpawnId = def.deathSpawnId,
            deathSpawnCount = def.deathSpawnCount,
            lifetimeRemainingSec = def.lifetimeSec,
            maxLifetimeSec = def.lifetimeSec,
            facingUp = isPlayer,
            shieldHp = shield,
            deathExplosionDamage = deathExpDmg,
            deathExplosionRadius = deathExpRad,
            periodicSpawnId = def.periodicSpawnId,
            periodicSpawnIntervalSec = def.periodicSpawnIntervalSec,
            periodicSpawnTimerSec = if (def.id == CardId.RICK_MORTY) 9f else if (def.periodicSpawnIntervalSec > 0f) 2.2f else 0f
        )
    }

    private fun findBestEnemyUnitIndex(
        u: ActiveUnit,
        units: List<ActiveUnit>,
        enemyTeam: Team
    ): Int? {
        if (u.buildingsOnly) {
            var bestIdx: Int? = null
            var bestDist = Float.MAX_VALUE
            for (j in units.indices) {
                val cand = units[j]
                if (cand.team == enemyTeam && cand.hp > 0 && cand.isBuilding) {
                    val d = hypot(cand.x - u.x, cand.y - u.y)
                    if (d < bestDist) {
                        bestDist = d
                        bestIdx = j
                    }
                }
            }
            return bestIdx
        }

        var bestIdx: Int? = null
        var bestDist = Float.MAX_VALUE
        for (j in units.indices) {
            val cand = units[j]
            if (cand.team == enemyTeam && cand.hp > 0) {
                if (cand.isFlying && !u.canHitAir) continue
                val d = hypot(cand.x - u.x, cand.y - u.y)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = j
                }
            }
        }
        return bestIdx
    }

    private fun findBestEnemyTowerIndex(
        u: ActiveUnit,
        towers: List<ArenaTower>,
        enemyTeam: Team
    ): Int? {
        var bestIdx: Int? = null
        var bestDist = Float.MAX_VALUE
        for (j in towers.indices) {
            val t = towers[j]
            if (t.team == enemyTeam && !t.isDestroyed) {
                val d = hypot(t.x - u.x, t.y - u.y)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = j
                }
            }
        }
        return bestIdx
    }
}
