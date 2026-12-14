package com.example.ui.art

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.model.ArenaCatalog
import com.example.model.ArenaDefinition
import com.example.model.BrigadierId
import com.example.model.CardId
import com.example.model.ChestType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CardArtworkCanvas(
    cardId: CardId,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val portrait = produceState<ImageBitmap?>(initialValue = null, cardId) {
        value = null
        value = withContext(Dispatchers.IO) { NextGenCardArt.load(context, cardId) }
    }.value
    if (portrait != null) {
        Image(bitmap = portrait, contentDescription = null, modifier = modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    } else {
        Canvas(modifier = modifier.fillMaxSize()) { drawCardArt(cardId) }
    }
}

fun DrawScope.drawCardArt(cardId: CardId) {
    val w = size.width
    val h = size.height
    when (cardId) {
        CardId.VADIK_THUNDER_RIDER -> drawBruceArt(w, h)
        CardId.ROMA_DEATH_SPLICER -> drawSumitomoWelderArt(w, h)
        CardId.VADIK_CRIMSON_PANDA -> drawDucatoArt(w, h)
        CardId.LESHA_PINK_PHANTOM -> drawSniperViktorArt(w, h)
        CardId.BRUCE -> drawBruceArt(w, h)
        CardId.UZK_CREW -> drawUzkCrewArt(w, h)
        CardId.SUMITOMO_WELDER -> drawSumitomoWelderArt(w, h)
        CardId.BOSCH_HAMMER -> drawBoschHammerArt(w, h)
        CardId.DRONE_MINI -> drawDroneArt(w, h)
        CardId.DEAD_END_CLOSURE -> drawClosureArt(w, h)
        CardId.OTDR_PULSE -> drawOtdrArt(w, h)
        CardId.ATTENUATION_SPELL -> drawAttenuationArt(w, h)
        CardId.COIL_192 -> drawCoilArt(w, h)
        CardId.STRIPPER_NINJA -> drawNinjaArt(w, h)
        CardId.GENERATOR_220V -> drawGeneratorArt(w, h)
        CardId.DUCATO_VAN -> drawDucatoArt(w, h)
        CardId.ARCHER_LASER -> drawArcherLaserArt(w, h)
        CardId.SHOVEL_KNIGHT -> drawShovelKnightArt(w, h)
        CardId.CABLE_SWARM -> drawCableSwarmArt(w, h)
        CardId.AIR_DRONES_PACK -> drawAirDronesPackArt(w, h)
        CardId.VALKYRIE_SAW -> drawValkyrieSawArt(w, h)
        CardId.MUSKETEER_OTDR -> drawMusketeerOtdrArt(w, h)
        CardId.PNEUMATIC_PRINCE -> drawPneumaticPrinceArt(w, h)
        CardId.FOREMAN_WITCH -> drawForemanWitchArt(w, h)
        CardId.LASER_DRAGON -> drawLaserDragonArt(w, h)
        CardId.SHIELD_NIKO -> drawShieldNikoArt(w, h)
        CardId.SNIPER_VIKTOR -> drawSniperViktorArt(w, h)
        CardId.EXCAVATOR_GOLEM -> drawExcavatorGolemArt(w, h)
        CardId.NAIL_VOLLEY_ARROWS -> drawNailVolleyArt(w, h)
        CardId.NITROGEN_FREEZE -> drawNitrogenFreezeArt(w, h)
        CardId.ESPRESSO_RAGE -> drawEspressoRageArt(w, h)
        CardId.CABLE_DRUM_LOG -> drawCableDrumLogArt(w, h)
        CardId.EPOXY_POISON -> drawEpoxyPoisonArt(w, h)
        CardId.VACUUM_TORNADO -> drawVacuumTornadoArt(w, h)
        CardId.ARC_LIGHTNING -> drawArcLightningArt(w, h)
        CardId.TRENCH_GRAVEYARD -> drawTrenchGraveyardArt(w, h)
        CardId.MEGA_EXCAVATOR -> drawMegaExcavatorArt(w, h)
        CardId.SPARKY_GEN -> drawSparkyGenArt(w, h)
        CardId.FIRECRACKER_FLARE -> drawFirecrackerFlareArt(w, h)
        CardId.MINER_MOLE -> drawMinerMoleArt(w, h)
        CardId.INFERNO_LASER_TOWER -> drawInfernoLaserTowerArt(w, h)
        CardId.BARRACKS_DEPOT -> drawBarracksDepotArt(w, h)
        CardId.BALLOON_ZEPPELIN -> drawBalloonZeppelinArt(w, h)
        CardId.ELECTRO_WIZARD_TECH -> drawElectroWizardArt(w, h)
        CardId.ROCKET_SPLICE -> drawRocketSpliceArt(w, h)
        CardId.CLONE_SPLITTER -> drawCloneSplitterArt(w, h)
        CardId.MIRROR_PATCH -> drawMirrorPatchArt(w, h)
        CardId.BARREL_GOBLINS -> drawBarrelGoblinsArt(w, h)
        CardId.SNOWBALL_FOAM -> drawSnowballFoamArt(w, h)
        CardId.EARTHQUAKE_TRENCH -> drawEarthquakeTrenchArt(w, h)
        CardId.HEAL_THERMOS -> drawHealThermosArt(w, h)
        CardId.ROYAL_DELIVERY_DROP -> drawRoyalDeliveryDropArt(w, h)
        else -> drawExtendedCardArt(cardId, w, h)
    }
}

private fun DrawScope.drawBruceArt(w: Float, h: Float) {
    // Sunny sky + radial action burst
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF1E3A8A))
        )
    )
    // Speed lines
    for (i in 0..5) {
        val y = h * (0.14f + i * 0.14f)
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(w * 0.04f, y),
            end = Offset(w * 0.32f, y + h * 0.03f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round
        )
    }
    // Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.25f),
        topLeft = Offset(w * 0.2f, h * 0.78f),
        size = Size(w * 0.62f, h * 0.14f)
    )
    // Body (white Jack Russell chest)
    drawOval(
        color = Color(0xFFFDFCFB),
        topLeft = Offset(w * 0.28f, h * 0.56f),
        size = Size(w * 0.44f, h * 0.30f)
    )
    drawOval(
        color = Color(0xFF1E1B18),
        topLeft = Offset(w * 0.28f, h * 0.56f),
        size = Size(w * 0.44f, h * 0.30f),
        style = Stroke(width = w * 0.028f)
    )
    // Blue TLC collar
    drawRoundRect(
        color = Color(0xFF2563EB),
        topLeft = Offset(w * 0.34f, h * 0.58f),
        size = Size(w * 0.32f, h * 0.075f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    drawCircle(
        color = Color(0xFFFFD43B),
        radius = w * 0.055f,
        center = Offset(w * 0.50f, h * 0.67f)
    )
    drawCircle(
        color = Color(0xFF451A03),
        radius = w * 0.055f,
        center = Offset(w * 0.50f, h * 0.67f),
        style = Stroke(width = w * 0.02f)
    )
    // Left & Right floppy brown ears
    val leftEar = Path().apply {
        moveTo(w * 0.28f, h * 0.27f)
        quadraticTo(w * 0.14f, h * 0.33f, w * 0.21f, h * 0.50f)
        quadraticTo(w * 0.29f, h * 0.46f, w * 0.34f, h * 0.34f)
        close()
    }
    drawPath(leftEar, Color(0xFFB45309))
    drawPath(leftEar, Color(0xFF1C1917), style = Stroke(w * 0.026f, join = StrokeJoin.Round))

    val rightEar = Path().apply {
        moveTo(w * 0.72f, h * 0.27f)
        quadraticTo(w * 0.86f, h * 0.33f, w * 0.79f, h * 0.50f)
        quadraticTo(w * 0.71f, h * 0.46f, w * 0.66f, h * 0.34f)
        close()
    }
    drawPath(rightEar, Color(0xFFB45309))
    drawPath(rightEar, Color(0xFF1C1917), style = Stroke(w * 0.026f, join = StrokeJoin.Round))

    // White Head
    drawOval(
        color = Color(0xFFFFFFFF),
        topLeft = Offset(w * 0.27f, h * 0.22f),
        size = Size(w * 0.46f, h * 0.40f)
    )
    // Classic Jack Russell chestnut patch over left eye
    drawOval(
        color = Color(0xFFC25E00),
        topLeft = Offset(w * 0.29f, h * 0.25f),
        size = Size(w * 0.20f, h * 0.21f)
    )
    // Head outline
    drawOval(
        color = Color(0xFF1C1917),
        topLeft = Offset(w * 0.27f, h * 0.22f),
        size = Size(w * 0.46f, h * 0.40f),
        style = Stroke(width = w * 0.03f)
    )
    // Eyes
    drawCircle(Color(0xFF111827), radius = w * 0.042f, center = Offset(w * 0.39f, h * 0.37f))
    drawCircle(Color.White, radius = w * 0.015f, center = Offset(w * 0.375f, h * 0.355f))
    drawCircle(Color(0xFF111827), radius = w * 0.042f, center = Offset(w * 0.61f, h * 0.37f))
    drawCircle(Color.White, radius = w * 0.015f, center = Offset(w * 0.595f, h * 0.355f))
    // Snout & shiny nose
    drawOval(
        color = Color(0xFFF3F4F6),
        topLeft = Offset(w * 0.38f, h * 0.43f),
        size = Size(w * 0.24f, h * 0.16f)
    )
    drawOval(
        color = Color(0xFF111827),
        topLeft = Offset(w * 0.445f, h * 0.44f),
        size = Size(w * 0.11f, h * 0.075f)
    )
    // Happy tongue
    drawOval(
        color = Color(0xFFFB7185),
        topLeft = Offset(w * 0.46f, h * 0.53f),
        size = Size(w * 0.08f, h * 0.075f)
    )
    // Fiber cable chew in corner
    drawLine(
        color = Color(0xFF22D3EE),
        start = Offset(w * 0.66f, h * 0.80f),
        end = Offset(w * 0.90f, h * 0.68f),
        strokeWidth = w * 0.04f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawUzkCrewArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF3B82F6), Color(0xFF1E3A8A))
        )
    )
    // Yellow UZK fiberglass reel behind crew
    drawCircle(
        color = Color(0xFFFACC15),
        radius = w * 0.28f,
        center = Offset(w * 0.50f, h * 0.48f),
        style = Stroke(width = w * 0.06f)
    )
    drawCircle(
        color = Color(0xFFCA8A04),
        radius = w * 0.21f,
        center = Offset(w * 0.50f, h * 0.48f),
        style = Stroke(width = w * 0.03f)
    )
    // 3 technicians in hardhats
    val positions = listOf(
        Triple(0.28f, 0.56f, 0.85f),
        Triple(0.72f, 0.56f, 0.85f),
        Triple(0.50f, 0.64f, 1.0f)
    )
    for ((px, py, sc) in positions) {
        val cx = w * px
        val cy = h * py
        val r = w * 0.13f * sc
        // Vest
        drawRoundRect(
            color = Color(0xFFF97316),
            topLeft = Offset(cx - r * 1.15f, cy),
            size = Size(r * 2.3f, r * 1.8f),
            cornerRadius = CornerRadius(r * 0.5f)
        )
        // Face
        drawCircle(Color(0xFFFED7AA), radius = r * 0.85f, center = Offset(cx, cy - r * 0.4f))
        // Yellow Hardhat
        drawArc(
            color = Color(0xFFFDE047),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r, cy - r * 1.45f),
            size = Size(r * 2f, r * 1.6f)
        )
        drawRoundRect(
            color = Color(0xFFEAB308),
            topLeft = Offset(cx - r * 1.15f, cy - r * 0.72f),
            size = Size(r * 2.3f, r * 0.26f),
            cornerRadius = CornerRadius(r * 0.1f)
        )
    }
}

