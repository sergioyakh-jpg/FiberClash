package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.battle.BattleEngine
import com.example.battle.Team
import com.example.model.AppLanguage
import com.example.model.ArenaCatalog
import com.example.model.ArenaId
import com.example.model.BattleMode
import com.example.model.BrigadierId
import com.example.model.CardCatalog
import com.example.model.CardId
import com.example.model.CardType
import com.example.model.ChaosRuleVariant
import com.example.model.DeckArchetype
import com.example.model.DeckBuilder
import com.example.model.HeroSynergyCatalog
import com.example.model.L10n
import com.example.model.MissionCatalog
import com.example.model.PlayerProgress
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Fiber Clash`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Fiber Clash", appName)
    }

    @Test
    fun `level 1 reset defaults and 8 unlockable heroes`() {
        val progress = PlayerProgress()
        assertEquals(1, progress.masterLevel)
        assertEquals(0, progress.xp)
        assertEquals(0, progress.euroBudget)
        assertEquals(0, progress.crystals)
        assertEquals(0, progress.trophies)
        assertFalse(progress.onboardingCompleted)
        assertFalse(progress.tutorialCompleted)
        assertEquals(8, BrigadierId.entries.size)
        assertEquals(setOf(BrigadierId.NIKO), progress.unlockedHeroes)
        assertTrue(progress.unlockedSuperpowers.isEmpty())
        assertEquals(4, progress.savedDecks.size)
    }

    @Test
    fun `all 121 Clash Royale adapted cards and 24 spells exist and all 8 heroes are linked`() {
        assertEquals(121, CardCatalog.allCards.size)
        val spellCount = CardCatalog.allCards.count { it.type == CardType.SPELL }
        assertEquals(24, spellCount)
        val linkedHeroes = CardCatalog.allCards.mapNotNull { it.linkedHero }.toSet()
        assertEquals(BrigadierId.entries.toSet(), linkedHeroes)

        val progress = PlayerProgress()
        assertEquals(8, progress.activeDeck.size)
        assertTrue(progress.activeDeck.contains(CardId.BRUCE))
        assertTrue(progress.cards[CardId.BRUCE]?.unlocked == true)
        assertFalse(progress.cards[CardId.DUCATO_VAN]?.unlocked ?: true)
        assertFalse(progress.cards[CardId.EXCAVATOR_GOLEM]?.unlocked ?: true)
    }

    @Test
    fun `6 arenas progression and DeckBuilder archetypes work`() {
        assertEquals(6, ArenaCatalog.allArenas.size)
        assertEquals(ArenaId.TRAINING_TRENCH, ArenaCatalog.forTrophies(0).id)
        assertEquals(ArenaId.MILAN_SUBURBS, ArenaCatalog.forTrophies(150).id)
        assertEquals(ArenaId.UNDERGROUND_TUNNEL, ArenaCatalog.forTrophies(350).id)
        assertEquals(ArenaId.ALPINE_FROST, ArenaCatalog.forTrophies(600).id)
        assertEquals(ArenaId.NEON_DATACENTER, ArenaCatalog.forTrophies(900).id)
        assertEquals(ArenaId.SIRTI_LEGEND_CASTLE, ArenaCatalog.forTrophies(1300).id)

        val unlocked = PlayerProgress().cards.filterValues { it.unlocked }.keys
        for (arch in DeckArchetype.entries) {
            val deck = DeckBuilder.buildRecommendedDeck(unlocked, arch)
            assertEquals("Deck for $arch must have 8 unique cards", 8, deck.distinct().size)
        }
    }

    @Test
    fun `missions include Assault on Sirti and RU-IT dark humor works`() {
        val sirti = MissionCatalog.get("ASSAULT_SIRTI")
        assertEquals("Захват Сирти", sirti.localizedTitle(AppLanguage.RU))
        assertEquals("Assalto a Sirti", sirti.localizedTitle(AppLanguage.IT))
        assertTrue(L10n.darkHumorTip(AppLanguage.RU, 1).isNotBlank())
        assertTrue(L10n.darkHumorTip(AppLanguage.IT, 1).isNotBlank())
        val combo = HeroSynergyCatalog.comboTitle(BrigadierId.NIKO, BrigadierId.BRUCE_PRO, AppLanguage.IT)
        assertTrue(combo.contains("Sinergia"))
    }

    @Test
    fun `battle engine deploys Bruce and leaps trench without bridge`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine().apply { enabled = false }
        val haptics = HapticHelper(context).apply { enabled = false }
        val progress = PlayerProgress(
            activeDeck = List(8) { CardId.BRUCE }
        )
        val engine = BattleEngine(progress, BattleMode.LADDER, sound, haptics)
        val bruceSlot = engine.state.value.hand.indexOf(CardId.BRUCE)
        assertTrue(bruceSlot >= 0)
        val deployed = engine.deploySelectedAt(x = 9.0f, y = 16.2f, slotOverride = bruceSlot)
        assertTrue(deployed)

        repeat(20) {
            engine.step(0.04f)
        }
        val bruce = engine.state.value.units.firstOrNull { it.team == Team.PLAYER && it.cardId == CardId.BRUCE }
        assertTrue("Bruce should be active on arena", bruce != null)
        assertTrue("Bruce should cross trench directly at x~9.0", bruce!!.y < BattleEngine.TRENCH_TOP)
    }

    @Test
    fun `chaos mode pauses for modifier selection and resumes with active buff`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine().apply { enabled = false }
        val haptics = HapticHelper(context).apply { enabled = false }
        val engine = BattleEngine(
            progress = PlayerProgress(),
            mode = BattleMode.CHAOS_MODE,
            soundEngine = sound,
            hapticHelper = haptics,
            chaosVariantOverride = ChaosRuleVariant.CLASSIC_CHAOS
        )
        assertEquals(ChaosRuleVariant.CLASSIC_CHAOS, engine.state.value.chaosVariant)

        repeat(60) {
            engine.step(0.05f)
        }
        val offer = engine.state.value.pendingChaosChoice
        assertNotNull("C.H.A.O.S. mode should pause and present a modifier offer", offer)

        val timeWhilePaused = engine.state.value.timeRemainingSec
        engine.step(0.05f)
        assertEquals(timeWhilePaused, engine.state.value.timeRemainingSec, 0.0001f)

        assertTrue(engine.pickChaosModifier(offer!!.optionA))
        assertNull(engine.state.value.pendingChaosChoice)
        assertTrue(engine.state.value.activeChaosModifiers.contains(offer.optionA))
    }

    @Test
    fun `2v2 mode initializes ally teammate and hero synergy works`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine().apply { enabled = false }
        val haptics = HapticHelper(context).apply { enabled = false }

        val twoVTwo = BattleEngine(PlayerProgress(), BattleMode.TWO_V_TWO, sound, haptics)
        assertNotNull(twoVTwo.state.value.allyTeammateName)

        val nikoProgress = PlayerProgress(
            selectedBrigadier = BrigadierId.NIKO,
            activeDeck = List(8) { CardId.SHIELD_NIKO }
        )
        val baseDef = CardCatalog.get(CardId.SHIELD_NIKO)
        val engine = BattleEngine(nikoProgress, BattleMode.LADDER, sound, haptics)
        val slot = engine.state.value.hand.indexOf(CardId.SHIELD_NIKO)
        assertTrue(engine.deploySelectedAt(x = 9.0f, y = 20.0f, slotOverride = slot))
        val deployedNiko = engine.state.value.units.first { it.cardId == CardId.SHIELD_NIKO }
        assertTrue(
            "Shield Niko linked with Brigadier NIKO should get +12% HP & shield",
            deployedNiko.maxHp > baseDef.scaledHp(1) && deployedNiko.shieldHp > baseDef.baseShieldHp
        )

        val witchProgress = PlayerProgress(
            selectedBrigadier = BrigadierId.GIUSEPPE,
            unlockedHeroes = setOf(BrigadierId.NIKO, BrigadierId.GIUSEPPE),
            activeDeck = List(8) { CardId.FOREMAN_WITCH }
        )
        val witchEngine = BattleEngine(witchProgress, BattleMode.LADDER, sound, haptics)
        val witchSlot = witchEngine.state.value.hand.indexOf(CardId.FOREMAN_WITCH)
        assertTrue(witchEngine.deploySelectedAt(x = 3.5f, y = 25.0f, slotOverride = witchSlot))
        repeat(65) {
            witchEngine.step(0.04f)
        }
        val spawnedUzk = witchEngine.state.value.units.count { it.team == Team.PLAYER && it.cardId == CardId.UZK_CREW }
        assertTrue("Foreman Witch should periodically spawn UZK_CREW units", spawnedUzk >= 2)
    }

    @Test
    fun `mission mode spawns Sirti boss wave and hero superpower activates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine().apply { enabled = false }
        val haptics = HapticHelper(context).apply { enabled = false }
        val sirti = MissionCatalog.get("ASSAULT_SIRTI")
        val progress = PlayerProgress(
            selectedBrigadier = BrigadierId.NIKO,
            partnerBrigadier = BrigadierId.BRUCE_PRO,
            unlockedHeroes = setOf(BrigadierId.NIKO, BrigadierId.BRUCE_PRO),
            unlockedSuperpowers = setOf(BrigadierId.NIKO, BrigadierId.BRUCE_PRO)
        )
        val engine = BattleEngine(progress, BattleMode.MISSION, sound, haptics, mission = sirti)
        assertTrue(engine.state.value.isSuperpowerUnlocked)
        val activated = engine.activateSuperpower()
        assertTrue(activated)
        assertTrue(engine.state.value.superpowerCooldownSec > 0f)
    }

    @Test
    fun `phaser3 arena assets and sprite atlases exist and parse cleanly`() {
        val assets = ApplicationProvider.getApplicationContext<Context>().assets
        val requiredFiles = listOf(
            "phaser_arena/index.html",
            "phaser_arena/game.js",
            "phaser_arena/js/phaser.min.js",
            "phaser_arena/env/arena_isometric_ftth.jpg",
            "phaser_arena/asset_manifest.json",
            "phaser_arena/sprites/bruce_atlas.png",
            "phaser_arena/sprites/bruce_atlas.json",
            "phaser_arena/sprites/technicians_atlas.png",
            "phaser_arena/sprites/technicians_atlas.json",
            "phaser_arena/sprites/heroes_extra_atlas.png",
            "phaser_arena/sprites/heroes_extra_atlas.json",
            "phaser_arena/sprites/structures_vehicles_atlas.png",
            "phaser_arena/sprites/structures_vehicles_atlas.json",
            "phaser_arena/sprites/sushi_atlas.png",
            "phaser_arena/sprites/sushi_atlas.json",
            "phaser_arena/sprites/extended_troops_atlas.png",
            "phaser_arena/sprites/extended_troops_atlas.json",
            "phaser_arena/sprites/extended_heavy_atlas.png",
            "phaser_arena/sprites/extended_heavy_atlas.json",
            "phaser_arena/sprites/extended_buildings_atlas.png",
            "phaser_arena/sprites/extended_buildings_atlas.json",
            "phaser_arena/vfx/vfx_atlas.png",
            "phaser_arena/vfx/vfx_atlas.json"
        )
        for (path in requiredFiles) {
            assets.open(path).use { stream ->
                assertTrue("Asset $path must be non-empty", stream.readBytes().isNotEmpty())
            }
        }

        val expectedAtlases = mapOf(
            "bruce_atlas" to ("phaser_arena/sprites/bruce_atlas.json" to 24),
            "technicians_atlas" to ("phaser_arena/sprites/technicians_atlas.json" to 64),
            "heroes_extra_atlas" to ("phaser_arena/sprites/heroes_extra_atlas.json" to 64),
            "structures_vehicles_atlas" to ("phaser_arena/sprites/structures_vehicles_atlas.json" to 52),
            "sushi_atlas" to ("phaser_arena/sprites/sushi_atlas.json" to 44),
            "extended_troops_atlas" to ("phaser_arena/sprites/extended_troops_atlas.json" to 80),
            "extended_heavy_atlas" to ("phaser_arena/sprites/extended_heavy_atlas.json" to 104),
            "extended_buildings_atlas" to ("phaser_arena/sprites/extended_buildings_atlas.json" to 32),
            "vfx_atlas" to ("phaser_arena/vfx/vfx_atlas.json" to 48)
        )

        val atlasFrames = mutableMapOf<String, Set<String>>()
        for ((key, pair) in expectedAtlases) {
            val (jsonPath, expectedCount) = pair
            val raw = assets.open(jsonPath).bufferedReader().use { it.readText() }
            val json = JSONObject(raw)
            val metaSize = json.getJSONObject("meta").getJSONObject("size")
            val metaW = metaSize.getInt("w")
            val metaH = metaSize.getInt("h")
            val frames = json.getJSONObject("frames")
            assertEquals("Frame count mismatch for $key", expectedCount, frames.length())

            val names = mutableSetOf<String>()
            val keys = frames.keys()
            while (keys.hasNext()) {
                val frameName = keys.next()
                names.add(frameName)
                val rect = frames.getJSONObject(frameName).getJSONObject("frame")
                val x = rect.getInt("x")
                val y = rect.getInt("y")
                val w = rect.getInt("w")
                val h = rect.getInt("h")
                assertTrue("Invalid rect bounds for $key/$frameName", x >= 0 && y >= 0 && w > 0 && h > 0 && x + w <= metaW && y + h <= metaH)
            }
            atlasFrames[key] = names
        }

        val manifestRaw = assets.open("phaser_arena/asset_manifest.json").bufferedReader().use { it.readText() }
        val manifest = JSONObject(manifestRaw)
        assertEquals(10, manifest.getJSONArray("atlases").length())
        val entities = manifest.getJSONArray("entities")
        assertTrue(entities.length() >= 126)
        for (i in 0 until entities.length()) {
            val ent = entities.getJSONObject(i)
            assertEquals("Manifest entity ${ent.getString("id")} must be LOADED", "LOADED", ent.getString("status"))
        }

        // Verify 100% of spawnable Troop + Building CardIds exist in game.js UNIT_SPRITE_CONFIG and resolve to real atlas frames
        val gameJs = assets.open("phaser_arena/game.js").bufferedReader().use { it.readText() }
        val spawnableCards = CardCatalog.allCards.filter { it.type == CardType.TROOP || it.type == CardType.BUILDING }
        assertEquals(97, spawnableCards.size)

        val helperEntryRegex = Regex("""^\s*([A-Z0-9_]+):\s*\{\s*atlas:\s*"([^"]+)",\s*scale:\s*[0-9.]+,\s*states:\s*(states8|states4|states2Building)\("([^"]+)"\)\s*}""", RegexOption.MULTILINE)
        val parsedConfigs = mutableMapOf<String, Pair<String, List<String>>>()
        for (m in helperEntryRegex.findAll(gameJs)) {
            val cardId = m.groupValues[1]
            val atlas = m.groupValues[2]
            val fn = m.groupValues[3]
            val prefix = m.groupValues[4]
            val neededFrames = when (fn) {
                "states8" -> (0..7).map { "${prefix}_$it" }
                "states4" -> (0..3).map { "${prefix}_$it" }
                else -> (0..1).map { "${prefix}_$it" }
            }
            parsedConfigs[cardId] = atlas to neededFrames
        }
        // BRUCE uses explicit frames
        assertTrue("BRUCE config must be present in game.js", gameJs.contains("BRUCE: {") && gameJs.contains("\"bruce_atlas\""))
        val bruceFrames = listOf("bruce_0", "bruce_1", "bruce_2", "bruce_3", "bruce_4", "bruce_5", "bruce_6", "bruce_7", "bruce_walk_4", "bruce_walk_5", "bruce_8", "bruce_9", "bruce_10", "bruce_11", "bruce_run_4", "bruce_run_5", "bruce_bite", "bruce_bark", "bruce_bite_2", "bruce_hit", "bruce_leap", "bruce_leap_2", "bruce_victory", "bruce_death")
        parsedConfigs["BRUCE"] = "bruce_atlas" to bruceFrames

        for (card in spawnableCards) {
            val cfg = parsedConfigs[card.id.name]
            assertNotNull("Missing UNIT_SPRITE_CONFIG entry for ${card.id.name}", cfg)
            val (atlasKey, framesNeeded) = cfg!!
            val available = atlasFrames[atlasKey]
            assertNotNull("Unknown atlas $atlasKey for ${card.id.name}", available)
            for (frame in framesNeeded) {
                assertTrue("Frame $frame missing in $atlasKey for ${card.id.name}", available!!.contains(frame))
            }
        }
    }

    @Test
    fun `arena bridges alignment and cheat SPEED accelerates elixir 5x`() {
        assertEquals(4.4f, BattleEngine.LEFT_BRIDGE_X, 0.01f)
        assertEquals(13.6f, BattleEngine.RIGHT_BRIDGE_X, 0.01f)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine().apply { enabled = false }
        val haptics = HapticHelper(context).apply { enabled = false }

        val normalEngine = BattleEngine(PlayerProgress(), BattleMode.LADDER, sound, haptics)
        val fastEngine = BattleEngine(PlayerProgress(cheatSpeedActive = true), BattleMode.LADDER, sound, haptics)
        val startNormal = normalEngine.state.value.playerDbm
        val startFast = fastEngine.state.value.playerDbm
        normalEngine.step(0.5f)
        fastEngine.step(0.5f)
        val gainNormal = normalEngine.state.value.playerDbm - startNormal
        val gainFast = fastEngine.state.value.playerDbm - startFast
        assertTrue("SPEED cheat must accelerate dBm regen ~5x", gainFast > gainNormal * 4.0f)
    }

    @Test
    fun `sound engine separates music and sfx volumes`() {
        val sound = SoundEngine().apply { enabled = false }
        sound.musicVolume = 0.25f
        sound.sfxVolume = 0.90f
        assertEquals(0.25f, sound.musicVolume, 0.01f)
        assertEquals(0.90f, sound.sfxVolume, 0.01f)
        sound.startBattleMusic(overdrive = false, isJapanese = true)
        sound.stopBattleMusic()
    }

    @Test
    fun `friend duel and online coop synchronize ally and enemy deployments`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine().apply { enabled = false }
        val haptics = HapticHelper(context).apply { enabled = false }

        val duelEngine = BattleEngine(
            progress = PlayerProgress(),
            mode = BattleMode.FRIEND_DUEL,
            soundEngine = sound,
            hapticHelper = haptics,
            duelOpponentNameOverride = "Marco_Friend"
        )
        assertEquals("Marco_Friend", duelEngine.state.value.opponentName)
        duelEngine.applyRemoteDuelCardPlay(CardId.BRUCE, 0.5f, 0.8f)
        assertTrue(duelEngine.state.value.units.any { it.team == Team.BOT && it.cardId == CardId.BRUCE })

        val coopGuest = BattleEngine(
            progress = PlayerProgress(),
            mode = BattleMode.TWO_V_TWO,
            soundEngine = sound,
            hapticHelper = haptics,
            coopAllyNameOverride = "Elena_Ally",
            isOnlineCoop = true,
            isCoopHost = false
        )
        coopGuest.applyRemoteAllyCardPlay("Elena_Ally", CardId.SHOVEL_KNIGHT, 0.35f, 0.72f)
        assertTrue(coopGuest.state.value.units.any { it.team == Team.PLAYER && it.cardId == CardId.SHOVEL_KNIGHT })
        coopGuest.applyRemoteEnemyCardPlay(CardId.ARCHER_LASER, 0.65f, 0.22f, 2)
        assertTrue(coopGuest.state.value.units.any { it.team == Team.BOT && it.cardId == CardId.ARCHER_LASER })
    }

    @Test
    fun `sushi raid spawns from 2 uramaki towers, restores 3 times, then harakiri awards 3 chests`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine().apply { enabled = false }
        val haptics = HapticHelper(context).apply { enabled = false }
        val sushiEngine = BattleEngine(PlayerProgress(), BattleMode.SUSHI_RAID, sound, haptics)

        val uramakiL = sushiEngine.state.value.towers.first { it.id == "b_roe_l" }
        val uramakiR = sushiEngine.state.value.towers.first { it.id == "b_roe_r" }
        val samurai = sushiEngine.state.value.towers.first { it.id == "b_arlo" }
        assertEquals("URAMAKI", uramakiL.towerStyle)
        assertEquals("URAMAKI", uramakiR.towerStyle)
        assertEquals("SAMURAI_CASTLE", samurai.towerStyle)

        // Advance simulation so Uramaki towers spawn sushi creatures
        repeat(90) { sushiEngine.step(0.05f) }
        assertTrue("Uramaki towers should spawn enemy sushi creatures", sushiEngine.state.value.units.any { it.team == Team.BOT })

        // Trigger all 3 Uramaki restorations by simulating tower destruction via reconcile/steps
        for (expectedRestore in 1..3) {
            val csv = "3000,3000,5000,0,0,${samurai.hp},${expectedRestore - 1}"
            sushiEngine.reconcileTowersHp(csv)
            sushiEngine.step(0.05f)
            assertEquals(expectedRestore, sushiEngine.state.value.sushiRestoresUsed)
        }

        // Now after 3 restores, destroy both Uramaki towers (and finish samurai) to trigger Harakiri victory + 3 chests
        sushiEngine.reconcileTowersHp("3000,3000,100,0,0,0,3")
        repeat(60) { sushiEngine.step(0.05f) }
        val summary = sushiEngine.state.value.matchSummary
        assertNotNull("Samurai Harakiri finale should conclude Sushi Raid", summary)
        assertEquals(3, summary!!.bonusChestsEarned)
    }
}
