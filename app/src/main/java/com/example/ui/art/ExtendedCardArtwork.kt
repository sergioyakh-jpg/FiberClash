package com.example.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.CardId
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawExtendedCardArt(cardId: CardId, w: Float, h: Float) {
    when (cardId) {
        // --- 9 Japanese Sushi Raid Cards ---
        CardId.SUSHI_MAKI_IMP -> drawSushiRollArt(w, h, Color(0xFF0F172A), Color(0xFFFB7185), Color(0xFF4ADE80), hasEyes = true)
        CardId.WASABI_SAMURAI -> drawSamuraiHelmetArt(w, h, Color(0xFF16A34A), Color(0xFFFACC15))
        CardId.TEMPURA_KNIGHT -> drawMechArmorArt(w, h, Color(0xFFF59E0B), Color(0xFF78350F), hasShield = true)
        CardId.NIGIRI_CRAB -> drawSushiRollArt(w, h, Color(0xFFF97316), Color(0xFFFFFFFF), Color(0xFF0F172A), hasEyes = true)
        CardId.SOY_BOMBER -> drawBombUnitArt(w, h, Color(0xFF3F2305), Color(0xFFF59E0B))
        CardId.ONIGIRI_GOLEM -> drawOnigiriArt(w, h)
        CardId.MATCHA_SPIRIT -> drawSpiritArt(w, h, Color(0xFF22C55E), Color(0xFFDCFCE7))
        CardId.FIBER_KATANA -> drawKatanaArt(w, h)
        CardId.URAMAKI_SHRINE_BUILDING -> drawUramakiShrineArt(w, h)

        // --- Spirits & Swarms ---
        CardId.GLITCH_SPIRIT -> drawSpiritArt(w, h, Color(0xFF06B6D4), Color(0xFFE0F2FE))
        CardId.SIGNAL_SPIRIT -> drawSpiritArt(w, h, Color(0xFF38BDF8), Color(0xFFBAE6FD))
        CardId.CRIMP_SKELETONS -> drawSwarmCrestArt(w, h, Color(0xFFE2E8F0), Color(0xFF475569), 3)
        CardId.PATCH_SPEAR_GOBLINS -> drawSwarmCrestArt(w, h, Color(0xFF4ADE80), Color(0xFF14532D), 3)
        CardId.FIBER_BATS -> drawFlyingWingArt(w, h, Color(0xFF7C3AED), Color(0xFF1E1B4B), 3)
        CardId.OPTIC_WALLBREAKERS -> drawBombUnitArt(w, h, Color(0xFF22D3EE), Color(0xFF0F172A))
        CardId.CABLE_BOMBER -> drawBombUnitArt(w, h, Color(0xFFEF4444), Color(0xFF450A0A))
        CardId.DRILL_GOBLINS -> drawSwarmCrestArt(w, h, Color(0xFF22C55E), Color(0xFF0F172A), 3)
        CardId.SPLICE_GUARDS -> drawSwarmCrestArt(w, h, Color(0xFF94A3B8), Color(0xFF1D4ED8), 3)
        CardId.SOLDER_DART_TECH -> drawRangedOpticArt(w, h, Color(0xFF10B981), Color(0xFFFACC15))
        CardId.CABLE_GANG -> drawSwarmCrestArt(w, h, Color(0xFF34D399), Color(0xFF064E3B), 5)
        CardId.BARBARIAN_SQUAD -> drawSwarmCrestArt(w, h, Color(0xFFF59E0B), Color(0xFF78350F), 5)
        CardId.ROYAL_HOGS_QUAD -> drawSwarmCrestArt(w, h, Color(0xFFFB923C), Color(0xFF7C2D12), 4)
        CardId.ROYAL_RECRUITS_WALL -> drawSwarmCrestArt(w, h, Color(0xFF60A5FA), Color(0xFF1E3A8A), 6)

        // --- Flying & Drones ---
        CardId.MEGA_DRONE_HEAVY -> drawFlyingWingArt(w, h, Color(0xFF38BDF8), Color(0xFF0F172A), 1)
        CardId.SKELETON_DRAGONS -> drawFlyingWingArt(w, h, Color(0xFFE2E8F0), Color(0xFF7C3AED), 2)
        CardId.NIGHT_DRONE_WITCH -> drawWitchMageArt(w, h, Color(0xFF7E22CE), Color(0xFF22D3EE))
        CardId.MOTHER_OPTIC_WITCH -> drawWitchMageArt(w, h, Color(0xFFEC4899), Color(0xFFFACC15))
        CardId.PHEONIX_DRONE -> drawFlyingWingArt(w, h, Color(0xFFF97316), Color(0xFF7F1D1D), 1)
        CardId.GIANT_MINION_HORDE -> drawFlyingWingArt(w, h, Color(0xFF3B82F6), Color(0xFF1E1B4B), 6)
        CardId.LAVA_HOUND_ZEPPELIN -> drawHeavyGolemArt(w, h, Color(0xFFEA580C), Color(0xFF450A0A))

        // --- Ranged, Mages & Specialists ---
        CardId.LASER_PRINCESS -> drawRangedOpticArt(w, h, Color(0xFFF43F5E), Color(0xFFFACC15))
        CardId.FIBER_FISHERMAN -> drawMechArmorArt(w, h, Color(0xFF0284C7), Color(0xFFFACC15), hasShield = false)
        CardId.GHOST_SPLICER -> drawSpiritArt(w, h, Color(0xFF38BDF8), Color(0xFF94A3B8))
        CardId.ICE_TECH_MAGE -> drawWitchMageArt(w, h, Color(0xFF0EA5E9), Color(0xFFE0F2FE))
        CardId.THIEF_CABLE -> drawMechArmorArt(w, h, Color(0xFF10B981), Color(0xFF0F172A), hasShield = false)
        CardId.ELIXIR_ABSORBER -> drawMechArmorArt(w, h, Color(0xFFD946EF), Color(0xFF4C1D95), hasShield = false)
        CardId.HYDRO_JET_MINER -> drawRangedOpticArt(w, h, Color(0xFF06B6D4), Color(0xFF1E3A8A))
        CardId.OPTIC_LUMBERJACK -> drawMechArmorArt(w, h, Color(0xFFDC2626), Color(0xFFD946EF), hasShield = false)
        CardId.TWIN_SPLICERS -> drawSwarmCrestArt(w, h, Color(0xFFFB7185), Color(0xFF312E81), 2)
        CardId.HUNTER_SHOTGUN -> drawRangedOpticArt(w, h, Color(0xFFB45309), Color(0xFFFACC15))
        CardId.TRENCH_ZAPPER_DUO -> drawSwarmCrestArt(w, h, Color(0xFF38BDF8), Color(0xFF0F172A), 2)
        CardId.BATTLE_HEALER_MEDIC -> drawWitchMageArt(w, h, Color(0xFF4ADE80), Color(0xFFFACC15))
        CardId.GOLDEN_FOREMAN -> drawSamuraiHelmetArt(w, h, Color(0xFFFACC15), Color(0xFFEA580C))
        CardId.MAGIC_ARCHER_LASER -> drawRangedOpticArt(w, h, Color(0xFF22D3EE), Color(0xFF312E81))
        CardId.WIZARD_INFERNO_ARC -> drawWitchMageArt(w, h, Color(0xFFF97316), Color(0xFFFDE047))
        CardId.EXECUTIONER_SAW -> drawMechArmorArt(w, h, Color(0xFF64748B), Color(0xFFEF4444), hasShield = false)
        CardId.THREE_MUSKETEERS_OTDR -> drawSwarmCrestArt(w, h, Color(0xFF3B82F6), Color(0xFFFACC15), 3)
        CardId.BOSS_BANDIT_CAPO -> drawSamuraiHelmetArt(w, h, Color(0xFFA855F7), Color(0xFFFACC15))

        // --- Heavy Tanks, Vehicles & Siege ---
        CardId.ICE_COOLER_GOLEM -> drawHeavyGolemArt(w, h, Color(0xFF67E8F9), Color(0xFF0284C7))
        CardId.DARK_DUCT_KNIGHT -> drawMechArmorArt(w, h, Color(0xFF334155), Color(0xFFA855F7), hasShield = true)
        CardId.MORTAR_PIG_RIDER -> drawHeavyGolemArt(w, h, Color(0xFFB45309), Color(0xFF22D3EE))
        CardId.RAM_RIDER_QUAD -> drawMechArmorArt(w, h, Color(0xFFD97706), Color(0xFF1E293B), hasShield = true)
        CardId.CANNON_CART_TURBO -> drawBuildingTurretArt(w, h, Color(0xFF475569), Color(0xFFF59E0B), isWheel = true)
        CardId.ROYAL_GIANT_LASER -> drawHeavyGolemArt(w, h, Color(0xFF3B82F6), Color(0xFFFACC15))
        CardId.ELITE_BARBS_DUO -> drawSwarmCrestArt(w, h, Color(0xFFFACC15), Color(0xFF991B1B), 2)
        CardId.GIANT_SKELETON_BOMB -> drawBombUnitArt(w, h, Color(0xFFE2E8F0), Color(0xFF1E293B))
        CardId.GOBLIN_GIANT_DRONE -> drawHeavyGolemArt(w, h, Color(0xFF22C55E), Color(0xFF064E3B))
        CardId.PEKKA_EXCAVATOR -> drawHeavyGolemArt(w, h, Color(0xFF1E293B), Color(0xFFD946EF))
        CardId.ELECTRO_GIANT_TESLA -> drawHeavyGolemArt(w, h, Color(0xFF0EA5E9), Color(0xFFFACC15))

        // --- Buildings ---
        CardId.CANNON_TURRET -> drawBuildingTurretArt(w, h, Color(0xFF334155), Color(0xFF94A3B8), isWheel = false)
        CardId.MORTAR_TRENCH -> drawBuildingTurretArt(w, h, Color(0xFF78350F), Color(0xFFF59E0B), isWheel = false)
        CardId.BOMB_TOWER_BUNKER -> drawBuildingTurretArt(w, h, Color(0xFF451A03), Color(0xFFEF4444), isWheel = false)
        CardId.TOMBSTONE_MANHOLE -> drawBuildingTurretArt(w, h, Color(0xFF1E293B), Color(0xFF22D3EE), isWheel = false)
        CardId.GOBLIN_CAGE_CONTAINER -> drawBuildingTurretArt(w, h, Color(0xFF14532D), Color(0xFF4ADE80), isWheel = false)
        CardId.FURNACE_BOILER -> drawBuildingTurretArt(w, h, Color(0xFF7F1D1D), Color(0xFFFB923C), isWheel = false)
        CardId.XBOW_OPTIC_TURRET -> drawBuildingTurretArt(w, h, Color(0xFF312E81), Color(0xFFA855F7), isWheel = false)
        CardId.DRILL_SUBWAY_SPAWNER -> drawBuildingTurretArt(w, h, Color(0xFF0F172A), Color(0xFFFACC15), isWheel = true)

        // --- Spells ---
        CardId.BARBARIAN_BARREL_VAN -> drawSpellOrbArt(w, h, Color(0xFFD97706), Color(0xFFFDE047))
        CardId.ROYAL_SHIELD_DOME -> drawSpellOrbArt(w, h, Color(0xFF38BDF8), Color(0xFFE0F2FE))
        CardId.VOID_ATTENUATOR -> drawSpellOrbArt(w, h, Color(0xFF6B21A8), Color(0xFFC084FC))
        CardId.GOBLIN_CURSE_BUG -> drawSpellOrbArt(w, h, Color(0xFF16A34A), Color(0xFF86EFAC))
        CardId.THERMAL_SMOKE -> drawSpellOrbArt(w, h, Color(0xFF475569), Color(0xFFFB7185))
        CardId.OPTIC_PRISM -> drawSpellOrbArt(w, h, Color(0xFFEC4899), Color(0xFF22D3EE))

        else -> drawSpellOrbArt(w, h, Color(0xFF2563EB), Color(0xFF38BDF8))
    }
}

