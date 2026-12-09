package com.example.battle

import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.BattleMode
import com.example.model.CardCatalog
import com.example.model.CardId
import com.example.model.CardType
import com.example.model.L10n
import com.example.model.MissionDefinition
import com.example.model.PlayerProgress
import com.example.model.TargetRule
import kotlin.random.Random

/**
 * UnityRoyale-Public inspired AIBrain (CPUState machine):
 * Evaluates board threat per lane, picks reactive spells/defenders/counter-pushes,
 * and drives 2v2 Ally AI, Mission wave progression, and Sushi Raid spawns.
 */
internal class AIBrain(
    private val progress: PlayerProgress,
    private val mode: BattleMode,
    private val mission: MissionDefinition?,
    private val coopTeammates: List<String>,
    private val isOnlineCoop: Boolean,
    private val isCoopHost: Boolean,
    private val soundEngine: SoundEngine,
    private val hapticHelper: HapticHelper,
    private val ids: BattleIdAllocator,
    private val onCoopHostBotDeployed: ((CardId, Float, Float, Int) -> Unit)?,
    private val rng: Random
) {
    private val botQueue: ArrayDeque<CardId> = ArrayDeque()
    private val allyQueue: ArrayDeque<CardId> = ArrayDeque()

    private var botDecisionTimer = if (mode == BattleMode.TUTORIAL) 3.0f else 1.4f
    private var allyDecisionTimer = 2.4f
    private var missionWaveTimer = 18.0f
    private var coopAssistTimer = 11.0f
    private var sushiSpawnTimer = 3.2f

    private val botDeckPool = listOf(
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

    fun initAiDecks() {
        botQueue.clear()
        botQueue.addAll(botDeckPool.shuffled(rng))
        allyQueue.clear()
        allyQueue.addAll(botDeckPool.shuffled(rng).take(8))
    }

    fun stepDirectors(
        curState: BattleState,
        dt: Float,
        cardManager: CardDeckManager,
        spellManager: SpellManager
    ): BattleState {
        var cur = curState
        val lang = cur.language

        // 2v2 Allied Teammate AI (offline 2v2 only)
        if (mode == BattleMode.TWO_V_TWO && !isOnlineCoop) {
            allyDecisionTimer -= dt
            if (allyDecisionTimer <= 0f) {
                cur = runAllyAi(cur, cardManager, spellManager)
                allyDecisionTimer = if (cur.isOverdrive) 1.5f else 2.2f
            }
        }

        // Offline Co-op Teammate Support Wave
        if (!isOnlineCoop && coopTeammates.size > 1 && mission != null) {
            coopAssistTimer -= dt
            if (coopAssistTimer <= 0f) {
                coopAssistTimer = 10.5f
                val mateName = coopTeammates.drop(1).random(rng)
                val assistCard = listOf(CardId.BRUCE, CardId.SUMITOMO_WELDER, CardId.DRONE_MINI, CardId.UZK_CREW).random(rng)
                val spawnX = if (rng.nextBoolean()) BattleEngine.LEFT_BRIDGE_X else BattleEngine.RIGHT_BRIDGE_X
                cur = cardManager.spawnCardEffect(cur, assistCard, Team.PLAYER, progress.masterLevel, spawnX, 17.5f, false, spellManager)
                cur = cur.copy(
                    bannerMessage = L10n.t(lang, "$mateName прислал подмогу!", "$mateName manda rinforzi!"),
                    bannerTimerSec = 1.8f
                )
            }
        }

        // SUSHI MODE: Both Uramaki towers continuously spawn sushi creatures while standing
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
                        val sx = (ut.x + (rng.nextFloat() - 0.5f) * 1.1f).coerceIn(1.5f, BattleEngine.ARENA_WIDTH - 1.5f)
                        val sy = (ut.y + 1.35f).coerceIn(2.0f, BattleEngine.TRENCH_TOP - 0.5f)
                        if (isOnlineCoop && isCoopHost) {
                            onCoopHostBotDeployed?.invoke(sCard, sx, sy, sLvl)
                        }
                        cur = cardManager.spawnCardEffect(cur, sCard, Team.BOT, sLvl, sx, sy, false, spellManager)
                    }
                }
            }
        }

        // Mission Multi-Wave Progression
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
                            Triple(CardId.SHOVEL_KNIGHT, BattleEngine.LEFT_BRIDGE_X, 9.0f),
                            Triple(CardId.ARCHER_LASER, BattleEngine.LEFT_BRIDGE_X - 0.8f, 8.1f),
                            Triple(CardId.SUMITOMO_WELDER, BattleEngine.RIGHT_BRIDGE_X, 8.2f)
                        )
                        for ((cid, sx, sy) in spawns) {
                            waveUnits.add(cardManager.buildUnit(CardCatalog.get(cid), Team.BOT, level, sx, sy, emptySet()))
                            if (isOnlineCoop && isCoopHost) onCoopHostBotDeployed?.invoke(cid, sx, sy, level)
                        }
                    }
                    3 -> {
                        val spawns = listOf(
                            Triple(CardId.VALKYRIE_SAW, BattleEngine.LEFT_BRIDGE_X, 8.6f),
                            Triple(CardId.LASER_DRAGON, BattleEngine.RIGHT_BRIDGE_X, 7.8f),
                            Triple(CardId.CABLE_SWARM, BattleEngine.RIGHT_BRIDGE_X, 8.8f)
                        )
                        for ((cid, sx, sy) in spawns) {
                            waveUnits.add(cardManager.buildUnit(CardCatalog.get(cid), Team.BOT, level, sx, sy, emptySet()))
                            if (isOnlineCoop && isCoopHost) onCoopHostBotDeployed?.invoke(cid, sx, sy, level)
                        }
                    }
                    else -> {
                        val bossUnit = cardManager.buildUnit(
                            CardCatalog.get(CardId.EXCAVATOR_GOLEM),
                            Team.BOT,
                            (level + 2).coerceAtMost(16),
                            9.0f,
                            6.0f,
                            emptySet()
                        ).copy(
                            isBossUnit = true,
                            hp = (2100 * mission.enemyScale).toInt(),
                            maxHp = (2100 * mission.enemyScale).toInt(),
                            damage = (175 * mission.enemyScale).toInt()
                        )
                        waveUnits.add(bossUnit)
                        waveUnits.add(cardManager.buildUnit(CardCatalog.get(CardId.PNEUMATIC_PRINCE), Team.BOT, level, BattleEngine.RIGHT_BRIDGE_X, 7.6f, emptySet()))
                        if (isOnlineCoop && isCoopHost) {
                            onCoopHostBotDeployed?.invoke(CardId.EXCAVATOR_GOLEM, 9.0f, 6.0f, (level + 2).coerceAtMost(16))
                            onCoopHostBotDeployed?.invoke(CardId.PNEUMATIC_PRINCE, BattleEngine.RIGHT_BRIDGE_X, 7.6f, level)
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
                waveVfx.add(RingExplosionVfx(ids.nextVfxId(), 9.0f, 7.0f, 4.0f, RingColorKind.TOWER_BOOM, waveLabel))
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

        // Bot AIBrain FSM (suppressed in Friend Duel, Sushi Raid, and non-host Co-op)
        if (mode != BattleMode.FRIEND_DUEL && mode != BattleMode.SUSHI_RAID && (!isOnlineCoop || isCoopHost)) {
            botDecisionTimer -= dt
            if (botDecisionTimer <= 0f) {
                cur = runBotCpuFsm(cur, cardManager, spellManager)
                botDecisionTimer = when {
                    mode == BattleMode.TUTORIAL -> 4.5f
                    mode == BattleMode.TWO_V_TWO -> if (cur.isOverdrive) 0.85f else 1.25f
                    mission != null -> 2.0f
                    cur.isOverdrive -> 0.90f
                    else -> 1.40f
                }
            }
        }

        return cur
    }

    private fun runBotCpuFsm(
        cur: BattleState,
        cardManager: CardDeckManager,
        spellManager: SpellManager
    ): BattleState {
        if (mode == BattleMode.TUTORIAL) {
            if (cur.units.count { it.team == Team.BOT } >= 2 || cur.botDbm < 3.0f) {
                return cur.copy(botCpuState = CPUState.WAITING_MANA)
            }
            val tutCard = if (rng.nextBoolean()) CardId.UZK_CREW else CardId.DRONE_MINI
            return cardManager.spawnCardEffect(
                cur.copy(botDbm = cur.botDbm - 2.5f, botCpuState = CPUState.OFFENSIVE_PUSH),
                tutCard,
                Team.BOT,
                1,
                BattleEngine.LEFT_BRIDGE_X,
                8.2f,
                false,
                spellManager
            )
        }

        // 1. ANALYZING_BOARD: score threats in left vs right lanes & bot surviving defenders
        val midX = BattleEngine.ARENA_WIDTH / 2f
        val threats = cur.units.filter { it.team == Team.PLAYER && it.hp > 0 && it.y <= BattleEngine.TRENCH_BOTTOM + 1.0f }
        val leftThreat = threats.filter { it.x <= midX }
        val rightThreat = threats.filter { it.x > midX }
        val leftThreatScore = leftThreat.sumOf { it.hp + it.damage * 2 }
        val rightThreatScore = rightThreat.sumOf { it.hp + it.damage * 2 }

        val botAttackers = cur.units.filter { it.team == Team.BOT && it.hp > 0 && it.y <= BattleEngine.TRENCH_BOTTOM }
        val botHand = botQueue.take(4)

        val desiredCpuState = when {
            threats.isNotEmpty() -> CPUState.DEFENDING_LANE
            botAttackers.any { it.maxHp >= 600 } -> CPUState.COUNTER_PUSHING
            cur.botDbm >= 6.0f -> CPUState.OFFENSIVE_PUSH
            else -> CPUState.ANALYZING_BOARD
        }

        val botLvl = (progress.masterLevel + (mission?.recommendedLevel ?: 1) - 1).coerceIn(1, 16)

        // 2. DEFENDING_LANE: prioritize AoE spell on cluster, or anti-air / swarm / tank stopper
        if (desiredCpuState == CPUState.DEFENDING_LANE) {
            val targetLane = if (leftThreatScore >= rightThreatScore) leftThreat else rightThreat
            val hasAirThreat = targetLane.any { it.isFlying }
            val hasSwarmThreat = targetLane.size >= 3

            if (targetLane.size >= 2 && cur.botDbm >= 3.0f) {
                val spellPick = botHand.firstOrNull { cid ->
                    val d = CardCatalog.get(cid)
                    d.type == CardType.SPELL && cur.botDbm >= d.costDbm &&
                        (cid == CardId.OTDR_PULSE || cid == CardId.NAIL_VOLLEY_ARROWS || cid == CardId.CABLE_DRUM_LOG || cid == CardId.ATTENUATION_SPELL)
                }
                if (spellPick != null) {
                    val def = CardCatalog.get(spellPick)
                    val avgX = targetLane.map { it.x }.average().toFloat().coerceIn(1.5f, BattleEngine.ARENA_WIDTH - 1.5f)
                    val avgY = targetLane.map { it.y }.average().toFloat().coerceIn(2.0f, BattleEngine.ARENA_HEIGHT - 2.0f)
                    cycleBotCard(spellPick)
                    return deployBotCard(cur.copy(botCpuState = CPUState.DEFENDING_LANE), spellPick, def.costDbm, botLvl, avgX, avgY, cardManager, spellManager)
                }
            }

            val defender = botHand.firstOrNull { cid ->
                val d = CardCatalog.get(cid)
                d.type != CardType.SPELL && cur.botDbm >= d.costDbm &&
                    (!hasAirThreat || d.targetRule == TargetRule.AIR_AND_GROUND) &&
                    (!hasSwarmThreat || d.splashRadius > 0f || d.spawnCount >= 3)
            } ?: botHand.firstOrNull { cur.botDbm >= CardCatalog.get(it).costDbm }

            if (defender != null) {
                val def = CardCatalog.get(defender)
                val primary = targetLane.maxByOrNull { it.hp } ?: threats.first()
                val sx = primary.x.coerceIn(2.2f, BattleEngine.ARENA_WIDTH - 2.2f)
                val sy = if (def.type == CardType.SPELL) primary.y else (primary.y - 2.6f).coerceIn(4.8f, 11.0f)
                cycleBotCard(defender)
                return deployBotCard(cur.copy(botCpuState = CPUState.DEFENDING_LANE), defender, def.costDbm, botLvl, sx, sy, cardManager, spellManager)
            }
            return cur.copy(botCpuState = CPUState.WAITING_MANA)
        }

        // 3. COUNTER_PUSHING: drop ranged/air support behind tanky bot unit
        if (desiredCpuState == CPUState.COUNTER_PUSHING) {
            val anchor = botAttackers.maxByOrNull { it.maxHp }
            val support = botHand.firstOrNull { cid ->
                val d = CardCatalog.get(cid)
                d.type == CardType.TROOP && d.rangeUnits >= 2.0f && cur.botDbm >= d.costDbm
            }
            if (anchor != null && support != null) {
                val def = CardCatalog.get(support)
                val sx = anchor.x.coerceIn(2.2f, BattleEngine.ARENA_WIDTH - 2.2f)
                val sy = (anchor.y - 1.5f).coerceIn(3.5f, BattleEngine.TRENCH_TOP - 0.6f)
                cycleBotCard(support)
                return deployBotCard(cur.copy(botCpuState = CPUState.COUNTER_PUSHING), support, def.costDbm, botLvl, sx, sy, cardManager, spellManager)
            }
        }

        // 4. OFFENSIVE_PUSH: pick weaker player flank tower & build push
        val nextBotCard = botQueue.firstOrNull() ?: return cur.copy(botCpuState = CPUState.WAITING_MANA)
        val def = CardCatalog.get(nextBotCard)
        val threshold = (def.costDbm + 1.2f).coerceAtMost(9.2f)
        if (cur.botDbm < threshold) {
            return cur.copy(botCpuState = CPUState.WAITING_MANA)
        }

        val leftPlayerTowerHp = cur.towers.firstOrNull { it.id == "p_roe_l" }?.hp ?: 0
        val rightPlayerTowerHp = cur.towers.firstOrNull { it.id == "p_roe_r" }?.hp ?: 0
        val pushLaneX = when {
            leftPlayerTowerHp in 1 until rightPlayerTowerHp -> BattleEngine.LEFT_BRIDGE_X
            rightPlayerTowerHp in 1 until leftPlayerTowerHp -> BattleEngine.RIGHT_BRIDGE_X
            rng.nextBoolean() -> BattleEngine.LEFT_BRIDGE_X
            else -> BattleEngine.RIGHT_BRIDGE_X
        }
        val spawnX = (pushLaneX + (rng.nextFloat() - 0.5f) * 0.9f).coerceIn(1.8f, BattleEngine.ARENA_WIDTH - 1.8f)
        val spawnY = when {
            def.type == CardType.SPELL -> 22.8f
            def.type == CardType.BUILDING -> 9.2f
            def.speedUnitsPerSec <= 1.5f -> 4.8f // Slow tanks start behind Arlo to build dBm push!
            else -> 9.6f
        }
        cycleBotCard(nextBotCard)
        return deployBotCard(cur.copy(botCpuState = CPUState.OFFENSIVE_PUSH), nextBotCard, def.costDbm, botLvl, spawnX, spawnY, cardManager, spellManager)
    }

    private fun cycleBotCard(cardId: CardId) {
        botQueue.remove(cardId)
        botQueue.addLast(cardId)
    }

    private fun deployBotCard(
        cur: BattleState,
        cardId: CardId,
        costDbm: Int,
        botLvl: Int,
        spawnX: Float,
        spawnY: Float,
        cardManager: CardDeckManager,
        spellManager: SpellManager
    ): BattleState {
        if (isOnlineCoop && isCoopHost) {
            onCoopHostBotDeployed?.invoke(cardId, spawnX, spawnY, botLvl)
        }
        return cardManager.spawnCardEffect(
            cur.copy(botDbm = (cur.botDbm - costDbm).coerceAtLeast(0f)),
            cardId,
            Team.BOT,
            botLvl,
            spawnX,
            spawnY,
            false,
            spellManager
        )
    }

    private fun runAllyAi(
        cur: BattleState,
        cardManager: CardDeckManager,
        spellManager: SpellManager
    ): BattleState {
        val nextAllyCard = allyQueue.firstOrNull() ?: return cur
        val def = CardCatalog.get(nextAllyCard)
        if (cur.allyDbm < def.costDbm) return cur

        allyQueue.removeFirst()
        allyQueue.addLast(nextAllyCard)

        val enemyThreat = cur.units.firstOrNull { it.team == Team.BOT && it.y >= 13f }
        val spawnX = when {
            def.type == CardType.SPELL && enemyThreat != null -> enemyThreat.x
            enemyThreat != null -> enemyThreat.x.coerceIn(2.5f, BattleEngine.ARENA_WIDTH - 2.5f)
            else -> if (rng.nextBoolean()) BattleEngine.LEFT_BRIDGE_X else BattleEngine.RIGHT_BRIDGE_X
        }
        val spawnY = when {
            def.type == CardType.SPELL && enemyThreat != null -> enemyThreat.y
            def.type == CardType.BUILDING -> 20.5f
            enemyThreat != null -> 19.2f
            else -> 21.5f
        }
        return cardManager.spawnCardEffect(
            cur.copy(allyDbm = (cur.allyDbm - def.costDbm).coerceAtLeast(0f)),
            nextAllyCard,
            Team.PLAYER,
            progress.masterLevel.coerceIn(1, 16),
            spawnX,
            spawnY,
            false,
            spellManager
        )
    }
}
