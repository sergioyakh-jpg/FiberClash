package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.alpha
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.BottomTab
import com.example.model.CardDefinition
import com.example.model.CardProgress
import com.example.model.CardRarity
import com.example.model.L10n
import com.example.model.PlayerProgress
import com.example.ui.art.CardArtworkCanvas
import com.example.ui.theme.BlueBright
import com.example.ui.theme.BlueDark
import com.example.ui.theme.BlueMid
import com.example.ui.theme.BlueShadow
import com.example.ui.theme.CrystalGreen
import com.example.ui.theme.DbmPink
import com.example.ui.theme.EuroGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldMid
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.GreenBright
import com.example.ui.theme.GreenDark
import com.example.ui.theme.GreenMid
import com.example.ui.theme.GreenShadow
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.PurpleDark
import com.example.ui.theme.PurpleMid
import com.example.ui.theme.RarityCommonFrame
import com.example.ui.theme.RarityEpicFrame
import com.example.ui.theme.RarityLegendaryFrame
import com.example.ui.theme.RarityLegendaryGold
import com.example.ui.theme.RarityRareFrame
import com.example.ui.theme.RedBright
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedMid
import com.example.ui.theme.RoyalIndigoBar
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalPurpleBg
import com.example.ui.theme.RoyalPurpleTile
import com.example.ui.theme.RubikFontFamily
import com.example.ui.theme.XpCyan

@Composable
fun DiamondPatternBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize().background(RoyalPurpleBg)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 42.dp.toPx()
            val cols = (size.width / step).toInt() + 2
            val rows = (size.height / step).toInt() + 2
            for (r in 0..rows) {
                for (c in 0..cols) {
                    if ((r + c) % 2 == 0) {
                        val cx = c * step
                        val cy = r * step
                        val path = Path().apply {
                            moveTo(cx, cy - step * 0.45f)
                            lineTo(cx + step * 0.45f, cy)
                            lineTo(cx, cy + step * 0.45f)
                            lineTo(cx - step * 0.45f, cy)
                            close()
                        }
                        drawPath(path, RoyalPurpleTile.copy(alpha = 0.55f))
                    }
                }
            }
            // Subtle top radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF4F46E5).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.15f),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * 0.5f, size.height * 0.15f)
            )
        }
        content()
    }
}

