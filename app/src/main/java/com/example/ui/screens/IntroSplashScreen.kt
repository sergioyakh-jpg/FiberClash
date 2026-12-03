package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.AppLanguage
import com.example.model.L10n
import com.example.ui.components.CartoonText
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.theme.GoldBright
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Native cinematic title sequence; no baked buttons or simulated loading percentages. */
@Composable
fun IntroSplashScreen(
    soundEngine: SoundEngine,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val artwork by produceState<ImageBitmap?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("nextgen/intro_storm.jpg").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    var musicOn by remember { mutableStateOf(soundEngine.enabled) }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(soundEngine) {
        if (soundEngine.enabled) soundEngine.startIntroMusic()
        reveal.animateTo(1f, tween(1700, easing = FastOutSlowInEasing))
    }
    val transition = rememberInfiniteTransition(label = "storm_title")
    val phase by transition.animateFloat(0f,1f,infiniteRepeatable(tween(7200,easing=LinearEasing)),label="fiber")
    val cta by transition.animateFloat(0.99f,1.015f,infiniteRepeatable(tween(1100),RepeatMode.Reverse),label="cta")

    Box(Modifier.fillMaxSize().background(Color(0xFF050A18))) {
        val image = artwork
        val revealValue = reveal.value
        val artModifier = Modifier.fillMaxSize().graphicsLayer {
            alpha = 0.30f + 0.70f * revealValue
            val scale = 1.075f - 0.055f * revealValue + 0.008f * sin(phase * 2f * PI.toFloat())
            scaleX = scale
            scaleY = scale
            translationY = (1f - revealValue) * 32f
        }
        if (image != null) {
            Image(bitmap=image, contentDescription=null,modifier=artModifier,contentScale=ContentScale.Crop)
        } else {
            Image(painter=painterResource(R.drawable.arena_isometric_ftth_1795800676796),contentDescription=null,modifier=artModifier,contentScale=ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0xF0050A18), 0.22f to Color(0x40050A18), 0.50f to Color.Transparent,
            0.76f to Color(0x22050A18), 1f to Color(0xFF050A18)
        )))
        Canvas(Modifier.fillMaxSize()) {
            val w=size.width; val h=size.height
            val t=phase*2f*PI.toFloat()
            repeat(8) { i ->
                val y = h*(0.24f+i*0.065f)
                val path=Path().apply {
                    moveTo(-w*.1f,y+sin(t+i)*h*.035f)
                    cubicTo(w*.22f,y-h*.09f,w*.67f,y+h*.15f,w*1.1f,y-h*.02f)
                }
                val a=(.055f+.045f*sin(t+i)).coerceIn(0f,1f)*revealValue
                val color=if(i%3==0) Color(0xFFFFB451) else Color(0xFF59DFFF)
                drawPath(path,color.copy(alpha=a),style=androidx.compose.ui.graphics.drawscope.Stroke(width=5.dp.toPx(),cap=StrokeCap.Round))
                drawPath(path,color.copy(alpha=a*2),style=androidx.compose.ui.graphics.drawscope.Stroke(width=1.dp.toPx(),cap=StrokeCap.Round))
            }
            repeat(45) { i ->
                val x=((i*.618034f + sin(t+i)*.008f)%1f)*w
                val y=((i*.173f + 1f - phase)%1f)*h
                val r=(0.8f+(i%5)*.37f).dp.toPx()
                val a=(.28f+.24f*sin(t*2+i)).coerceIn(0f,1f)*revealValue
                val color=if(i%3==0)Color(0xFFFFB76C)else Color(0xFF53DCFF)
                drawCircle(color.copy(alpha=a*.26f),r*4.2f,Offset(x,y))
                drawCircle(color.copy(alpha=a),r,Offset(x,y))
            }
        }

        Row(Modifier.fillMaxWidth().align(Alignment.TopCenter).statusBarsPadding().padding(horizontal=16.dp,vertical=10.dp),
            horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Row(Modifier.background(Color(0xC30B1728),RoundedCornerShape(14.dp))
                .border(1.dp,Color(0xFF446277),RoundedCornerShape(14.dp)).padding(4.dp),
                horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                AppLanguage.entries.forEach { lang ->
                    Box(Modifier.clip(RoundedCornerShape(10.dp))
                        .background(if(lang==language) Color(0xFFB8E9FC) else Color.Transparent)
                        .clickable { soundEngine.play(SoundId.UI_CLICK);onLanguageChange(lang) }
                        .padding(horizontal=12.dp,vertical=7.dp)) {
                        CartoonText(text=lang.code,fontSize=12.sp,color=if(lang==language)Color(0xFF0A1728)else Color.White,strokeWidthPx=1f)
                    }
                }
            }
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xC30B1728))
                .border(1.dp,Color(0xFF446277),CircleShape).clickable {
                    musicOn=!musicOn
                    soundEngine.enabled=musicOn
                    if(musicOn)soundEngine.startIntroMusic() else soundEngine.stopIntroMusic()
                },contentAlignment=Alignment.Center) {
                Icon(if(musicOn) Icons.Filled.MusicNote else Icons.Filled.MusicOff,contentDescription=L10n.t(language,"Музыка","Musica"),tint=Color(0xFFB8E9FC))
            }
        }

        Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top=76.dp)
            .graphicsLayer { alpha=revealValue;translationY=(1f-revealValue)*-24f;scaleX=.92f+.08f*revealValue;scaleY=scaleX },
            horizontalAlignment=Alignment.CenterHorizontally) {
            CartoonText(text="MESA  •  PRESENTS",fontSize=12.sp,color=Color(0xFFB4CCDB),strokeWidthPx=2f)
            Spacer(Modifier.height(9.dp))
            Box(contentAlignment=Alignment.Center) {
                CartoonText(text="FIBERCLASH",fontSize=38.sp,color=Color(0xFF1E77AB),strokeWidthPx=9f,textAlign=TextAlign.Center)
                CartoonText(text="FIBERCLASH",fontSize=38.sp,color=Color(0xFFF2F8FC),strokeWidthPx=5f,textAlign=TextAlign.Center)
            }
            Box(Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF0A3B5D),Color(0xFF1E698D),Color(0xFF0A3B5D))),RoundedCornerShape(8.dp))
                .border(1.dp,Color(0xFF65DFFF),RoundedCornerShape(8.dp)).padding(horizontal=20.dp,vertical=5.dp)) {
                CartoonText(text="F I B E R   S T O R M",fontSize=15.sp,color=Color(0xFFB6EEFF),strokeWidthPx=2.5f)
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal=20.dp,vertical=24.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            CartoonText(text=L10n.t(language,"СОБЕРИ КОМАНДУ. ЗАЩИТИ СЕТЬ.","CREA LA SQUADRA. DIFENDI LA RETE."),
                fontSize=11.sp,color=Color(0xFFBFD5E5),strokeWidthPx=2f,textAlign=TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            GlossyButton(text=L10n.t(language,"В БОЙ!","IN BATTAGLIA!"),onClick={
                soundEngine.play(SoundId.UI_CLICK);onContinue()
            },style=GlossyStyle.YELLOW,fontSize=24.sp,height=62.dp,
                modifier=Modifier.fillMaxWidth(.88f).scale(cta).testTag("intro_continue_button"))
            Spacer(Modifier.height(9.dp))
            CartoonText(text="FIBERCLASH  /  NEXTGEN",fontSize=10.sp,color=Color(0xFF8DAABD),strokeWidthPx=1.5f)
        }
    }
}
