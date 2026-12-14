package com.example.ui.art

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.CardId
import com.example.model.CardCatalog
import com.example.model.CardRarity
import org.json.JSONObject
import kotlin.math.*
import kotlin.random.Random

/**
 * One visual pipeline for the complete collection. Original rendered JPEGs take precedence.
 * Other cards receive a newly composed portrait based on the existing sprite, not a generic icon.
 * Cache is bounded by bytes, not by the number of cards, to protect memory on Android phones.
 */
internal object NextGenCardArt {
    private val cache = object : LruCache<CardId, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: CardId, value: ImageBitmap): Int = value.width * value.height * 4
    }
    private val atlasMeta = HashMap<String, JSONObject>()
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


    private data class SpellScene(val atlas: String, val frame: String, val effect: String, val color: Int)
    private val spells = mapOf(
        CardId.OTDR_PULSE to SpellScene("technicians_atlas", "elena_0", "vfx_arc_4", 0xFF35C7FF.toInt()),
        CardId.ATTENUATION_SPELL to SpellScene("structures_vehicles_atlas", "closure_0", "vfx_rage_3", 0xFFB65BFF.toInt()),
        CardId.NAIL_VOLLEY_ARROWS to SpellScene("technicians_atlas", "archer_6", "vfx_spark_4", 0xFFFFD05A.toInt()),
        CardId.NITROGEN_FREEZE to SpellScene("extended_troops_atlas", "cryo_golem_0", "vfx_ice_4", 0xFF74E4FF.toInt()),
        CardId.ESPRESSO_RAGE to SpellScene("heroes_extra_atlas", "giuseppe_0", "vfx_rage_5", 0xFFFF934D.toInt()),
        CardId.CABLE_DRUM_LOG to SpellScene("structures_vehicles_atlas", "cable_drum_log_0", "vfx_spark_2", 0xFFE2B75C.toInt()),
        CardId.EPOXY_POISON to SpellScene("structures_vehicles_atlas", "closure_1", "vfx_poison_4", 0xFF8EE558.toInt()),
        CardId.VACUUM_TORNADO to SpellScene("extended_heavy_atlas", "hydro_miner_0", "vfx_arc_2", 0xFF9DB7F1.toInt()),
        CardId.ARC_LIGHTNING to SpellScene("structures_vehicles_atlas", "sparky_0", "vfx_arc_5", 0xFF7EDCFF.toInt()),
        CardId.TRENCH_GRAVEYARD to SpellScene("extended_buildings_atlas", "b_tombstone_0", "vfx_rage_2", 0xFF8C83E5.toInt()),
        CardId.ROCKET_SPLICE to SpellScene("heroes_extra_atlas", "firecracker_0", "vfx_fire_5", 0xFFFF763C.toInt()),
        CardId.CLONE_SPLITTER to SpellScene("extended_troops_atlas", "spirit_glitch_0", "vfx_arc_1", 0xFF62F1D9.toInt()),
        CardId.MIRROR_PATCH to SpellScene("extended_troops_atlas", "spirit_signal_0", "vfx_ice_3", 0xFFA6CFFF.toInt()),
        CardId.BARREL_GOBLINS to SpellScene("extended_troops_atlas", "goblin_spear_0", "vfx_spark_5", 0xFFD5F567.toInt()),
        CardId.SNOWBALL_FOAM to SpellScene("extended_troops_atlas", "cryo_golem_1", "vfx_ice_5", 0xFFC8F6FF.toInt()),
        CardId.EARTHQUAKE_TRENCH to SpellScene("structures_vehicles_atlas", "jcb_1", "vfx_fire_3", 0xFFFFAC5A.toInt()),
        CardId.HEAL_THERMOS to SpellScene("extended_heavy_atlas", "healer_0", "vfx_spark_6", 0xFF7CF6A6.toInt()),
        CardId.ROYAL_DELIVERY_DROP to SpellScene("structures_vehicles_atlas", "barracks_0", "vfx_fire_4", 0xFFFFCE72.toInt()),
        CardId.BARBARIAN_BARREL_VAN to SpellScene("structures_vehicles_atlas", "cable_drum_log_1", "vfx_fire_2", 0xFFFFA14C.toInt()),
        CardId.ROYAL_SHIELD_DOME to SpellScene("technicians_atlas", "niko_0", "vfx_ice_2", 0xFF83C9FF.toInt()),
        CardId.VOID_ATTENUATOR to SpellScene("extended_troops_atlas", "ghost_0", "vfx_rage_4", 0xFFB082FA.toInt()),
        CardId.GOBLIN_CURSE_BUG to SpellScene("extended_troops_atlas", "goblin_drill_0", "vfx_poison_5", 0xFFA6E354.toInt()),
        CardId.THERMAL_SMOKE to SpellScene("extended_buildings_atlas", "b_furnace_0", "vfx_fire_6", 0xFFF7825E.toInt()),
        CardId.OPTIC_PRISM to SpellScene("extended_troops_atlas", "magic_archer_0", "vfx_arc_6", 0xFFC9AAFF.toInt())
    )

    @Synchronized
    fun load(context: Context, id: CardId): ImageBitmap? {
        cache.get(id)?.let { return it }
        val assets = context.assets
        val original = runCatching {
            assets.open("nextgen/cards/${id.name}.jpg").use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
        if (original != null) {
            val result = original.asImageBitmap()
            cache.put(id, result)
            return result
        }
        if (id == CardId.RICK_MORTY) {
            val drawable = context.getDrawable(com.example.R.drawable.portal_duo_card) ?: return null
            val bitmap = Bitmap.createBitmap(384,384,Bitmap.Config.ARGB_8888)
            drawable.setBounds(0,0,384,384)
            drawable.draw(Canvas(bitmap))
            val image = composePortrait(id, bitmap, null, 0xFF65EAA3.toInt(), 1).asImageBitmap()
            cache.put(id,image)
            return image
        }
        val scene = spells[id]
        val pair = frames[id]
        val atlas = scene?.atlas ?: pair?.first ?: return null
        val frame = scene?.frame ?: pair?.second ?: return null
        val subject = decode(context, atlas, frame) ?: return null
        val effect = scene?.let { decode(context, "vfx_atlas", it.effect) }
        val card = CardCatalog.get(id)
        val accent = scene?.color ?: when (card.rarity) {
            CardRarity.COMMON -> 0xFF50AED9.toInt()
            CardRarity.RARE -> 0xFFF9A949.toInt()
            CardRarity.EPIC -> 0xFFBE70ED.toInt()
            CardRarity.LEGENDARY -> 0xFFFFCE6B.toInt()
        }
        val image = composePortrait(id, subject, effect, accent, card.spawnCount).asImageBitmap()
        cache.put(id, image)
        return image
    }

    @Suppress("DEPRECATION")
    private fun decode(context: Context, atlas: String, frame: String): Bitmap? = runCatching {
        val root = if (atlas == "vfx_atlas") "phaser_arena/vfx/$atlas" else "phaser_arena/sprites/$atlas"
        val json = atlasMeta.getOrPut(atlas) {
            context.assets.open("$root.json").bufferedReader().use { JSONObject(it.readText()) }
        }
        val box = json.getJSONObject("frames").getJSONObject(frame).getJSONObject("frame")
        val x=box.getInt("x"); val y=box.getInt("y")
        val w=box.getInt("w"); val h=box.getInt("h")
        context.assets.open("$root.png").use { stream ->
            val decoder = BitmapRegionDecoder.newInstance(stream, false)
            try { decoder?.decodeRegion(Rect(x, y, x+w, y+h), BitmapFactory.Options()) }
            finally { decoder?.recycle() }
        }
    }.getOrNull()

    private fun composePortrait(id: CardId, sprite: Bitmap, effect: Bitmap?, accent: Int, count: Int): Bitmap {
        val w = 360f
        val h = 448f
        val result = Bitmap.createBitmap(w.toInt(), h.toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(result)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        fun color(alpha: Int): Int = (accent and 0x00FFFFFF) or (alpha.coerceIn(0,255) shl 24)
        c.drawColor(0xFF081221.toInt())
        p.shader = RadialGradient(w*.50f,h*.43f,w*.72f,
            intArrayOf(color(175),color(65),0xFF081221.toInt()),floatArrayOf(0f,.45f,1f),Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,w,h,p)
        p.shader = null
        val rng = Random(id.ordinal*997 + 37)
        // Fine optical trails and sparks: different layout for every card, always behind the subject.
        repeat(13) { j ->
            val a = (j / 13f * PI * 2 + id.ordinal * .19).toFloat()
            val x = w*.5f + cos(a)*w*.77f
            val y = h*.44f + sin(a)*h*.73f
            val path = Path().apply {
                moveTo(x,y)
                cubicTo(w*.50f+cos(a+.4f)*w*.34f,h*.48f+sin(a+.4f)*h*.30f,
                    w*.5f+cos(a)*w*.25f,h*.46f+sin(a)*h*.19f,w*.5f,h*.46f)
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = if(j%3==0) 3.2f else 1.15f
            p.color = color(if(j%3==0) 33 else 18)
            c.drawPath(path,p)
        }
        p.style = Paint.Style.FILL
        repeat(33) {
            val x = rng.nextFloat()*w
            val y = rng.nextFloat()*h*.88f
            val r = .7f + rng.nextFloat()*1.7f
            p.color = color(35+rng.nextInt(90))
            c.drawCircle(x,y,r,p)
        }
        // Render the actual source frame with alpha-bound fitting.
        val bounds = alphaBounds(sprite)
        val scale = min((w*.94f)/bounds.width().coerceAtLeast(1), (h*.82f)/bounds.height().coerceAtLeast(1))
        val sw = bounds.width()*scale
        val sh = bounds.height()*scale
        val x = (w-sw)*.5f
        val y = h*.52f-sh*.5f
        val subject = RectF(x,y,x+sw,y+sh)
        if(effect!=null) {
            p.alpha=150
            val er=RectF(w*.02f,h*.09f,w*.98f,h*.84f)
            c.drawBitmap(effect,null,er,p)
            p.alpha=255
        }
        // Layered rim and contact shadow separate the portrait from its background.
        p.shader = RadialGradient(w*.50f,h*.87f,w*.34f,0x99000000.toInt(),0x00000000,Shader.TileMode.CLAMP)
        c.save(); c.scale(1f,.30f,w*.5f,h*.87f);c.drawCircle(w*.5f,h*.87f,w*.34f,p);c.restore()
        p.shader=null
        p.colorFilter=PorterDuffColorFilter(accent,PorterDuff.Mode.SRC_IN)
        p.alpha=40
        val halo=RectF(subject).apply { inset(-4f,-4f) }
        c.drawBitmap(sprite,bounds,halo,p)
        p.alpha=255
        val matrix=ColorMatrix().apply { setSaturation(1.13f) }
        matrix.postConcat(ColorMatrix(floatArrayOf(
            1.06f,0f,0f,0f,1f, 0f,1.06f,0f,0f,1f, 0f,0f,1.06f,0f,1f, 0f,0f,0f,1f,0f)))
        p.colorFilter=ColorMatrixColorFilter(matrix)
        if(count>1) {
            val sideW=sw*.66f;val sideH=sh*.66f
            p.alpha=155
            c.drawBitmap(sprite,bounds,RectF(w*.02f,y+sh*.08f,w*.02f+sideW,y+sh*.08f+sideH),p)
            c.drawBitmap(sprite,bounds,RectF(w*.98f-sideW,y+sh*.08f,w*.98f,y+sh*.08f+sideH),p)
            p.alpha=255
        }
        c.drawBitmap(sprite,bounds,subject,p)
        p.colorFilter=null
        p.alpha=255
        p.shader=LinearGradient(0f,h*.75f,0f,h,intArrayOf(0x00081221,0xDC081221.toInt()),null,Shader.TileMode.CLAMP)
        c.drawRect(0f,h*.75f,w,h,p)
        p.shader=null
        return result
    }

    private fun alphaBounds(bitmap: Bitmap): Rect {
        val w=bitmap.width; val h=bitmap.height
        val px=IntArray(w*h)
        bitmap.getPixels(px,0,w,0,0,w,h)
        var l=w;var t=h;var r=0;var b=0
        for(y in 0 until h) for(x in 0 until w) {
            if((px[y*w+x] ushr 24)>30) {
                if(x<l) l=x
                if(x>r) r=x
                if(y<t) t=y
                if(y>b) b=y
            }
        }
        return if(r>=l && b>=t) Rect(l,t,r+1,b+1) else Rect(0,0,w,h)
    }
}