@Composable
fun CartoonText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    color: Color = Color.White,
    outlineColor: Color = Color(0xFF0A0D1C),
    strokeWidthPx: Float = 6f,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = 1
) {
    val baseStyle = LocalTextStyle.current.merge(
        TextStyle(
            fontFamily = RubikFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = fontSize,
            textAlign = textAlign
        )
    )
    Box(modifier = modifier) {
        // Drop shadow offset
        Text(
            text = text,
            style = baseStyle.copy(color = outlineColor),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.offset(y = 1.5.dp)
        )
        // Black outline stroke
        Text(
            text = text,
            style = baseStyle.copy(
                color = outlineColor,
                drawStyle = Stroke(width = strokeWidthPx, join = StrokeJoin.Round)
            ),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
        // Crisp foreground fill
        Text(
            text = text,
            style = baseStyle.copy(color = color),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

enum class GlossyStyle {
    YELLOW, BLUE, GREEN, PURPLE, RED, GRAY
}

@Composable
fun GlossyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlossyStyle = GlossyStyle.YELLOW,
    fontSize: TextUnit = 16.sp,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val (topColor, midColor, lipColor) = when (style) {
        GlossyStyle.YELLOW -> Triple(GoldBright, GoldMid, GoldShadow)
        GlossyStyle.BLUE -> Triple(BlueBright, BlueMid, BlueShadow)
        GlossyStyle.GREEN -> Triple(GreenBright, GreenMid, GreenShadow)
        GlossyStyle.PURPLE -> Triple(PurpleBright, PurpleMid, PurpleDark)
        GlossyStyle.RED -> Triple(RedBright, RedMid, RedDark)
        GlossyStyle.GRAY -> Triple(Color(0xFFCBD5E1), Color(0xFF94A3B8), Color(0xFF475569))
    }

    val lipHeight = if (isPressed) 1.dp else 4.dp
    val topOffset = if (isPressed) 3.dp else 0.dp
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(Color(0xFF0A0D1C), shape)
            .padding(2.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // Bottom 3D lip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (enabled) lipColor else Color(0xFF334155), RoundedCornerShape(12.dp))
        )
        // Main glossy face
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = lipHeight)
                .offset(y = topOffset)
                .background(
                    brush = Brush.verticalGradient(
                        if (enabled) listOf(topColor, midColor) else listOf(Color(0xFF64748B), Color(0xFF475569))
                    ),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            // Top glossy specular highlight pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.92f)
                    .height(height * 0.34f)
                    .padding(top = 3.dp)
                    .background(
                        Color.White.copy(alpha = if (enabled) 0.28f else 0.1f),
                        RoundedCornerShape(10.dp)
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                if (leadingContent != null) {
                    leadingContent()
                    Spacer(Modifier.width(8.dp))
                }
                CartoonText(
                    text = text,
                    fontSize = fontSize,
                    color = Color.White,
                    strokeWidthPx = 5.5f
                )
            }
        }
    }
}

@Composable
fun TopResourceBar(
    progress: PlayerProgress,
    onResourceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Master level + XP bar
        Row(
            modifier = Modifier
                .weight(1.05f)
                .height(34.dp)
                .clickable(onClick = onResourceClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        Brush.verticalGradient(listOf(BlueBright, BlueDark)),
                        RoundedCornerShape(10.dp)
                    )
                    .border(2.dp, Color(0xFF0B1024), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                CartoonText(
                    text = "${progress.masterLevel}",
                    fontSize = 14.sp,
                    strokeWidthPx = 4.5f
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .offset(x = (-4).dp)
                    .background(Color(0xFF0C122B), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    .padding(2.dp)
            ) {
                val frac = (progress.xp.toFloat() / progress.xpMax.coerceAtLeast(1)).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac)
                        .background(Brush.horizontalGradient(listOf(XpCyan, BlueMid)), RoundedCornerShape(6.dp))
                )
                CartoonText(
                    text = "${progress.xp}",
                    fontSize = 12.sp,
                    strokeWidthPx = 4f,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // Euro Budget
        ResourcePill(
            valueText = formatSpacedNumber(progress.euroBudget),
            iconColor = EuroGold,
            iconLabel = "€",
            onClick = onResourceClick,
            modifier = Modifier.weight(1.1f)
        )

        // Crystals / Diodes
        ResourcePill(
            valueText = formatSpacedNumber(progress.crystals),
            iconColor = CrystalGreen,
            iconLabel = "◆",
            onClick = onResourceClick,
            modifier = Modifier.weight(0.85f)
        )
    }
}

@Composable
private fun ResourcePill(
    valueText: String,
    iconColor: Color,
    iconLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0C122B))
            .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(21.dp)
                .background(iconColor, CircleShape)
                .border(1.5.dp, Color(0xFF0F172A), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = iconLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF0F172A)
            )
        }
        CartoonText(
            text = valueText,
            fontSize = 13.sp,
            strokeWidthPx = 4f
        )
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(GreenMid, RoundedCornerShape(4.dp))
                .border(1.dp, Color(0xFF0F172A), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("+", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White, lineHeight = 12.sp)
        }
    }
}

@Composable
fun BottomNavBar(
    selectedTab: BottomTab,
    upgradeableCount: Int,
    language: AppLanguage = AppLanguage.RU,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF28345E), Color(0xFF151C36)))
            )
            .border(1.5.dp, Color(0xFF0A0D1C))
            .navigationBarsPadding()
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val weight = if (isSelected) 1.32f else 1f
            val bg = if (isSelected) {
                Brush.verticalGradient(listOf(Color(0xFF3A528D), Color(0xFF23325C)))
            } else {
                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
            }

            Box(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .background(bg)
                    .clickable { onSelectTab(tab) },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val icon = when (tab) {
                        BottomTab.SHOP -> Icons.Filled.ShoppingCart
                        BottomTab.WAREHOUSE -> Icons.Filled.Inventory2
                        BottomTab.COLLECTION -> Icons.Filled.Style
                        BottomTab.BATTLE -> Icons.Filled.Shield
                        BottomTab.CLAN -> Icons.Filled.Groups
                        BottomTab.TOURNAMENTS -> Icons.Filled.EmojiEvents
                    }
                    val tint = when {
                        isSelected && tab == BottomTab.BATTLE -> GoldBright
                        isSelected -> Color(0xFF7DD3FC)
                        else -> Color(0xFF94A3B8)
                    }
                    val tabLabel = tab.localizedTitle(language)
                    Icon(
                        imageVector = icon,
                        contentDescription = tabLabel,
                        tint = tint,
                        modifier = Modifier.size(if (isSelected) 28.dp else 23.dp)
                    )
                    if (isSelected) {
                        Spacer(Modifier.height(2.dp))
                        CartoonText(
                            text = tabLabel,
                            fontSize = 11.sp,
                            strokeWidthPx = 4f
                        )
                    }
                }
                if (tab == BottomTab.COLLECTION && upgradeableCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 8.dp)
                            .size(18.dp)
                            .background(RedMid, CircleShape)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$upgradeableCount",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DbmDroplet(
    cost: Int,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                cubicTo(w * 0.88f, h * 0.42f, w * 0.94f, h * 0.65f, w * 0.80f, h * 0.84f)
                cubicTo(w * 0.65f, h * 0.98f, w * 0.35f, h * 0.98f, w * 0.20f, h * 0.84f)
                cubicTo(w * 0.06f, h * 0.65f, w * 0.12f, h * 0.42f, w * 0.5f, h * 0.04f)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(Color(0xFFFF72F2), DbmPink, Color(0xFF9D1795)))
            )
            drawPath(path, Color(0xFF1E0B24), style = Stroke(width = w * 0.09f))
        }
        CartoonText(
            text = "$cost",
            fontSize = (size.value * 0.50f).sp,
            strokeWidthPx = 4f,
            modifier = Modifier.offset(y = 1.dp)
        )
    }
}

