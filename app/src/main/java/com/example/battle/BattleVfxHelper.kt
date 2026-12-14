package com.example.battle

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal class BattleIdAllocator(private val rng: Random) {
    private var nextUid = 1
    private var nextVfxId = 1

    fun nextUnitId(): Int = nextUid++
    fun nextVfxId(): Int = nextVfxId++
    fun nextRandomFloat(): Float = rng.nextFloat()
}

internal object BattleVfxHelper {

    fun applyDamageToUnit(unit: ActiveUnit, dmg: Int): ActiveUnit {
        if (dmg <= 0) return unit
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

    fun spawnHitFeedback(
        ids: BattleIdAllocator,
        x: Float,
        y: Float,
        isBiological: Boolean,
        dmg: Int,
        isCrit: Boolean,
        vfxList: MutableList<BattleVfx>,
        decalsList: MutableList<BloodDecal>
    ) {
        if (isBiological) {
            emitParticles(ids, vfxList, x, y, ParticleKind.BLOOD_DROP, if (isCrit) 10 else 5, 3.6f)
            if (isCrit && decalsList.size < 45) {
                decalsList.add(BloodDecal(ids.nextVfxId(), x, y, 0.48f))
            }
        } else {
            emitParticles(ids, vfxList, x, y, ParticleKind.ELECTRIC_SPARK, 5, 3.4f)
        }
        if (isCrit || dmg >= 85) {
            vfxList.add(
                FloatingNumberVfx(
                    id = ids.nextVfxId(),
                    x = x,
                    y = y - 0.5f,
                    text = if (isCrit) "КРИТ -$dmg!" else "-$dmg",
                    isCrit = isCrit
                )
            )
        }
    }

    fun emitParticles(
        ids: BattleIdAllocator,
        vfxList: MutableList<BattleVfx>,
        x: Float,
        y: Float,
        kind: ParticleKind,
        count: Int,
        speed: Float
    ) {
        repeat(count) {
            val angle = ids.nextRandomFloat() * 2f * PI.toFloat()
            val mag = speed * (0.45f + ids.nextRandomFloat() * 0.75f)
            vfxList.add(
                ParticleVfx(
                    id = ids.nextVfxId(),
                    x = x,
                    y = y,
                    z = 0.25f,
                    vx = cos(angle) * mag,
                    vy = sin(angle) * mag * 0.75f,
                    vz = 2.4f + ids.nextRandomFloat() * 3.5f,
                    sizeUnits = if (kind == ParticleKind.BLOOD_DROP) {
                        0.14f + ids.nextRandomFloat() * 0.14f
                    } else {
                        0.16f + ids.nextRandomFloat() * 0.18f
                    },
                    kind = kind,
                    durationSec = 0.45f + ids.nextRandomFloat() * 0.35f
                )
            )
        }
    }

    fun emitExplosionBurst(
        ids: BattleIdAllocator,
        vfxList: MutableList<BattleVfx>,
        x: Float,
        y: Float,
        small: Boolean,
        countScale: Int = 1
    ) {
        val fireCount = (if (small) 6 else 12) * countScale
        val smokeCount = (if (small) 4 else 8) * countScale
        val sparkCount = (if (small) 5 else 10) * countScale
        emitParticles(ids, vfxList, x, y, ParticleKind.EXPLOSION_FIRE, fireCount, if (small) 2.5f else 4.5f)
        emitParticles(ids, vfxList, x, y, ParticleKind.EXPLOSION_SMOKE, smokeCount, if (small) 1.6f else 2.8f)
        emitParticles(ids, vfxList, x, y, ParticleKind.METAL_SHARD, sparkCount, if (small) 3.0f else 5.2f)
    }

    fun advanceVfxList(vfxList: List<BattleVfx>, dt: Float): MutableList<BattleVfx> {
        return vfxList.mapNotNull { v ->
            val nextAge = v.ageSec + dt
            if (nextAge >= v.durationSec) {
                null
            } else {
                when (v) {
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
            }
        }.toMutableList()
    }
}
