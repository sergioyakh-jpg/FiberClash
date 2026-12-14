package com.example.battle

import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.BrigadierId
import com.example.model.CardCatalog
import com.example.model.CardDefinition
import com.example.model.CardId
import com.example.model.ChaosModifierId
import com.example.model.PlayerProgress
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Handles instant & zone-over-time spells (all 24 Fiber Clash spells).
 */
internal class SpellManager(
    private val progress: PlayerProgress,
    private val soundEngine: SoundEngine,
    private val hapticHelper: HapticHelper,
    private val ids: BattleIdAllocator,
    private val rng: Random
) {
    fun deploySpell(
        state: BattleState,
        def: CardDefinition,
        team: Team,
        level: Int,
        x: Float,
        y: Float,
        playAudio: Boolean,
        cardManager: CardDeckManager
    ): BattleState {
        val cardId = def.id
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
        val otdrBonus = if (isPlayerTeam && cardId == CardId.OTDR_PULSE &&
            (progress.selectedBrigadier == BrigadierId.ELENA || progress.partnerBrigadier == BrigadierId.ELENA)
        ) 1.15f else 1f
        val chaosSpellMult = when {
            isPlayerTeam && chaosMods.contains(ChaosModifierId.OTDR_TOXIC_BLAST) &&
                (cardId == CardId.OTDR_PULSE || cardId == CardId.ROCKET_SPLICE) -> 1.45f
            isPlayerTeam && chaosMods.contains(ChaosModifierId.LOG_BOOMERANG) &&
                cardId == CardId.CABLE_DRUM_LOG -> 1.70f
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
                                uid = ids.nextUnitId(),
                                x = (u.x + 0.65f).coerceIn(1.0f, BattleEngine.ARENA_WIDTH - 1.0f),
                                hp = 1,
                                maxHp = 1,
                                shieldHp = 120,
                                isClone = true
                            )
                        )
                    }
                }
                newUnits.addAll(clones)
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.OTDR_CYAN, "CLONE x${clones.size}!"))
                if (playAudio) soundEngine.play(SoundId.CHAOS_PICK)
            }

            CardId.BARREL_GOBLINS -> {
                for (i in newUnits.indices) {
                    val u = newUnits[i]
                    if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                        newUnits[i] = BattleVfxHelper.applyDamageToUnit(u, dmg).copy(hitFlashSec = 0.2f)
                    }
                }
                val count = 3
                for (k in 0 until count) {
                    val angle = k * (2f * PI.toFloat() / count)
                    val sx = (x + cos(angle) * 0.9f).coerceIn(1.0f, BattleEngine.ARENA_WIDTH - 1.0f)
                    val sy = (y + sin(angle) * 0.9f).coerceIn(1.5f, BattleEngine.ARENA_HEIGHT - 1.5f)
                    newUnits.add(cardManager.buildUnit(CardCatalog.get(CardId.UZK_CREW), team, level, sx, sy, chaosMods))
                }
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "БОЧКА!"))
                BattleVfxHelper.emitExplosionBurst(ids, newVfx, x, y, small = true)
                if (playAudio) soundEngine.play(SoundId.CARD_DEPLOY)
            }

            CardId.ROYAL_DELIVERY_DROP -> {
                for (i in newUnits.indices) {
                    val u = newUnits[i]
                    if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                        newUnits[i] = BattleVfxHelper.applyDamageToUnit(u, dmg).copy(hitFlashSec = 0.2f)
                        BattleVfxHelper.spawnHitFeedback(ids, u.x, u.y, u.isBiological, dmg, true, newVfx, newDecals)
                    }
                }
                newUnits.add(cardManager.buildUnit(CardCatalog.get(CardId.SHOVEL_KNIGHT), team, level, x, y, chaosMods))
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "EXPRESS!"))
                BattleVfxHelper.emitExplosionBurst(ids, newVfx, x, y, small = false)
                shake = max(shake, 0.55f)
                if (playAudio) soundEngine.play(SoundId.BOSCH_IMPACT)
            }

            CardId.NITROGEN_FREEZE -> {
                val freezeDur = def.stunDurationSec + if (isPlayerTeam && chaosMods.contains(ChaosModifierId.FREEZE_PERMAFROST)) 2.5f else 0f
                for (i in newUnits.indices) {
                    val u = newUnits[i]
                    if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                        newUnits[i] = BattleVfxHelper.applyDamageToUnit(u, dmg).copy(
                            freezeTimerSec = max(u.freezeTimerSec, freezeDur),
                            targetUid = null,
                            targetTowerId = null,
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
                            targetUid = null,
                            isActive = true
                        )
                    }
                }
                if (isPlayerTeam && chaosMods.contains(ChaosModifierId.FREEZE_PERMAFROST)) {
                    newUnits.add(cardManager.buildUnit(CardCatalog.get(CardId.DRONE_MINI), team, level, x, y, chaosMods))
                }
                newZones.add(ActiveSpellZone(ids.nextVfxId(), cardId, team, x, y, effectiveRadius, durationSec = freezeDur))
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.ICE_BLUE, "FREEZE!"))
                BattleVfxHelper.emitParticles(ids, newVfx, x, y, ParticleKind.ICE_SHARD, 16, 4.2f)
                if (playAudio) {
                    soundEngine.play(SoundId.SPELL_FREEZE)
                    hapticHelper.doublePulse()
                }
            }

            CardId.ESPRESSO_RAGE -> {
                for (i in newUnits.indices) {
                    val u = newUnits[i]
                    if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                        newUnits[i] = BattleVfxHelper.applyDamageToUnit(u, dmg).copy(hitFlashSec = 0.16f)
                    } else if (u.team == team && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                        newUnits[i] = u.copy(hasteTimerSec = max(u.hasteTimerSec, 2.0f))
                    }
                }
                if (isPlayerTeam && chaosMods.contains(ChaosModifierId.ESPRESSO_OVERDOSE)) {
                    bonusDbm += 1.5f
                }
                newZones.add(ActiveSpellZone(ids.nextVfxId(), cardId, team, x, y, effectiveRadius, durationSec = def.lifetimeSec))
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.RAGE_PURPLE, "ESPRESSO!"))
                if (playAudio) soundEngine.play(SoundId.SPELL_RAGE)
            }

            CardId.HEAL_THERMOS -> {
                if (isPlayerTeam && chaosMods.contains(ChaosModifierId.ESPRESSO_OVERDOSE)) {
                    bonusDbm += 1.5f
                }
                newZones.add(
                    ActiveSpellZone(
                        id = ids.nextVfxId(),
                        cardId = cardId,
                        team = team,
                        x = x,
                        y = y,
                        radius = effectiveRadius,
                        durationSec = def.lifetimeSec,
                        damagePerTick = (dmg / 6).coerceAtLeast(24)
                    )
                )
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.HEAL_GREEN, "+HEAL!"))
                BattleVfxHelper.emitParticles(ids, newVfx, x, y, ParticleKind.HEAL_SPARK, 12, 3.0f)
                if (playAudio) soundEngine.play(SoundId.SPELL_HEAL)
            }

            CardId.EPOXY_POISON -> {
                newZones.add(
                    ActiveSpellZone(
                        id = ids.nextVfxId(),
                        cardId = cardId,
                        team = team,
                        x = x,
                        y = y,
                        radius = effectiveRadius,
                        durationSec = def.lifetimeSec,
                        damagePerTick = (dmg / 12).coerceAtLeast(14)
                    )
                )
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.POISON_GREEN, "POISON!"))
                BattleVfxHelper.emitParticles(ids, newVfx, x, y, ParticleKind.POISON_BUBBLE, 14, 3.0f)
                if (playAudio) soundEngine.play(SoundId.OTDR_BEEP)
            }

            CardId.EARTHQUAKE_TRENCH -> {
                newZones.add(
                    ActiveSpellZone(
                        id = ids.nextVfxId(),
                        cardId = cardId,
                        team = team,
                        x = x,
                        y = y,
                        radius = effectiveRadius,
                        durationSec = def.lifetimeSec,
                        damagePerTick = (dmg / 7).coerceAtLeast(18)
                    )
                )
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "900 Hz!"))
                shake = max(shake, 0.55f)
                if (playAudio) soundEngine.play(SoundId.BOSCH_IMPACT)
            }

            CardId.VACUUM_TORNADO -> {
                newZones.add(
                    ActiveSpellZone(
                        id = ids.nextVfxId(),
                        cardId = cardId,
                        team = team,
                        x = x,
                        y = y,
                        radius = effectiveRadius,
                        durationSec = def.lifetimeSec,
                        damagePerTick = (dmg / 4).coerceAtLeast(16)
                    )
                )
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.TORNADO_SLATE, "TORNADO!"))
                if (playAudio) soundEngine.play(SoundId.SPELL_TORNADO)
            }

            CardId.CABLE_DRUM_LOG -> {
                val rollSpeed = def.speedUnitsPerSec * if (isPlayerTeam && chaosMods.contains(ChaosModifierId.LOG_BOOMERANG)) 1.6f else 1.0f
                val velY = if (isPlayerTeam) -rollSpeed else rollSpeed
                newZones.add(
                    ActiveSpellZone(
                        id = ids.nextVfxId(),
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
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "LOG!"))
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
                        newUnits[idx] = BattleVfxHelper.applyDamageToUnit(u, dmg).copy(
                            stunTimerSec = max(u.stunTimerSec, def.stunDurationSec),
                            targetUid = null,
                            targetTowerId = null,
                            hitFlashSec = 0.25f
                        )
                        newVfx.add(LaserBeamVfx(ids.nextVfxId(), u.x, (u.y - 5f).coerceAtLeast(0.5f), u.x, u.y, isElectricArc = true, isPlayer = isPlayerTeam, durationSec = 0.34f))
                        BattleVfxHelper.spawnHitFeedback(ids, u.x, u.y, u.isBiological, dmg, true, newVfx, newDecals)
                    } else {
                        val tw = newTowers[idx]
                        val td = (dmg * 0.4f * towerDmgMult).toInt()
                        newTowers[idx] = tw.copy(hp = (tw.hp - td).coerceAtLeast(0), isActive = true, hitFlashSec = 0.25f)
                        newVfx.add(LaserBeamVfx(ids.nextVfxId(), tw.x, (tw.y - 5f).coerceAtLeast(0.5f), tw.x, tw.y, isElectricArc = true, isPlayer = isPlayerTeam, durationSec = 0.34f))
                    }
                }
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.OTDR_CYAN, "10 kV!"))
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
                        id = ids.nextVfxId(),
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
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.ATTENUATION_PURPLE, "УЗК-ЗОВ!"))
                if (playAudio) soundEngine.play(SoundId.CARD_DEPLOY)
            }

            CardId.BARBARIAN_BARREL_VAN -> {
                val rollSpeed = def.speedUnitsPerSec.coerceAtLeast(4.2f)
                val velY = if (isPlayerTeam) -rollSpeed else rollSpeed
                newZones.add(
                    ActiveSpellZone(
                        id = ids.nextVfxId(),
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
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.BOSCH_SHOCK, "БОЧКА-ЛОМ!"))
                if (playAudio) soundEngine.play(SoundId.SPELL_LOG)
            }

            CardId.ROYAL_SHIELD_DOME -> {
                for (i in newUnits.indices) {
                    val u = newUnits[i]
                    if (u.team == team && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                        newUnits[i] = u.copy(shieldHp = u.shieldHp + 180)
                    }
                }
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.OTDR_CYAN, "ЩИТ +180!"))
                if (playAudio) soundEngine.play(SoundId.SPELL_HEAL)
            }

            CardId.VOID_ATTENUATOR -> {
                for (i in newUnits.indices) {
                    val u = newUnits[i]
                    if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                        newUnits[i] = BattleVfxHelper.applyDamageToUnit(u, dmg).copy(
                            stunTimerSec = max(u.stunTimerSec, 0.45f),
                            targetUid = null,
                            targetTowerId = null,
                            hitFlashSec = 0.25f
                        )
                    }
                }
                for (i in newTowers.indices) {
                    val t = newTowers[i]
                    if (t.team == enemyTeam && !t.isDestroyed && hypot(t.x - x, t.y - y) <= effectiveRadius + 0.9f) {
                        newTowers[i] = t.copy(hp = (t.hp - (dmg * 0.45f * towerDmgMult).toInt()).coerceAtLeast(0), isActive = true, hitFlashSec = 0.2f)
                    }
                }
                newZones.add(ActiveSpellZone(ids.nextVfxId(), cardId, team, x, y, effectiveRadius, durationSec = 2.0f, damagePerTick = 42))
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.ATTENUATION_PURPLE, "VOID!"))
                if (playAudio) soundEngine.play(SoundId.SPELL_LIGHTNING)
            }

            CardId.GOBLIN_CURSE_BUG -> {
                for (i in newUnits.indices) {
                    val u = newUnits[i]
                    if (u.team == enemyTeam && hypot(u.x - x, u.y - y) <= effectiveRadius) {
                        newUnits[i] = BattleVfxHelper.applyDamageToUnit(u, dmg).copy(
                            poisonTimerSec = max(u.poisonTimerSec, 3.0f),
                            hitFlashSec = 0.16f
                        )
                    }
                }
                newZones.add(
                    ActiveSpellZone(
                        id = ids.nextVfxId(),
                        cardId = cardId,
                        team = team,
                        x = x,
                        y = y,
                        radius = effectiveRadius,
                        durationSec = 4.2f,
                        spawnIntervalSec = 1.4f,
                        spawnTimerSec = 0.4f,
                        targetLevel = level
                    )
                )
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.POISON_GREEN, "ВИРУС!"))
                if (playAudio) soundEngine.play(SoundId.OTDR_BEEP)
            }

            CardId.THERMAL_SMOKE -> {
                newZones.add(ActiveSpellZone(ids.nextVfxId(), cardId, team, x, y, effectiveRadius, durationSec = 4.5f, damagePerTick = 22))
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.TORNADO_SLATE, "ДЫМ!"))
                if (playAudio) soundEngine.play(SoundId.SPELL_TORNADO)
            }

            CardId.OPTIC_PRISM -> {
                newZones.add(ActiveSpellZone(ids.nextVfxId(), cardId, team, x, y, effectiveRadius, durationSec = 5.0f))
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, RingColorKind.CHAOS_VIOLET, "ПРИЗМА!"))
                if (playAudio) soundEngine.play(SoundId.SPELL_RAGE)
            }

            else -> {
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
                            pushedX = (u.x + (dx / d) * def.knockbackUnits).coerceIn(1f, BattleEngine.ARENA_WIDTH - 1f)
                            pushedY = (u.y + (dy / d) * def.knockbackUnits).coerceIn(1.5f, BattleEngine.ARENA_HEIGHT - 1.5f)
                        }
                        val resetTarget = def.stunDurationSec > 0f || def.knockbackUnits > 0f
                        newUnits[i] = BattleVfxHelper.applyDamageToUnit(u, dmg).copy(
                            x = pushedX,
                            y = pushedY,
                            stunTimerSec = max(u.stunTimerSec, def.stunDurationSec),
                            freezeTimerSec = max(u.freezeTimerSec, freezeExtras),
                            targetUid = if (resetTarget) null else u.targetUid,
                            targetTowerId = if (resetTarget) null else u.targetTowerId,
                            hitFlashSec = 0.22f
                        )
                        BattleVfxHelper.spawnHitFeedback(ids, pushedX, pushedY, u.isBiological, dmg, true, newVfx, newDecals)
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

                if (isPlayerTeam && chaosMods.contains(ChaosModifierId.OTDR_TOXIC_BLAST) &&
                    (cardId == CardId.OTDR_PULSE || cardId == CardId.ROCKET_SPLICE)
                ) {
                    newZones.add(
                        ActiveSpellZone(
                            id = ids.nextVfxId(),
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
                newVfx.add(RingExplosionVfx(ids.nextVfxId(), x, y, effectiveRadius, colorKind, label))
                BattleVfxHelper.emitExplosionBurst(ids, newVfx, x, y, small = cardId == CardId.ATTENUATION_SPELL || cardId == CardId.SNOWBALL_FOAM)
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

    fun stepSpellZones(
        spellZones: List<ActiveSpellZone>,
        dt: Float,
        unitsList: MutableList<ActiveUnit>,
        towersList: MutableList<ArenaTower>,
        newlySpawnedUnits: MutableList<ActiveUnit>,
        vfxList: MutableList<BattleVfx>,
        decalsList: MutableList<BloodDecal>,
        chaosMods: Set<ChaosModifierId>,
        towerDmgMultPlayer: Float,
        cardManager: CardDeckManager,
        currentShake: Float
    ): Pair<MutableList<ActiveSpellZone>, Float> {
        val activeZones = mutableListOf<ActiveSpellZone>()
        var nextShake = currentShake

        for (rawZone in spellZones) {
            var z = rawZone.copy(
                ageSec = rawZone.ageSec + dt,
                y = (rawZone.y + rawZone.velocityY * dt).coerceIn(1.2f, BattleEngine.ARENA_HEIGHT - 1.2f),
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
                        val healAmt = z.damagePerTick.coerceAtLeast(18)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == z.team && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                unitsList[ui] = u.copy(
                                    hp = (u.hp + healAmt).coerceAtMost(u.maxHp),
                                    poisonTimerSec = 0f
                                )
                            }
                        }
                        BattleVfxHelper.emitParticles(ids, vfxList, z.x, z.y, ParticleKind.HEAL_SPARK, 4, 1.8f)
                    }
                }
                CardId.EPOXY_POISON -> {
                    if (z.tickAccumSec >= 0.5f) {
                        z = z.copy(tickAccumSec = 0f)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == enemyTeam && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                unitsList[ui] = BattleVfxHelper.applyDamageToUnit(u, z.damagePerTick).copy(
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
                        BattleVfxHelper.emitParticles(
                            ids,
                            vfxList,
                            z.x + (rng.nextFloat() - 0.5f) * 2f,
                            z.y + (rng.nextFloat() - 0.5f) * 2f,
                            ParticleKind.POISON_BUBBLE,
                            3,
                            1.4f
                        )
                    }
                }
                CardId.EARTHQUAKE_TRENCH -> {
                    if (z.tickAccumSec >= 0.45f) {
                        z = z.copy(tickAccumSec = 0f)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == enemyTeam && !u.isFlying && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                val dmg = if (u.isBuilding) (z.damagePerTick * 2.5f).toInt() else z.damagePerTick
                                unitsList[ui] = BattleVfxHelper.applyDamageToUnit(u, dmg).copy(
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
                                    x = (u.x + (dx / dist) * pullSpeed * dt).coerceIn(0.9f, BattleEngine.ARENA_WIDTH - 0.9f),
                                    y = (u.y + (dy / dist) * pullSpeed * dt).coerceIn(1.3f, BattleEngine.ARENA_HEIGHT - 1.3f),
                                    targetUid = null,
                                    targetTowerId = null
                                )
                            }
                        }
                    }
                    if (z.tickAccumSec >= 0.35f) {
                        z = z.copy(tickAccumSec = 0f)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == enemyTeam && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                unitsList[ui] = BattleVfxHelper.applyDamageToUnit(u, z.damagePerTick).copy(hitFlashSec = 0.08f)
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
                                val ny = if (u.isBuilding) u.y else (u.y + pushDir).coerceIn(1.5f, BattleEngine.ARENA_HEIGHT - 1.5f)
                                unitsList[ui] = BattleVfxHelper.applyDamageToUnit(u, z.damagePerTick).copy(
                                    y = ny,
                                    stunTimerSec = max(u.stunTimerSec, logStun),
                                    targetUid = null,
                                    targetTowerId = null,
                                    hitFlashSec = 0.2f
                                )
                                BattleVfxHelper.spawnHitFeedback(ids, u.x, ny, u.isBiological, z.damagePerTick, true, vfxList, decalsList)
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
                        val sx = (z.x + cos(angle) * r).coerceIn(1.0f, BattleEngine.ARENA_WIDTH - 1.0f)
                        val sy = (z.y + sin(angle) * r).coerceIn(1.5f, BattleEngine.ARENA_HEIGHT - 1.5f)
                        newlySpawnedUnits.add(
                            cardManager.buildUnit(CardCatalog.get(CardId.UZK_CREW), z.team, z.targetLevel, sx, sy, if (isPlayerZone) chaosMods else emptySet())
                        )
                        vfxList.add(RingExplosionVfx(ids.nextVfxId(), sx, sy, 0.85f, RingColorKind.ATTENUATION_PURPLE))
                        z = z.copy(spawnTimerSec = spawnInt)
                    }
                }
                CardId.BARBARIAN_BARREL_VAN -> {
                    val newHitUnits = z.hitUnitIds.toMutableSet()
                    for (ui in unitsList.indices) {
                        val u = unitsList[ui]
                        if (u.team == enemyTeam && !u.isFlying && u.hp > 0 && !newHitUnits.contains(u.uid) && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                            newHitUnits.add(u.uid)
                            unitsList[ui] = BattleVfxHelper.applyDamageToUnit(u, z.damagePerTick).copy(hitFlashSec = 0.2f)
                        }
                    }
                    z = z.copy(hitUnitIds = newHitUnits)
                    if (z.ageSec + dt >= z.durationSec) {
                        newlySpawnedUnits.add(
                            cardManager.buildUnit(CardCatalog.get(CardId.SHOVEL_KNIGHT), z.team, z.targetLevel, z.x, z.y, if (isPlayerZone) chaosMods else emptySet())
                        )
                    }
                }
                CardId.THERMAL_SMOKE, CardId.VOID_ATTENUATOR -> {
                    if (z.tickAccumSec >= 0.5f) {
                        z = z.copy(tickAccumSec = 0f)
                        for (ui in unitsList.indices) {
                            val u = unitsList[ui]
                            if (u.team == enemyTeam && u.hp > 0 && hypot(u.x - z.x, u.y - z.y) <= z.radius) {
                                unitsList[ui] = BattleVfxHelper.applyDamageToUnit(u, z.damagePerTick).copy(
                                    poisonTimerSec = max(u.poisonTimerSec, 0.7f),
                                    hitFlashSec = 0.1f
                                )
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

        return activeZones to nextShake
    }
}
