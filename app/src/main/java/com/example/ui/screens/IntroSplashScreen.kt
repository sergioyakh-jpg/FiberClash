package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.AppLanguage
import com.example.model.L10n
import com.example.ui.components.CartoonText
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.theme.BlueBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GreenBright
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun IntroSplashScreen(
    soundEngine: SoundEngine,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onContinue: () -> Unit
) {
    var revealed by remember { mutableStateOf(false) }
    var musicOn by remember { mutableStateOf(soundEngine.enabled) }

    LaunchedEffect(Unit) {
        revealed = true
        if (soundEngine.enabled) {
            soundEngine.startIntroMusic()
        }
    }

    val logoScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.72f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "logoScale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(750),
        label = "logoAlpha"
    )

    val inf = rememberInfiniteTransition(label = "introLoop")
    val rayAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing)),
        label = "rays"
    )
    val bounce by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(820, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bounce"
    )
    val fiberPulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "pulse"
    )
    val ctaPulse by inf.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(680, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cta"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF06091A), Color(0xFF1A1446), Color(0xFF0E1B3E), Color(0xFF050814))
                )
            )
    ) {
        // Animated Fiber Stadium Background & Spinning Sunburst Rays
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.44f

            // Spinning conic rays behind emblem
            rotate(rayAngle, pivot = Offset(cx, cy)) {
                for (i in 0 until 12) {
                    val a1 = i * 30f
                    val rad1 = a1 * (PI / 180.0)
                    val rad2 = (a1 + 13f) * (PI / 180.0)
                    val r = maxOf(w, h) * 0.95f
                    val p = Path().apply {
                        moveTo(cx, cy)
                        lineTo(cx + cos(rad1).toFloat() * r, cy + sin(rad1).toFloat() * r)
                        lineTo(cx + cos(rad2).toFloat() * r, cy + sin(rad2).toFloat() * r)
                        close()
                    }
                    drawPath(
                        path = p,
                        brush = Brush.radialGradient(
                            listOf(Color(0x3838BDF8), Color(0x001E1B4B)),
                            center = Offset(cx, cy),
                            radius = r * 0.72f
                        )
                    )
                }
            }

            // Streaming optical fiber arcs across bottom and top
            for (lane in 0..4) {
                val baseY = h * (0.14f + lane * 0.19f)
                val fiberColor = if (lane % 2 == 0) Color(0xFF22D3EE) else Color(0xFFF97316)
                val path = Path().apply {
                    moveTo(-20f, baseY)
                    cubicTo(w * 0.3f, baseY - 45f, w * 0.7f, baseY + 45f, w + 20f, baseY)
                }
                drawPath(path, fiberColor.copy(alpha = 0.22f), style = Stroke(width = 4f))

                val px = ((fiberPulse + lane * 0.21f) % 1f) * w
                val py = baseY + sin(((px / w) * 2f * PI).toFloat()) * 22f
                drawCircle(fiberColor.copy(alpha = 0.75f), radius = 6f, center = Offset(px, py))
                drawCircle(Color.White, radius = 2.5f, center = Offset(px, py))
            }
        }

        // Top Bar: Language Toggle + Intro Music Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .background(Color(0xAA0F172A), RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color(0xFF475569), RoundedCornerShape(12.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppLanguage.entries.forEach { lang ->
                    val sel = lang == language
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) GoldBright else Color.Transparent)
                            .clickable {
                                soundEngine.play(SoundId.UI_CLICK)
                                onLanguageChange(lang)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        CartoonText(
                            text = lang.code,
                            fontSize = 12.sp,
                            color = if (sel) Color(0xFF0A0D1C) else Color.White,
                            outlineColor = if (sel) Color.White else Color(0xFF0A0D1C),
                            strokeWidthPx = 2f
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA0F172A))
                    .border(2.dp, GoldBright, CircleShape)
                    .clickable {
                        musicOn = !musicOn
                        if (musicOn) {
                            soundEngine.enabled = true
                            soundEngine.startIntroMusic()
                        } else {
                            soundEngine.stopIntroMusic()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (musicOn) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                    contentDescription = "Intro Music",
                    tint = if (musicOn) GoldBright else Color(0xFF94A3B8)
                )
            }
        }

        // Main Animated Centerpiece
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .scale(logoScale)
                .alpha(logoAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // MESA PRODUCTION Studio Reveal Badge
            Box(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF0F172A), Color(0xFF312E81), Color(0xFF0F172A))),
                        RoundedCornerShape(14.dp)
                    )
                    .border(2.dp, GoldBright, RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 6.dp)
            ) {
                CartoonText(
                    text = "★ MESA PRODUCTION ★",
                    fontSize = 14.sp,
                    color = GoldBright,
                    strokeWidthPx = 4f
                )
            }

            Spacer(Modifier.height(14.dp))

            // Animated Jack Russell ("Bruce") Biting Optical Fiber Crest
            Box(
                modifier = Modifier
                    .size(235.dp)
                    .offset(y = bounce.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Outer Royal Golden Shield Crest
                    val shieldPath = Path().apply {
                        moveTo(w * 0.50f, h * 0.05f)
                        lineTo(w * 0.90f, h * 0.20f)
                        lineTo(w * 0.84f, h * 0.72f)
                        lineTo(w * 0.50f, h * 0.96f)
                        lineTo(w * 0.16f, h * 0.72f)
                        lineTo(w * 0.10f, h * 0.20f)
                        close()
                    }
                    drawPath(
                        path = shieldPath,
                        brush = Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1E1B4B)))
                    )
                    drawPath(
                        path = shieldPath,
                        color = Color(0xFFFACC15),
                        style = Stroke(width = w * 0.036f, join = StrokeJoin.Round)
                    )

                    // Crown on top of crest
                    val crown = Path().apply {
                        moveTo(w * 0.34f, h * 0.14f)
                        lineTo(w * 0.38f, h * 0.02f)
                        lineTo(w * 0.46f, h * 0.10f)
                        lineTo(w * 0.50f, h * 0.00f)
                        lineTo(w * 0.54f, h * 0.10f)
                        lineTo(w * 0.62f, h * 0.02f)
                        lineTo(w * 0.66f, h * 0.14f)
                        close()
                    }
                    drawPath(crown, Color(0xFFFACC15))
                    drawPath(crown, Color(0xFF451A03), style = Stroke(width = 3f, join = StrokeJoin.Round))

                    // Jack Russell Body & Chest
                    drawOval(
                        color = Color(0xFFFDFCFB),
                        topLeft = Offset(w * 0.31f, h * 0.54f),
                        size = Size(w * 0.38f, h * 0.28f)
                    )
                    drawOval(
                        color = Color(0xFF1E1B18),
                        topLeft = Offset(w * 0.31f, h * 0.54f),
                        size = Size(w * 0.38f, h * 0.28f),
                        style = Stroke(w * 0.02f)
                    )

                    // Wagging animated tail
                    val tailAngle = sin(fiberPulse * 4f * PI).toFloat() * 18f
                    rotate(tailAngle, pivot = Offset(w * 0.67f, h * 0.64f)) {
                        drawLine(
                            color = Color(0xFFB45309),
                            start = Offset(w * 0.66f, h * 0.64f),
                            end = Offset(w * 0.78f, h * 0.53f),
                            strokeWidth = w * 0.045f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Blue TLC Collar + Golden Tag
                    drawRoundRect(
                        color = Color(0xFF0284C7),
                        topLeft = Offset(w * 0.35f, h * 0.53f),
                        size = Size(w * 0.30f, h * 0.065f),
                        cornerRadius = CornerRadius(w * 0.03f)
                    )
                    drawCircle(Color(0xFFFACC15), radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.60f))

                    // Jack Russell Floppy Brown Ears
                    val leftEar = Path().apply {
                        moveTo(w * 0.30f, h * 0.25f)
                        quadraticTo(w * 0.15f, h * 0.34f, w * 0.23f, h * 0.48f)
                        quadraticTo(w * 0.31f, h * 0.44f, w * 0.35f, h * 0.32f)
                        close()
                    }
                    val rightEar = Path().apply {
                        moveTo(w * 0.70f, h * 0.25f)
                        quadraticTo(w * 0.85f, h * 0.34f, w * 0.77f, h * 0.48f)
                        quadraticTo(w * 0.69f, h * 0.44f, w * 0.65f, h * 0.32f)
                        close()
                    }
                    drawPath(leftEar, Color(0xFFB45309))
                    drawPath(leftEar, Color(0xFF1E1B18), style = Stroke(w * 0.02f))
                    drawPath(rightEar, Color(0xFFB45309))
                    drawPath(rightEar, Color(0xFF1E1B18), style = Stroke(w * 0.02f))

                    // Jack Russell Head
                    drawCircle(Color(0xFFFDFCFB), radius = w * 0.185f, center = Offset(w * 0.50f, h * 0.39f))
                    drawCircle(Color(0xFF1E1B18), radius = w * 0.185f, center = Offset(w * 0.50f, h * 0.39f), style = Stroke(w * 0.022f))

                    // Signature Brown Patch around Right Eye
                    drawOval(
                        color = Color(0xFFC2410C),
                        topLeft = Offset(w * 0.51f, h * 0.27f),
                        size = Size(w * 0.135f, h * 0.145f)
                    )
                    // Eyes
                    drawCircle(Color(0xFF0F172A), radius = w * 0.028f, center = Offset(w * 0.42f, h * 0.35f))
                    drawCircle(Color(0xFF0F172A), radius = w * 0.028f, center = Offset(w * 0.58f, h * 0.35f))
                    drawCircle(Color.White, radius = w * 0.01f, center = Offset(w * 0.415f, h * 0.343f))
                    drawCircle(Color.White, radius = w * 0.01f, center = Offset(w * 0.575f, h * 0.343f))

                    // Nose & Snout
                    drawOval(
                        color = Color(0xFFF1F5F9),
                        topLeft = Offset(w * 0.40f, h * 0.40f),
                        size = Size(w * 0.20f, h * 0.13f)
                    )
                    drawOval(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(w * 0.46f, h * 0.41f),
                        size = Size(w * 0.08f, h * 0.055f)
                    )

                    // Glowing Fiber Cable in Bruce's Mouth + Electric Spark Burst!
                    val fiberPath = Path().apply {
                        moveTo(w * 0.18f, h * 0.54f)
                        quadraticTo(w * 0.35f, h * 0.48f, w * 0.50f, h * 0.49f)
                        quadraticTo(w * 0.65f, h * 0.50f, w * 0.82f, h * 0.44f)
                    }
                    drawPath(fiberPath, Color(0xFFF97316), style = Stroke(w * 0.028f, cap = StrokeCap.Round))
                    drawPath(fiberPath, Color(0xFF22D3EE), style = Stroke(w * 0.014f, cap = StrokeCap.Round))

                    val sparkScale = 0.65f + 0.55f * sin(fiberPulse * 2f * PI).toFloat()
                    drawCircle(Color(0xFF38BDF8).copy(alpha = 0.6f), radius = w * 0.055f * sparkScale, center = Offset(w * 0.20f, h * 0.54f))
                    drawCircle(Color(0xFFFDE047), radius = w * 0.025f * sparkScale, center = Offset(w * 0.80f, h * 0.45f))
                }
            }

            Spacer(Modifier.height(10.dp))

            CartoonText(
                text = "FIBER CLASH",
                fontSize = 36.sp,
                color = Color.White,
                strokeWidthPx = 9f,
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFFDC2626), Color(0xFFF59E0B), Color(0xFFDC2626))),
                        RoundedCornerShape(12.dp)
                    )
                    .border(2.5.dp, Color(0xFF0A0D1C), RoundedCornerShape(12.dp))
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                CartoonText(
                    text = "GO ROYALE • TECNICI TLC",
                    fontSize = 15.sp,
                    color = Color.White,
                    strokeWidthPx = 4.5f
                )
            }

            Spacer(Modifier.height(12.dp))

            CartoonText(
                text = L10n.t(
                    language,
                    "Оптоволокно, кровь, сварка и бешеный Пёс Брюс!",
                    "Fibra ottica, sangue, giunzioni e Bruce il cane furioso!"
                ),
                fontSize = 13.sp,
                color = BlueBright,
                maxLines = 2,
                textAlign = TextAlign.Center,
                strokeWidthPx = 3f
            )

            Spacer(Modifier.height(26.dp))

            GlossyButton(
                text = L10n.t(language, "ИГРАТЬ", "GIOCA ORA"),
                onClick = {
                    soundEngine.play(SoundId.UI_CLICK)
                    onContinue()
                },
                style = GlossyStyle.YELLOW,
                fontSize = 22.sp,
                height = 60.dp,
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .scale(ctaPulse)
                    .testTag("intro_continue_button")
            )

            Spacer(Modifier.height(10.dp))
            CartoonText(
                text = L10n.t(
                    language,
                    "MESA Production © FTTH Warfare",
                    "MESA Production © Guerra FTTH"
                ),
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                strokeWidthPx = 2f
            )
        }
    }
}