private fun DrawScope.drawSushiRollArt(
    w: Float,
    h: Float,
    wrapColor: Color,
    fillingA: Color,
    fillingB: Color,
    hasEyes: Boolean
) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF7F1D1D), Color(0xFF1E1B4B))))
    drawOval(Color.Black.copy(alpha = 0.28f), Offset(w * 0.16f, h * 0.72f), Size(w * 0.68f, h * 0.14f))
    // Outer cylinder
    drawRoundRect(
        color = wrapColor,
        topLeft = Offset(w * 0.18f, h * 0.24f),
        size = Size(w * 0.64f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.16f)
    )
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(w * 0.18f, h * 0.24f),
        size = Size(w * 0.64f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.16f),
        style = Stroke(w * 0.03f)
    )
    // Rice top oval
    drawOval(Color(0xFFF8FAFC), Offset(w * 0.20f, h * 0.20f), Size(w * 0.60f, h * 0.24f))
    drawOval(Color(0xFF0F172A), Offset(w * 0.20f, h * 0.20f), Size(w * 0.60f, h * 0.24f), style = Stroke(w * 0.025f))
    // Salmon / Cucumber core
    drawOval(fillingA, Offset(w * 0.34f, h * 0.25f), Size(w * 0.18f, h * 0.12f))
    drawOval(fillingB, Offset(w * 0.50f, h * 0.27f), Size(w * 0.15f, h * 0.10f))
    if (hasEyes) {
        drawCircle(Color.White, w * 0.05f, Offset(w * 0.39f, h * 0.54f))
        drawCircle(Color.White, w * 0.05f, Offset(w * 0.61f, h * 0.54f))
        drawCircle(Color(0xFF0F172A), w * 0.025f, Offset(w * 0.39f, h * 0.54f))
        drawCircle(Color(0xFF0F172A), w * 0.025f, Offset(w * 0.61f, h * 0.54f))
    }
}

