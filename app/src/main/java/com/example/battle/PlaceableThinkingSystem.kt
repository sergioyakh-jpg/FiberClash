package com.example.battle

import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.AppLanguage
import com.example.model.BrigadierId
import com.example.model.CardCatalog
import com.example.model.CardId
import com.example.model.ChaosModifierId
import com.example.model.L10n
import com.example.model.PlayerProgress
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

/**
 * UnityRoyale-Public inspired ThinkingPlaceable FSM + Tower Targeting & Death Resolver:
 * - ThinkingState lifecycle: IDLE -> SEEKING -> ATTACKING / JUMPING -> DEAD
 * - Sticky target acquisition with aggro leash + melee threat override
 * - Soft crowd separation steering between units on the same plane
 * - Bridge waypoint & trench-jump navigation
 */
internal class PlaceableThinkingSystem(
    private val progress: PlayerProgress,
    private val soundEngine: SoundEngine,
    private val hapticHelper: HapticHelper,
    private val ids: BattleIdAllocator,
    private val projectileSystem: ProjectileSystem,
    private val rng: Random
) {
    fun stepUnits(
        dt: Float,
        lang: AppLanguage,
        speedScale: Float,
        unitsList: MutableList<ActiveUnit>,
        towersList: MutableList<ArenaTower>,
        projectilesOut: MutableList<BattleProjectile>,
        newlySpawnedUnits: MutableList<ActiveUnit>,
        vfxList: MutableList<BattleVfx>,
        decalsList: MutableList<BloodDecal>,
        chaosMods: Set<ChaosModifierId>,
        towerDmgMultPlayer: Float,
        cardManager: CardDeckManager,
        currentShake: Float
    ): Float {
        var nextShake = currentShake
        val snapshotPositions = unitsList.toList()

        for (i in unitsList.indices) {
            var u = unitsList[i]
            if (u.hp <= 0) {
                unitsList[i] = u.copy(thinkingState = ThinkingState.DEAD)
                continue
            }

            val isPlayerUnit = u.team == Team.PLAYER
            val hasGlobalHaste = isPlayerUnit && chaosMods.contains(ChaosModifierId.GLOBAL_HYPER_HASTE)
            val chaosRateBonus = if (hasGlobalHaste) 1.30f else 1f
            val welderChaosBonus = if (isPlayerUnit && chaosMods.contains(ChaosModifierId.WELDER_CHAIN_ARC) &&
                (u.cardId == CardId.SUMITOMO_WELDER || u.cardId == CardId.ELECTRO_WIZARD_TECH)
            ) 1.45f else 1f

            val frozen = u.freezeTimerSec > 0f
            val slowMult = if (u.poisonTimerSec > 0f) 0.72f else 1f
            val hasteMult = (if (u.hasteTimerSec > 0f) 1.45f else 1f) * speedScale * slowMult * chaosRateBonus * welderChaosBonus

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
                    unitsList[i] = u.copy(hp = 0, thinkingState = ThinkingState.DEAD)
                    continue
                }
                u = u.copy(lifetimeRemainingSec = rem)
            }

            if (frozen || u.stunTimerSec > 0f) {
                unitsList[i] = u.copy(
                    thinkingState = ThinkingState.IDLE,
                    targetUid = if (u.stunTimerSec > 0f) null else u.targetUid,
                    targetTowerId = if (u.stunTimerSec > 0f) null else u.targetTowerId
                )
                continue
            }

            // JUMPING state over trench
            if (u.jumpProgress >= 0f) {
                val nextProg = (u.jumpProgress + dt * 2.4f).coerceAtMost(1f)
                val curY = u.jumpStartY + (u.jumpTargetY - u.jumpStartY) * nextProg
                if (nextProg >= 1f) {
                    u = u.copy(y = u.jumpTargetY, jumpProgress = -1f, thinkingState = ThinkingState.SEEKING)
                } else {
                    unitsList[i] = u.copy(y = curY, jumpProgress = nextProg, thinkingState = ThinkingState.JUMPING)
                    continue
                }
            }

            // Periodic spawning (Foreman Witch, Tombstone, Furnace, Uramaki Shrine, Rick & Morty)
            if (u.periodicSpawnId != null && u.periodicSpawnIntervalSec > 0f) {
                val spawnRateMult = if (isPlayerUnit && chaosMods.contains(ChaosModifierId.GRAVEYARD_SWARM)) 2f else 1f
                val nextSpawnT = u.periodicSpawnTimerSec - dt * spawnRateMult
                if (nextSpawnT <= 0f) {
                    val spawnDef = CardCatalog.get(u.periodicSpawnId)
                    val offsetDir = if (u.team == Team.PLAYER) -0.9f else 0.9f
                    val count = if (u.cardId == CardId.RICK_MORTY) 3 else 2
                    repeat(count) { k ->
                        val sx = (u.x + (k - (count - 1) / 2f) * 1.1f).coerceIn(1.0f, BattleEngine.ARENA_WIDTH - 1.0f)
                        val sy = (u.y + offsetDir).coerceIn(1.5f, BattleEngine.ARENA_HEIGHT - 1.5f)
                        newlySpawnedUnits.add(
                            cardManager.buildUnit(spawnDef, u.team, u.level, sx, sy, if (isPlayerUnit) chaosMods else emptySet())
                        )
                    }
                    vfxList.add(
                        RingExplosionVfx(
                            id = ids.nextVfxId(),
                            x = u.x,
                            y = u.y,
                            maxRadius = 1.8f,
                            colorKind = if (u.cardId == CardId.RICK_MORTY) RingColorKind.POISON_GREEN else RingColorKind.ATTENUATION_PURPLE,
                            labelText = if (u.cardId == CardId.RICK_MORTY) "BRUCE PORTAL!" else L10n.t(lang, "ПРИЗЫВ!", "RINFORZI!")
                        )
                    )
                    u = u.copy(periodicSpawnTimerSec = u.periodicSpawnIntervalSec)
                } else {
                    u = u.copy(periodicSpawnTimerSec = nextSpawnT)
                }
            }

            // Passive utility buildings (Generator 220V, Tombstone, etc.) stay IDLE
            if (u.damage <= 0 && u.isBuilding) {
                unitsList[i] = u.copy(thinkingState = ThinkingState.IDLE)
                continue
            }

            // Sticky Target Acquisition (UnityRoyale ThinkingPlaceable pattern)
            val enemyTeam = if (u.team == Team.PLAYER) Team.BOT else Team.PLAYER
            val aggroRange = if (u.isBuilding) u.rangeUnits else 5.8f
            val acquisition = acquireOrValidateTarget(u, unitsList, towersList, enemyTeam, aggroRange)
            u = u.copy(targetUid = acquisition.targetUid, targetTowerId = acquisition.targetTowerId)

            val targetIsUnit = acquisition.targetUnitIdx != null
            val enemyUnitIdx = acquisition.targetUnitIdx
            val enemyTowerIdx = acquisition.targetTowerIdx
            val targetDist = acquisition.targetDist
            val targetX = acquisition.targetX
            val targetY = acquisition.targetY

            val effectiveRange = if (!targetIsUnit && enemyTowerIdx != null) u.rangeUnits + 0.9f else u.rangeUnits
            if (targetDist <= effectiveRange && (enemyUnitIdx != null || enemyTowerIdx != null)) {
                u = u.copy(
                    thinkingState = ThinkingState.ATTACKING,
                    facingUp = if (abs(targetY - u.y) > 0.05f) targetY < u.y else u.facingUp
                )
                if (u.attackTimerSec <= 0f) {
                    if (u.cardId == CardId.ROMA_DEATH_SPLICER && u.heroWindupSec < 0f) {
                        u = u.copy(heroWindupSec = 1.0f, attackRecoilSec = 1.0f)
                        vfxList.add(RingExplosionVfx(ids.nextVfxId(), u.x, u.y, 3.8f, RingColorKind.OTDR_CYAN, "FUSION!", durationSec = 1f))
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

                    if ((u.cardId == CardId.BRUCE || u.cardId == CardId.VADIK_THUNDER_RIDER) &&
                        dmgMult > 1f && u.stunDurationOnDashSec > 0f
                    ) {
                        vfxList.add(RingExplosionVfx(ids.nextVfxId(), u.x, u.y, 1.9f, RingColorKind.BRUCE_BARK_GOLD, L10n.t(lang, "ГАВ!", "BAU!")))
                        if (u.team == Team.PLAYER) {
                            soundEngine.play(SoundId.BRUCE_BARK)
                            hapticHelper.doublePulse()
                        }
                    }

                    val style = projectileSystem.classifyAttackStyle(u.cardId)
                    if (style != AttackStyle.MELEE &&
                        style != AttackStyle.BEAM_ELECTRIC &&
                        style != AttackStyle.BEAM_LASER
                    ) {
                        // Spawn real flying UnityRoyale Projectile!
                        val projTargetUid = if (targetIsUnit) enemyUnitIdx?.let { unitsList[it].uid } else null
                        val projTargetTowerId = if (!targetIsUnit && enemyTowerIdx != null) towersList[enemyTowerIdx].id else null
                        val stunSec = if (u.cardId == CardId.TRENCH_ZAPPER_DUO || u.cardId == CardId.FIBER_FISHERMAN) u.stunDurationOnDashSec else 0f
                        projectilesOut.add(
                            projectileSystem.spawnUnitProjectile(
                                shooter = u,
                                style = style,
                                targetX = targetX,
                                targetY = targetY,
                                targetUid = projTargetUid,
                                targetTowerId = projTargetTowerId,
                                damage = dealt,
                                isCrit = isCrit,
                                stunDurationSec = stunSec
                            )
                        )
                        if (u.team == Team.PLAYER && (u.cardId == CardId.MUSKETEER_OTDR || u.cardId == CardId.CANNON_TURRET || u.cardId == CardId.CANNON_CART_TURBO)) {
                            soundEngine.play(SoundId.CANNON_SHOT)
                        }
                    } else {
                        // Melee or instant laser/arc strike
                        nextShake = executeImmediateStrike(
                            u = u,
                            targetIsUnit = targetIsUnit,
                            enemyUnitIdx = enemyUnitIdx,
                            enemyTowerIdx = enemyTowerIdx,
                            enemyTeam = enemyTeam,
                            targetX = targetX,
                            targetY = targetY,
                            dealt = dealt,
                            dmgMult = dmgMult,
                            isCrit = isCrit,
                            isPlayerUnit = isPlayerUnit,
                            towerDmgMultPlayer = towerDmgMultPlayer,
                            chaosMods = chaosMods,
                            unitsList = unitsList,
                            towersList = towersList,
                            vfxList = vfxList,
                            decalsList = decalsList,
                            currentShake = nextShake
                        ) { healedUnit ->
                            u = healedUnit
                        }
                    }

                    u = u.copy(attackTimerSec = u.attackSpeedSec, attackRecoilSec = 0.18f, heroWindupSec = -1f)
                }
                unitsList[i] = u
                continue
            }

            // SEEKING state: Waypoint / Bridge Navigation + Soft Separation Steering
            if (u.heroWindupSec >= 0f) u = u.copy(heroWindupSec = -1f)
            if (!u.isBuilding && u.speedUnitsPerSec > 0f) {
                var navX = targetX
                var navY = targetY

                val crossingToTop = u.y >= BattleEngine.TRENCH_BOTTOM && navY <= BattleEngine.TRENCH_TOP
                val crossingToBottom = u.y <= BattleEngine.TRENCH_TOP && navY >= BattleEngine.TRENCH_BOTTOM
                val needsTrenchCross = crossingToTop || crossingToBottom

                if (needsTrenchCross && !u.isFlying) {
                    if (u.canJumpTrench) {
                        val nearBottomEdge = crossingToTop && u.y <= BattleEngine.TRENCH_BOTTOM + 0.55f
                        val nearTopEdge = crossingToBottom && u.y >= BattleEngine.TRENCH_TOP - 0.55f
                        if (nearBottomEdge || nearTopEdge) {
                            val landingY = if (crossingToTop) BattleEngine.TRENCH_TOP - 0.45f else BattleEngine.TRENCH_BOTTOM + 0.45f
                            vfxList.add(RingExplosionVfx(ids.nextVfxId(), u.x, u.y, 1.3f, RingColorKind.BRUCE_BARK_GOLD, L10n.t(lang, "ПРЫГ!", "SALTO!")))
                            if (u.team == Team.PLAYER) {
                                soundEngine.play(SoundId.BRUCE_BARK)
                                hapticHelper.doublePulse()
                            }
                            unitsList[i] = u.copy(
                                thinkingState = ThinkingState.JUMPING,
                                jumpProgress = 0f,
                                jumpStartY = u.y,
                                jumpTargetY = landingY
                            )
                            continue
                        }
                    } else {
                        val bridgeX = if (abs(u.x - BattleEngine.LEFT_BRIDGE_X) <= abs(u.x - BattleEngine.RIGHT_BRIDGE_X)) {
                            BattleEngine.LEFT_BRIDGE_X
                        } else {
                            BattleEngine.RIGHT_BRIDGE_X
                        }
                        if (abs(u.x - bridgeX) > 0.7f) {
                            navX = bridgeX
                            navY = if (crossingToTop) BattleEngine.TRENCH_BOTTOM + 0.1f else BattleEngine.TRENCH_TOP - 0.1f
                        }
                    }
                }

                val dx = navX - u.x
                val dy = navY - u.y
                val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                val bruceHeroSpeed = if (u.team == Team.PLAYER && u.cardId == CardId.BRUCE &&
                    (progress.selectedBrigadier == BrigadierId.BRUCE_PRO || progress.partnerBrigadier == BrigadierId.BRUCE_PRO)
                ) 1.15f else 1f
                val stepDist = u.speedUnitsPerSec * bruceHeroSpeed * hasteMult * dt

                val (sepX, sepY) = computeSeparationVector(u, snapshotPositions)
                val moveX = (dx / dist) * stepDist + sepX * dt
                val moveY = (dy / dist) * stepDist + sepY * dt

                val nx = (u.x + moveX).coerceIn(0.8f, BattleEngine.ARENA_WIDTH - 0.8f)
                val ny = (u.y + moveY).coerceIn(1.2f, BattleEngine.ARENA_HEIGHT - 1.2f)
                u = u.copy(
                    x = nx,
                    y = ny,
                    facingUp = dy < 0f,
                    thinkingState = ThinkingState.SEEKING
                )
            } else {
                u = u.copy(thinkingState = ThinkingState.IDLE)
            }

            unitsList[i] = u
        }

        return nextShake
    }

    fun processDeaths(
        lang: AppLanguage,
        unitsList: MutableList<ActiveUnit>,
        towersList: MutableList<ArenaTower>,
        newlySpawnedUnits: MutableList<ActiveUnit>,
        vfxList: MutableList<BattleVfx>,
        decalsList: MutableList<BloodDecal>,
        chaosMods: Set<ChaosModifierId>,
        cardManager: CardDeckManager,
        currentShake: Float
    ): Float {
        var nextShake = currentShake
        val processedDeaths = mutableSetOf<Int>()
        while (true) {
            val deathIndex = unitsList.indexOfFirst { it.hp <= 0 && it.uid !in processedDeaths }
            if (deathIndex < 0) break
            val u = unitsList[deathIndex]
            processedDeaths.add(u.uid)

            if (u.isBiological) {
                BattleVfxHelper.emitParticles(ids, vfxList, u.x, u.y, ParticleKind.BLOOD_DROP, 14, 4.5f)
                if (decalsList.size < 45) {
                    decalsList.add(BloodDecal(ids.nextVfxId(), u.x, u.y, radiusUnits = 0.55f + rng.nextFloat() * 0.35f))
                }
            } else {
                BattleVfxHelper.emitExplosionBurst(ids, vfxList, u.x, u.y, small = false, countScale = if (u.isBossUnit) 2 else 1)
                soundEngine.play(SoundId.EXPLOSION_BLAST)
                nextShake = max(nextShake, if (u.isBossUnit) 0.9f else 0.55f)
            }

            if (u.deathExplosionDamage > 0 && u.deathExplosionRadius > 0f) {
                val enemyTeam = if (u.team == Team.PLAYER) Team.BOT else Team.PLAYER
                for (j in unitsList.indices) {
                    val cand = unitsList[j]
                    if (cand.team == enemyTeam && cand.hp > 0 && hypot(cand.x - u.x, cand.y - u.y) <= u.deathExplosionRadius) {
                        unitsList[j] = BattleVfxHelper.applyDamageToUnit(cand, u.deathExplosionDamage).copy(hitFlashSec = 0.2f)
                    }
                }
                for (j in towersList.indices) {
                    val tw = towersList[j]
                    if (tw.team == enemyTeam && !tw.isDestroyed && hypot(tw.x - u.x, tw.y - u.y) <= u.deathExplosionRadius + 0.8f) {
                        towersList[j] = tw.copy(hp = (tw.hp - u.deathExplosionDamage).coerceAtLeast(0), hitFlashSec = 0.2f, isActive = true)
                    }
                }
                if (u.cardId == CardId.LESHA_PINK_PHANTOM) {
                    vfxList.add(RingExplosionVfx(ids.nextVfxId(), u.x, u.y, u.deathExplosionRadius, RingColorKind.POISON_GREEN, "PRRRT!", durationSec = 1.2f))
                    BattleVfxHelper.emitParticles(ids, vfxList, u.x, u.y, ParticleKind.POISON_BUBBLE, 18, 3f)
                    soundEngine.play(SoundId.PHANTOM_FART)
                } else {
                    vfxList.add(RingExplosionVfx(ids.nextVfxId(), u.x, u.y, u.deathExplosionRadius, RingColorKind.TOWER_BOOM, "BOOM!"))
                    BattleVfxHelper.emitExplosionBurst(ids, vfxList, u.x, u.y, small = false, countScale = 2)
                }
                nextShake = max(nextShake, 0.85f)
            }

            if (u.deathSpawnId != null && u.deathSpawnCount > 0) {
                val spawnDef = CardCatalog.get(u.deathSpawnId)
                for (k in 0 until u.deathSpawnCount) {
                    val offsetX = (k - (u.deathSpawnCount - 1) / 2f) * 1.15f
                    newlySpawnedUnits.add(
                        cardManager.buildUnit(
                            spawnDef,
                            u.team,
                            u.level,
                            (u.x + offsetX).coerceIn(1f, BattleEngine.ARENA_WIDTH - 1f),
                            u.y,
                            if (u.team == Team.PLAYER) chaosMods else emptySet()
                        )
                    )
                }
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), u.x, u.y, 1.9f, RingColorKind.BOSCH_SHOCK, L10n.t(lang, "ДЕСАНТ!", "RINFORZI!")))
            } else if (u.team == Team.PLAYER && !u.isClone && u.cardId != CardId.UZK_CREW && u.cardId != CardId.CABLE_SWARM &&
                chaosMods.contains(ChaosModifierId.GLOBAL_CLONE_ON_DEATH)
            ) {
                newlySpawnedUnits.add(
                    cardManager.buildUnit(CardCatalog.get(CardId.UZK_CREW), Team.PLAYER, u.level, u.x, u.y, chaosMods).copy(isClone = true)
                )
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), u.x, u.y, 1.3f, RingColorKind.CHAOS_VIOLET, "REBIRTH!"))
            }
        }
        return nextShake
    }

    fun stepTowers(
        dt: Float,
        lang: AppLanguage,
        prevTowers: List<ArenaTower>,
        towersList: MutableList<ArenaTower>,
        survivingUnits: MutableList<ActiveUnit>,
        projectilesOut: MutableList<BattleProjectile>,
        vfxList: MutableList<BattleVfx>,
        currentShake: Float
    ): Float {
        var nextShake = currentShake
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
                // Sticky tower targeting: keep shooting locked unit while alive & in range
                var victim = t.targetUid?.let { tid ->
                    survivingUnits.firstOrNull {
                        it.uid == tid && it.team == enemyTeam && it.hp > 0 && hypot(it.x - t.x, it.y - t.y) <= t.range
                    }
                }
                if (victim == null) {
                    victim = survivingUnits
                        .filter { it.team == enemyTeam && it.hp > 0 && hypot(it.x - t.x, it.y - t.y) <= t.range }
                        .minByOrNull { hypot(it.x - t.x, it.y - t.y) }
                }

                if (victim != null) {
                    val laserDmg = if (t.team == Team.PLAYER &&
                        (progress.selectedBrigadier == BrigadierId.MARCO || progress.partnerBrigadier == BrigadierId.MARCO)
                    ) (t.damage * 1.10f).toInt() else t.damage
                    projectilesOut.add(projectileSystem.spawnTowerProjectile(t, victim, laserDmg))
                    if (t.team == Team.PLAYER) {
                        soundEngine.play(SoundId.CANNON_SHOT)
                    }
                    t = t.copy(attackCooldownSec = 0.85f, targetUid = victim.uid)
                } else {
                    t = t.copy(targetUid = null)
                }
            }
            towersList[i] = t
        }

        // Collapse explosions & screen shake
        for (i in towersList.indices) {
            val prevTower = prevTowers.getOrNull(i) ?: continue
            val nowTower = towersList[i]
            if (!prevTower.isDestroyed && nowTower.isDestroyed) {
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), nowTower.x, nowTower.y, 3.6f, RingColorKind.TOWER_BOOM, L10n.t(lang, "БУМ!", "BOOM!")))
                BattleVfxHelper.emitExplosionBurst(ids, vfxList, nowTower.x, nowTower.y, small = false, countScale = 2)
                nextShake = 1.0f
                soundEngine.play(SoundId.TOWER_DESTROY)
                hapticHelper.heavyImpact()
            }
        }
        return nextShake
    }

    private data class TargetAcquisition(
        val targetUid: Int?,
        val targetTowerId: String?,
        val targetUnitIdx: Int?,
        val targetTowerIdx: Int?,
        val targetDist: Float,
        val targetX: Float,
        val targetY: Float
    )

    private fun acquireOrValidateTarget(
        u: ActiveUnit,
        units: List<ActiveUnit>,
        towers: List<ArenaTower>,
        enemyTeam: Team,
        aggroRange: Float
    ): TargetAcquisition {
        // 1. Validate sticky unit lock
        if (!u.buildingsOnly && u.targetUid != null) {
            val lockedIdx = units.indexOfFirst { it.uid == u.targetUid && it.team == enemyTeam && it.hp > 0 }
            if (lockedIdx >= 0) {
                val locked = units[lockedIdx]
                val d = hypot(locked.x - u.x, locked.y - u.y)
                if (!locked.isFlying || u.canHitAir) {
                    if (d <= max(aggroRange * 1.15f, u.rangeUnits + 0.5f)) {
                        return TargetAcquisition(locked.uid, null, lockedIdx, null, d, locked.x, locked.y)
                    }
                }
            }
        }

        // 2. Check nearest enemy unit / building
        val bestUnitIdx = findBestEnemyUnitIndex(u, units, enemyTeam)
        val bestTowerIdx = findBestEnemyTowerIndex(u, towers, enemyTeam)

        val unitDist = if (bestUnitIdx != null) {
            val eu = units[bestUnitIdx]
            hypot(eu.x - u.x, eu.y - u.y)
        } else Float.MAX_VALUE

        val towerDist = if (bestTowerIdx != null) {
            val et = towers[bestTowerIdx]
            hypot(et.x - u.x, et.y - u.y)
        } else Float.MAX_VALUE

        // Sticky tower target until an enemy troop steps inside aggro range
        val takeUnit = (!u.buildingsOnly && bestUnitIdx != null && (unitDist <= towerDist || unitDist <= aggroRange)) ||
            (u.buildingsOnly && bestUnitIdx != null && unitDist <= aggroRange)

        return if (takeUnit) {
            val eu = units[bestUnitIdx!!]
            TargetAcquisition(eu.uid, null, bestUnitIdx, bestTowerIdx, unitDist, eu.x, eu.y)
        } else if (bestTowerIdx != null) {
            val et = towers[bestTowerIdx]
            TargetAcquisition(null, et.id, null, bestTowerIdx, towerDist, et.x, et.y)
        } else {
            TargetAcquisition(null, null, null, null, Float.MAX_VALUE, u.x, u.y)
        }
    }

    private fun computeSeparationVector(u: ActiveUnit, others: List<ActiveUnit>): Pair<Float, Float> {
        var pushX = 0f
        var pushY = 0f
        for (other in others) {
            if (other.uid == u.uid || other.hp <= 0 || other.isBuilding) continue
            if (other.isFlying != u.isFlying) continue
            val minSep = u.collisionRadius + other.collisionRadius
            val dx = u.x - other.x
            val dy = u.y - other.y
            val dist = hypot(dx, dy)
            if (dist < minSep && dist > 0.0001f) {
                val overlap = (minSep - dist) / minSep
                val strength = overlap * 2.4f
                pushX += (dx / dist) * strength
                pushY += (dy / dist) * strength
            }
        }
        return pushX.coerceIn(-2.2f, 2.2f) to pushY.coerceIn(-2.2f, 2.2f)
    }

    private fun executeImmediateStrike(
        u: ActiveUnit,
        targetIsUnit: Boolean,
        enemyUnitIdx: Int?,
        enemyTowerIdx: Int?,
        enemyTeam: Team,
        targetX: Float,
        targetY: Float,
        dealt: Int,
        dmgMult: Float,
        isCrit: Boolean,
        isPlayerUnit: Boolean,
        towerDmgMultPlayer: Float,
        chaosMods: Set<ChaosModifierId>,
        unitsList: MutableList<ActiveUnit>,
        towersList: MutableList<ArenaTower>,
        vfxList: MutableList<BattleVfx>,
        decalsList: MutableList<BloodDecal>,
        currentShake: Float,
        onSelfHealed: (ActiveUnit) -> Unit
    ): Float {
        var nextShake = currentShake
        when (u.cardId) {
            CardId.RICK_MORTY -> {
                vfxList.add(LaserBeamVfx(ids.nextVfxId(), u.x - 0.18f, u.y, targetX, targetY, isElectricArc = true, isPlayer = isPlayerUnit))
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), targetX, targetY, u.splashRadius, RingColorKind.POISON_GREEN, "PORTAL!"))
                BattleVfxHelper.emitParticles(ids, vfxList, targetX, targetY, ParticleKind.ELECTRIC_SPARK, 8, 3f)
                nextShake = max(nextShake, 0.42f)
                soundEngine.play(SoundId.WELDER_ARC)
            }
            CardId.ROMA_DEATH_SPLICER -> {
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), u.x, u.y, u.splashRadius, RingColorKind.OTDR_CYAN, "DEATH SPLICE!", durationSec = 0.85f))
                BattleVfxHelper.emitExplosionBurst(ids, vfxList, u.x, u.y, small = false)
                nextShake = max(nextShake, 0.72f)
                soundEngine.play(SoundId.WELDER_ARC)
            }
            CardId.VADIK_THUNDER_RIDER, CardId.VADIK_CRIMSON_PANDA -> {
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), targetX, targetY, 1.6f, RingColorKind.BRUCE_BARK_GOLD, if (isCrit) "CHARGE!" else null))
                BattleVfxHelper.emitExplosionBurst(ids, vfxList, targetX, targetY, small = true)
                nextShake = max(nextShake, 0.35f)
                soundEngine.play(if (u.cardId == CardId.VADIK_THUNDER_RIDER) SoundId.BRUCE_BARK else SoundId.BOSCH_IMPACT)
            }
            CardId.LESHA_PINK_PHANTOM -> {
                vfxList.add(LaserBeamVfx(ids.nextVfxId(), u.x, u.y, targetX, targetY, isElectricArc = false, isPlayer = false))
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), targetX, targetY, 0.8f, RingColorKind.CHAOS_VIOLET))
                soundEngine.play(SoundId.PHANTOM_SHOT)
            }
            CardId.SUMITOMO_WELDER, CardId.FOREMAN_WITCH, CardId.ELECTRO_WIZARD_TECH, CardId.INFERNO_LASER_TOWER -> {
                vfxList.add(LaserBeamVfx(ids.nextVfxId(), u.x, u.y, targetX, targetY, isElectricArc = true, isPlayer = isPlayerUnit))
                BattleVfxHelper.emitParticles(ids, vfxList, targetX, targetY, ParticleKind.ELECTRIC_SPARK, 6, 3.2f)
                if (isPlayerUnit) soundEngine.play(SoundId.WELDER_ARC)
            }
            CardId.BOSCH_HAMMER, CardId.COIL_192, CardId.EXCAVATOR_GOLEM, CardId.MEGA_EXCAVATOR -> {
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), targetX, targetY, 1.45f, RingColorKind.BOSCH_SHOCK))
                BattleVfxHelper.emitExplosionBurst(ids, vfxList, targetX, targetY, small = true)
                nextShake = max(nextShake, 0.38f)
                if (isPlayerUnit) {
                    soundEngine.play(SoundId.BOSCH_IMPACT)
                    hapticHelper.doublePulse()
                }
            }
            CardId.SPARKY_GEN -> {
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), targetX, targetY, u.splashRadius, RingColorKind.OTDR_CYAN, "10 kV!"))
                BattleVfxHelper.emitExplosionBurst(ids, vfxList, targetX, targetY, small = false)
                nextShake = max(nextShake, 0.65f)
                if (isPlayerUnit) {
                    soundEngine.play(SoundId.SPELL_LIGHTNING)
                    hapticHelper.heavyImpact()
                }
            }
            CardId.VALKYRIE_SAW -> {
                vfxList.add(RingExplosionVfx(ids.nextVfxId(), u.x, u.y, u.splashRadius, RingColorKind.BRUCE_BARK_GOLD, "360°"))
                BattleVfxHelper.emitParticles(ids, vfxList, u.x, u.y, ParticleKind.ELECTRIC_SPARK, 8, 4.0f)
                if (isPlayerUnit) soundEngine.play(SoundId.BOSCH_IMPACT)
            }
            CardId.LASER_DRAGON, CardId.WIZARD_INFERNO_ARC -> {
                vfxList.add(LaserBeamVfx(ids.nextVfxId(), u.x, u.y, targetX, targetY, isElectricArc = true, isPlayer = isPlayerUnit))
                BattleVfxHelper.emitExplosionBurst(ids, vfxList, targetX, targetY, small = true)
            }
            CardId.DEAD_END_CLOSURE, CardId.SNIPER_VIKTOR, CardId.MAGIC_ARCHER_LASER,
            CardId.ROYAL_GIANT_LASER, CardId.XBOW_OPTIC_TURRET, CardId.URAMAKI_SHRINE_BUILDING -> {
                vfxList.add(LaserBeamVfx(ids.nextVfxId(), u.x, u.y, targetX, targetY, isElectricArc = false, isPlayer = isPlayerUnit))
                BattleVfxHelper.emitParticles(ids, vfxList, targetX, targetY, ParticleKind.ELECTRIC_SPARK, 4, 2.2f)
            }
            CardId.PNEUMATIC_PRINCE, CardId.SHIELD_NIKO, CardId.GOLDEN_FOREMAN, CardId.DARK_DUCT_KNIGHT -> {
                if (dmgMult > 1f) {
                    vfxList.add(RingExplosionVfx(ids.nextVfxId(), targetX, targetY, 1.55f, RingColorKind.BRUCE_BARK_GOLD, "x${dmgMult.toInt()}!"))
                    if (isPlayerUnit) soundEngine.play(SoundId.BOSCH_IMPACT)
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
                            unitsList[j] = BattleVfxHelper.applyDamageToUnit(cand, dealt).copy(
                                stunTimerSec = max(cand.stunTimerSec, extraStun),
                                targetUid = if (extraStun > 0f) null else cand.targetUid,
                                targetTowerId = if (extraStun > 0f) null else cand.targetTowerId,
                                hitFlashSec = 0.14f
                            )
                            totalDealtThisStrike += dealt
                            BattleVfxHelper.spawnHitFeedback(ids, cand.x, cand.y, cand.isBiological, dealt, isCrit, vfxList, decalsList)
                        }
                    }
                }
            } else {
                val victim = unitsList[enemyUnitIdx]
                val stunExtra = if ((u.cardId == CardId.BRUCE || u.cardId == CardId.VADIK_THUNDER_RIDER ||
                        u.cardId == CardId.SHIELD_NIKO || u.cardId == CardId.ELECTRO_WIZARD_TECH) &&
                    (dmgMult > 1f || u.cardId == CardId.ELECTRO_WIZARD_TECH)
                ) u.stunDurationOnDashSec else 0f
                unitsList[enemyUnitIdx] = BattleVfxHelper.applyDamageToUnit(victim, dealt).copy(
                    stunTimerSec = max(victim.stunTimerSec, stunExtra),
                    targetUid = if (stunExtra > 0f) null else victim.targetUid,
                    targetTowerId = if (stunExtra > 0f) null else victim.targetTowerId,
                    hitFlashSec = 0.14f
                )
                totalDealtThisStrike += dealt
                BattleVfxHelper.spawnHitFeedback(ids, victim.x, victim.y, victim.isBiological, dealt, isCrit, vfxList, decalsList)
            }
        } else if (enemyTowerIdx != null) {
            if (u.cardId == CardId.ROMA_DEATH_SPLICER) {
                for (j in unitsList.indices) {
                    val cand = unitsList[j]
                    if (cand.team == enemyTeam && cand.hp > 0 && hypot(cand.x - u.x, cand.y - u.y) <= u.splashRadius) {
                        unitsList[j] = BattleVfxHelper.applyDamageToUnit(cand, dealt).copy(hitFlashSec = 0.14f)
                        totalDealtThisStrike += dealt
                        BattleVfxHelper.spawnHitFeedback(ids, cand.x, cand.y, cand.isBiological, dealt, isCrit, vfxList, decalsList)
                    }
                }
            }
            val tower = towersList[enemyTowerIdx]
            val towerDealt = if (isPlayerUnit) (dealt * towerDmgMultPlayer).toInt() else dealt
            val newHp = (tower.hp - towerDealt).coerceAtLeast(0)
            towersList[enemyTowerIdx] = tower.copy(hp = newHp, hitFlashSec = 0.14f, isActive = true)
            totalDealtThisStrike += towerDealt
            BattleVfxHelper.emitParticles(ids, vfxList, tower.x, tower.y, ParticleKind.METAL_SHARD, 5, 3.0f)
            if (isCrit) {
                vfxList.add(FloatingNumberVfx(ids.nextVfxId(), tower.x, tower.y - 0.8f, "-$towerDealt!", isCrit = true))
            }
            if (tower.kind != TowerKind.ARLO && newHp <= 0) {
                val arloIdx = towersList.indexOfFirst { it.team == enemyTeam && it.kind == TowerKind.ARLO }
                if (arloIdx >= 0) {
                    towersList[arloIdx] = towersList[arloIdx].copy(isActive = true)
                }
            }
        }

        if (isPlayerUnit && chaosMods.contains(ChaosModifierId.GLOBAL_VAMPIRISM) && totalDealtThisStrike > 0 && !u.isClone) {
            val vampHeal = (totalDealtThisStrike * 0.30f).toInt().coerceAtLeast(8)
            onSelfHealed(u.copy(hp = (u.hp + vampHeal).coerceAtMost(u.maxHp)))
        }

        return nextShake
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