@Composable
fun FiberCardTile(
    card: CardDefinition,
    progress: CardProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showUpgradeBar: Boolean = true,
    isSelected: Boolean = false,
    language: AppLanguage = AppLanguage.RU
) {
    val frameColors = progress.activeSkin?.let { listOf(Color(0xFF101A2D), Color(it.tint), Color(0xFFEAF7FF), Color(it.tint)) } ?: when (card.rarity) {
        CardRarity.COMMON -> listOf(Color(0xFFCBD5E1), RarityCommonFrame)
        CardRarity.RARE -> listOf(Color(0xFFFDBA74), RarityRareFrame)
        CardRarity.EPIC -> listOf(Color(0xFFD8B4FE), RarityEpicFrame)
        CardRarity.LEGENDARY -> listOf(RarityLegendaryGold, RarityLegendaryFrame, Color(0xFFE879F9))
    }

    val req = progress.requiredShardsForNext()
    val isReady = progress.unlocked && req > 0 && progress.shards >= req

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .alpha(if (progress.unlocked) 1f else 0.62f)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.80f)
                .shadow(if (isSelected) 10.dp else 4.dp, RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(frameColors),
                    RoundedCornerShape(10.dp)
                )
                .border(
                    width = if (isSelected) 3.dp else 2.dp,
                    color = if (isSelected) GoldBright else Color(0xFF0A0D1C),
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(4.dp)
        ) {
            // Card artwork
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, Color(0xFF0F172A), RoundedCornerShape(6.dp))
            ) {
                CardArtworkCanvas(cardId = card.id)
                if (progress.activeSkin != null) {
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(progress.activeSkin.tint).copy(alpha=.20f),Color.Transparent,Color(progress.activeSkin.tint).copy(alpha=.16f)))))
                }

                if (!progress.unlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x99080B18)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = GoldBright,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Level tag at bottom
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color(0xAA0A0D1C))
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CartoonText(
                        text = if (progress.unlocked) {
                            "${progress.level} ${L10n.t(language, "ур.", "liv.")}"
                        } else {
                            L10n.t(language, "Закрыта", "Bloccata")
                        },
                        fontSize = 10.sp,
                        color = if (!progress.unlocked) Color(0xFF94A3B8) else if (card.rarity == CardRarity.LEGENDARY) RarityLegendaryGold else Color.White,
                        strokeWidthPx = 3.5f
                    )
                }
            }

            // dBm cost droplet top-left
            DbmDroplet(
                cost = card.costDbm,
                size = 24.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-5).dp, y = (-5).dp)
            )

            // Hero Champion badge top-right when card is tied to a Brigadier Hero
            if (card.linkedHero != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(20.dp)
                        .background(GoldBright, CircleShape)
                        .border(1.5.dp, Color(0xFF0A0D1C), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("★", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF0A0D1C))
                }
            }
        }

        if (showUpgradeBar) {
            Spacer(Modifier.height(3.dp))
            val barColor = if (isReady) GreenMid else XpCyan
            val frac = if (!progress.unlocked) 0f else if (req > 0) (progress.shards.toFloat() / req).coerceIn(0f, 1f) else 1f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .background(Color(0xFF0F172A), RoundedCornerShape(6.dp))
                    .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(6.dp))
                    .padding(1.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac)
                        .background(barColor, RoundedCornerShape(4.dp))
                )
                CartoonText(
                    text = when {
                        !progress.unlocked -> L10n.t(language, "Из кейсов", "Nelle casse")
                        req > 0 -> "${progress.shards}/$req"
                        else -> L10n.t(language, "Макс.", "Max")
                    },
                    fontSize = 9.sp,
                    strokeWidthPx = 3f,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

fun formatSpacedNumber(value: Int): String {
    val s = value.toString()
    val sb = StringBuilder()
    var count = 0
    for (i in s.length - 1 downTo 0) {
        sb.append(s[i])
        count++
        if (count % 3 == 0 && i != 0) sb.append(' ')
    }
    return sb.reverse().toString()
}
