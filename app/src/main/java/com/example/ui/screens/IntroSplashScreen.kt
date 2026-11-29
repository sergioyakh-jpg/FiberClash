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
import androidx.compose.ui.graphics.asImageBitmap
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
import kotlin.math.sin

@Composable
fun IntroSplashScreen(
    soundEngine: SoundEngine,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val splash by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("nextgen/splash.jpg").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    var musicOn by remember { mutableStateOf(soundEngine.enabled) }
    LaunchedEffect(soundEngine) { if (soundEngine.enabled) soundEngine.startIntroMusic() }
    val transition = rememberInfiniteTransition(label = "fiber-intro")
    val phase by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "embers")
    val cta by transition.animateFloat(0.98f, 1.025f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "cta")

    Box(Modifier.fillMaxSize().background(Color(0xFF080D1C))) {
        val artwork = splash
        if (artwork != null) {
            Image(bitmap = artwork, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Image(painter = painterResource(R.drawable.arena_isometric_ftth_1795800676796), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xB0091020),Color.Transparent,Color(0x18080D1C),Color(0xF0080D1C)))))
        Canvas(Modifier.fillMaxSize()) {
            repeat(34) { i ->
                val x = ((i * 0.6180339f) % 1f) * size.width
                val y = ((i * 0.173f + 1f - phase) % 1f) * size.height
                val r = 1.4f + (i % 5) * 0.55f
                val a = (0.25f + 0.25f * sin(i + phase * 6.28f)).coerceIn(0f,1f)
                drawCircle(if (i % 2 == 0) Color(0xFFFFB64A).copy(alpha=a) else Color(0xFF40D9FF).copy(alpha=a), radius = r*2.7f, center=Offset(x,y))
                drawCircle(Color.White.copy(alpha=a), radius=r, center=Offset(x,y))
            }
        }
        if (artwork == null) {
            Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top=84.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                CartoonText(text="MESA PRODUCTION",fontSize=13.sp,color=GoldBright,strokeWidthPx=3f)
                Spacer(Modifier.height(12.dp))
                CartoonText(text="FIBERCLASH",fontSize=38.sp,color=GoldBright,strokeWidthPx=8f,textAlign=TextAlign.Center)
                CartoonText(text="FIBER STORM",fontSize=19.sp,color=Color(0xFF75E3FF),strokeWidthPx=4f)
            }
        }
        Row(Modifier.fillMaxWidth().align(Alignment.TopCenter).statusBarsPadding().padding(14.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Row(Modifier.background(Color(0xCE10182B),RoundedCornerShape(14.dp)).border(1.dp,GoldBright,RoundedCornerShape(14.dp)).padding(4.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                AppLanguage.entries.forEach { lang ->
                    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if(lang==language) GoldBright else Color.Transparent).clickable {
                        soundEngine.play(SoundId.UI_CLICK)
                        onLanguageChange(lang)
                    }.padding(horizontal=12.dp,vertical=7.dp)) {
                        CartoonText(text=lang.code,fontSize=13.sp,color=if(lang==language) Color(0xFF10182B) else Color.White,strokeWidthPx=2f)
                    }
                }
            }
            Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xCE10182B)).border(1.5.dp,GoldBright,CircleShape).clickable {
                musicOn=!musicOn
                if(musicOn){soundEngine.enabled=true;soundEngine.startIntroMusic()} else soundEngine.stopIntroMusic()
            },contentAlignment=Alignment.Center) {
                Icon(if(musicOn) Icons.Filled.MusicNote else Icons.Filled.MusicOff,contentDescription="Music",tint=GoldBright)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal=20.dp,vertical=24.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            GlossyButton(text=L10n.t(language,"В БОЙ!","IN BATTAGLIA!"),onClick={soundEngine.play(SoundId.UI_CLICK);onContinue()},style=GlossyStyle.YELLOW,fontSize=22.sp,height=60.dp,modifier=Modifier.fillMaxWidth(0.86f).scale(cta).testTag("intro_continue_button"))
            Spacer(Modifier.height(8.dp))
            CartoonText(text="HEROES • FIBER • CHAOS",fontSize=12.sp,color=Color(0xFFD8E6FF),strokeWidthPx=3f)
        }
    }
}