private fun DrawScope.drawOnigiriArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0F766E), Color(0xFF0F172A))))
    val ricePath = Path().apply {
        moveTo(w * 0.50f, h * 0.14f)
        quadraticTo(w * 0.86f, h * 0.24f, w * 0.82f, h * 0.78f)
        quadraticTo(w * 0.50f, h * 0.86f, w * 0.18f, h * 0.78f)
        quadraticTo(w * 0.14f, h * 0.24f, w * 0.50f, h * 0.14f)
        close()
    }
    drawPath(ricePath, Color(0xFFF8FAFC))
    drawPath(ricePath, Color(0xFF0F172A), style = Stroke(w * 0.03f, join = StrokeJoin.Round))
    drawRoundRect(Color(0xFF14532D), Offset(w * 0.30f, h * 0.56f), Size(w * 0.40f, h * 0.24f), CornerRadius(w * 0.06f))
    drawCircle(Color(0xFFEF4444), w * 0.05f, Offset(w * 0.41f, h * 0.43f))
    drawCircle(Color(0xFFEF4444), w * 0.05f, Offset(w * 0.59f, h * 0.43f))
}

private fun DrawScope.drawSamuraiHelmetArt(w: Float, h: Float, primary: Color, crest: Color) {
    drawRect(Brush.verticalGradient(listOf(primary.copy(alpha = 0.85f), Color(0xFF0F172A))))
    // Crescent Kabuto horns
    val horn = Path().apply {
        moveTo(w * 0.22f, h * 0.18f)
        lineTo(w * 0.50f, h * 0.36f)
        lineTo(w * 0.78f, h * 0.18f)
        lineTo(w * 0.64f, h * 0.44f)
        lineTo(w * 0.36f, h * 0.44f)
        close()
    }
    drawPath(horn, crest)
    drawPath(horn, Color(0xFF0F172A), style = Stroke(w * 0.025f))
    // Helmet dome
    drawArc(primary, 180f, 180f, true, Offset(w * 0.22f, h * 0.28f), Size(w * 0.56f, h * 0.40f))
    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.24f, h * 0.48f), Size(w * 0.52f, h * 0.30f), CornerRadius(w * 0.08f))
    drawCircle(crest, w * 0.045f, Offset(w * 0.40f, h * 0.60f))
    drawCircle(crest, w * 0.045f, Offset(w * 0.60f, h * 0.60f))
}

