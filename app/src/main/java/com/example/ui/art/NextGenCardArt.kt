package com.example.ui.art

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.CardId
import org.json.JSONObject

/** Rendered portraits when installed, otherwise reuse the in-game sprite atlas rather than flat icons. */
internal object NextGenCardArt {
    private val cache = LruCache<CardId, ImageBitmap>(96)
    private val frames = mapOf(
        CardId.SHIELD_NIKO to ("technicians_atlas" to "niko_0"),
        CardId.SUMITOMO_WELDER to ("technicians_atlas" to "welder_0"),
        CardId.MUSKETEER_OTDR to ("technicians_atlas" to "elena_0"),
        CardId.THREE_MUSKETEERS_OTDR to ("technicians_atlas" to "elena_0"),
        CardId.BOSCH_HAMMER to ("technicians_atlas" to "bosch_0"),
        CardId.STRIPPER_NINJA to ("technicians_atlas" to "ninja_0"),
        CardId.UZK_CREW to ("technicians_atlas" to "uzk_0"),
        CardId.SHOVEL_KNIGHT to ("technicians_atlas" to "shovel_0"),
        CardId.ARCHER_LASER to ("technicians_atlas" to "archer_0"),
        CardId.PNEUMATIC_PRINCE to ("heroes_extra_atlas" to "marco_0"),
        CardId.FOREMAN_WITCH to ("heroes_extra_atlas" to "giuseppe_0"),
        CardId.ELECTRO_WIZARD_TECH to ("heroes_extra_atlas" to "tony_0"),
        CardId.SNIPER_VIKTOR to ("heroes_extra_atlas" to "viktor_0"),
        CardId.VALKYRIE_SAW to ("heroes_extra_atlas" to "valkyrie_0"),
        CardId.FIRECRACKER_FLARE to ("heroes_extra_atlas" to "firecracker_0"),
        CardId.MINER_MOLE to ("heroes_extra_atlas" to "miner_0"),
        CardId.ICE_TECH_MAGE to ("heroes_extra_atlas" to "ice_mage_0"),
        CardId.DUCATO_VAN to ("structures_vehicles_atlas" to "van_0"),
        CardId.EXCAVATOR_GOLEM to ("structures_vehicles_atlas" to "jcb_0"),
        CardId.MEGA_EXCAVATOR to ("structures_vehicles_atlas" to "mega_exc_0"),
        CardId.SPARKY_GEN to ("structures_vehicles_atlas" to "sparky_0"),
        CardId.COIL_192 to ("structures_vehicles_atlas" to "coil192_0"),
        CardId.LASER_DRAGON to ("structures_vehicles_atlas" to "dragon_0"),
        CardId.BALLOON_ZEPPELIN to ("structures_vehicles_atlas" to "balloon_0"),
        CardId.DEAD_END_CLOSURE to ("structures_vehicles_atlas" to "closure_0"),
        CardId.GENERATOR_220V to ("structures_vehicles_atlas" to "gen220_0"),
        CardId.INFERNO_LASER_TOWER to ("structures_vehicles_atlas" to "inferno_0"),
        CardId.BARRACKS_DEPOT to ("structures_vehicles_atlas" to "barracks_0"),
        CardId.SUSHI_MAKI_IMP to ("sushi_atlas" to "sushi_maki_0"),
        CardId.WASABI_SAMURAI to ("sushi_atlas" to "sushi_wasabi_0"),
        CardId.TEMPURA_KNIGHT to ("sushi_atlas" to "sushi_tempura_0"),
        CardId.NIGIRI_CRAB to ("sushi_atlas" to "sushi_nigiri_0"),
        CardId.SOY_BOMBER to ("sushi_atlas" to "sushi_soy_0"),
        CardId.ONIGIRI_GOLEM to ("sushi_atlas" to "sushi_onigiri_0"),
        CardId.MATCHA_SPIRIT to ("sushi_atlas" to "sushi_matcha_0"),
        CardId.FIBER_KATANA to ("sushi_atlas" to "sushi_katana_0"),
        CardId.URAMAKI_SHRINE_BUILDING to ("sushi_atlas" to "uramaki_tower_0"),
        CardId.GLITCH_SPIRIT to ("extended_troops_atlas" to "spirit_glitch_0"),
        CardId.SIGNAL_SPIRIT to ("extended_troops_atlas" to "spirit_signal_0"),
        CardId.CRIMP_SKELETONS to ("extended_troops_atlas" to "crimp_skel_0"),
        CardId.CABLE_SWARM to ("extended_troops_atlas" to "crimp_skel_0"),
        CardId.PATCH_SPEAR_GOBLINS to ("extended_troops_atlas" to "goblin_spear_0"),
        CardId.CABLE_GANG to ("extended_troops_atlas" to "goblin_spear_0"),
        CardId.FIBER_BATS to ("extended_troops_atlas" to "fiber_bat_0"),
        CardId.DRONE_MINI to ("extended_troops_atlas" to "drone_mini_0"),
        CardId.AIR_DRONES_PACK to ("extended_troops_atlas" to "air_drone_0"),
        CardId.GIANT_MINION_HORDE to ("extended_troops_atlas" to "air_drone_0"),
        CardId.OPTIC_WALLBREAKERS to ("extended_troops_atlas" to "wallbreaker_0"),
        CardId.CABLE_BOMBER to ("extended_troops_atlas" to "bomber_0"),
        CardId.DRILL_GOBLINS to ("extended_troops_atlas" to "goblin_drill_0"),
        CardId.SPLICE_GUARDS to ("extended_troops_atlas" to "guard_0"),
        CardId.TWIN_SPLICERS to ("extended_troops_atlas" to "guard_0"),
        CardId.SOLDER_DART_TECH to ("extended_troops_atlas" to "dart_tech_0"),
        CardId.MEGA_DRONE_HEAVY to ("extended_troops_atlas" to "mega_drone_0"),
        CardId.ICE_COOLER_GOLEM to ("extended_troops_atlas" to "cryo_golem_0"),
        CardId.LASER_PRINCESS to ("extended_troops_atlas" to "princess_0"),
        CardId.FIBER_FISHERMAN to ("extended_troops_atlas" to "fisherman_0"),
        CardId.GHOST_SPLICER to ("extended_troops_atlas" to "ghost_0"),
        CardId.THIEF_CABLE to ("extended_troops_atlas" to "thief_0"),
        CardId.MAGIC_ARCHER_LASER to ("extended_troops_atlas" to "magic_archer_0"),
        CardId.BARBARIAN_SQUAD to ("extended_troops_atlas" to "barb_0"),
        CardId.ELITE_BARBS_DUO to ("extended_troops_atlas" to "barb_0"),
        CardId.ELIXIR_ABSORBER to ("extended_heavy_atlas" to "elixir_golem_0"),
        CardId.HYDRO_JET_MINER to ("extended_heavy_atlas" to "hydro_miner_0"),
        CardId.DARK_DUCT_KNIGHT to ("extended_heavy_atlas" to "dark_knight_0"),
        CardId.OPTIC_LUMBERJACK to ("extended_heavy_atlas" to "lumberjack_0"),
        CardId.HUNTER_SHOTGUN to ("extended_heavy_atlas" to "hunter_0"),
        CardId.TRENCH_ZAPPER_DUO to ("extended_heavy_atlas" to "zapper_0"),
        CardId.BATTLE_HEALER_MEDIC to ("extended_heavy_atlas" to "healer_0"),
        CardId.SKELETON_DRAGONS to ("extended_heavy_atlas" to "skel_dragon_0"),
        CardId.NIGHT_DRONE_WITCH to ("extended_heavy_atlas" to "night_witch_0"),
        CardId.MOTHER_OPTIC_WITCH to ("extended_heavy_atlas" to "mother_witch_0"),
        CardId.GOLDEN_FOREMAN to ("extended_heavy_atlas" to "golden_foreman_0"),
        CardId.PHEONIX_DRONE to ("extended_heavy_atlas" to "phoenix_0"),
        CardId.MORTAR_PIG_RIDER to ("extended_heavy_atlas" to "quad_rider_0"),
        CardId.ROYAL_HOGS_QUAD to ("extended_heavy_atlas" to "hog_mole_0"),
        CardId.WIZARD_INFERNO_ARC to ("extended_heavy_atlas" to "inferno_wizard_0"),
        CardId.EXECUTIONER_SAW to ("extended_heavy_atlas" to "executioner_0"),
        CardId.RAM_RIDER_QUAD to ("extended_heavy_atlas" to "ram_buggy_0"),
        CardId.CANNON_CART_TURBO to ("extended_heavy_atlas" to "cannon_cart_0"),
        CardId.ROYAL_GIANT_LASER to ("extended_heavy_atlas" to "royal_giant_0"),
        CardId.GIANT_SKELETON_BOMB to ("extended_heavy_atlas" to "giant_skel_0"),
        CardId.GOBLIN_GIANT_DRONE to ("extended_heavy_atlas" to "goblin_giant_0"),
        CardId.BOSS_BANDIT_CAPO to ("extended_heavy_atlas" to "boss_capo_0"),
        CardId.PEKKA_EXCAVATOR to ("extended_heavy_atlas" to "pekka_0"),
        CardId.LAVA_HOUND_ZEPPELIN to ("extended_heavy_atlas" to "lava_zepp_0"),
        CardId.ROYAL_RECRUITS_WALL to ("extended_heavy_atlas" to "recruit_0"),
        CardId.ELECTRO_GIANT_TESLA to ("extended_heavy_atlas" to "electro_giant_0"),
        CardId.CANNON_TURRET to ("extended_buildings_atlas" to "b_cannon_0"),
        CardId.MORTAR_TRENCH to ("extended_buildings_atlas" to "b_mortar_0"),
        CardId.BOMB_TOWER_BUNKER to ("extended_buildings_atlas" to "b_bunker_0"),
        CardId.TOMBSTONE_MANHOLE to ("extended_buildings_atlas" to "b_tombstone_0"),
        CardId.GOBLIN_CAGE_CONTAINER to ("extended_buildings_atlas" to "b_cage_0"),
        CardId.FURNACE_BOILER to ("extended_buildings_atlas" to "b_furnace_0"),
        CardId.XBOW_OPTIC_TURRET to ("extended_buildings_atlas" to "b_xbow_0"),
        CardId.DRILL_SUBWAY_SPAWNER to ("extended_buildings_atlas" to "b_drill_0"),
        CardId.BRUCE to ("bruce_atlas" to "bruce_0"),
        CardId.VADIK_THUNDER_RIDER to ("bruce_atlas" to "bruce_0"),
        CardId.ROMA_DEATH_SPLICER to ("technicians_atlas" to "welder_6"),
        CardId.VADIK_CRIMSON_PANDA to ("structures_vehicles_atlas" to "van_0"),
        CardId.LESHA_PINK_PHANTOM to ("heroes_extra_atlas" to "viktor_6")
    )

    @Suppress("DEPRECATION")
    @Synchronized
    fun load(context: Context, id: CardId): ImageBitmap? {
        cache.get(id)?.let { return it }
        val assets = context.assets
        val portrait = runCatching {
            assets.open("nextgen/cards/${id.name}.jpg").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        }.getOrNull()
        if (portrait != null) {
            cache.put(id, portrait)
            return portrait
        }
        val (atlas, frame) = frames[id] ?: return null
        return runCatching {
            val root = "phaser_arena/sprites/$atlas"
            val json = assets.open("$root.json").bufferedReader().use { JSONObject(it.readText()) }
            val box = json.getJSONObject("frames").getJSONObject(frame).getJSONObject("frame")
            val x=box.getInt("x"); val y=box.getInt("y")
            val w=box.getInt("w"); val h=box.getInt("h")
            val bitmap = assets.open("$root.png").use { stream ->
                val decoder = BitmapRegionDecoder.newInstance(stream, false)
                try { decoder?.decodeRegion(Rect(x, y, x+w, y+h), BitmapFactory.Options()) }
                finally { decoder?.recycle() }
            }?.asImageBitmap()
            if (bitmap != null) cache.put(id, bitmap)
            bitmap
        }.getOrNull()
    }
}