private fun DrawScope.drawSumitomoWelderArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0F172A), Color(0xFF1E40AF), Color(0xFF0284C7))
        )
    )
    // Electric glow
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFF67E8F9), Color(0xFF06B6D4).copy(alpha = 0.2f), Color.Transparent),
            center = Offset(w * 0.50f, h * 0.56f),
            radius = w * 0.42f
        ),
        radius = w * 0.42f,
        center = Offset(w * 0.50f, h * 0.56f)
    )
    // Technician head + visor
    drawCircle(Color(0xFFFDBA74), radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.30f))
    drawRoundRect(
        color = Color(0xFF0EA5E9),
        topLeft = Offset(w * 0.34f, h * 0.22f),
        size = Size(w * 0.32f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    // Hardhat
    drawArc(
        color = Color(0xFF38BDF8),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(w * 0.32f, h * 0.10f),
        size = Size(w * 0.36f, h * 0.25f)
    )
    // Sumitomo Blue Splicer Box
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(w * 0.22f, h * 0.55f),
        size = Size(w * 0.56f, h * 0.26f),
        cornerRadius = CornerRadius(w * 0.05f)
    )
    drawRoundRect(
        color = Color(0xFF38BDF8),
        topLeft = Offset(w * 0.22f, h * 0.55f),
        size = Size(w * 0.56f, h * 0.26f),
        cornerRadius = CornerRadius(w * 0.05f),
        style = Stroke(w * 0.025f)
    )
    // Fusion arc bolt
    val arcPath = Path().apply {
        moveTo(w * 0.32f, h * 0.52f)
        lineTo(w * 0.45f, h * 0.46f)
        lineTo(w * 0.52f, h * 0.54f)
        lineTo(w * 0.68f, h * 0.46f)
    }
    drawPath(arcPath, Color(0xFF67E8F9), style = Stroke(w * 0.045f, cap = StrokeCap.Round))
    drawCircle(Color.White, radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.50f))
}

private fun DrawScope.drawBoschHammerArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF9A3412), Color(0xFFEA580C), Color(0xFF431407))
        )
    )
    // Big muscular shoulders
    drawRoundRect(
        color = Color(0xFF1D4ED8),
        topLeft = Offset(w * 0.20f, h * 0.48f),
        size = Size(w * 0.60f, h * 0.40f),
        cornerRadius = CornerRadius(w * 0.14f)
    )
    // Head + beard + goggles
    drawCircle(Color(0xFFFDBA74), radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.28f))
    drawRoundRect(
        color = Color(0xFF111827),
        topLeft = Offset(w * 0.36f, h * 0.23f),
        size = Size(w * 0.28f, h * 0.09f),
        cornerRadius = CornerRadius(w * 0.03f)
    )
    // Bosch blue rotary hammer body
    drawRoundRect(
        color = Color(0xFF0284C7),
        topLeft = Offset(w * 0.18f, h * 0.55f),
        size = Size(w * 0.48f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    drawRoundRect(
        color = Color(0xFFDC2626),
        topLeft = Offset(w * 0.24f, h * 0.59f),
        size = Size(w * 0.16f, h * 0.09f),
        cornerRadius = CornerRadius(w * 0.02f)
    )
    // Drill bit + impact burst
    drawLine(
        color = Color(0xFFE2E8F0),
        start = Offset(w * 0.66f, h * 0.64f),
        end = Offset(w * 0.90f, h * 0.64f),
        strokeWidth = w * 0.055f,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = Color(0xFFFDE047),
        radius = w * 0.09f,
        center = Offset(w * 0.88f, h * 0.64f),
        style = Stroke(w * 0.025f)
    )
}

private fun DrawScope.drawDroneArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFFBAE6FD))
        )
    )
    // Arms
    drawLine(Color(0xFF334155), Offset(w * 0.22f, h * 0.36f), Offset(w * 0.78f, h * 0.62f), w * 0.05f)
    drawLine(Color(0xFF334155), Offset(w * 0.78f, h * 0.36f), Offset(w * 0.22f, h * 0.62f), w * 0.05f)
    // 4 spinning rotor blurs
    val rotors = listOf(
        Offset(w * 0.22f, h * 0.36f),
        Offset(w * 0.78f, h * 0.36f),
        Offset(w * 0.22f, h * 0.62f),
        Offset(w * 0.78f, h * 0.62f)
    )
    for (pt in rotors) {
        drawCircle(Color.White.copy(alpha = 0.35f), radius = w * 0.14f, center = pt)
        drawCircle(Color(0xFF1E293B), radius = w * 0.14f, center = pt, style = Stroke(w * 0.018f))
    }
    // Drone center body
    drawRoundRect(
        color = Color(0xFFF8FAFC),
        topLeft = Offset(w * 0.36f, h * 0.38f),
        size = Size(w * 0.28f, h * 0.22f),
        cornerRadius = CornerRadius(w * 0.08f)
    )
    // 4K camera gimbal
    drawCircle(Color(0xFF0F172A), radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.57f))
    drawCircle(Color(0xFF22D3EE), radius = w * 0.04f, center = Offset(w * 0.50f, h * 0.57f))
}

private fun DrawScope.drawClosureArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF334155), Color(0xFF1E293B), Color(0xFF0F172A))
        )
    )
    // Base cables
    drawLine(Color(0xFFF97316), Offset(w * 0.38f, h * 0.70f), Offset(w * 0.34f, h * 0.92f), w * 0.045f)
    drawLine(Color(0xFF38BDF8), Offset(w * 0.62f, h * 0.70f), Offset(w * 0.66f, h * 0.92f), w * 0.045f)
    // Cylindrical black dome
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF475569), Color(0xFF0F172A))),
        topLeft = Offset(w * 0.28f, h * 0.20f),
        size = Size(w * 0.44f, h * 0.54f),
        cornerRadius = CornerRadius(w * 0.18f)
    )
    drawRoundRect(
        color = Color.Black,
        topLeft = Offset(w * 0.28f, h * 0.20f),
        size = Size(w * 0.44f, h * 0.54f),
        cornerRadius = CornerRadius(w * 0.18f),
        style = Stroke(w * 0.025f)
    )
    // Clamp ring
    drawRect(Color(0xFF94A3B8), topLeft = Offset(w * 0.26f, h * 0.54f), size = Size(w * 0.48f, h * 0.08f))
    // Red VFL Laser emitter
    drawCircle(Color(0xFFEF4444), radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.36f))
    drawCircle(Color(0xFFFCA5A5), radius = w * 0.025f, center = Offset(w * 0.50f, h * 0.36f))
}

private fun DrawScope.drawOtdrArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.radialGradient(
            listOf(Color(0xFF22D3EE), Color(0xFF1D4ED8), Color(0xFF1E1B4B)),
            center = Offset(w * 0.50f, h * 0.50f),
            radius = w * 0.65f
        )
    )
    // Expanding shockwaves
    drawCircle(Color(0xFFFDE047).copy(alpha = 0.5f), radius = w * 0.40f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(w * 0.03f))
    drawCircle(Color(0xFF67E8F9), radius = w * 0.29f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(w * 0.025f))
    // Yellow rugged OTDR device
    drawRoundRect(
        color = Color(0xFFFACC15),
        topLeft = Offset(w * 0.26f, h * 0.26f),
        size = Size(w * 0.48f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.08f)
    )
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(w * 0.32f, h * 0.32f),
        size = Size(w * 0.36f, h * 0.24f),
        cornerRadius = CornerRadius(w * 0.03f)
    )
    // Pulse trace on screen
    val trace = Path().apply {
        moveTo(w * 0.34f, h * 0.50f)
        lineTo(w * 0.43f, h * 0.47f)
        lineTo(w * 0.47f, h * 0.36f)
        lineTo(w * 0.52f, h * 0.48f)
        lineTo(w * 0.66f, h * 0.51f)
    }
    drawPath(trace, Color(0xFF22D3EE), style = Stroke(w * 0.028f, cap = StrokeCap.Round))
}

