package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.battle.BattleEngine
import com.example.battle.CPUState
import com.example.battle.Team
import com.example.battle.ThinkingState
import com.example.model.BattleMode
import com.example.model.CardId
import com.example.model.PlayerProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnityRoyaleEngineTest {

    private fun createSoundAndHaptics(): Pair<SoundEngine, HapticHelper> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine().apply { enabled = false }
        val haptics = HapticHelper(context).apply { enabled = false }
        return sound to haptics
    }

    @Test
    fun `placeable ThinkingState transitions from SEEKING to JUMPING and ATTACKING with sticky target`() {
        val (sound, haptics) = createSoundAndHaptics()
        val progress = PlayerProgress(
            activeDeck = listOf(
                CardId.BRUCE,
                CardId.SHOVEL_KNIGHT,
                CardId.BRUCE,
                CardId.SHOVEL_KNIGHT,
                CardId.BRUCE,
                CardId.SHOVEL_KNIGHT,
                CardId.BRUCE,
                CardId.SHOVEL_KNIGHT
            )
        )
        val engine = BattleEngine(progress, BattleMode.FRIEND_DUEL, sound, haptics, duelOpponentNameOverride = "TestDummy")

        // Deploy Bruce right below the trench so he enters JUMPING state crossing it
        val bruceSlot = engine.state.value.hand.indexOf(CardId.BRUCE)
        assertTrue(bruceSlot >= 0)
        assertTrue(engine.deploySelectedAt(x = 9.0f, y = 16.0f, slotOverride = bruceSlot))

        var sawJumping = false
        repeat(15) {
            engine.step(0.04f)
            val b = engine.state.value.units.firstOrNull { it.team == Team.PLAYER && it.cardId == CardId.BRUCE }
            if (b?.thinkingState == ThinkingState.JUMPING) sawJumping = true
        }
        assertTrue("Bruce must enter ThinkingState.JUMPING when leaping the trench", sawJumping)

        // Deploy remote enemy melee unit ahead of Bruce (mirrored normY=0.72f -> y=8.4f)
        engine.applyRemoteDuelCardPlay(CardId.SHOVEL_KNIGHT, 0.5f, 0.72f)
        var sawLockedAttack = false
        repeat(60) {
            engine.step(0.04f)
            val b = engine.state.value.units.firstOrNull { it.team == Team.PLAYER && it.cardId == CardId.BRUCE }
            val ek = engine.state.value.units.firstOrNull { it.team == Team.BOT && it.cardId == CardId.SHOVEL_KNIGHT }
            if (b != null && ek != null && b.thinkingState == ThinkingState.ATTACKING && b.targetUid == ek.uid) {
                sawLockedAttack = true
            }
        }
        assertTrue("Bruce must lock sticky targetUid onto enemy knight when entering ATTACKING", sawLockedAttack)
    }

    @Test
    fun `ranged units and arena towers fire flying BattleProjectiles that deliver damage on arrival`() {
        val (sound, haptics) = createSoundAndHaptics()
        val progress = PlayerProgress(activeDeck = List(8) { CardId.ARCHER_LASER })
        val engine = BattleEngine(progress, BattleMode.FRIEND_DUEL, sound, haptics, duelOpponentNameOverride = "TargetDummy")

        val archerSlot = engine.state.value.hand.indexOf(CardId.ARCHER_LASER)
        assertTrue(archerSlot >= 0)
        // Deploy ARCHER_LASER in range of enemy right ROE tower (x=13.6, y=6.5) -> deploy at (13.6, 10.5) via friend duel
        assertTrue(engine.deploySelectedAt(x = 13.6f, y = 16.2f, slotOverride = archerSlot))
        engine.applyRemoteDuelCardPlay(CardId.BRUCE, 0.75f, 0.52f)

        var sawActiveProjectile = false
        val initialEnemyHp = engine.state.value.units.firstOrNull { it.team == Team.BOT }?.hp ?: Int.MAX_VALUE

        repeat(45) {
            engine.step(0.04f)
            if (engine.state.value.projectiles.isNotEmpty()) {
                sawActiveProjectile = true
            }
        }
        assertTrue("Ranged combat / towers should spawn active BattleProjectiles in flight", sawActiveProjectile)

        val enemyAfter = engine.state.value.units.firstOrNull { it.team == Team.BOT }
        assertTrue(
            "Enemy unit must take damage after projectile arrival",
            enemyAfter == null || enemyAfter.hp < initialEnemyHp
        )
    }

    @Test
    fun `crowd separation prevents ground swarm units from stacking on identical coordinates`() {
        val (sound, haptics) = createSoundAndHaptics()
        val progress = PlayerProgress(activeDeck = List(8) { CardId.BARBARIAN_SQUAD })
        val engine = BattleEngine(progress, BattleMode.FRIEND_DUEL, sound, haptics, duelOpponentNameOverride = "Dummy")

        val slot = engine.state.value.hand.indexOf(CardId.BARBARIAN_SQUAD)
        assertTrue(slot >= 0)
        assertTrue(engine.deploySelectedAt(x = 4.4f, y = 20.0f, slotOverride = slot))

        repeat(15) { engine.step(0.04f) }
        val squad = engine.state.value.units.filter { it.team == Team.PLAYER && it.cardId == CardId.BARBARIAN_SQUAD }
        assertTrue("Barbarian squad should have multiple active units", squad.size >= 3)
        for (i in squad.indices) {
            for (j in i + 1 until squad.size) {
                val dist = kotlin.math.hypot(squad[i].x - squad[j].x, squad[i].y - squad[j].y)
                assertTrue("Crowd separation should keep squad members spaced apart (dist=$dist)", dist > 0.25f)
            }
        }
    }

    @Test
    fun `AIBrain transitions CPUState to DEFENDING_LANE when player troops cross trench`() {
        val (sound, haptics) = createSoundAndHaptics()
        val progress = PlayerProgress(activeDeck = List(8) { CardId.BRUCE })
        val engine = BattleEngine(progress, BattleMode.LADDER, sound, haptics)

        // Deploy Bruce and advance him onto enemy side so threat triggers DEFENDING_LANE
        val bruceSlot = engine.state.value.hand.indexOf(CardId.BRUCE)
        assertTrue(bruceSlot >= 0)
        assertTrue(engine.deploySelectedAt(x = 4.4f, y = 16.0f, slotOverride = bruceSlot))

        var sawDefending = false
        repeat(120) {
            engine.step(0.05f)
            if (engine.state.value.botCpuState == CPUState.DEFENDING_LANE) {
                sawDefending = true
            }
        }
        assertTrue("AIBrain CPUState must enter DEFENDING_LANE against enemy push", sawDefending)
    }
}
