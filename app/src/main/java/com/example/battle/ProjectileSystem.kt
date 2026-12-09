package com.example.battle

import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.CardId
import com.example.model.ChaosModifierId
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * UnityRoyale-Public inspired ProjectileManager:
 * Models flying ballistic/homing projectiles for ranged Placeables and Arena Towers,
 * dealing damage and splash/status effects upon impact rather than instant hitscan.
 */
internal class ProjectileSystem(
    private val soundEngine: SoundEngine,
    private val hapticHelper: HapticHelper,
    private val ids: BattleIdAllocator
) {
    fun classifyAttackStyle(cardId: CardId): AttackStyle = when (cardId) {
        // Electric / Continuous Beam units & towers
        CardId.SUMITOMO_WELDER,
        CardId.ELECTRO_WIZARD_TECH,
        CardId.INFERNO_LASER_TOWER,
        CardId.FOREMAN_WITCH,
        CardId.SPARKY_GEN,
        CardId.RICK_MORTY -> AttackStyle.BEAM_ELECTRIC

        CardId.LASER_DRAGON,
        CardId.WIZARD_INFERNO_ARC,
        CardId.DEAD_END_CLOSURE,
        CardId.SNIPER_VIKTOR,
        CardId.MAGIC_ARCHER_LASER,
        CardId.ROYAL_GIANT_LASER,
        CardId.XBOW_OPTIC_TURRET,
        CardId.URAMAKI_SHRINE_BUILDING,
        CardId.LESHA_PINK_PHANTOM -> AttackStyle.BEAM_LASER

        // Ballistic Projectile Ranged Troops & Buildings
        CardId.FIRECRACKER_FLARE -> AttackStyle.PROJECTILE_FLARE
        CardId.BALLOON_ZEPPELIN,
        CardId.SOY_BOMBER,
        CardId.CABLE_BOMBER,
        CardId.BOMB_TOWER_BUNKER -> AttackStyle.PROJECTILE_BOMB
        CardId.MORTAR_TRENCH -> AttackStyle.PROJECTILE_MORTAR
        CardId.ICE_TECH_MAGE -> AttackStyle.PROJECTILE_ICE
        CardId.EXECUTIONER_SAW -> AttackStyle.PROJECTILE_SAW
        CardId.TRENCH_ZAPPER_DUO,
        CardId.FIBER_FISHERMAN -> AttackStyle.PROJECTILE_ORB

        CardId.ARCHER_LASER,
        CardId.MUSKETEER_OTDR,
        CardId.THREE_MUSKETEERS_OTDR,
        CardId.DRONE_MINI,
        CardId.AIR_DRONES_PACK,
        CardId.PATCH_SPEAR_GOBLINS,
        CardId.SOLDER_DART_TECH,
        CardId.CABLE_GANG,
        CardId.LASER_PRINCESS,
        CardId.HUNTER_SHOTGUN,
        CardId.SKELETON_DRAGONS,
        CardId.MOTHER_OPTIC_WITCH,
        CardId.CANNON_CART_TURBO,
        CardId.CANNON_TURRET -> AttackStyle.PROJECTILE_BOLT

        else -> AttackStyle.MELEE
    }

    fun spawnUnitProjectile(
        shooter: ActiveUnit,
        style: AttackStyle,
        targetX: Float,
        targetY: Float,
        targetUid: Int?,
        targetTowerId: String?,
        damage: Int,
        isCrit: Boolean,
        stunDurationSec: Float
    ): BattleProjectile {
        val (kind, speed, arc) = when (style) {
            AttackStyle.PROJECTILE_FLARE -> Triple(ProjectileKind.ROCKET_FLARE, 11.5f, 0.55f)
            AttackStyle.PROJECTILE_BOMB -> Triple(
                ProjectileKind.BOMB_SHELL,
                if (shooter.cardId == CardId.BALLOON_ZEPPELIN) 9.0f else 8.8f,
                if (shooter.cardId == CardId.BALLOON_ZEPPELIN) 0.35f else 1.25f
            )
            AttackStyle.PROJECTILE_MORTAR -> Triple(ProjectileKind.MORTAR_SHELL, 6.8f, 2.4f)
            AttackStyle.PROJECTILE_ICE -> Triple(ProjectileKind.ICE_SHARD, 11.0f, 0.45f)
            AttackStyle.PROJECTILE_SAW -> Triple(ProjectileKind.SAW_DISC, 10.5f, 0.15f)
            AttackStyle.PROJECTILE_ORB -> Triple(ProjectileKind.ELECTRIC_ORB, 10.0f, 0.4f)
            else -> Triple(ProjectileKind.LASER_BOLT, 13.5f, 0.3f)
        }
        val groundOnlySplash = shooter.cardId == CardId.SOY_BOMBER ||
            shooter.cardId == CardId.CABLE_BOMBER ||
            shooter.cardId == CardId.BOMB_TOWER_BUNKER ||
            shooter.cardId == CardId.MORTAR_TRENCH ||
            shooter.cardId == CardId.BALLOON_ZEPPELIN

        return BattleProjectile(
            id = ids.nextVfxId(),
            kind = kind,
            team = shooter.team,
            sourceUnitUid = shooter.uid,
            sourceCardId = shooter.cardId,
            fromX = shooter.x,
            fromY = shooter.y,
            x = shooter.x,
            y = shooter.y,
            z = if (shooter.isFlying) 0.95f else 0.55f,
            targetX = targetX,
            targetY = targetY,
            targetUid = targetUid,
            targetTowerId = targetTowerId,
            speedUnitsPerSec = speed,
            arcHeight = arc,
            progress = 0f,
            damage = damage,
            splashRadius = shooter.splashRadius,
            canHitAir = shooter.canHitAir,
            stunDurationSec = stunDurationSec,
            freezeDurationSec = shooter.freezeOnHitSec,
            isCrit = isCrit,
            groundOnlySplash = groundOnlySplash
        )
    }

    fun spawnTowerProjectile(
        tower: ArenaTower,
        victim: ActiveUnit,
        damage: Int
    ): BattleProjectile {
        return BattleProjectile(
            id = ids.nextVfxId(),
            kind = ProjectileKind.TOWER_BOLT,
            team = tower.team,
            sourceUnitUid = null,
            sourceCardId = null,
            fromX = tower.x,
            fromY = tower.y - 0.5f,
            x = tower.x,
            y = tower.y - 0.5f,
            z = 1.05f,
            targetX = victim.x,
            targetY = victim.y,
            targetUid = victim.uid,
            targetTowerId = null,
            speedUnitsPerSec = 14.5f,
            arcHeight = 0.55f,
            progress = 0f,
            damage = damage,
            splashRadius = 0f,
            canHitAir = true
        )
    }

    fun stepProjectiles(
        projectiles: List<BattleProjectile>,
        dt: Float,
        unitsList: MutableList<ActiveUnit>,
        towersList: MutableList<ArenaTower>,
        vfxList: MutableList<BattleVfx>,
        decalsList: MutableList<BloodDecal>,
        chaosMods: Set<ChaosModifierId>,
        towerDmgMultPlayer: Float,
        currentShake: Float
    ): Pair<MutableList<BattleProjectile>, Float> {
        val active = mutableListOf<BattleProjectile>()
        var nextShake = currentShake

        for (raw in projectiles) {
            // Update homing target coordinates while target is still alive (non-mortar projectiles)
            var tx = raw.targetX
            var ty = raw.targetY
            if (raw.kind != ProjectileKind.MORTAR_SHELL) {
                if (raw.targetUid != null) {
                    val tu = unitsList.firstOrNull { it.uid == raw.targetUid && it.hp > 0 }
                    if (tu != null) {
                        tx = tu.x
                        ty = tu.y
                    }
                } else if (raw.targetTowerId != null) {
                    val tt = towersList.firstOrNull { it.id == raw.targetTowerId && !it.isDestroyed }
                    if (tt != null) {
                        tx = tt.x
                        ty = tt.y
                    }
                }
            }

            val totalDist = hypot(tx - raw.fromX, ty - raw.fromY).coerceAtLeast(0.45f)
            val nextProgress = (raw.progress + (raw.speedUnitsPerSec * dt) / totalDist).coerceAtMost(1f)
            val curX = raw.fromX + (tx - raw.fromX) * nextProgress
            val curY = raw.fromY + (ty - raw.fromY) * nextProgress
            val curZ = 0.45f * (1f - nextProgress) + sin(nextProgress * PI.toFloat()) * raw.arcHeight

            if (nextProgress < 1f) {
                active.add(
                    raw.copy(
                        x = curX,
                        y = curY,
                        z = curZ,
                        targetX = tx,
                        targetY = ty,
                        progress = nextProgress
                    )
                )
                continue
            }

            // Impact! Deliver single-target or splash damage
            val enemyTeam = if (raw.team == Team.PLAYER) Team.BOT else Team.PLAYER
            val isPlayerShot = raw.team == Team.PLAYER
            var totalDealt = 0

            if (raw.splashRadius > 0f) {
                for (j in unitsList.indices) {
                    val cand = unitsList[j]
                    if (cand.team == enemyTeam && cand.hp > 0) {
                        if (raw.groundOnlySplash && cand.isFlying) continue
                        if (!raw.canHitAir && cand.isFlying) continue
                        if (hypot(cand.x - tx, cand.y - ty) <= raw.splashRadius) {
                            val resetTarget = raw.stunDurationSec > 0f
                            unitsList[j] = BattleVfxHelper.applyDamageToUnit(cand, raw.damage).copy(
                                stunTimerSec = max(cand.stunTimerSec, raw.stunDurationSec),
                                freezeTimerSec = max(cand.freezeTimerSec, raw.freezeDurationSec),
                                targetUid = if (resetTarget) null else cand.targetUid,
                                targetTowerId = if (resetTarget) null else cand.targetTowerId,
                                hitFlashSec = 0.14f
                            )
                            totalDealt += raw.damage
                            BattleVfxHelper.spawnHitFeedback(ids, cand.x, cand.y, cand.isBiological, raw.damage, raw.isCrit, vfxList, decalsList)
                        }
                    }
                }
                if (raw.targetTowerId != null || raw.kind == ProjectileKind.MORTAR_SHELL || raw.kind == ProjectileKind.BOMB_SHELL) {
                    for (tj in towersList.indices) {
                        val tw = towersList[tj]
                        if (tw.team == enemyTeam && !tw.isDestroyed && hypot(tw.x - tx, tw.y - ty) <= raw.splashRadius + 0.85f) {
                            val tDmg = if (isPlayerShot) (raw.damage * towerDmgMultPlayer).toInt() else raw.damage
                            val newHp = (tw.hp - tDmg).coerceAtLeast(0)
                            towersList[tj] = tw.copy(hp = newHp, hitFlashSec = 0.14f, isActive = true)
                            totalDealt += tDmg
                            activateEnemyArloIfNeeded(tw, newHp, enemyTeam, towersList)
                        }
                    }
                }
            } else if (raw.targetUid != null) {
                val victimIdx = unitsList.indexOfFirst { it.uid == raw.targetUid && it.hp > 0 }
                if (victimIdx >= 0) {
                    val victim = unitsList[victimIdx]
                    val resetTarget = raw.stunDurationSec > 0f
                    unitsList[victimIdx] = BattleVfxHelper.applyDamageToUnit(victim, raw.damage).copy(
                        stunTimerSec = max(victim.stunTimerSec, raw.stunDurationSec),
                        freezeTimerSec = max(victim.freezeTimerSec, raw.freezeDurationSec),
                        targetUid = if (resetTarget) null else victim.targetUid,
                        targetTowerId = if (resetTarget) null else victim.targetTowerId,
                        hitFlashSec = 0.14f
                    )
                    totalDealt += raw.damage
                    BattleVfxHelper.spawnHitFeedback(ids, victim.x, victim.y, victim.isBiological, raw.damage, raw.isCrit, vfxList, decalsList)
                } else {
                    // Target perished before arrival: tiny spark at last target coords
                    BattleVfxHelper.emitParticles(ids, vfxList, tx, ty, ParticleKind.ELECTRIC_SPARK, 3, 2.0f)
                }
            } else if (raw.targetTowerId != null) {
                val tIdx = towersList.indexOfFirst { it.id == raw.targetTowerId && !it.isDestroyed }
                if (tIdx >= 0) {
                    val tw = towersList[tIdx]
                    val tDmg = if (isPlayerShot) (raw.damage * towerDmgMultPlayer).toInt() else raw.damage
                    val newHp = (tw.hp - tDmg).coerceAtLeast(0)
                    towersList[tIdx] = tw.copy(hp = newHp, hitFlashSec = 0.14f, isActive = true)
                    totalDealt += tDmg
                    BattleVfxHelper.emitParticles(ids, vfxList, tw.x, tw.y, ParticleKind.METAL_SHARD, 5, 3.0f)
                    activateEnemyArloIfNeeded(tw, newHp, enemyTeam, towersList)
                }
            }

            // Vampirism Chaos Modifier heal on shooter unit
            if (isPlayerShot && raw.sourceUnitUid != null && totalDealt > 0 && chaosMods.contains(ChaosModifierId.GLOBAL_VAMPIRISM)) {
                val shooterIdx = unitsList.indexOfFirst { it.uid == raw.sourceUnitUid && it.hp > 0 && !it.isClone }
                if (shooterIdx >= 0) {
                    val su = unitsList[shooterIdx]
                    val heal = (totalDealt * 0.30f).toInt().coerceAtLeast(8)
                    unitsList[shooterIdx] = su.copy(hp = (su.hp + heal).coerceAtMost(su.maxHp))
                }
            }

            // Impact VFX & audio feedback
            when (raw.kind) {
                ProjectileKind.BOMB_SHELL, ProjectileKind.MORTAR_SHELL, ProjectileKind.ROCKET_FLARE -> {
                    vfxList.add(RingExplosionVfx(ids.nextVfxId(), tx, ty, raw.splashRadius.coerceAtLeast(1.35f), RingColorKind.BOSCH_SHOCK))
                    BattleVfxHelper.emitExplosionBurst(ids, vfxList, tx, ty, small = raw.kind != ProjectileKind.MORTAR_SHELL)
                    nextShake = max(nextShake, if (raw.kind == ProjectileKind.MORTAR_SHELL) 0.42f else 0.25f)
                    if (isPlayerShot) {
                        soundEngine.play(SoundId.BOSCH_IMPACT)
                        if (raw.kind == ProjectileKind.MORTAR_SHELL) hapticHelper.doublePulse()
                    }
                }
                ProjectileKind.ICE_SHARD -> {
                    vfxList.add(RingExplosionVfx(ids.nextVfxId(), tx, ty, raw.splashRadius.coerceAtLeast(1.2f), RingColorKind.ICE_BLUE))
                    BattleVfxHelper.emitParticles(ids, vfxList, tx, ty, ParticleKind.ICE_SHARD, 6, 2.8f)
                }
                ProjectileKind.ELECTRIC_ORB -> {
                    BattleVfxHelper.emitParticles(ids, vfxList, tx, ty, ParticleKind.ELECTRIC_SPARK, 6, 3.0f)
                }
                ProjectileKind.SAW_DISC -> {
                    vfxList.add(RingExplosionVfx(ids.nextVfxId(), tx, ty, raw.splashRadius.coerceAtLeast(1.4f), RingColorKind.BRUCE_BARK_GOLD))
                    BattleVfxHelper.emitParticles(ids, vfxList, tx, ty, ParticleKind.METAL_SHARD, 5, 3.2f)
                }
                ProjectileKind.TOWER_BOLT, ProjectileKind.LASER_BOLT -> {
                    BattleVfxHelper.emitParticles(ids, vfxList, tx, ty, ParticleKind.ELECTRIC_SPARK, 3, 2.2f)
                }
            }
        }

        return active to nextShake
    }

    private fun activateEnemyArloIfNeeded(
        tower: ArenaTower,
        newHp: Int,
        enemyTeam: Team,
        towersList: MutableList<ArenaTower>
    ) {
        if (tower.kind != TowerKind.ARLO && newHp <= 0) {
            val arloIdx = towersList.indexOfFirst { it.team == enemyTeam && it.kind == TowerKind.ARLO }
            if (arloIdx >= 0) {
                towersList[arloIdx] = towersList[arloIdx].copy(isActive = true)
            }
        }
    }
}