private fun DrawScope.drawAttenuationArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.radialGradient(
            listOf(Color(0xFFE879F9), Color(0xFF7E22CE), Color(0xFF2E1065)),
            center = Offset(w * 0.50f, h * 0.50f),
            radius = w * 0.65f
        )
    )
    // Concentric signal loss rings
    for (r in listOf(0.40f, 0.29f, 0.18f)) {
        drawCircle(
            color = Color(0xFFF5D0FE).copy(alpha = 0.65f),
            radius = w * r,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(w * 0.03f)
        )
    }
    // Downward optical drop bolt
    val bolt = Path().apply {
        moveTo(w * 0.54f, h * 0.22f)
        lineTo(w * 0.36f, h * 0.52f)
        lineTo(w * 0.50f, h * 0.52f)
        lineTo(w * 0.44f, h * 0.78f)
        lineTo(w * 0.66f, h * 0.46f)
        lineTo(w * 0.52f, h * 0.46f)
        close()
    }
    drawPath(bolt, Color(0xFFFDE047))
    drawPath(bolt, Color(0xFF3B0764), style = Stroke(w * 0.025f))
}

private fun DrawScope.drawCoilArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF581C87), Color(0xFF3B0764), Color(0xFF1E1B4B))
        )
    )
    // Wooden spool flanges
    drawCircle(Color(0xFFB45309), radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.52f))
    drawCircle(Color(0xFFD97706), radius = w * 0.30f, center = Offset(w * 0.50f, h * 0.52f))
    drawCircle(Color(0xFF1E293B), radius = w * 0.22f, center = Offset(w * 0.50f, h * 0.52f))
    // 192 FO rainbow fiber strands
    val colors = listOf(Color(0xFF38BDF8), Color(0xFFFACC15), Color(0xFF4ADE80), Color(0xFFF43F5E), Color(0xFFC084FC))
    colors.forEachIndexed { idx, col ->
        drawCircle(
            color = col,
            radius = w * (0.18f - idx * 0.025f),
            center = Offset(w * 0.50f, h * 0.52f),
            style = Stroke(w * 0.02f)
        )
    }
    drawCircle(Color(0xFF0F172A), radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.52f))
}

private fun DrawScope.drawNinjaArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF0F172A))
        )
    )
    // Hooded ninja silhouette
    drawCircle(Color(0xFF1E293B), radius = w * 0.22f, center = Offset(w * 0.50f, h * 0.40f))
    // Headband
    drawRect(Color(0xFFEF4444), topLeft = Offset(w * 0.28f, h * 0.27f), size = Size(w * 0.44f, h * 0.06f))
    // Eyes slit
    drawRoundRect(
        color = Color(0xFFFED7AA),
        topLeft = Offset(w * 0.35f, h * 0.35f),
        size = Size(w * 0.30f, h * 0.09f),
        cornerRadius = CornerRadius(w * 0.03f)
    )
    drawCircle(Color(0xFF0F172A), radius = w * 0.026f, center = Offset(w * 0.43f, h * 0.395f))
    drawCircle(Color(0xFF0F172A), radius = w * 0.026f, center = Offset(w * 0.57f, h * 0.395f))
    // Crossed Yellow Fiber Strippers
    rotate(-35f, Offset(w * 0.50f, h * 0.68f)) {
        drawRoundRect(Color(0xFFFACC15), Offset(w * 0.46f, h * 0.50f), Size(w * 0.08f, h * 0.36f), CornerRadius(w * 0.03f))
    }
    rotate(35f, Offset(w * 0.50f, h * 0.68f)) {
        drawRoundRect(Color(0xFFFACC15), Offset(w * 0.46f, h * 0.50f), Size(w * 0.08f, h * 0.36f), CornerRadius(w * 0.03f))
    }
}

private fun DrawScope.drawGeneratorArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF022C22))
        )
    )
    // Frame
    drawRoundRect(
        color = Color(0xFFFACC15),
        topLeft = Offset(w * 0.18f, h * 0.28f),
        size = Size(w * 0.64f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.06f),
        style = Stroke(w * 0.05f)
    )
    // Engine block
    drawRoundRect(
        color = Color(0xFFDC2626),
        topLeft = Offset(w * 0.24f, h * 0.34f),
        size = Size(w * 0.52f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    // 220V bolt
    val bolt = Path().apply {
        moveTo(w * 0.53f, h * 0.37f)
        lineTo(w * 0.41f, h * 0.52f)
        lineTo(w * 0.50f, h * 0.52f)
        lineTo(w * 0.46f, h * 0.66f)
        lineTo(w * 0.60f, h * 0.49f)
        lineTo(w * 0.51f, h * 0.49f)
        close()
    }
    drawPath(bolt, Color(0xFFFDE047))
}

private fun DrawScope.drawDucatoArt(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0369A1), Color(0xFF1E3A8A), Color(0xFF0F172A))
        )
    )
    // Road shadow
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(w * 0.12f, h * 0.72f), Size(w * 0.76f, h * 0.14f))
    // White Ducato van body
    val van = Path().apply {
        moveTo(w * 0.14f, h * 0.36f)
        lineTo(w * 0.68f, h * 0.36f)
        lineTo(w * 0.85f, h * 0.52f)
        lineTo(w * 0.86f, h * 0.72f)
        lineTo(w * 0.14f, h * 0.72f)
        close()
    }
    drawPath(van, Color(0xFFF8FAFC))
    drawPath(van, Color(0xFF0F172A), style = Stroke(w * 0.025f, join = StrokeJoin.Round))
    // Blue & Yellow Tecnici TLC stripe
    drawRect(Color(0xFF2563EB), Offset(w * 0.16f, h * 0.56f), Size(w * 0.68f, h * 0.07f))
    drawRect(Color(0xFFFACC15), Offset(w * 0.16f, h * 0.63f), Size(w * 0.68f, h * 0.03f))
    // Windshield
    val glass = Path().apply {
        moveTo(w * 0.62f, h * 0.39f)
        lineTo(w * 0.67f, h * 0.39f)
        lineTo(w * 0.80f, h * 0.51f)
        lineTo(w * 0.62f, h * 0.51f)
        close()
    }
    drawPath(glass, Color(0xFF38BDF8))
    // Wheels
    drawCircle(Color(0xFF111827), radius = w * 0.095f, center = Offset(w * 0.30f, h * 0.74f))
    drawCircle(Color(0xFF94A3B8), radius = w * 0.045f, center = Offset(w * 0.30f, h * 0.74f))
    drawCircle(Color(0xFF111827), radius = w * 0.095f, center = Offset(w * 0.70f, h * 0.74f))
    drawCircle(Color(0xFF94A3B8), radius = w * 0.045f, center = Offset(w * 0.70f, h * 0.74f))
    // Headlight beam
    drawCircle(Color(0xFFFDE047), radius = w * 0.045f, center = Offset(w * 0.84f, h * 0.60f))
}

private fun DrawScope.drawArcherLaserArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF831843), Color(0xFFBE185D), Color(0xFF1E1B4B))))
    // Red laser beams shooting upward-right
    drawLine(Color(0xFFEF4444), Offset(w * 0.34f, h * 0.44f), Offset(w * 0.90f, h * 0.14f), w * 0.03f, StrokeCap.Round)
    drawLine(Color(0xFFFCA5A5), Offset(w * 0.66f, h * 0.50f), Offset(w * 0.96f, h * 0.24f), w * 0.025f, StrokeCap.Round)
    // Two snipers
    for ((px, py) in listOf(0.32f to 0.54f, 0.64f to 0.60f)) {
        val cx = w * px
        val cy = h * py
        drawRoundRect(Color(0xFFEC4899), Offset(cx - w * 0.13f, cy), Size(w * 0.26f, h * 0.24f), CornerRadius(w * 0.06f))
        drawCircle(Color(0xFFFED7AA), radius = w * 0.11f, center = Offset(cx, cy - h * 0.05f))
        drawArc(Color(0xFFDB2777), 180f, 180f, true, Offset(cx - w * 0.12f, cy - h * 0.15f), Size(w * 0.24f, h * 0.18f))
    }
}

private fun DrawScope.drawShovelKnightArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF1E40AF), Color(0xFF0F172A))))
    // Steel armor chest
    drawRoundRect(Color(0xFF64748B), Offset(w * 0.24f, h * 0.50f), Size(w * 0.52f, h * 0.36f), CornerRadius(w * 0.12f))
    drawCircle(Color(0xFFFED7AA), radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.30f))
    // Steel knight hardhat + mustache
    drawArc(Color(0xFFCBD5E1), 180f, 180f, true, Offset(w * 0.32f, h * 0.12f), Size(w * 0.36f, h * 0.24f))
    drawRoundRect(Color(0xFF92400E), Offset(w * 0.39f, h * 0.34f), Size(w * 0.22f, h * 0.05f), CornerRadius(4f))
    // Heavy shovel blade
    drawLine(Color(0xFF78350F), Offset(w * 0.72f, h * 0.25f), Offset(w * 0.72f, h * 0.78f), w * 0.055f, StrokeCap.Round)
    val blade = Path().apply {
        moveTo(w * 0.62f, h * 0.20f)
        lineTo(w * 0.82f, h * 0.20f)
        lineTo(w * 0.78f, h * 0.38f)
        lineTo(w * 0.72f, h * 0.43f)
        lineTo(w * 0.66f, h * 0.38f)
        close()
    }
    drawPath(blade, Color(0xFFE2E8F0))
    drawPath(blade, Color(0xFF0F172A), style = Stroke(w * 0.02f))
}

