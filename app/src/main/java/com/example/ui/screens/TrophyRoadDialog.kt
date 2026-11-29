package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ArenaCatalog
import com.example.model.L10n
import com.example.model.PlayerProgress
import com.example.model.TrophyMilestone
import com.example.model.TrophyRoadCatalog
import com.example.ui.art.CardArtworkCanvas
import com.example.ui.components.CartoonText
import com.example.ui.components.DiamondPatternBackground
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.theme.BlueBright
import com.example.ui.theme.CrystalGreen
import com.example.ui.theme.EuroGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GreenBright
import com.example.ui.theme.GreenMid

@Composable
fun TrophyRoadDialog(
    progress: PlayerProgress,
    onClaimMilestone: (TrophyMilestone) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = progress.language
    val sorted = TrophyRoadCatalog.milestones.sortedByDescending { it.trophies }

    Box(modifier = Modifier.fillMaxSize()) {
        DiamondPatternBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xAA0B1024))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            CartoonText(L10n.t(lang, "Путь к славе", "Cammino dei Trofei"), fontSize = 20.sp, color = GoldBright, strokeWidthPx = 5f)
                            CartoonText("${L10n.t(lang, "Ваши муфты", "I tuoi trofei")}: ${progress.trophies}", fontSize = 12.sp, color = BlueBright, strokeWidthPx = 3f)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(sorted, key = { it.trophies }) { milestone ->
                        val reached = progress.trophies >= milestone.trophies
                        val claimed = progress.claimedMilestones.contains(milestone.trophies)
                        val unlockedArena = ArenaCatalog.allArenas.firstOrNull {
                            it.requiredTrophies > 0 && it.requiredTrophies <= milestone.trophies &&
                                sorted.firstOrNull { m -> m.trophies >= it.requiredTrophies }?.trophies == milestone.trophies
                        }

                        if (unlockedArena != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                                    .background(
                                        Brush.horizontalGradient(listOf(Color(unlockedArena.turfLightHex), Color(unlockedArena.borderHex))),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .border(2.dp, GoldBright, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CartoonText(
                                    text = "${L10n.t(lang, "НОВАЯ АРЕНА", "NUOVA ARENA")} ${unlockedArena.number}: ${unlockedArena.localizedName(lang)}",
                                    fontSize = 12.sp,
                                    color = GoldBright,
                                    strokeWidthPx = 3.5f
                                )
                                CartoonText(
                                    text = "${unlockedArena.requiredTrophies}+",
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    strokeWidthPx = 3f
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(72.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (reached) BlueBright else Color(0xFF1E293B),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    CartoonText("${milestone.trophies}", fontSize = 14.sp, strokeWidthPx = 4f)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        Brush.horizontalGradient(
                                            if (reached) listOf(Color(0xFF92400E), Color(0xFFB45309))
                                            else listOf(Color(0xFF332A7E), Color(0xFF1E1B4B))
                                        ),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .border(
                                        2.5.dp,
                                        if (reached && !claimed) GoldBright else Color(0xFF0A0D1C),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (milestone.rewardCardId != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp, 54.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(2.dp, GoldBright, RoundedCornerShape(8.dp))
                                        ) {
                                            CardArtworkCanvas(cardId = milestone.rewardCardId)
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .background(
                                                    if (milestone.rewardCrystals > 0) CrystalGreen else EuroGold,
                                                    CircleShape
                                                )
                                                .border(2.dp, Color(0xFF0A0D1C), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CartoonText(
                                                if (milestone.rewardCrystals > 0) "◆" else "€",
                                                fontSize = 18.sp,
                                                strokeWidthPx = 3f
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        CartoonText(
                                            milestone.rewardTitle,
                                            fontSize = 13.sp,
                                            maxLines = 2,
                                            strokeWidthPx = 3.5f
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        CartoonText(
                                            when {
                                                claimed -> L10n.t(lang, "Получено", "Ottenuto")
                                                reached -> L10n.t(lang, "Готово к выдаче!", "Pronto!")
                                                else -> "${L10n.t(lang, "Нужно", "Servono")} ${milestone.trophies}"
                                            },
                                            fontSize = 11.sp,
                                            color = when {
                                                claimed -> GreenBright
                                                reached -> GoldBright
                                                else -> Color(0xFFCBD5E1)
                                            },
                                            strokeWidthPx = 2.5f
                                        )
                                    }
                                }

                                Spacer(Modifier.width(8.dp))
                                when {
                                    claimed -> {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .background(GreenMid, CircleShape)
                                                .border(2.dp, Color.White, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                                        }
                                    }
                                    reached -> {
                                        GlossyButton(
                                            text = L10n.t(lang, "Взять", "Riscatta"),
                                            onClick = { onClaimMilestone(milestone) },
                                            style = GlossyStyle.GREEN,
                                            height = 38.dp,
                                            fontSize = 13.sp,
                                            modifier = Modifier.width(84.dp)
                                        )
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    GlossyButton(
                        text = "OK",
                        onClick = onDismiss,
                        style = GlossyStyle.BLUE,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