private fun DrawScope.drawKatanaArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF090D16))))
    drawLine(Color(0xFF22D3EE), Offset(w * 0.18f, h * 0.82f), Offset(w * 0.84f, h * 0.16f), w * 0.08f, StrokeCap.Round)
    drawLine(Color.White, Offset(w * 0.24f, h * 0.76f), Offset(w * 0.82f, h * 0.18f), w * 0.03f, StrokeCap.Round)
    drawCircle(Color(0xFFFACC15), w * 0.09f, Offset(w * 0.32f, h * 0.68f))
    drawLine(Color(0xFFEF4444), Offset(w * 0.16f, h * 0.84f), Offset(w * 0.32f, h * 0.68f), w * 0.07f, StrokeCap.Round)
}

private fun DrawScope.drawUramakiShrineArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF991B1B), Color(0xFF1E1B4B))))
    // Pagoda Torii bar
    drawRoundRect(Color(0xFFDC2626), Offset(w * 0.14f, h * 0.16f), Size(w * 0.72f, h * 0.10f), CornerRadius(w * 0.04f))
    drawSushiRollArt(w, h, Color(0xFFF8FAFC), Color(0xFFF97316), Color(0xFF22C55E), hasEyes = false)
}

private fun DrawScope.drawSpiritArt(w: Float, h: Float, core: Color, glow: Color) {
    drawRect(Brush.verticalGradient(listOf(core.copy(alpha = 0.6f), Color(0xFF0F172A))))
    drawCircle(glow.copy(alpha = 0.35f), w * 0.36f, Offset(w * 0.50f, h * 0.50f))
    drawCircle(core, w * 0.25f, Offset(w * 0.50f, h * 0.54f))
    drawCircle(Color(0xFF0F172A), w * 0.25f, Offset(w * 0.50f, h * 0.54f), style = Stroke(w * 0.03f))
    drawCircle(Color.White, w * 0.055f, Offset(w * 0.42f, h * 0.52f))
    drawCircle(Color.White, w * 0.055f, Offset(w * 0.58f, h * 0.52f))
    drawCircle(Color(0xFF0F172A), w * 0.025f, Offset(w * 0.42f, h * 0.52f))
    drawCircle(Color(0xFF0F172A), w * 0.025f, Offset(w * 0.58f, h * 0.52f))
}