private fun DrawScope.drawCableSwarmArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF4C1D95), Color(0xFF2E1065), Color(0xFF0F172A))))
    val pts = listOf(0.24f to 0.38f, 0.50f to 0.32f, 0.76f to 0.38f, 0.22f to 0.66f, 0.50f to 0.62f, 0.78f to 0.66f)
    for ((px, py) in pts) {
        val cx = w * px
        val cy = h * py
        drawRoundRect(Color(0xFFF97316), Offset(cx - w * 0.09f, cy + h * 0.02f), Size(w * 0.18f, h * 0.14f), CornerRadius(w * 0.04f))
        drawCircle(Color(0xFFFED7AA), radius = w * 0.075f, center = Offset(cx, cy - h * 0.02f))
        drawArc(Color(0xFFFACC15), 180f, 180f, true, Offset(cx - w * 0.085f, cy - h * 0.09f), Size(w * 0.17f, h * 0.12f))
    }
}

private fun DrawScope.drawAirDronesPackArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0284C7), Color(0xFF0369A1), Color(0xFF1E1B4B))))
    for ((px, py, sc) in listOf(Triple(0.28f, 0.42f, 0.75f), Triple(0.72f, 0.42f, 0.75f), Triple(0.50f, 0.62f, 0.95f))) {
        val cx = w * px
        val cy = h * py
        val r = w * 0.12f * sc
        drawLine(Color(0xFF1E293B), Offset(cx - r * 1.4f, cy - r * 0.9f), Offset(cx + r * 1.4f, cy + r * 0.9f), w * 0.025f)
        drawLine(Color(0xFF1E293B), Offset(cx + r * 1.4f, cy - r * 0.9f), Offset(cx - r * 1.4f, cy + r * 0.9f), w * 0.025f)
        drawCircle(Color(0xFF38BDF8), radius = r * 0.8f, center = Offset(cx, cy))
        drawCircle(Color(0xFFEF4444), radius = r * 0.3f, center = Offset(cx, cy))
    }
}

private fun DrawScope.drawValkyrieSawArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFFEA580C), Color(0xFF9A3412), Color(0xFF451A03))))
    // 360 degree spark ring
    drawCircle(Color(0xFFFDE047), radius = w * 0.40f, center = Offset(w * 0.50f, h * 0.56f), style = Stroke(w * 0.035f))
    drawCircle(Color(0xFFFB923C).copy(alpha = 0.45f), radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.56f), style = Stroke(w * 0.045f))
    // Saw blade
    drawCircle(Color(0xFFE2E8F0), radius = w * 0.20f, center = Offset(w * 0.50f, h * 0.58f))
    drawCircle(Color(0xFF0EA5E9), radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.58f))
    // Operator head + orange ginger braid/helmet
    drawCircle(Color(0xFFFED7AA), radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.28f))
    drawArc(Color(0xFFF97316), 160f, 220f, false, Offset(w * 0.33f, h * 0.12f), Size(w * 0.34f, h * 0.26f), style = Stroke(w * 0.07f))
}

private fun DrawScope.drawMusketeerOtdrArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF7E22CE), Color(0xFF4C1D95), Color(0xFF0F172A))))
    // Elena portrait + high-tech OTDR rifle
    drawRoundRect(Color(0xFFC084FC), Offset(w * 0.24f, h * 0.56f), Size(w * 0.52f, h * 0.32f), CornerRadius(w * 0.14f))
    drawCircle(Color(0xFFFFE4C4), radius = w * 0.16f, center = Offset(w * 0.44f, h * 0.34f))
    drawArc(Color(0xFFE879F9), 180f, 180f, true, Offset(w * 0.26f, h * 0.14f), Size(w * 0.36f, h * 0.22f))
    // Long rifle barrel + cyan laser beam
    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.38f, h * 0.52f), Size(w * 0.52f, h * 0.10f), CornerRadius(w * 0.03f))
    drawLine(Color(0xFF22D3EE), Offset(w * 0.88f, h * 0.57f), Offset(w * 0.98f, h * 0.57f), w * 0.04f)
}

private fun DrawScope.drawPneumaticPrinceArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF15803D), Color(0xFF047857), Color(0xFF0F172A))))
    // Gold lance diagonal
    drawLine(Color(0xFFFACC15), Offset(w * 0.18f, h * 0.72f), Offset(w * 0.90f, h * 0.26f), w * 0.07f, StrokeCap.Round)
    drawLine(Color(0xFF22D3EE), Offset(w * 0.75f, h * 0.35f), Offset(w * 0.94f, h * 0.23f), w * 0.04f, StrokeCap.Round)
    // Marco armored shoulder + crown helmet
    drawRoundRect(Color(0xFFF97316), Offset(w * 0.26f, h * 0.48f), Size(w * 0.42f, h * 0.32f), CornerRadius(w * 0.12f))
    drawCircle(Color(0xFFFED7AA), radius = w * 0.14f, center = Offset(w * 0.46f, h * 0.30f))
    drawArc(Color(0xFF38BDF8), 180f, 180f, true, Offset(w * 0.30f, h * 0.12f), Size(w * 0.32f, h * 0.22f))
}

private fun DrawScope.drawForemanWitchArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6D28D9), Color(0xFF3B0764), Color(0xFF0F172A))))
    // Glowing purple summon aura
    drawCircle(Color(0xFFE879F9).copy(alpha = 0.45f), radius = w * 0.32f, center = Offset(w * 0.50f, h * 0.48f), style = Stroke(w * 0.03f))
    // Giuseppe + magic OTDR staff
    drawRoundRect(Color(0xFFEAB308), Offset(w * 0.26f, h * 0.54f), Size(w * 0.48f, h * 0.34f), CornerRadius(w * 0.12f))
    drawCircle(Color(0xFFFED7AA), radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.33f))
    drawArc(Color(0xFFE2E8F0), 0f, 180f, true, Offset(w * 0.36f, h * 0.30f), Size(w * 0.28f, h * 0.20f))
    drawLine(Color(0xFFFACC15), Offset(w * 0.80f, h * 0.22f), Offset(w * 0.80f, h * 0.84f), w * 0.045f)
    drawCircle(Color(0xFFE879F9), radius = w * 0.07f, center = Offset(w * 0.80f, h * 0.20f))
}

private fun DrawScope.drawLaserDragonArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF065F46), Color(0xFF0EA5E9), Color(0xFF1E1B4B))))
    // Armored wing arcs
    drawArc(Color(0xFF10B981), 140f, 140f, true, Offset(w * 0.08f, h * 0.24f), Size(w * 0.38f, h * 0.34f))
    drawArc(Color(0xFF10B981), 260f, 140f, true, Offset(w * 0.54f, h * 0.24f), Size(w * 0.38f, h * 0.34f))
    // Heavy thermal body
    drawOval(Color(0xFF047857), Offset(w * 0.26f, h * 0.30f), Size(w * 0.48f, h * 0.40f))
    drawOval(Color(0xFF0F172A), Offset(w * 0.26f, h * 0.30f), Size(w * 0.48f, h * 0.40f), style = Stroke(w * 0.025f))
    // Plasma flame
    drawCircle(Color(0xFFF97316), radius = w * 0.11f, center = Offset(w * 0.50f, h * 0.72f))
    drawCircle(Color(0xFFFDE047), radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.72f))
}

private fun DrawScope.drawShieldNikoArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8), Color(0xFF0F172A))))
    // Niko face + yellow crown hardhat
    drawCircle(Color(0xFFFED7AA), radius = w * 0.16f, center = Offset(w * 0.46f, h * 0.32f))
    drawArc(Color(0xFFFACC15), 180f, 180f, true, Offset(w * 0.28f, h * 0.12f), Size(w * 0.36f, h * 0.24f))
    // Glowing blue dielectric shield
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF67E8F9), Color(0xFF0284C7))),
        topLeft = Offset(w * 0.26f, h * 0.48f),
        size = Size(w * 0.50f, h * 0.38f),
        cornerRadius = CornerRadius(w * 0.14f)
    )
    drawRoundRect(Color(0xFFFACC15), Offset(w * 0.26f, h * 0.48f), Size(w * 0.50f, h * 0.38f), CornerRadius(w * 0.14f), style = Stroke(w * 0.03f))
}

private fun DrawScope.drawSniperViktorArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0F766E), Color(0xFF134E4A), Color(0xFF0F172A))))
    drawRoundRect(Color(0xFF14B8A6), Offset(w * 0.24f, h * 0.56f), Size(w * 0.52f, h * 0.34f), CornerRadius(w * 0.14f))
    drawCircle(Color(0xFFFED7AA), radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.34f))
    // Glowing cyan sniper visor
    drawRoundRect(Color(0xFF22D3EE), Offset(w * 0.32f, h * 0.28f), Size(w * 0.36f, h * 0.10f), CornerRadius(w * 0.03f))
    // Crosshair reticle
    drawCircle(Color(0xFFFACC15), radius = w * 0.16f, center = Offset(w * 0.72f, h * 0.58f), style = Stroke(w * 0.025f))
    drawLine(Color(0xFFFACC15), Offset(w * 0.54f, h * 0.58f), Offset(w * 0.90f, h * 0.58f), w * 0.02f)
}

