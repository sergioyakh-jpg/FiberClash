package com.example.battle

import com.example.model.AppLanguage
import com.example.model.ArenaCatalog
import com.example.model.ArenaDefinition
import com.example.model.BattleMode
import com.example.model.BrigadierId
import com.example.model.CardId
import com.example.model.ChaosModifierId
import com.example.model.ChaosRuleVariant

enum class Team { PLAYER, BOT }

enum class TowerKind { ROE_LEFT, ROE_RIGHT, ARLO }

/**
 * UnityRoyale-Public inspired ThinkingPlaceable finite state machine states.
 */
enum class ThinkingState {
    IDLE,
    SEEKING,
    ATTACKING,
    JUMPING,
    DEAD
}

/**
 * UnityRoyale-Public inspired AIBrain finite state machine states.
 */
enum class CPUState {
    WAITING_MANA,
    ANALYZING_BOARD,
    DEFENDING_LANE,
    COUNTER_PUSHING,
    OFFENSIVE_PUSH
}

enum class AttackStyle {
    MELEE,
    BEAM_LASER,
    BEAM_ELECTRIC,
    PROJECTILE_BOLT,
    PROJECTILE_BOMB,
    PROJECTILE_FLARE,
    PROJECTILE_MORTAR,
    PROJECTILE_ICE,
    PROJECTILE_SAW,
    PROJECTILE_ORB
}

enum class ProjectileKind {
    TOWER_BOLT,
    LASER_BOLT,
    ROCKET_FLARE,
    BOMB_SHELL,
    MORTAR_SHELL,
    ICE_SHARD,
    SAW_DISC,
    ELECTRIC_ORB
}

data class ArenaTower(
    val id: String,
    val team: Team,
    val kind: TowerKind,
    val x: Float,
    val y: Float,
    val maxHp: Int,
    val hp: Int,
    val isActive: Boolean,
    val damage: Int,
    val range: Float,
    val attackCooldownSec: Float = 0f,
    val hitFlashSec: Float = 0f,
    val freezeTimerSec: Float = 0f,
    val targetUid: Int? = null,
    val customLabel: String? = null,
    val towerStyle: String = "STANDARD"
) {
    val isDestroyed: Boolean get() = hp <= 0
}

data class ActiveUnit(
    val uid: Int,
    val cardId: CardId,
    val team: Team,
    val level: Int,
    val x: Float,
    val y: Float,
    val hp: Int,
    val maxHp: Int,
    val damage: Int,
    val attackSpeedSec: Float,
    val speedUnitsPerSec: Float,
    val rangeUnits: Float,
    val splashRadius: Float,
    val isFlying: Boolean,
    val canJumpTrench: Boolean,
    val isBuilding: Boolean,
    val buildingsOnly: Boolean,
    val canHitAir: Boolean,
    val isBiological: Boolean = true,
    val stunDurationOnDashSec: Float = 0f,
    val chargeMultiplier: Float = 1f,
    val dbmBoostFactor: Float = 0f,
    val deathSpawnId: CardId? = null,
    val deathSpawnCount: Int = 0,
    val attackTimerSec: Float = 0f,
    val attackRecoilSec: Float = 0f,
    val stunTimerSec: Float = 0f,
    val hasteTimerSec: Float = 0f,
    val freezeTimerSec: Float = 0f,
    val poisonTimerSec: Float = 0f,
    val poisonDps: Int = 0,
    val lifetimeRemainingSec: Float = 0f,
    val maxLifetimeSec: Float = 0f,
    val jumpProgress: Float = -1f,
    val jumpStartY: Float = 0f,
    val jumpTargetY: Float = 0f,
    val hasChargedHit: Boolean = false,
    val animPhase: Float = 0f,
    val hitFlashSec: Float = 0f,
    val facingUp: Boolean = true,
    val shieldHp: Int = 0,
    val isBossUnit: Boolean = false,
    val isClone: Boolean = false,
    val deathExplosionDamage: Int = 0,
    val deathExplosionRadius: Float = 0f,
    val periodicSpawnId: CardId? = null,
    val periodicSpawnIntervalSec: Float = 0f,
    val periodicSpawnTimerSec: Float = 0f,
    val heroWindupSec: Float = -1f,
    val thinkingState: ThinkingState = ThinkingState.IDLE,
    val targetUid: Int? = null,
    val targetTowerId: String? = null,
    val collisionRadius: Float = 0.55f,
    val freezeOnHitSec: Float = 0f
)

data class BattleProjectile(
    val id: Int,
    val kind: ProjectileKind,
    val team: Team,
    val sourceUnitUid: Int? = null,
    val sourceCardId: CardId? = null,
    val fromX: Float,
    val fromY: Float,
    val x: Float,
    val y: Float,
    val z: Float = 0.6f,
    val targetX: Float,
    val targetY: Float,
    val targetUid: Int? = null,
    val targetTowerId: String? = null,
    val speedUnitsPerSec: Float = 11.5f,
    val arcHeight: Float = 0.7f,
    val progress: Float = 0f,
    val damage: Int,
    val splashRadius: Float = 0f,
    val canHitAir: Boolean = true,
    val stunDurationSec: Float = 0f,
    val freezeDurationSec: Float = 0f,
    val isCrit: Boolean = false,
    val groundOnlySplash: Boolean = false
)

