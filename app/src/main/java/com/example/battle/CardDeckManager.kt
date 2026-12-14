package com.example.battle

import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.BattleMode
import com.example.model.BrigadierId
import com.example.model.CardCatalog
import com.example.model.CardDefinition
import com.example.model.CardId
import com.example.model.CardMod
import com.example.model.CardType
import com.example.model.ChaosModifierId
import com.example.model.L10n
import com.example.model.PlayerProgress
import com.example.model.TargetRule
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

/**
 * UnityRoyale-Public inspired CardManager:
 * Owns deck cycling, Mirror Patch resolution, deployment validation, and Placeable instantiation.
 */
internal class CardDeckManager(
    private val progress: PlayerProgress,
    private val mode: BattleMode,
    private val coopLobbyId: String?,
    private val duelOpponentNameOverride: String?,
    private val isOnlineCoop: Boolean,
    private val soundEngine: SoundEngine,
    private val hapticHelper: HapticHelper,
    private val ids: BattleIdAllocator,
    private val rng: Random
) {
    val deckQueue: ArrayDeque<CardId> = ArrayDeque()

    fun initPlayerDeck(): Pair<List<CardId>, CardId> {
        deckQueue.clear()
        val initialHand: List<CardId>
        val next: CardId
        when (mode) {
            BattleMode.TUTORIAL -> {
                initialHand = listOf(CardId.BRUCE, CardId.OTDR_PULSE, CardId.UZK_CREW, CardId.SUMITOMO_WELDER)
                deckQueue.addAll(
                    listOf(
                        CardId.BOSCH_HAMMER,
                        CardId.DRONE_MINI,
                        CardId.DEAD_END_CLOSURE,
                        CardId.ATTENUATION_SPELL
                    )
                )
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
        return initialHand to next
    }

    fun canPlayerDeployAt(state: BattleState, cardId: CardId, x: Float, y: Float): Boolean {
        val card = CardCatalog.get(cardId)
        if (x < 0.8f || x > BattleEngine.ARENA_WIDTH - 0.8f || y < 1.2f || y > BattleEngine.ARENA_HEIGHT - 1.2f) {
            return false
        }
        if (card.type == CardType.SPELL || card.canDeployAnywhere) return true
        if (y >= BattleEngine.TRENCH_BOTTOM + 0.3f) return true

        val towers = state.towers
        val leftBotRoeDown = towers.firstOrNull { it.id == "b_roe_l" }?.isDestroyed == true
        val rightBotRoeDown = towers.firstOrNull { it.id == "b_roe_r" }?.isDestroyed == true
        if (leftBotRoeDown && x <= BattleEngine.ARENA_WIDTH / 2f && y >= 8.5f && y <= BattleEngine.TRENCH_TOP - 0.4f) {
            return true
        }
        if (rightBotRoeDown && x >= BattleEngine.ARENA_WIDTH / 2f && y >= 8.5f && y <= BattleEngine.TRENCH_TOP - 0.4f) {
            return true
        }
        return false
    }

    fun cycleAndResolveCard(cur: BattleState, slotIdx: Int): Triple<BattleState, CardId, Int>? {
        val cardId = cur.hand.getOrNull(slotIdx) ?: return null
        val def = CardCatalog.get(cardId)
        if (cur.playerDbm < def.costDbm) return null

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

        val updated = cur.copy(
            playerDbm = (cur.playerDbm - def.costDbm).coerceAtLeast(0f),
            hand = newHand,
            nextCard = nextCard,
            selectedSlotIndex = null,
            lastPlayedNonMirrorCard = if (cardId != CardId.MIRROR_PATCH) cardId else cur.lastPlayedNonMirrorCard
        )
        return Triple(updated, resolvedCardId, resolvedLevel)
    }

    fun spawnCardEffect(
        state: BattleState,
        cardId: CardId,
        team: Team,
        level: Int,
        x: Float,
        y: Float,
        playAudio: Boolean,
        spellManager: SpellManager
    ): BattleState {
        val def = CardCatalog.get(cardId)
        if (def.type == CardType.SPELL) {
            return spellManager.deploySpell(state, def, team, level, x, y, playAudio, this)
        }

        val newUnits = state.units.toMutableList()
        val newVfx = state.vfxList.toMutableList()
        val isPlayerTeam = team == Team.PLAYER
        val chaosMods = if (isPlayerTeam) state.activeChaosModifiers else emptySet()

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
            val sx = (x + angleOffsetX).coerceIn(1.0f, BattleEngine.ARENA_WIDTH - 1.0f)
            val sy = (y + angleOffsetY).coerceIn(1.5f, BattleEngine.ARENA_HEIGHT - 1.5f)
            newUnits.add(buildUnit(def, team, level, sx, sy, chaosMods))
        }

        // Mega Excavator / Electro Wizard / Chaos Global Spawn Zap AoE impact on deploy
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
                    newUnits[i] = BattleVfxHelper.applyDamageToUnit(eu, impactDmg).copy(
                        stunTimerSec = max(eu.stunTimerSec, 0.5f),
                        targetUid = null,
                        targetTowerId = null,
                        hitFlashSec = 0.2f
                    )
                }
            }
            newVfx.add(
                RingExplosionVfx(
                    id = ids.nextVfxId(),
                    x = x,
                    y = y,
                    maxRadius = impactRad,
                    colorKind = RingColorKind.OTDR_CYAN,
                    labelText = if (cardId == CardId.MEGA_EXCAVATOR) "SLAM!" else "ZAP!"
                )
            )
        }

        if (playAudio) {
            if (cardId == CardId.BRUCE) {
                soundEngine.play(SoundId.BRUCE_BARK)
                hapticHelper.doublePulse()
                newVfx.add(
                    RingExplosionVfx(
                        id = ids.nextVfxId(),
                        x = x,
                        y = y,
                        maxRadius = 1.5f,
                        colorKind = RingColorKind.BRUCE_BARK_GOLD,
                        labelText = L10n.t(state.language, "ГАВ-ГАВ!", "BAU-BAU!")
                    )
                )
            } else {
                soundEngine.play(SoundId.CARD_DEPLOY)
                hapticHelper.lightTap()
            }
        }

        return state.copy(
            units = newUnits,
            vfxList = newVfx
        )
    }

    fun buildUnit(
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
            if (chaosMods.contains(ChaosModifierId.BOSCH_TITAN) &&
                (def.id == CardId.BOSCH_HAMMER || def.id == CardId.MEGA_EXCAVATOR || def.id == CardId.EXCAVATOR_GOLEM)
            ) {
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
        val colRadius = when {
            def.type == CardType.BUILDING -> 0.92f
            def.baseHp >= 900 -> 0.84f
            def.spawnCount >= 4 || def.baseHp <= 120 -> 0.40f
            else -> 0.56f
        }
        val freezeHit = when (def.id) {
            CardId.ICE_TECH_MAGE -> 1.35f
            CardId.ICE_COOLER_GOLEM -> 1.8f
            else -> 0f
        }

        return ActiveUnit(
            uid = ids.nextUnitId(),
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
            periodicSpawnTimerSec = if (def.id == CardId.RICK_MORTY) 9f else if (def.periodicSpawnIntervalSec > 0f) 2.2f else 0f,
            thinkingState = ThinkingState.IDLE,
            collisionRadius = colRadius,
            freezeOnHitSec = freezeHit
        )
    }
}