private fun DrawScope.drawExcavatorGolemArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFFB45309), Color(0xFF78350F), Color(0xFF1E1B4B))))
    // Heavy black caterpillar tracks
    drawRoundRect(Color(0xFF111827), Offset(w * 0.14f, h * 0.68f), Size(w * 0.72f, h * 0.18f), CornerRadius(w * 0.08f))
    // Yellow JCB cab + boom arm
    drawRoundRect(Color(0xFFFACC15), Offset(w * 0.22f, h * 0.42f), Size(w * 0.46f, h * 0.28f), CornerRadius(w * 0.06f))
    drawRoundRect(Color(0xFF38BDF8), Offset(w * 0.26f, h * 0.45f), Size(w * 0.18f, h * 0.14f), CornerRadius(w * 0.03f))
    drawLine(Color(0xFFF59E0B), Offset(w * 0.56f, h * 0.48f), Offset(w * 0.78f, h * 0.26f), w * 0.09f, StrokeCap.Round)
    drawLine(Color(0xFFF59E0B), Offset(w * 0.78f, h * 0.26f), Offset(w * 0.84f, h * 0.50f), w * 0.07f, StrokeCap.Round)
    // Bucket teeth
    drawRoundRect(Color(0xFF475569), Offset(w * 0.72f, h * 0.48f), Size(w * 0.18f, h * 0.14f), CornerRadius(w * 0.03f))
    // Glowing core
    drawCircle(Color(0xFFEF4444), radius = w * 0.065f, center = Offset(w * 0.52f, h * 0.58f))
}

private fun DrawScope.drawNailVolleyArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0284C7), Color(0xFF0F172A))))
    drawCircle(Color(0xFFFDE047).copy(alpha = 0.25f), radius = w * 0.42f, center = Offset(w * 0.5f, h * 0.55f))
    val arrows = listOf(0.26f to 0.26f, 0.45f to 0.20f, 0.66f to 0.28f, 0.34f to 0.52f, 0.56f to 0.46f, 0.72f to 0.58f)
    for ((px, py) in arrows) {
        val sx = w * px
        val sy = h * py
        drawLine(Color(0xFFE2E8F0), Offset(sx - w * 0.10f, sy - h * 0.10f), Offset(sx + w * 0.12f, sy + h * 0.12f), w * 0.04f, StrokeCap.Round)
        drawCircle(Color(0xFFEF4444), radius = w * 0.032f, center = Offset(sx - w * 0.10f, sy - h * 0.10f))
        drawCircle(Color(0xFFFACC15), radius = w * 0.028f, center = Offset(sx + w * 0.12f, sy + h * 0.12f))
    }
}

private fun DrawScope.drawNitrogenFreezeArt(w: Float, h: Float) {
    drawRect(Brush.radialGradient(listOf(Color(0xFFE0F2FE), Color(0xFF0EA5E9), Color(0xFF0C4A6E)), Offset(w * 0.5f, h * 0.5f), w * 0.65f))
    drawCircle(Color.White.copy(alpha = 0.45f), radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(w * 0.03f))
    for (k in 0..5) {
        val ang = k * 60f * (Math.PI / 180.0).toFloat()
        val dx = cos(ang) * w * 0.28f
        val dy = sin(ang) * w * 0.28f
        drawLine(Color.White, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f + dx, h * 0.5f + dy), w * 0.045f, StrokeCap.Round)
        drawCircle(Color(0xFF67E8F9), radius = w * 0.045f, center = Offset(w * 0.5f + dx, h * 0.5f + dy))
    }
    drawCircle(Color(0xFF38BDF8), radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.5f))
}

private fun DrawScope.drawEspressoRageArt(w: Float, h: Float) {
    drawRect(Brush.radialGradient(listOf(Color(0xFFE879F9), Color(0xFF7E22CE), Color(0xFF2E1065)), Offset(w * 0.5f, h * 0.5f), w * 0.68f))
    drawCircle(Color(0xFFF5D0FE).copy(alpha = 0.4f), radius = w * 0.36f, center = Offset(w * 0.5f, h * 0.52f), style = Stroke(w * 0.03f))
    // White Italian espresso cup
    drawRoundRect(Color(0xFFF8FAFC), Offset(w * 0.28f, h * 0.44f), Size(w * 0.40f, h * 0.30f), CornerRadius(w * 0.12f))
    drawArc(Color(0xFFF8FAFC), -90f, 180f, false, Offset(w * 0.60f, h * 0.48f), Size(w * 0.14f, h * 0.18f), style = Stroke(w * 0.04f))
    // Dark crema coffee top
    drawOval(Color(0xFF451A03), Offset(w * 0.30f, h * 0.41f), Size(w * 0.36f, h * 0.10f))
    // Steaming energy bolts
    drawLine(Color(0xFFFDE047), Offset(w * 0.40f, h * 0.34f), Offset(w * 0.44f, h * 0.18f), w * 0.04f, StrokeCap.Round)
    drawLine(Color(0xFFFDE047), Offset(w * 0.54f, h * 0.34f), Offset(w * 0.58f, h * 0.18f), w * 0.04f, StrokeCap.Round)
}

private fun DrawScope.drawCableDrumLogArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF78350F), Color(0xFF451A03), Color(0xFF1E1B4B))))
    // Rolling wooden log / cable drum with spikes
    rotate(-20f, Offset(w * 0.5f, h * 0.5f)) {
        drawRoundRect(Color(0xFFB45309), Offset(w * 0.16f, h * 0.34f), Size(w * 0.68f, h * 0.34f), CornerRadius(w * 0.10f))
        drawRoundRect(Color(0xFF0F172A), Offset(w * 0.16f, h * 0.34f), Size(w * 0.68f, h * 0.34f), CornerRadius(w * 0.10f), style = Stroke(w * 0.025f))
        drawRect(Color(0xFF94A3B8), Offset(w * 0.24f, h * 0.34f), Size(w * 0.08f, h * 0.34f))
        drawRect(Color(0xFF94A3B8), Offset(w * 0.68f, h * 0.34f), Size(w * 0.08f, h * 0.34f))
        // Steel spikes
        drawCircle(Color(0xFFE2E8F0), radius = w * 0.045f, center = Offset(w * 0.44f, h * 0.42f))
        drawCircle(Color(0xFFE2E8F0), radius = w * 0.045f, center = Offset(w * 0.56f, h * 0.58f))
    }
}

private fun DrawScope.drawEpoxyPoisonArt(w: Float, h: Float) {
    drawRect(Brush.radialGradient(listOf(Color(0xFF4ADE80), Color(0xFF15803D), Color(0xFF052E16)), Offset(w * 0.5f, h * 0.52f), w * 0.68f))
    // Toxic flask / resin drum
    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.30f, h * 0.34f), Size(w * 0.40f, h * 0.46f), CornerRadius(w * 0.08f))
    drawRoundRect(Color(0xFF22C55E), Offset(w * 0.33f, h * 0.48f), Size(w * 0.34f, h * 0.28f), CornerRadius(w * 0.06f))
    // Bubbles
    drawCircle(Color(0xFFBBF7D0), radius = w * 0.065f, center = Offset(w * 0.36f, h * 0.24f))
    drawCircle(Color(0xFF86EFAC), radius = w * 0.045f, center = Offset(w * 0.60f, h * 0.20f))
    drawCircle(Color(0xFF4ADE80), radius = w * 0.05f, center = Offset(w * 0.52f, h * 0.30f))
}

private fun DrawScope.drawVacuumTornadoArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A), Color(0xFF020617))))
    // Funnel rings
    val rings = listOf(0.36f to 0.26f, 0.28f to 0.40f, 0.21f to 0.54f, 0.14f to 0.68f, 0.08f to 0.80f)
    for ((rw, py) in rings) {
        drawOval(
            color = Color(0xFF38BDF8).copy(alpha = 0.72f),
            topLeft = Offset(w * (0.5f - rw), h * py),
            size = Size(w * rw * 2f, h * 0.10f),
            style = Stroke(w * 0.032f)
        )
    }
    drawCircle(Color(0xFFFACC15), radius = w * 0.04f, center = Offset(w * 0.30f, h * 0.35f))
    drawCircle(Color(0xFFE2E8F0), radius = w * 0.035f, center = Offset(w * 0.68f, h * 0.48f))
}

private fun DrawScope.drawArcLightningArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF1D4ED8), Color(0xFF0284C7))))
    for (bx in listOf(0.28f, 0.50f, 0.72f)) {
        val bolt = Path().apply {
            moveTo(w * bx, h * 0.12f)
            lineTo(w * (bx - 0.07f), h * 0.46f)
            lineTo(w * (bx + 0.04f), h * 0.46f)
            lineTo(w * (bx - 0.04f), h * 0.82f)
        }
        drawPath(bolt, Color(0xFF67E8F9), style = Stroke(w * 0.065f, cap = StrokeCap.Round))
        drawPath(bolt, Color(0xFFFDE047), style = Stroke(w * 0.03f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawTrenchGraveyardArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2E1065), Color(0xFF4C1D95), Color(0xFF0F172A))))
    // Eerie green mist oval
    drawOval(Color(0xFF22C55E).copy(alpha = 0.32f), Offset(w * 0.14f, h * 0.52f), Size(w * 0.72f, h * 0.34f))
    // Tombstone manhole cover / shovel
    drawRoundRect(Color(0xFF475569), Offset(w * 0.32f, h * 0.24f), Size(w * 0.36f, h * 0.44f), CornerRadius(w * 0.14f))
    drawRoundRect(Color(0xFF0F172A), Offset(w * 0.32f, h * 0.24f), Size(w * 0.36f, h * 0.44f), CornerRadius(w * 0.14f), style = Stroke(w * 0.025f))
    // Ghostly hardhat popping up
    drawArc(Color(0xFFFDE047), 180f, 180f, true, Offset(w * 0.34f, h * 0.54f), Size(w * 0.32f, h * 0.24f))
    drawCircle(Color(0xFF86EFAC), radius = w * 0.04f, center = Offset(w * 0.24f, h * 0.42f))
    drawCircle(Color(0xFF86EFAC), radius = w * 0.03f, center = Offset(w * 0.76f, h * 0.38f))
}

