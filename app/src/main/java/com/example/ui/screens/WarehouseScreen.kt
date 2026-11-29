package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.CardCatalog
import com.example.model.ChestType
import com.example.model.L10n
import com.example.model.PlayerProgress
import com.example.ui.art.BrigadierAvatarCanvas
import com.example.ui.art.CardArtworkCanvas
import com.example.ui.art.ChestArtworkCanvas
import com.example.ui.components.CartoonText
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.components.formatSpacedNumber
import com.example.ui.theme.BlueBright
import com.example.ui.theme.CrystalGreen
import com.example.ui.theme.EuroGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GreenBright

@Composable
fun WarehouseScreen(
    progress: PlayerProgress,
    nowMs: Long,
    onStartOrOpenSlot: (Int) -> Unit,
    onInstantOpenSlot: (Int) -> Unit,
    onBuyChest: (ChestType) -> Unit,
    onUiClick: () -> Unit
) {
    val lang = progress.language

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CartoonText(
            L10n.t(lang, "Склад инструментов", "Magazzino Attrezzi"),
            fontSize = 20.sp,
            color = GoldBright,
            strokeWidthPx = 5f
        )

        // Active Chest Slots Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A214D), RoundedCornerShape(16.dp))
                .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CartoonText(L10n.t(lang, "Слоты кейсов", "Slot Valigette"), fontSize = 15.sp, strokeWidthPx = 4f)
            progress.chestSlots.forEach { slot ->
                val type = slot.chestType
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                        .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (type == null) {
                        CartoonText(
                            "${L10n.t(lang, "Слот", "Slot")} ${slot.slotIndex + 1}: ${L10n.t(lang, "Пусто", "Vuoto")}",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B),
                            strokeWidthPx = 3f
                        )
                        CartoonText(L10n.t(lang, "Выиграйте бой!", "Vinci un turno!"), fontSize = 12.sp, color = BlueBright, strokeWidthPx = 3f)
                    } else {
                        val ready = slot.isReady(nowMs)
                        val rem = slot.remainingSeconds(nowMs)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(Modifier.size(46.dp)) {
                                ChestArtworkCanvas(chestType = type)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                CartoonText(type.localizedTitle(lang), fontSize = 14.sp, strokeWidthPx = 4f)
                                CartoonText(
                                    when {
                                        ready -> L10n.t(lang, "Готов к открытию!", "Pronta per l'apertura!")
                                        slot.isUnlocking -> "${L10n.t(lang, "Осталось", "Mancano")}: ${rem}s"
                                        else -> "${type.unlockSeconds}s • ${type.cardCount} ${L10n.t(lang, "карт", "carte")}"
                                    },
                                    fontSize = 11.sp,
                                    color = if (ready) GreenBright else Color(0xFFCBD5E1),
                                    strokeWidthPx = 2.5f
                                )
                            }
                        }

                        when {
                            ready -> {
                                GlossyButton(
                                    text = L10n.t(lang, "Открыть", "Apri"),
                                    onClick = { onStartOrOpenSlot(slot.slotIndex) },
                                    style = GlossyStyle.GREEN,
                                    height = 38.dp,
                                    fontSize = 13.sp,
                                    modifier = Modifier.width(104.dp)
                                )
                            }
                            slot.isUnlocking -> {
                                GlossyButton(
                                    text = "${type.crystalInstantCost} ◆",
                                    onClick = { onInstantOpenSlot(slot.slotIndex) },
                                    style = GlossyStyle.GREEN,
                                    height = 38.dp,
                                    fontSize = 13.sp,
                                    modifier = Modifier.width(92.dp)
                                )
                            }
                            else -> {
                                GlossyButton(
                                    text = L10n.t(lang, "Запуск", "Avvia"),
                                    onClick = { onStartOrOpenSlot(slot.slotIndex) },
                                    style = GlossyStyle.BLUE,
                                    height = 38.dp,
                                    fontSize = 13.sp,
                                    modifier = Modifier.width(96.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Warehouse Shop
        CartoonText(L10n.t(lang, "Поставки кейсов (герои внутри!)", "Forniture (con Eroi rari!)"), fontSize = 17.sp, color = GoldBright, strokeWidthPx = 4.5f)

        ChestType.entries.forEach { type ->
            val useEuro = type.shopPriceEuro > 0
            val priceLabel = if (useEuro) "${formatSpacedNumber(type.shopPriceEuro)} €" else "${type.shopPriceCrystals} ◆"
            val canAfford = if (useEuro) progress.euroBudget >= type.shopPriceEuro else progress.crystals >= type.shopPriceCrystals

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF312E81), Color(0xFF1E1B4B))),
                        RoundedCornerShape(16.dp)
                    )
                    .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(Modifier.size(64.dp)) {
                        ChestArtworkCanvas(chestType = type)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        CartoonText(type.localizedTitle(lang), fontSize = 15.sp, color = GoldBright, strokeWidthPx = 4f)
                        CartoonText(
                            "${type.euroMin}–${type.euroMax} € • ${type.cardCount} ${L10n.t(lang, "карт", "carte")}",
                            fontSize = 12.sp,
                            color = Color(0xFFE2E8F0),
                            strokeWidthPx = 3f
                        )
                        CartoonText(
                            "${L10n.t(lang, "Шанс героя", "Chance Eroe")}: ${(type.heroUnlockChance * 100).toInt()}%",
                            fontSize = 11.sp,
                            color = GreenBright,
                            strokeWidthPx = 2.5f
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                GlossyButton(
                    text = priceLabel,
                    onClick = {
                        onUiClick()
                        onBuyChest(type)
                    },
                    style = if (canAfford) (if (useEuro) GlossyStyle.YELLOW else GlossyStyle.GREEN) else GlossyStyle.GRAY,
                    enabled = canAfford,
                    height = 44.dp,
                    fontSize = 14.sp,
                    modifier = Modifier.width(114.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun CaseOpeningDialog(
    reward: OpenedChestReward,
    language: AppLanguage = AppLanguage.RU,
    onDismiss: () -> Unit
) {
    var step by remember(reward) { mutableIntStateOf(0) }

    val wobble by rememberInfiniteTransition(label = "wobble").animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(140, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rot"
    )
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "sc"
    )

    val hasHeroReveal = reward.unlockedHero != null
    val totalSteps = reward.cardDrops.size + (if (hasHeroReveal) 1 else 0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDC050816))
            .clickable {
                if (step < totalSteps) step++ else onDismiss()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (step == 0) {
                CartoonText(reward.chestType.localizedTitle(language), fontSize = 24.sp, color = GoldBright, strokeWidthPx = 6f)
                Spacer(Modifier.height(28.dp))
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .rotate(wobble)
                        .scale(pulse)
                ) {
                    ChestArtworkCanvas(chestType = reward.chestType)
                }
                Spacer(Modifier.height(28.dp))
                CartoonText(
                    L10n.t(language, "Нажмите, чтобы открыть!", "Tocca per aprire!"),
                    fontSize = 17.sp,
                    color = BlueBright,
                    strokeWidthPx = 4.5f
                )
            } else if (hasHeroReveal && step == totalSteps) {
                val hero = reward.unlockedHero!!
                CartoonText(
                    L10n.t(language, "★ НОВЫЙ ГЕРОЙ! ★", "★ NUOVO EROE! ★"),
                    fontSize = 24.sp,
                    color = GoldBright,
                    strokeWidthPx = 6f
                )
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .scale(pulse)
                        .clip(RoundedCornerShape(22.dp))
                        .border(4.dp, GoldBright, RoundedCornerShape(22.dp))
                ) {
                    BrigadierAvatarCanvas(id = hero)
                }
                Spacer(Modifier.height(14.dp))
                CartoonText(hero.localizedTitle(language), fontSize = 22.sp, strokeWidthPx = 5f)
                CartoonText(hero.localizedBonus(language), fontSize = 14.sp, color = GreenBright, strokeWidthPx = 3.5f)
                Spacer(Modifier.height(12.dp))
                CartoonText(
                    L10n.t(language, "Готово! Нажмите для сбора", "Fatto! Tocca per raccogliere"),
                    fontSize = 14.sp,
                    color = GoldBright,
                    strokeWidthPx = 3.5f
                )
            } else {
                val dropIdx = (step - 1).coerceIn(0, reward.cardDrops.lastIndex)
                val (cardId, count) = reward.cardDrops[dropIdx]
                val card = CardCatalog.get(cardId)
                val isNewCard = reward.newlyUnlockedCards.contains(cardId)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CartoonText("+${reward.euroEarned} €", fontSize = 20.sp, color = EuroGold, strokeWidthPx = 5f)
                    CartoonText("+${reward.crystalsEarned} ◆", fontSize = 20.sp, color = CrystalGreen, strokeWidthPx = 5f)
                }

                Spacer(Modifier.height(16.dp))

                if (isNewCard) {
                    CartoonText(
                        L10n.t(language, "НОВАЯ КАРТА!", "NUOVA CARTA!"),
                        fontSize = 18.sp,
                        color = GoldBright,
                        strokeWidthPx = 4.5f
                    )
                    Spacer(Modifier.height(6.dp))
                }

                Box(
                    modifier = Modifier
                        .size(150.dp, 185.dp)
                        .scale(pulse)
                        .clip(RoundedCornerShape(16.dp))
                        .border(3.5.dp, GoldBright, RoundedCornerShape(16.dp))
                ) {
                    CardArtworkCanvas(cardId = cardId)
                }

                Spacer(Modifier.height(14.dp))
                CartoonText(card.localizedName(language), fontSize = 23.sp, strokeWidthPx = 5.5f)
                CartoonText("x$count ${L10n.t(language, "карточек", "carte")}", fontSize = 20.sp, color = GreenBright, strokeWidthPx = 5f)

                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .background(Color(0xFF1E293B), RoundedCornerShape(10.dp))
                        .border(1.5.dp, GoldBright, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    CartoonText(
                        if (step < totalSteps) {
                            "${L10n.t(language, "Осталось", "Restano")}: ${totalSteps - step}"
                        } else {
                            L10n.t(language, "Готово! Нажмите для сбора", "Fatto! Tocca per raccogliere")
                        },
                        fontSize = 14.sp,
                        strokeWidthPx = 3.5f
                    )
                }
            }
        }
    }
}