data class ActiveSpellZone(
    val id: Int,
    val cardId: CardId,
    val team: Team,
    val x: Float,
    val y: Float,
    val radius: Float,
    val ageSec: Float = 0f,
    val durationSec: Float,
    val tickAccumSec: Float = 0f,
    val spawnIntervalSec: Float = 0f,
    val spawnTimerSec: Float = 0f,
    val velocityY: Float = 0f,
    val damagePerTick: Int = 0,
    val targetLevel: Int = 1,
    val hitUnitIds: Set<Int> = emptySet(),
    val hitTowerIds: Set<String> = emptySet()
)

data class ChaosModifierOffer(
    val optionA: ChaosModifierId,
    val optionB: ChaosModifierId,
    val roundNumber: Int
)

sealed interface BattleVfx {
    val id: Int
    val ageSec: Float
    val durationSec: Float
}

data class LaserBeamVfx(
    override val id: Int,
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val isElectricArc: Boolean,
    val isPlayer: Boolean,
    override val ageSec: Float = 0f,
    override val durationSec: Float = 0.24f
) : BattleVfx

data class RingExplosionVfx(
    override val id: Int,
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val colorKind: RingColorKind,
    val labelText: String? = null,
    override val ageSec: Float = 0f,
    override val durationSec: Float = 0.58f
) : BattleVfx

enum class RingColorKind {
    OTDR_CYAN,
    ATTENUATION_PURPLE,
    BRUCE_BARK_GOLD,
    BOSCH_SHOCK,
    TOWER_BOOM,
    ICE_BLUE,
    RAGE_PURPLE,
    POISON_GREEN,
    TORNADO_SLATE,
    HEAL_GREEN,
    CHAOS_VIOLET
}

enum class ParticleKind {
    BLOOD_DROP,
    EXPLOSION_FIRE,
    EXPLOSION_SMOKE,
    ELECTRIC_SPARK,
    METAL_SHARD,
    ICE_SHARD,
    POISON_BUBBLE,
    HEAL_SPARK
}

data class ParticleVfx(
    override val id: Int,
    val x: Float,
    val y: Float,
    val z: Float = 0.2f,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val sizeUnits: Float,
    val kind: ParticleKind,
    override val ageSec: Float = 0f,
    override val durationSec: Float = 0.65f
) : BattleVfx

data class BloodDecal(
    val id: Int,
    val x: Float,
    val y: Float,
    val radiusUnits: Float,
    val ageSec: Float = 0f,
    val maxAgeSec: Float = 14f
)

data class FloatingNumberVfx(
    override val id: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val isCrit: Boolean = false,
    override val ageSec: Float = 0f,
    override val durationSec: Float = 0.78f
) : BattleVfx

enum class MatchOutcome { VICTORY, DEFEAT, DRAW }

data class MatchSummary(
    val outcome: MatchOutcome,
    val playerCrowns: Int,
    val botCrowns: Int,
    val trophyDelta: Int,
    val euroEarned: Int,
    val crystalsEarned: Int = 0,
    val bonusChestsEarned: Int = 0,
    val opponentName: String,
    val mode: BattleMode,
    val missionId: String? = null
)

data class BattleState(
    val language: AppLanguage = AppLanguage.RU,
    val mode: BattleMode = BattleMode.LADDER,
    val arena: ArenaDefinition = ArenaCatalog.allArenas.first(),
    val opponentName: String = "SplicerBot_IT",
    val playerBrigadier: BrigadierId = BrigadierId.NIKO,
    val partnerBrigadier: BrigadierId? = null,
    val isSuperpowerUnlocked: Boolean = false,
    val superpowerCooldownSec: Float = 0f,
    val superpowerMaxCooldownSec: Float = 15f,
    val missionId: String? = null,
    val missionTitle: String? = null,
    val currentWave: Int = 1,
    val totalWaves: Int = 1,
    val bossName: String? = null,
    val coopLobbyId: String? = null,
    val coopTeammateNames: List<String> = emptyList(),
    val allyTeammateName: String? = null,
    val allyDbm: Float = 5.0f,
    val timeRemainingSec: Float = 180f,
    val isOverdrive: Boolean = false,
    val overdriveMultiplier: Int = 1,
    val isOvertime: Boolean = false,
    val overtimeSec: Float = 0f,
    val playerDbm: Float = 5.0f,
    val botDbm: Float = 5.0f,
    val hand: List<CardId> = emptyList(),
    val nextCard: CardId = CardId.BRUCE,
    val selectedSlotIndex: Int? = null,
    val lastPlayedNonMirrorCard: CardId? = null,
    val chaosVariant: ChaosRuleVariant? = null,
    val activeChaosModifiers: Set<ChaosModifierId> = emptySet(),
    val pendingChaosChoice: ChaosModifierOffer? = null,
    val towers: List<ArenaTower> = emptyList(),
    val units: List<ActiveUnit> = emptyList(),
    val projectiles: List<BattleProjectile> = emptyList(),
    val spellZones: List<ActiveSpellZone> = emptyList(),
    val vfxList: List<BattleVfx> = emptyList(),
    val bloodDecals: List<BloodDecal> = emptyList(),
    val botCpuState: CPUState = CPUState.WAITING_MANA,
    val screenShakeIntensity: Float = 0f,
    val fiberPulsePhase: Float = 0f,
    val sushiRestoresUsed: Int = 0,
    val samuraiDefeatAnim: Float = -1f,
    val isSpeedCheatActive: Boolean = false,
    val isOnlineCoop: Boolean = false,
    val tutorialStep: Int = 0,
    val playerCrowns: Int = 0,
    val botCrowns: Int = 0,
    val matchSummary: MatchSummary? = null,
    val bannerMessage: String? = null,
    val bannerTimerSec: Float = 0f
)