private fun DrawScope.drawMegaExcavatorArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF9A3412), Color(0xFFEA580C), Color(0xFF0F172A))))
    // Heavy steel treads
    drawRoundRect(Color(0xFF111827), Offset(w * 0.14f, h * 0.64f), Size(w * 0.72f, h * 0.20f), CornerRadius(w * 0.08f))
    // CAT yellow armored body
    drawRoundRect(Color(0xFFFACC15), Offset(w * 0.18f, h * 0.30f), Size(w * 0.64f, h * 0.38f), CornerRadius(w * 0.10f))
    drawRoundRect(Color(0xFF0F172A), Offset(w * 0.18f, h * 0.30f), Size(w * 0.64f, h * 0.38f), CornerRadius(w * 0.10f), style = Stroke(w * 0.03f))
    // Spiked bulldozer blade front
    drawRoundRect(Color(0xFF475569), Offset(w * 0.10f, h * 0.50f), Size(w * 0.80f, h * 0.14f), CornerRadius(w * 0.03f))
    drawCircle(Color(0xFFEF4444), radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.44f))
}

private fun DrawScope.drawSparkyGenArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1D4ED8), Color(0xFF0284C7))))
    // Wheeled chassis
    drawRoundRect(Color(0xFF92400E), Offset(w * 0.18f, h * 0.60f), Size(w * 0.64f, h * 0.18f), CornerRadius(w * 0.05f))
    drawCircle(Color(0xFF111827), radius = w * 0.09f, center = Offset(w * 0.28f, h * 0.78f))
    drawCircle(Color(0xFF111827), radius = w * 0.09f, center = Offset(w * 0.72f, h * 0.78f))
    // Tesla coils + plasma sphere
    drawRoundRect(Color(0xFF475569), Offset(w * 0.28f, h * 0.38f), Size(w * 0.44f, h * 0.22f), CornerRadius(w * 0.04f))
    drawCircle(Color(0xFF22D3EE), radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.30f))
    drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.30f))
}

private fun DrawScope.drawFirecrackerFlareArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFFBE123C), Color(0xFF9D174D), Color(0xFF1E1B4B))))
    // Flare tube bazooka
    rotate(-28f, Offset(w * 0.52f, h * 0.54f)) {
        drawRoundRect(Color(0xFFF97316), Offset(w * 0.24f, h * 0.44f), Size(w * 0.58f, h * 0.16f), CornerRadius(w * 0.04f))
        drawRect(Color(0xFF0F172A), Offset(w * 0.72f, h * 0.43f), Size(w * 0.12f, h * 0.18f))
    }
    // Technician head
    drawCircle(Color(0xFFFED7AA), radius = w * 0.15f, center = Offset(w * 0.38f, h * 0.34f))
    drawArc(Color(0xFFEC4899), 180f, 180f, true, Offset(w * 0.22f, h * 0.15f), Size(w * 0.32f, h * 0.22f))
    // Flare sparks
    drawCircle(Color(0xFFFDE047), radius = w * 0.09f, center = Offset(w * 0.80f, h * 0.28f))
    drawCircle(Color(0xFFFB7185), radius = w * 0.05f, center = Offset(w * 0.86f, h * 0.44f))
}

private fun DrawScope.drawMinerMoleArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF451A03), Color(0xFF78350F), Color(0xFF1E1B4B))))
    // Dirt mound
    drawArc(Color(0xFF92400E), 180f, 180f, true, Offset(w * 0.12f, h * 0.54f), Size(w * 0.76f, h * 0.44f))
    // Driller character + headlamp
    drawCircle(Color(0xFFFED7AA), radius = w * 0.18f, center = Offset(w * 0.48f, h * 0.44f))
    drawArc(Color(0xFFFACC15), 180f, 180f, true, Offset(w * 0.28f, h * 0.24f), Size(w * 0.40f, h * 0.26f))
    drawCircle(Color(0xFF67E8F9), radius = w * 0.065f, center = Offset(w * 0.48f, h * 0.30f))
    // Steel drill cone
    val drill = Path().apply {
        moveTo(w * 0.66f, h * 0.46f)
        lineTo(w * 0.88f, h * 0.34f)
        lineTo(w * 0.78f, h * 0.62f)
        close()
    }
    drawPath(drill, Color(0xFFCBD5E1))
    drawPath(drill, Color(0xFF0F172A), style = Stroke(w * 0.02f))
}

private fun DrawScope.drawInfernoLaserTowerArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF7F1D1D), Color(0xFF9A3412), Color(0xFF0F172A))))
    // Metal lattice tower
    drawRoundRect(Color(0xFF334155), Offset(w * 0.30f, h * 0.34f), Size(w * 0.40f, h * 0.52f), CornerRadius(w * 0.05f))
    drawRoundRect(Color(0xFF0F172A), Offset(w * 0.30f, h * 0.34f), Size(w * 0.40f, h * 0.52f), CornerRadius(w * 0.05f), style = Stroke(w * 0.025f))
    // Glowing orange CO2 plasma core + beam
    drawCircle(Color(0xFFF97316), radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.28f))
    drawCircle(Color(0xFFFDE047), radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.28f))
    drawLine(Color(0xFFEF4444), Offset(w * 0.50f, h * 0.28f), Offset(w * 0.90f, h * 0.12f), w * 0.05f, StrokeCap.Round)
}

private fun DrawScope.drawBarracksDepotArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0F172A))))
    // Site container cabin
    drawRoundRect(Color(0xFF94A3B8), Offset(w * 0.14f, h * 0.34f), Size(w * 0.72f, h * 0.46f), CornerRadius(w * 0.05f))
    drawRect(Color(0xFF2563EB), Offset(w * 0.14f, h * 0.34f), Size(w * 0.72f, h * 0.10f))
    // Door + window
    drawRect(Color(0xFF1E293B), Offset(w * 0.24f, h * 0.48f), Size(w * 0.20f, h * 0.32f))
    drawRect(Color(0xFFFDE047), Offset(w * 0.54f, h * 0.48f), Size(w * 0.22f, h * 0.16f))
    drawRoundRect(Color(0xFF0F172A), Offset(w * 0.14f, h * 0.34f), Size(w * 0.72f, h * 0.46f), CornerRadius(w * 0.05f), style = Stroke(w * 0.025f))
}

private fun DrawScope.drawBalloonZeppelinArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFF0F172A))))
    // Blimp envelope
    drawOval(Color(0xFFEF4444), Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.42f))
    drawOval(Color(0xFFF8FAFC), Offset(w * 0.32f, h * 0.17f), Size(w * 0.36f, h * 0.40f))
    drawOval(Color(0xFF0F172A), Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.42f), style = Stroke(w * 0.025f))
    // Ropes + suspended Wi-Fi antenna bomb
    drawLine(Color(0xFF334155), Offset(w * 0.36f, h * 0.56f), Offset(w * 0.42f, h * 0.70f), w * 0.025f)
    drawLine(Color(0xFF334155), Offset(w * 0.64f, h * 0.56f), Offset(w * 0.58f, h * 0.70f), w * 0.025f)
    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.36f, h * 0.68f), Size(w * 0.28f, h * 0.16f), CornerRadius(w * 0.04f))
    drawCircle(Color(0xFF22D3EE), radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.76f))
}

private fun DrawScope.drawElectroWizardArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0284C7), Color(0xFF0F172A))))
    // Lightning arcs from hands
    drawLine(Color(0xFF67E8F9), Offset(w * 0.14f, h * 0.52f), Offset(w * 0.34f, h * 0.56f), w * 0.05f, StrokeCap.Round)
    drawLine(Color(0xFF67E8F9), Offset(w * 0.66f, h * 0.56f), Offset(w * 0.86f, h * 0.52f), w * 0.05f, StrokeCap.Round)
    // Spiky hair + face + blue jacket
    drawRoundRect(Color(0xFF2563EB), Offset(w * 0.28f, h * 0.54f), Size(w * 0.44f, h * 0.32f), CornerRadius(w * 0.12f))
    drawCircle(Color(0xFFFED7AA), radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.36f))
    drawCircle(Color(0xFF67E8F9), radius = w * 0.04f, center = Offset(w * 0.43f, h * 0.35f))
    drawCircle(Color(0xFF67E8F9), radius = w * 0.04f, center = Offset(w * 0.57f, h * 0.35f))
    drawArc(Color(0xFF1E293B), 180f, 180f, true, Offset(w * 0.30f, h * 0.14f), Size(w * 0.40f, h * 0.22f))
}