private fun DrawScope.drawSwarmCrestArt(w: Float, h: Float, primary: Color, bg: Color, count: Int) {
    drawRect(Brush.verticalGradient(listOf(bg, Color(0xFF090D16))))
    val spots = when (count) {
        2 -> listOf(Offset(w * 0.34f, h * 0.54f), Offset(w * 0.66f, h * 0.54f))
        3 -> listOf(Offset(w * 0.50f, h * 0.34f), Offset(w * 0.30f, h * 0.64f), Offset(w * 0.70f, h * 0.64f))
        4 -> listOf(Offset(w * 0.34f, h * 0.38f), Offset(w * 0.66f, h * 0.38f), Offset(w * 0.34f, h * 0.68f), Offset(w * 0.66f, h * 0.68f))
        else -> listOf(
            Offset(w * 0.50f, h * 0.30f), Offset(w * 0.26f, h * 0.52f), Offset(w * 0.74f, h * 0.52f),
            Offset(w * 0.36f, h * 0.72f), Offset(w * 0.64f, h * 0.72f)
        )
    }
    spots.forEach { c ->
        drawCircle(primary, w * 0.13f, c)
        drawCircle(Color(0xFF0F172A), w * 0.13f, c, style = Stroke(w * 0.025f))
        drawCircle(Color(0xFFFACC15), w * 0.045f, c)
    }
}

