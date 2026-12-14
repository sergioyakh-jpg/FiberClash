package com.example.battle

import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.ArenaCatalog
import com.example.model.ArenaId
import com.example.model.BattleMode
import com.example.model.BrigadierId
import com.example.model.CardCatalog
import com.example.model.CardId
import com.example.model.ChaosModifierCatalog
import com.example.model.ChaosModifierId
import com.example.model.ChaosRuleVariant
import com.example.model.HeroSynergyCatalog
import com.example.model.L10n
import com.example.model.MissionDefinition
import com.example.model.PlayerProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.random.Random

/**
 * UnityRoyale-Public inspired GameManager / BattleEngine orchestrator.
 * Coordinates CardDeckManager, SpellManager, ProjectileSystem, PlaceableThinkingSystem, and AIBrain.
 */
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

    private val rng = Random(System.currentTimeMillis())
    private val ids = BattleIdAllocator(rng)
    private val cardManager = CardDeckManager(
        progress = progress,
        mode = mode,
        coopLobbyId = coopLobbyId,
        duelOpponentNameOverride = duelOpponentNameOverride,
        isOnlineCoop = isOnlineCoop,
        soundEngine = soundEngine,
        hapticHelper = hapticHelper,
        ids = ids,
        rng = rng
    )
    private val spellManager = SpellManager(progress, soundEngine, hapticHelper, ids, rng)
    private val projectileSystem = ProjectileSystem(soundEngine, hapticHelper, ids)
    private val placeableSystem = PlaceableThinkingSystem(progress, soundEngine, hapticHelper, ids, projectileSystem, rng)
    private val aiBrain = AIBrain(
        progress = progress,
        mode = mode,
        mission = mission,
        coopTeammates = coopTeammates,
        isOnlineCoop = isOnlineCoop,
        isCoopHost = isCoopHost,
        soundEngine = soundEngine,
        hapticHelper = hapticHelper,
        ids = ids,
        onCoopHostBotDeployed = onCoopHostBotDeployed,
        rng = rng
    )

    private var samuraiHarakiriTimer = -1f
    private var chaosChoiceTimerSec = 2.2f
    private var chaosRoundsCompleted = 0
    private var chaosBarrageTimerSec = 9.0f

    private val opponentPool = listOf(
        "FibraMaster_RM", "Splicer_MI", "OTDR_Hunter", "CableKing_TO", "Marco_FTTH", "NodeRunner99"
    )

    private val _state = MutableStateFlow(createInitialState())
    val state: StateFlow<BattleState> = _state.asStateFlow()

    private fun createInitialState(): BattleState {
        val (initialHand, next) = cardManager.initPlayerDeck()
        aiBrain.initAiDecks()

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
                cardManager.buildUnit(CardCatalog.get(CardId.SUSHI_MAKI_IMP), Team.BOT, progress.masterLevel, LEFT_BRIDGE_X, 9.4f, emptySet()),
                cardManager.buildUnit(CardCatalog.get(CardId.WASABI_SAMURAI), Team.BOT, progress.masterLevel, RIGHT_BRIDGE_X, 9.4f, emptySet())
            )
            mission != null -> listOf(
                cardManager.buildUnit(CardCatalog.get(CardId.UZK_CREW), Team.BOT, progress.masterLevel, LEFT_BRIDGE_X, 9.2f, emptySet()),
                cardManager.buildUnit(CardCatalog.get(CardId.UZK_CREW), Team.BOT, progress.masterLevel, RIGHT_BRIDGE_X, 9.2f, emptySet())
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

    fun applyRemoteDuelCardPlay(cardId: CardId, normX: Float, normY: Float) {
        val cur = _state.value
        if (cur.matchSummary != null) return
        val mirroredX = ((1f - normX.coerceIn(0.05f, 0.95f)) * ARENA_WIDTH).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
        val mirroredY = ((1f - normY.coerceIn(0.05f, 0.95f)) * ARENA_HEIGHT).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
        val def = CardCatalog.get(cardId)
        val updated = cardManager.spawnCardEffect(cur, cardId, Team.BOT, progress.masterLevel, mirroredX, mirroredY, true, spellManager)
        _state.value = updated.copy(bannerMessage = "${cur.opponentName}: ${def.shortName}", bannerTimerSec = 1.4f)
    }

    fun applyRemoteAllyCardPlay(allyName: String, cardId: CardId, normX: Float, normY: Float) {
        val cur = _state.value
        if (cur.matchSummary != null) return
        val sx = (normX.coerceIn(0.05f, 0.95f) * ARENA_WIDTH).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
        val sy = (normY.coerceIn(0.05f, 0.95f) * ARENA_HEIGHT).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
        val def = CardCatalog.get(cardId)
        val updated = cardManager.spawnCardEffect(cur, cardId, Team.PLAYER, progress.masterLevel, sx, sy, true, spellManager)
        _state.value = updated.copy(bannerMessage = "$allyName: ${def.shortName}", bannerTimerSec = 1.4f)
    }

    fun applyRemoteAllySuperpower(allyName: String) {
        val cur = _state.value
        if (cur.matchSummary != null) return
        val newUnits = cur.units.map { u ->
            if (u.team == Team.PLAYER) u.copy(shieldHp = u.shieldHp + 180, hasteTimerSec = max(u.hasteTimerSec, 3.0f)) else u
        }
        val newVfx = cur.vfxList.toMutableList()
        newVfx.add(RingExplosionVfx(ids.nextVfxId(), 9.0f, 18.0f, 4.2f, RingColorKind.OTDR_CYAN, "$allyName УЛЬТА!"))
        soundEngine.play(SoundId.EXPLOSION_BLAST)
        _state.value = cur.copy(
            units = newUnits,
            vfxList = newVfx,
            bannerMessage = L10n.t(cur.language, "$allyName применил суперспособность!", "$allyName attiva superpotere!"),
            bannerTimerSec = 1.8f
        )
    }

    fun applyRemoteEnemyCardPlay(cardId: CardId, normX: Float, normY: Float, level: Int) {
        val cur = _state.value
        if (cur.matchSummary != null) return
        val sx = (normX.coerceIn(0.05f, 0.95f) * ARENA_WIDTH).coerceIn(1.0f, ARENA_WIDTH - 1.0f)
        val sy = (normY.coerceIn(0.05f, 0.95f) * ARENA_HEIGHT).coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
        _state.value = cardManager.spawnCardEffect(cur, cardId, Team.BOT, level.coerceIn(1, 16), sx, sy, false, spellManager)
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
        val idsOrdered = listOf("p_roe_l", "p_roe_r", "p_arlo", "b_roe_l", "b_roe_r", "b_arlo")
        val updatedTowers = cur.towers.map { t ->
            val idx = idsOrdered.indexOf(t.id)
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

        newVfx.add(RingExplosionVfx(ids.nextVfxId(), 9.0f, 15.0f, 5.5f, RingColorKind.CHAOS_VIOLET, chosen.badgeTag))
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
                        if (u.team == Team.PLAYER) newUnits[i] = u.copy(shieldHp = u.shieldHp + (240 * powerScale).toInt())
                    }
                    newVfx.add(RingExplosionVfx(ids.nextVfxId(), 9.0f, 20.0f, 4.5f, RingColorKind.OTDR_CYAN, b.localizedPowerName(lang)))
                }
                BrigadierId.MARCO -> {
                    val targets = newUnits.filter { it.team == Team.BOT && it.hp > 0 }.take(3)
                    val dmg = (340 * powerScale).toInt()
                    for (t in targets) {
                        val idx = newUnits.indexOfFirst { it.uid == t.uid }
                        if (idx >= 0) {
                            newUnits[idx] = t.copy(hp = (t.hp - dmg).coerceAtLeast(0), hitFlashSec = 0.25f)
                            newVfx.add(LaserBeamVfx(ids.nextVfxId(), 9.0f, 25.0f, t.x, t.y, isElectricArc = false, isPlayer = true, durationSec = 0.35f))
                            BattleVfxHelper.spawnHitFeedback(ids, t.x, t.y, t.isBiological, dmg, true, newVfx, newDecals)
                        }
                    }
                    if (targets.isEmpty()) {
                        val bt = newTowers.indexOfFirst { it.team == Team.BOT && !it.isDestroyed }
                        if (bt >= 0) {
                            val tw = newTowers[bt]
                            newTowers[bt] = tw.copy(hp = (tw.hp - dmg).coerceAtLeast(0), hitFlashSec = 0.25f, isActive = true)
                            newVfx.add(LaserBeamVfx(ids.nextVfxId(), 9.0f, 25.0f, tw.x, tw.y, isElectricArc = false, isPlayer = true, durationSec = 0.35f))
                        }
                    }
                }
                BrigadierId.GIUSEPPE -> {
                    extraDbm += 4.0f * powerScale
                    val uzkDef = CardCatalog.get(CardId.UZK_CREW)
                    repeat(3) { k ->
                        newUnits.add(cardManager.buildUnit(uzkDef, Team.PLAYER, progress.masterLevel, 7.2f + k * 1.8f, 18.5f, cur.activeChaosModifiers))
                    }
                    newVfx.add(RingExplosionVfx(ids.nextVfxId(), 9.0f, 18.5f, 2.5f, RingColorKind.BRUCE_BARK_GOLD, "+4 dBm!"))
                }
                BrigadierId.ELENA -> {
                    val dmg = (420 * powerScale).toInt()
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == Team.BOT && u.y <= 15.5f) {
                            newUnits[i] = u.copy(hp = (u.hp - dmg).coerceAtLeast(0), stunTimerSec = max(u.stunTimerSec, 1.4f), targetUid = null, targetTowerId = null, hitFlashSec = 0.25f)
                            BattleVfxHelper.spawnHitFeedback(ids, u.x, u.y, u.isBiological, dmg, true, newVfx, newDecals)
                        }
                    }
                    newVfx.add(RingExplosionVfx(ids.nextVfxId(), 9.0f, 9.0f, 5.5f, RingColorKind.OTDR_CYAN, "OTDR MAX!"))
                    BattleVfxHelper.emitExplosionBurst(ids, newVfx, 9.0f, 9.0f, small = false, countScale = 2)
                }
                BrigadierId.ALEX -> {
                    for (i in newTowers.indices) {
                        val tw = newTowers[i]
                        if (tw.team == Team.PLAYER && !tw.isDestroyed) {
                            newTowers[i] = tw.copy(hp = (tw.hp + (320 * powerScale).toInt()).coerceAtMost(tw.maxHp))
                        }
                    }
                    newUnits.add(cardManager.buildUnit(CardCatalog.get(CardId.DEAD_END_CLOSURE), Team.PLAYER, progress.masterLevel, 9.0f, 18.5f, cur.activeChaosModifiers))
                    newVfx.add(RingExplosionVfx(ids.nextVfxId(), 9.0f, 22.0f, 3.2f, RingColorKind.BOSCH_SHOCK, "+HP!"))
                }
                BrigadierId.TONY -> {
                    for (i in newUnits.indices) {
                        val u = newUnits[i]
                        if (u.team == Team.PLAYER) newUnits[i] = u.copy(hasteTimerSec = 5.5f)
                    }
                    newVfx.add(RingExplosionVfx(ids.nextVfxId(), 9.0f, 16.0f, 4.2f, RingColorKind.OTDR_CYAN, "380V!"))
                    BattleVfxHelper.emitParticles(ids, newVfx, 9.0f, 16.0f, ParticleKind.ELECTRIC_SPARK, 18, 5.0f)
                }
                BrigadierId.VIKTOR -> {
                    val targetIdx = newUnits.indices.filter { newUnits[it].team == Team.BOT && newUnits[it].hp > 0 }.maxByOrNull { newUnits[it].hp }
                    val dmg = (680 * powerScale).toInt()
                    if (targetIdx != null) {
                        val u = newUnits[targetIdx]
                        newUnits[targetIdx] = u.copy(hp = (u.hp - dmg).coerceAtLeast(0), hitFlashSec = 0.25f)
                        newVfx.add(LaserBeamVfx(ids.nextVfxId(), 9.0f, 26.0f, u.x, u.y, isElectricArc = true, isPlayer = true, durationSec = 0.36f))
                        BattleVfxHelper.spawnHitFeedback(ids, u.x, u.y, u.isBiological, dmg, true, newVfx, newDecals)
                    } else {
                        val bt = newTowers.indexOfFirst { it.team == Team.BOT && !it.isDestroyed }
                        if (bt >= 0) {
                            val tw = newTowers[bt]
                            newTowers[bt] = tw.copy(hp = (tw.hp - dmg / 2).coerceAtLeast(0), hitFlashSec = 0.25f, isActive = true)
                            newVfx.add(LaserBeamVfx(ids.nextVfxId(), 9.0f, 26.0f, tw.x, tw.y, isElectricArc = true, isPlayer = true, durationSec = 0.36f))
                        }
                    }
                }
                BrigadierId.BRUCE_PRO -> {
                    val bruceDef = CardCatalog.get(CardId.BRUCE)
                    newUnits.add(cardManager.buildUnit(bruceDef, Team.PLAYER, progress.masterLevel, LEFT_BRIDGE_X, 16.2f, cur.activeChaosModifiers).copy(shieldHp = 180))
                    newUnits.add(cardManager.buildUnit(bruceDef, Team.PLAYER, progress.masterLevel, RIGHT_BRIDGE_X, 16.2f, cur.activeChaosModifiers).copy(shieldHp = 180))
                    newVfx.add(RingExplosionVfx(ids.nextVfxId(), LEFT_BRIDGE_X, 16.2f, 2.0f, RingColorKind.BRUCE_BARK_GOLD, "ГАВ!"))
                    newVfx.add(RingExplosionVfx(ids.nextVfxId(), RIGHT_BRIDGE_X, 16.2f, 2.0f, RingColorKind.BRUCE_BARK_GOLD, "ГАВ!"))
                }
            }
        }

        applyHeroPower(hero, 1.0f)
        if (partner != null) applyHeroPower(partner, 0.65f)

        soundEngine.play(SoundId.EXPLOSION_BLAST)
        hapticHelper.heavyImpact()

        val comboBanner = if (partner != null) HeroSynergyCatalog.comboTitle(hero, partner, lang) else hero.localizedPowerName(lang)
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

    fun canPlayerDeployAt(cardId: CardId, x: Float, y: Float): Boolean =
        cardManager.canPlayerDeployAt(_state.value, cardId, x, y)

    fun deploySelectedAt(x: Float, y: Float, slotOverride: Int? = null): Boolean {
        val cur = _state.value
        if (cur.matchSummary != null || cur.pendingChaosChoice != null) return false
        val slotIdx = slotOverride ?: cur.selectedSlotIndex ?: return false
        val cardId = cur.hand.getOrNull(slotIdx) ?: return false

        val clampedX = x.coerceIn(1.0f, ARENA_WIDTH - 1.0f)
        val clampedY = y.coerceIn(1.5f, ARENA_HEIGHT - 1.5f)
        if (!canPlayerDeployAt(cardId, clampedX, clampedY)) return false

        val (cycledState, resolvedCardId, resolvedLevel) = cardManager.cycleAndResolveCard(cur, slotIdx) ?: return false
        var updated = cycledState

        if (mode == BattleMode.TUTORIAL) {
            if (cur.tutorialStep == 0 && cardId == CardId.BRUCE) {
                val drone = cardManager.buildUnit(CardCatalog.get(CardId.DRONE_MINI), Team.BOT, 1, LEFT_BRIDGE_X, 9.8f, emptySet())
                updated = updated.copy(tutorialStep = 1, units = updated.units + drone)
            } else if (cur.tutorialStep == 1 && (cardId == CardId.OTDR_PULSE || cardId == CardId.SUMITOMO_WELDER)) {
                updated = updated.copy(tutorialStep = 2)
            }
        }

        updated = cardManager.spawnCardEffect(updated, resolvedCardId, Team.PLAYER, resolvedLevel, clampedX, clampedY, true, spellManager)
        _state.value = updated
        onLocalCardDeployed?.invoke(resolvedCardId, clampedX, clampedY)
        return true
    }

    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0f, 0.05f)
        var cur = _state.value
        if (cur.matchSummary != null || cur.pendingChaosChoice != null) return

        val lang = cur.language

        // Samurai Ceremonial Defeat Animation (2.0s before Victory summary + 3 chests)
        if (samuraiHarakiriTimer >= 0f) {
            stepSamuraiHarakiri(cur, dt)
            return
        }

        // C.H.A.O.S. Mode pause check
        if (mode == BattleMode.CHAOS_MODE && chaosRoundsCompleted < 5) {
            chaosChoiceTimerSec -= dt
            if (chaosChoiceTimerSec <= 0f) {
                chaosRoundsCompleted++
                chaosChoiceTimerSec = 22.0f
                val deckCards = (cur.hand + cur.nextCard).distinct()
                val (optA, optB) = ChaosModifierCatalog.rollTwoChoices(deckCards, cur.activeChaosModifiers, rng)
                _state.value = cur.copy(pendingChaosChoice = ChaosModifierOffer(optA, optB, chaosRoundsCompleted))
                return
            }
        }

        // Chaos Global Mega Barrage
        if (cur.activeChaosModifiers.contains(ChaosModifierId.GLOBAL_MEGA_BARRAGE)) {
            chaosBarrageTimerSec -= dt
            if (chaosBarrageTimerSec <= 0f) {
                chaosBarrageTimerSec = 9.0f
                val enemyTarget = cur.units.firstOrNull { it.team == Team.BOT && it.hp > 0 }
                val bx = enemyTarget?.x ?: if (rng.nextBoolean()) LEFT_BRIDGE_X else RIGHT_BRIDGE_X
                val by = enemyTarget?.y ?: 7.0f
                cur = cardManager.spawnCardEffect(cur, CardId.NAIL_VOLLEY_ARROWS, Team.PLAYER, progress.masterLevel, bx, by, true, spellManager)
            }
        }

        cur = stepClockAndDbm(cur, dt)
        cur = aiBrain.stepDirectors(cur, dt, cardManager, spellManager)

        val unitsList = cur.units.toMutableList()
        val towersList = cur.towers.toMutableList()
        val projectilesList = cur.projectiles.toMutableList()
        val decalsList = cur.bloodDecals.mapNotNull { d ->
            val nextAge = d.ageSec + dt
            if (nextAge >= d.maxAgeSec) null else d.copy(ageSec = nextAge)
        }.toMutableList()
        val vfxList = BattleVfxHelper.advanceVfxList(cur.vfxList, dt)

        val newlySpawnedUnits = mutableListOf<ActiveUnit>()
        val chaosMods = cur.activeChaosModifiers
        val towerDmgMultPlayer = if (chaosMods.contains(ChaosModifierId.GLOBAL_TOWER_SHREDDER)) 1.45f else 1f
        var nextShake = cur.screenShakeIntensity

        val (activeZones, zoneShake) = spellManager.stepSpellZones(
            spellZones = cur.spellZones,
            dt = dt,
            unitsList = unitsList,
            towersList = towersList,
            newlySpawnedUnits = newlySpawnedUnits,
            vfxList = vfxList,
            decalsList = decalsList,
            chaosMods = chaosMods,
            towerDmgMultPlayer = towerDmgMultPlayer,
            cardManager = cardManager,
            currentShake = nextShake
        )
        nextShake = zoneShake

        val (activeProjectiles, projShake) = projectileSystem.stepProjectiles(
            projectiles = projectilesList,
            dt = dt,
            unitsList = unitsList,
            towersList = towersList,
            vfxList = vfxList,
            decalsList = decalsList,
            chaosMods = chaosMods,
            towerDmgMultPlayer = towerDmgMultPlayer,
            currentShake = nextShake
        )
        nextShake = projShake

        val speedScale = if (mode == BattleMode.SPEED_SPLICE) 1.18f else if (mode == BattleMode.RAGE_ARENA) 1.35f else 1.0f
        nextShake = placeableSystem.stepUnits(
            dt = dt,
            lang = lang,
            speedScale = speedScale,
            unitsList = unitsList,
            towersList = towersList,
            projectilesOut = activeProjectiles,
            newlySpawnedUnits = newlySpawnedUnits,
            vfxList = vfxList,
            decalsList = decalsList,
            chaosMods = chaosMods,
            towerDmgMultPlayer = towerDmgMultPlayer,
            cardManager = cardManager,
            currentShake = nextShake
        )

        nextShake = placeableSystem.processDeaths(
            lang = lang,
            unitsList = unitsList,
            towersList = towersList,
            newlySpawnedUnits = newlySpawnedUnits,
            vfxList = vfxList,
            decalsList = decalsList,
            chaosMods = chaosMods,
            cardManager = cardManager,
            currentShake = nextShake
        )

        val survivingUnits = unitsList.filter { it.hp > 0 }.toMutableList()
        survivingUnits.addAll(newlySpawnedUnits)

        nextShake = placeableSystem.stepTowers(
            dt = dt,
            lang = lang,
            prevTowers = cur.towers,
            towersList = towersList,
            survivingUnits = survivingUnits,
            projectilesOut = activeProjectiles,
            vfxList = vfxList,
            currentShake = nextShake
        )

        // Sushi Raid restoration & Harakiri trigger + Victory evaluation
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
                val castle = towersList[sCastleIdx]
                if (castle.hp < castle.maxHp) towersList[sCastleIdx] = castle.copy(hp = castle.maxHp)
            }
            if (uLeftDown && uRightDown) {
                if (nextSushiRestores < 3) {
                    nextSushiRestores += 1
                    nextWaveVal = nextSushiRestores + 1
                    val coopScale = if (isOnlineCoop) 1.30f else 1f
                    val newUramakiHp = ((920 + nextSushiRestores * 180) * coopScale).toInt()
                    towersList[uLeftIdx] = towersList[uLeftIdx].copy(hp = newUramakiHp, maxHp = newUramakiHp, hitFlashSec = 0.25f)
                    towersList[uRightIdx] = towersList[uRightIdx].copy(hp = newUramakiHp, maxHp = newUramakiHp, hitFlashSec = 0.25f)
                    vfxList.add(RingExplosionVfx(ids.nextVfxId(), towersList[uLeftIdx].x, towersList[uLeftIdx].y, 2.8f, RingColorKind.BRUCE_BARK_GOLD, "УРАМАКИ!"))
                    vfxList.add(RingExplosionVfx(ids.nextVfxId(), towersList[uRightIdx].x, towersList[uRightIdx].y, 2.8f, RingColorKind.BRUCE_BARK_GOLD, "УРАМАКИ!"))
                    nextBannerMsg = L10n.t(lang, "САМУРАЙ ВОССТАНОВИЛ УРАМАКИ ($nextSushiRestores/3)!", "SAMURAI RIPRISTINA URAMAKI ($nextSushiRestores/3)!")
                    nextBannerSec = 2.8f
                    nextShake = 0.9f
                    soundEngine.play(SoundId.SAMURAI_GONG)
                    hapticHelper.heavyImpact()
                } else if (samuraiHarakiriTimer < 0f) {
                    samuraiHarakiriTimer = 2.0f
                    val castleX = if (sCastleIdx >= 0) towersList[sCastleIdx].x else 9.0f
                    val castleY = if (sCastleIdx >= 0) towersList[sCastleIdx].y else 4.2f
                    vfxList.add(RingExplosionVfx(ids.nextVfxId(), castleX, castleY, 4.5f, RingColorKind.BRUCE_BARK_GOLD, L10n.t(lang, "ХАРАКИРИ! +3 СУНДУКА!", "HARAKIRI! +3 FORZIERI!")))
                    BattleVfxHelper.emitParticles(ids, vfxList, castleX, castleY, ParticleKind.EXPLOSION_FIRE, 18, 4.5f)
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

        val summary = evaluateMatchEnd(cur, towersList, playerCrowns, botCrowns, botArloDown, playerArloDown, botRoeDown)

        _state.value = cur.copy(
            towers = towersList,
            units = survivingUnits.filter { it.hp > 0 },
            projectiles = activeProjectiles,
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

    private fun stepClockAndDbm(cur: BattleState, dt: Float): BattleState {
        val lang = cur.language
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
        if (!cur.isOvertime && isOvertime) {
            bannerMsg = L10n.t(lang, "ОВЕРТАЙМ! x$mult dBm!", "TEMPI SUPPLEMENTARI! x$mult")
            bannerTimer = 2.8f
        } else if (!wasOverdrive && isOverdrive) {
            bannerMsg = L10n.t(lang, "ДВОЙНОЙ dBm x$mult!", "DOPPIO dBm x$mult!")
            bannerTimer = 2.6f
            soundEngine.setBattleOverdrive(true)
        } else if (bannerTimer <= 0f) {
            bannerMsg = null
        }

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

        return cur.copy(
            timeRemainingSec = newTime,
            isOverdrive = isOverdrive,
            overdriveMultiplier = mult,
            isOvertime = isOvertime,
            overtimeSec = overtimeSec,
            playerDbm = (cur.playerDbm + pRegen * dt).coerceAtMost(10f),
            botDbm = (cur.botDbm + bRegen * dt).coerceAtMost(10f),
            allyDbm = if (mode == BattleMode.TWO_V_TWO && !isOnlineCoop) (cur.allyDbm + baseRegenPerSec * dt).coerceAtMost(10f) else cur.allyDbm,
            superpowerCooldownSec = if (cur.isSuperpowerUnlocked) (cur.superpowerCooldownSec - dt).coerceAtLeast(0f) else cur.superpowerCooldownSec,
            bannerMessage = bannerMsg,
            bannerTimerSec = bannerTimer,
            fiberPulsePhase = (cur.fiberPulsePhase + dt * 0.65f) % 1f,
            screenShakeIntensity = (cur.screenShakeIntensity - dt * 2.8f).coerceAtLeast(0f)
        )
    }

    private fun stepSamuraiHarakiri(cur: BattleState, dt: Float) {
        samuraiHarakiriTimer = (samuraiHarakiriTimer - dt).coerceAtLeast(0f)
        val animProg = ((2.0f - samuraiHarakiriTimer) / 2.0f).coerceIn(0f, 1f)
        val remainingVfx = BattleVfxHelper.advanceVfxList(cur.vfxList, dt)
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
    }

    private fun evaluateMatchEnd(
        cur: BattleState,
        towersList: List<ArenaTower>,
        playerCrowns: Int,
        botCrowns: Int,
        botArloDown: Boolean,
        playerArloDown: Boolean,
        botRoeDown: Int
    ): MatchSummary? {
        val isSuddenDeathRule = mode.suddenDeath || cur.isOvertime || cur.chaosVariant == ChaosRuleVariant.SUDDEN_DEATH_CHAOS
        val suddenDeathWin = isSuddenDeathRule && (playerCrowns != botCrowns)
        val tutorialDone = mode == BattleMode.TUTORIAL && (botArloDown || botRoeDown >= 1)

        if (samuraiHarakiriTimer >= 0f || !(botArloDown || playerArloDown || cur.timeRemainingSec <= 0f || suddenDeathWin || tutorialDone)) {
            return null
        }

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
        return MatchSummary(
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
}