private fun DrawScope.drawRocketSpliceArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF7F1D1D), Color(0xFFDC2626), Color(0xFF0F172A))))
    rotate(32f, Offset(w * 0.50f, h * 0.50f)) {
        // Flame exhaust
        drawOval(Color(0xFFFDE047), Offset(w * 0.43f, h * 0.66f), Size(w * 0.14f, h * 0.24f))
        // Rocket body
        drawRoundRect(Color(0xFFE2E8F0), Offset(w * 0.38f, h * 0.26f), Size(w * 0.24f, h * 0.44f), CornerRadius(w * 0.10f))
        // Red nose cone
        val nose = Path().apply {
            moveTo(w * 0.38f, h * 0.30f)
            lineTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.62f, h * 0.30f)
            close()
        }
        drawPath(nose, Color(0xFFEF4444))
    }
}

private fun DrawScope.drawCloneSplitterArt(w: Float, h: Float) {
    drawRect(Brush.radialGradient(listOf(Color(0xFF22D3EE), Color(0xFF0284C7), Color(0xFF0F172A)), Offset(w * 0.5f, h * 0.5f), w * 0.65f))
    // Twin hologram silhouettes
    drawCircle(Color(0xFF67E8F9).copy(alpha = 0.7f), radius = w * 0.15f, center = Offset(w * 0.34f, h * 0.48f))
    drawCircle(Color(0xFF67E8F9).copy(alpha = 0.9f), radius = w * 0.15f, center = Offset(w * 0.66f, h * 0.48f))
    drawLine(Color.White, Offset(w * 0.50f, h * 0.80f), Offset(w * 0.34f, h * 0.56f), w * 0.03f)
    drawLine(Color.White, Offset(w * 0.50f, h * 0.80f), Offset(w * 0.66f, h * 0.56f), w * 0.03f)
    drawRoundRect(Color(0xFFF8FAFC), Offset(w * 0.40f, h * 0.70f), Size(w * 0.20f, h * 0.14f), CornerRadius(w * 0.03f))
}

private fun DrawScope.drawMirrorPatchArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF7E22CE), Color(0xFF4C1D95), Color(0xFF0F172A))))
    // Reflective mirror glass
    drawRoundRect(Color(0xFF94A3B8), Offset(w * 0.22f, h * 0.18f), Size(w * 0.56f, h * 0.64f), CornerRadius(w * 0.12f))
    drawRoundRect(
        Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFFC084FC))),
        Offset(w * 0.27f, h * 0.23f),
        Size(w * 0.46f, h * 0.54f),
        CornerRadius(w * 0.09f)
    )
    drawLine(Color.White.copy(alpha = 0.75f), Offset(w * 0.32f, h * 0.38f), Offset(w * 0.56f, h * 0.26f), w * 0.04f, StrokeCap.Round)
    drawCircle(Color(0xFFFACC15), radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.54f), style = Stroke(w * 0.04f))
}

private fun DrawScope.drawBarrelGoblinsArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6D28D9), Color(0xFF3B0764), Color(0xFF0F172A))))
    // Wooden/steel barrel
    drawOval(Color(0xFFB45309), Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.58f))
    drawOval(Color(0xFF0F172A), Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.58f), style = Stroke(w * 0.025f))
    drawRect(Color(0xFF94A3B8), Offset(w * 0.24f, h * 0.38f), Size(w * 0.52f, h * 0.06f))
    drawRect(Color(0xFF94A3B8), Offset(w * 0.24f, h * 0.60f), Size(w * 0.52f, h * 0.06f))
    // Yellow hardhat peeking out top
    drawArc(Color(0xFFFACC15), 180f, 180f, true, Offset(w * 0.36f, h * 0.14f), Size(w * 0.28f, h * 0.20f))
}

private fun DrawScope.drawSnowballFoamArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF0369A1), Color(0xFF0F172A))))
    drawCircle(Color(0xFFFEF9C3), radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.50f))
    drawCircle(Color(0xFFFDE047), radius = w * 0.15f, center = Offset(w * 0.38f, h * 0.42f))
    drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.60f, h * 0.56f))
    drawCircle(Color(0xFF0F172A), radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(w * 0.025f))
}

private fun DrawScope.drawEarthquakeTrenchArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF78350F), Color(0xFF451A03), Color(0xFF1C1917))))
    // Seismic rings
    drawOval(Color(0xFFF97316).copy(alpha = 0.65f), Offset(w * 0.14f, h * 0.58f), Size(w * 0.72f, h * 0.24f), style = Stroke(w * 0.03f))
    drawOval(Color(0xFFFACC15).copy(alpha = 0.85f), Offset(w * 0.24f, h * 0.62f), Size(w * 0.52f, h * 0.16f), style = Stroke(w * 0.025f))
    // Plate compactor machine
    drawRoundRect(Color(0xFFFACC15), Offset(w * 0.28f, h * 0.36f), Size(w * 0.44f, h * 0.30f), CornerRadius(w * 0.05f))
    drawRect(Color(0xFF334155), Offset(w * 0.24f, h * 0.62f), Size(w * 0.52f, h * 0.09f))
}

private fun DrawScope.drawHealThermosArt(w: Float, h: Float) {
    drawRect(Brush.radialGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A), Color(0xFF052E16)), Offset(w * 0.5f, h * 0.5f), w * 0.65f))
    // Thermos bottle
    drawRoundRect(Color(0xFFE2E8F0), Offset(w * 0.36f, h * 0.26f), Size(w * 0.28f, h * 0.54f), CornerRadius(w * 0.06f))
    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.38f, h * 0.18f), Size(w * 0.24f, h * 0.12f), CornerRadius(w * 0.04f))
    // Green medical cross
    drawRect(Color(0xFF22C55E), Offset(w * 0.46f, h * 0.42f), Size(w * 0.08f, h * 0.24f))
    drawRect(Color(0xFF22C55E), Offset(w * 0.38f, h * 0.50f), Size(w * 0.24f, h * 0.08f))
}

private fun DrawScope.drawRoyalDeliveryDropArt(w: Float, h: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF1E3A8A), Color(0xFF0F172A))))
    // Parachute canopy
    drawArc(Color(0xFFFACC15), 180f, 180f, true, Offset(w * 0.20f, h * 0.10f), Size(w * 0.60f, h * 0.32f))
    drawLine(Color.White, Offset(w * 0.24f, h * 0.26f), Offset(w * 0.36f, h * 0.52f), w * 0.018f)
    drawLine(Color.White, Offset(w * 0.76f, h * 0.26f), Offset(w * 0.64f, h * 0.52f), w * 0.018f)
    // Heavy Bosch Express wooden crate
    drawRoundRect(Color(0xFFB45309), Offset(w * 0.28f, h * 0.50f), Size(w * 0.44f, h * 0.32f), CornerRadius(w * 0.04f))
    drawRect(Color(0xFFDC2626), Offset(w * 0.34f, h * 0.58f), Size(w * 0.32f, h * 0.12f))
    drawRoundRect(Color(0xFF0F172A), Offset(w * 0.28f, h * 0.50f), Size(w * 0.44f, h * 0.32f), CornerRadius(w * 0.04f), style = Stroke(w * 0.025f))
}