private fun DrawScope.drawFlyingWingArt(w: Float, h: Float, wing: Color, bg: Color, count: Int) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF312E81), bg)))
    val wingPath = Path().apply {
        moveTo(w * 0.50f, h * 0.54f)
        lineTo(w * 0.12f, h * 0.28f)
        lineTo(w * 0.26f, h * 0.60f)
        close()
    }
    drawPath(wingPath, wing)
    val wingR = Path().apply {
        moveTo(w * 0.50f, h * 0.54f)
        lineTo(w * 0.88f, h * 0.28f)
        lineTo(w * 0.74f, h * 0.60f)
        close()
    }
    drawPath(wingR, wing)
    drawCircle(Color(0xFFF8FAFC), w * 0.14f, Offset(w * 0.50f, h * 0.52f))
    drawCircle(Color(0xFF0F172A), w * 0.14f, Offset(w * 0.50f, h * 0.52f), style = Stroke(w * 0.03f))
    if (count > 1) {
        drawCircle(wing, w * 0.07f, Offset(w * 0.28f, h * 0.76f))
        drawCircle(wing, w * 0.07f, Offset(w * 0.72f, h * 0.76f))
    }
}

private fun DrawScope.drawBombUnitArt(w: Float, h: Float, accent: Color, bg: Color) {
    drawRect(Brush.verticalGradient(listOf(accent.copy(alpha = 0.45f), bg)))
    drawCircle(Color(0xFF1E293B), w * 0.26f, Offset(w * 0.50f, h * 0.56f))
    drawCircle(Color(0xFF0F172A), w * 0.26f, Offset(w * 0.50f, h * 0.56f), style = Stroke(w * 0.03f))
    drawLine(Color(0xFFFACC15), Offset(w * 0.50f, h * 0.30f), Offset(w * 0.68f, h * 0.16f), w * 0.04f, StrokeCap.Round)
    drawCircle(accent, w * 0.09f, Offset(w * 0.70f, h * 0.16f))
}

private fun DrawScope.drawMechArmorArt(w: Float, h: Float, primary: Color, secondary: Color, hasShield: Boolean) {
    drawRect(Brush.verticalGradient(listOf(primary.copy(alpha = 0.75f), Color(0xFF0F172A))))
    drawRoundRect(primary, Offset(w * 0.24f, h * 0.44f), Size(w * 0.52f, h * 0.40f), CornerRadius(w * 0.10f))
    drawCircle(Color(0xFFFED7AA), w * 0.17f, Offset(w * 0.50f, h * 0.34f))
    drawArc(secondary, 180f, 180f, true, Offset(w * 0.31f, h * 0.15f), Size(w * 0.38f, h * 0.24f))
    if (hasShield) {
        drawCircle(Color(0xFFFACC15), w * 0.14f, Offset(w * 0.72f, h * 0.62f))
        drawCircle(Color(0xFF0F172A), w * 0.14f, Offset(w * 0.72f, h * 0.62f), style = Stroke(w * 0.03f))
    }
}

private fun DrawScope.drawRangedOpticArt(w: Float, h: Float, primary: Color, laser: Color) {
    drawRect(Brush.verticalGradient(listOf(primary.copy(alpha = 0.6f), Color(0xFF0F172A))))
    drawCircle(laser.copy(alpha = 0.25f), w * 0.30f, Offset(w * 0.50f, h * 0.48f))
    drawCircle(primary, w * 0.20f, Offset(w * 0.50f, h * 0.48f), style = Stroke(w * 0.05f))
    drawLine(laser, Offset(w * 0.18f, h * 0.48f), Offset(w * 0.82f, h * 0.48f), w * 0.035f, StrokeCap.Round)
    drawLine(laser, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.76f), w * 0.035f, StrokeCap.Round)
}

private fun DrawScope.drawWitchMageArt(w: Float, h: Float, robe: Color, orb: Color) {
    drawRect(Brush.verticalGradient(listOf(robe.copy(alpha = 0.65f), Color(0xFF090D16))))
    val hat = Path().apply {
        moveTo(w * 0.50f, h * 0.12f)
        lineTo(w * 0.76f, h * 0.44f)
        lineTo(w * 0.24f, h * 0.44f)
        close()
    }
    drawPath(hat, robe)
    drawPath(hat, Color(0xFF0F172A), style = Stroke(w * 0.025f))
    drawCircle(orb, w * 0.15f, Offset(w * 0.50f, h * 0.66f))
    drawCircle(Color.White.copy(alpha = 0.6f), w * 0.06f, Offset(w * 0.46f, h * 0.62f))
}

private fun DrawScope.drawHeavyGolemArt(w: Float, h: Float, body: Color, core: Color) {
    drawRect(Brush.verticalGradient(listOf(body.copy(alpha = 0.5f), Color(0xFF090D16))))
    drawRoundRect(body, Offset(w * 0.16f, h * 0.28f), Size(w * 0.68f, h * 0.54f), CornerRadius(w * 0.14f))
    drawRoundRect(Color(0xFF0F172A), Offset(w * 0.16f, h * 0.28f), Size(w * 0.68f, h * 0.54f), CornerRadius(w * 0.14f), style = Stroke(w * 0.035f))
    drawCircle(core, w * 0.11f, Offset(w * 0.50f, h * 0.58f))
    drawCircle(Color(0xFFFACC15), w * 0.045f, Offset(w * 0.36f, h * 0.42f))
    drawCircle(Color(0xFFFACC15), w * 0.045f, Offset(w * 0.64f, h * 0.42f))
}

private fun DrawScope.drawBuildingTurretArt(w: Float, h: Float, base: Color, accent: Color, isWheel: Boolean) {
    drawRect(Brush.verticalGradient(listOf(base, Color(0xFF0F172A))))
    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.20f, h * 0.42f), Size(w * 0.60f, h * 0.40f), CornerRadius(w * 0.08f))
    drawRoundRect(accent, Offset(w * 0.38f, h * 0.20f), Size(w * 0.24f, h * 0.32f), CornerRadius(w * 0.05f))
    drawRoundRect(Color(0xFF0F172A), Offset(w * 0.20f, h * 0.42f), Size(w * 0.60f, h * 0.40f), CornerRadius(w * 0.08f), style = Stroke(w * 0.03f))
    if (isWheel) {
        drawCircle(accent, w * 0.09f, Offset(w * 0.28f, h * 0.80f))
        drawCircle(accent, w * 0.09f, Offset(w * 0.72f, h * 0.80f))
    }
}

private fun DrawScope.drawSpellOrbArt(w: Float, h: Float, outer: Color, inner: Color) {
    drawRect(Brush.verticalGradient(listOf(outer.copy(alpha = 0.65f), Color(0xFF090D16))))
    drawCircle(outer.copy(alpha = 0.45f), w * 0.36f, Offset(w * 0.50f, h * 0.50f))
    drawCircle(outer, w * 0.24f, Offset(w * 0.50f, h * 0.50f))
    drawCircle(inner, w * 0.14f, Offset(w * 0.50f, h * 0.50f))
    for (i in 0..5) {
        val rad = Math.toRadians((i * 60).toDouble())
        val x = w * 0.50f + cos(rad).toFloat() * w * 0.32f
        val y = h * 0.50f + sin(rad).toFloat() * h * 0.30f
        drawCircle(inner, w * 0.035f, Offset(x, y))
    }
}