@Composable
fun PlayerHeroAvatar(
    photoUri: String,
    fallbackBrigadier: BrigadierId,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val decodedBitmap = produceState<ImageBitmap?>(initialValue = null, key1 = photoUri) {
        value = if (photoUri.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(photoUri)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else {
                        context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }
                }.getOrNull()
            }
        }
    }.value

    if (decodedBitmap != null) {
        Image(
            bitmap = decodedBitmap,
            contentDescription = "Фото героя",
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else {
        BrigadierAvatarCanvas(id = fallbackBrigadier, modifier = modifier)
    }
}

@Composable
fun BrigadierAvatarCanvas(
    id: BrigadierId,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (id == BrigadierId.BRUCE_PRO) {
            drawBruceArt(w, h)
            // Tactical gold commando beret / crown accent
            drawArc(
                color = Color(0xFFFACC15),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.30f, h * 0.08f),
                size = Size(w * 0.40f, h * 0.22f)
            )
            return@Canvas
        }

        val bgTop = when (id) {
            BrigadierId.NIKO -> Color(0xFF1D4ED8)
            BrigadierId.MARCO -> Color(0xFF047857)
            BrigadierId.GIUSEPPE -> Color(0xFFB45309)
            BrigadierId.ELENA -> Color(0xFF9333EA)
            BrigadierId.ALEX -> Color(0xFF0284C7)
            BrigadierId.TONY -> Color(0xFFDC2626)
            BrigadierId.VIKTOR -> Color(0xFF0F766E)
            BrigadierId.BRUCE_PRO -> Color(0xFFF59E0B)
        }
        drawRect(Brush.verticalGradient(listOf(bgTop, Color(0xFF0F172A))))

        // Radial highlight
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.40f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.50f, h * 0.40f)
        )

        // Shoulders
        drawRoundRect(
            color = when (id) {
                BrigadierId.NIKO -> Color(0xFF3B82F6)
                BrigadierId.MARCO -> Color(0xFFF97316)
                BrigadierId.GIUSEPPE -> Color(0xFFEAB308)
                BrigadierId.ELENA -> Color(0xFFC084FC)
                BrigadierId.ALEX -> Color(0xFF38BDF8)
                BrigadierId.TONY -> Color(0xFFEF4444)
                BrigadierId.VIKTOR -> Color(0xFF14B8A6)
                BrigadierId.BRUCE_PRO -> Color(0xFFFACC15)
            },
            topLeft = Offset(w * 0.22f, h * 0.60f),
            size = Size(w * 0.56f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.16f)
        )
        // Face
        val skinColor = if (id == BrigadierId.ELENA) Color(0xFFFFE4C4) else Color(0xFFFED7AA)
        drawCircle(skinColor, radius = w * 0.20f, center = Offset(w * 0.50f, h * 0.42f))
        drawCircle(Color(0xFF0F172A), radius = w * 0.20f, center = Offset(w * 0.50f, h * 0.42f), style = Stroke(w * 0.025f))

        // Hair / Beard / Visor per hero
        when (id) {
            BrigadierId.GIUSEPPE, BrigadierId.ALEX -> {
                drawArc(
                    color = if (id == BrigadierId.GIUSEPPE) Color(0xFFE2E8F0) else Color(0xFF7C2D12),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.32f, h * 0.38f),
                    size = Size(w * 0.36f, h * 0.26f)
                )
            }
            BrigadierId.ELENA -> {
                // Stylish ponytail / bangs
                drawArc(
                    color = Color(0xFF7C2D12),
                    startAngle = 160f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(w * 0.27f, h * 0.20f),
                    size = Size(w * 0.46f, h * 0.42f),
                    style = Stroke(w * 0.08f, cap = StrokeCap.Round)
                )
            }
            BrigadierId.VIKTOR -> {
                // High-tech cyan optical visor
                drawRoundRect(
                    color = Color(0xFF0EA5E9),
                    topLeft = Offset(w * 0.33f, h * 0.35f),
                    size = Size(w * 0.34f, h * 0.10f),
                    cornerRadius = CornerRadius(w * 0.04f)
                )
            }
            BrigadierId.TONY -> {
                // Cool dark shades
                drawRoundRect(Color(0xFF0F172A), Offset(w * 0.34f, h * 0.36f), Size(w * 0.14f, h * 0.08f), CornerRadius(w * 0.02f))
                drawRoundRect(Color(0xFF0F172A), Offset(w * 0.52f, h * 0.36f), Size(w * 0.14f, h * 0.08f), CornerRadius(w * 0.02f))
            }
            BrigadierId.MARCO -> {
                // Pneumatic orange visor & jawline strap
                drawRoundRect(Color(0xFFF97316), Offset(w * 0.32f, h * 0.36f), Size(w * 0.36f, h * 0.085f), CornerRadius(w * 0.03f))
                drawCircle(Color(0xFF38BDF8), w * 0.045f, Offset(w * 0.72f, h * 0.68f))
            }
            BrigadierId.NIKO -> {
                // Cyan tactical headset mic
                drawLine(Color(0xFF22D3EE), Offset(w * 0.30f, h * 0.42f), Offset(w * 0.44f, h * 0.49f), w * 0.028f, StrokeCap.Round)
            }
            else -> Unit
        }

        if (id != BrigadierId.VIKTOR && id != BrigadierId.TONY && id != BrigadierId.MARCO) {
            drawCircle(Color(0xFF111827), radius = w * 0.028f, center = Offset(w * 0.42f, h * 0.40f))
            drawCircle(Color(0xFF111827), radius = w * 0.028f, center = Offset(w * 0.58f, h * 0.40f))
        }

        // Helmet / Crown
        drawArc(
            color = when (id) {
                BrigadierId.NIKO -> Color(0xFFFACC15)
                BrigadierId.MARCO -> Color(0xFF38BDF8)
                BrigadierId.GIUSEPPE -> Color(0xFFF59E0B)
                BrigadierId.ELENA -> Color(0xFFE879F9)
                BrigadierId.ALEX -> Color(0xFFFB923C)
                BrigadierId.TONY -> Color(0xFFEF4444)
                BrigadierId.VIKTOR -> Color(0xFF22D3EE)
                BrigadierId.BRUCE_PRO -> Color(0xFFFACC15)
            },
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.28f, h * 0.16f),
            size = Size(w * 0.44f, h * 0.30f)
        )
        drawRoundRect(
            color = Color(0xFFFFD43B),
            topLeft = Offset(w * 0.25f, h * 0.28f),
            size = Size(w * 0.50f, h * 0.055f),
            cornerRadius = CornerRadius(w * 0.02f)
        )
    }
}

@Composable
fun ChestArtworkCanvas(
    chestType: ChestType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val (bodyMain, bodyDark, trimColor) = when (chestType) {
            ChestType.WOODEN_BOX -> Triple(Color(0xFFB45309), Color(0xFF78350F), Color(0xFF94A3B8))
            ChestType.KNIPEX_CASE -> Triple(Color(0xFFDC2626), Color(0xFF1E3A8A), Color(0xFFE2E8F0))
            ChestType.SUMITOMO_CASE -> Triple(Color(0xFF1D4ED8), Color(0xFF0F172A), Color(0xFFFACC15))
        }
        // Shadow
        drawOval(Color.Black.copy(alpha = 0.35f), Offset(w * 0.12f, h * 0.78f), Size(w * 0.76f, h * 0.14f))
        // Base
        drawRoundRect(
            color = bodyDark,
            topLeft = Offset(w * 0.14f, h * 0.40f),
            size = Size(w * 0.72f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.08f)
        )
        // Lid
        drawRoundRect(
            color = bodyMain,
            topLeft = Offset(w * 0.12f, h * 0.22f),
            size = Size(w * 0.76f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.10f)
        )
        // Straps / Trim
        drawRect(trimColor, Offset(w * 0.26f, h * 0.22f), Size(w * 0.08f, h * 0.60f))
        drawRect(trimColor, Offset(w * 0.66f, h * 0.22f), Size(w * 0.08f, h * 0.60f))
        // Outline
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(w * 0.12f, h * 0.22f),
            size = Size(w * 0.76f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.10f),
            style = Stroke(w * 0.035f)
        )
        // Center lock emblem
        drawRoundRect(
            color = Color(0xFFFACC15),
            topLeft = Offset(w * 0.42f, h * 0.41f),
            size = Size(w * 0.16f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.04f)
        )
        drawCircle(Color(0xFF0F172A), radius = w * 0.03f, center = Offset(w * 0.50f, h * 0.50f))
    }
}

@Composable
fun ArenaPedestalCanvas(
    arena: ArenaDefinition = ArenaCatalog.allArenas.first(),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val turfLight = Color(arena.turfLightHex)
        val turfDark = Color(arena.turfDarkHex)
        val trenchTop = Color(arena.trenchTopHex)
        val fiberPrimary = Color(arena.fiberLinePrimaryHex)
        val fiberSecondary = Color(arena.fiberLineSecondaryHex)
        val borderColor = Color(arena.borderHex)
        val glowColor = Color(arena.accentGlowHex)

        // Soft aura behind arena pedestal
        drawCircle(
            brush = Brush.radialGradient(
                listOf(glowColor.copy(alpha = 0.50f), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.48f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.50f, h * 0.48f)
        )
        // Golden laurel base pedestal
        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0xFFFACC15), Color(0xFFD97706))),
            topLeft = Offset(w * 0.16f, h * 0.70f),
            size = Size(w * 0.68f, h * 0.18f)
        )
        drawOval(
            color = Color(0xFF451A03),
            topLeft = Offset(w * 0.16f, h * 0.70f),
            size = Size(w * 0.68f, h * 0.18f),
            style = Stroke(w * 0.015f)
        )
        // Mini 2.5D FTTH Arena Island themed to current Arena
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(turfLight, turfDark)),
            topLeft = Offset(w * 0.22f, h * 0.28f),
            size = Size(w * 0.56f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.08f)
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(w * 0.22f, h * 0.28f),
            size = Size(w * 0.56f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = Stroke(w * 0.022f)
        )
        // Trench across center
        drawRect(trenchTop, Offset(w * 0.23f, h * 0.47f), Size(w * 0.54f, h * 0.06f))
        // Dual fiber conduits inside trench
        drawLine(fiberPrimary, Offset(w * 0.24f, h * 0.495f), Offset(w * 0.76f, h * 0.495f), w * 0.012f)
        drawLine(fiberSecondary, Offset(w * 0.24f, h * 0.51f), Offset(w * 0.76f, h * 0.51f), w * 0.012f)
        // Two bridges
        drawRoundRect(Color(0xFFD49B54), Offset(w * 0.30f, h * 0.45f), Size(w * 0.09f, h * 0.10f), CornerRadius(w * 0.015f))
        drawRoundRect(Color(0xFFD49B54), Offset(w * 0.61f, h * 0.45f), Size(w * 0.09f, h * 0.10f), CornerRadius(w * 0.015f))
        // Enemy Red ARLO top
        drawRoundRect(Color(0xFFE63946), Offset(w * 0.44f, h * 0.21f), Size(w * 0.12f, h * 0.12f), CornerRadius(w * 0.025f))
        drawRoundRect(Color(0xFF450A0A), Offset(w * 0.44f, h * 0.21f), Size(w * 0.12f, h * 0.12f), CornerRadius(w * 0.025f), style = Stroke(w * 0.012f))
        // Player Blue ARLO bottom
        drawRoundRect(Color(0xFF2589FF), Offset(w * 0.43f, h * 0.57f), Size(w * 0.14f, h * 0.14f), CornerRadius(w * 0.025f))
        drawRoundRect(Color(0xFF0F172A), Offset(w * 0.43f, h * 0.57f), Size(w * 0.14f, h * 0.14f), CornerRadius(w * 0.025f), style = Stroke(w * 0.012f))
        // Side ROE towers
        drawRoundRect(Color(0xFF38BDF8), Offset(w * 0.29f, h * 0.58f), Size(w * 0.08f, h * 0.08f), CornerRadius(w * 0.015f))
        drawRoundRect(Color(0xFF38BDF8), Offset(w * 0.63f, h * 0.58f), Size(w * 0.08f, h * 0.08f), CornerRadius(w * 0.015f))
    }
}
