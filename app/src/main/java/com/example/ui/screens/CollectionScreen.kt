package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.BrigadierId
import com.example.model.CardCatalog
import com.example.model.CardDefinition
import com.example.model.CardId
import com.example.model.CardProgress
import com.example.model.CardType
import com.example.model.DeckArchetype
import com.example.model.HeroSynergyCatalog
import com.example.model.L10n
import com.example.model.PlayerProgress
import com.example.ui.art.BrigadierAvatarCanvas
import com.example.ui.art.CardArtworkCanvas
import com.example.ui.components.CartoonText
import com.example.ui.components.DbmDroplet
import com.example.ui.components.FiberCardTile
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.components.formatSpacedNumber
import com.example.ui.theme.BlueBright
import com.example.ui.theme.DbmGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GreenBright
import com.example.ui.theme.PurpleBright
import java.util.Locale

enum class CollectionSubTab {
    DECK,
    HEROES,
    CARDS;

    fun localizedTitle(lang: AppLanguage): String = when (this) {
        DECK -> L10n.t(lang, "Состав", "Mazzo")
        HEROES -> L10n.t(lang, "Герои", "Eroi")
        CARDS -> L10n.t(lang, "Карты", "Carte")
    }
}

enum class CardSortMode {
    LEVEL,
    DBM,
    RARITY;

    fun localizedTitle(lang: AppLanguage): String = when (this) {
        LEVEL -> L10n.t(lang, "По уровню", "Livello")
        DBM -> L10n.t(lang, "По dBm", "Costo dBm")
        RARITY -> L10n.t(lang, "По редкости", "Rarità")
    }
}

enum class CardFilterMode {
    ALL,
    TROOPS,
    SPELLS,
    HEROES,
    TACTICAL;

    fun localizedTitle(lang: AppLanguage): String = when (this) {
        ALL -> L10n.t(lang, "Все", "Tutte")
        TROOPS -> L10n.t(lang, "Войска", "Truppe")
        SPELLS -> L10n.t(lang, "Спеллы", "Magie")
        HEROES -> L10n.t(lang, "Герои", "Eroi")
        TACTICAL -> L10n.t(lang, "Здания", "Edifici")
    }
}

@Composable
fun CollectionScreen(
    progress: PlayerProgress,
    onSelectBrigadier: (BrigadierId) -> Unit,
    onSelectPartnerBrigadier: (BrigadierId?) -> Unit,
    onBuySuperpower: (BrigadierId) -> Unit,
    onUpgradeCard: (CardId) -> Unit,
    onSwapCardInDeck: (CardId, Int) -> Unit,
    onSelectDeckSlot: (Int) -> Unit = {},
    onApplyDeckArchetype: (DeckArchetype) -> Unit = {},
    onUiClick: () -> Unit
) {
    val lang = progress.language
    var subTab by remember { mutableStateOf(CollectionSubTab.DECK) }
    var sortMode by remember { mutableStateOf(CardSortMode.LEVEL) }
    var inspectedCardId by remember { mutableStateOf<CardId?>(null) }
    var swappingNewCardId by remember { mutableStateOf<CardId?>(null) }

    val upgradeableCount = progress.cards.values.count {
        val req = it.requiredShardsForNext()
        it.unlocked && req > 0 && it.shards >= req
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            // Top SubTabs ("Состав" | "Герои" | "Карты")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF15193B), RoundedCornerShape(14.dp))
                    .border(2.dp, Color(0xFF0A0D1C), RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CollectionSubTab.entries.forEach { tab ->
                    val selected = subTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1)))
                                else Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
                            )
                            .clickable {
                                onUiClick()
                                subTab = tab
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CartoonText(
                                text = tab.localizedTitle(lang),
                                fontSize = 13.sp,
                                color = if (selected) Color(0xFF0F172A) else Color.White,
                                outlineColor = if (selected) Color.White else Color(0xFF0A0D1C),
                                strokeWidthPx = if (selected) 2f else 4f
                            )
                            if (tab == CollectionSubTab.CARDS && upgradeableCount > 0) {
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFE11D48), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    CartoonText("$upgradeableCount", fontSize = 10.sp, strokeWidthPx = 3f)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            when (subTab) {
                CollectionSubTab.DECK -> DeckCompositionView(
                    progress = progress,
                    swappingNewCardId = swappingNewCardId,
                    onOpenHeroesTab = { subTab = CollectionSubTab.HEROES },
                    onSelectDeckSlot = onSelectDeckSlot,
                    onApplyDeckArchetype = onApplyDeckArchetype,
                    onDeckSlotClick = { slotIdx, cardId ->
                        onUiClick()
                        if (swappingNewCardId != null) {
                            onSwapCardInDeck(swappingNewCardId!!, slotIdx)
                            swappingNewCardId = null
                        } else {
                            inspectedCardId = cardId
                        }
                    },
                    onCancelSwap = { swappingNewCardId = null }
                )

                CollectionSubTab.HEROES -> HeroesAndSuperpowersView(
                    progress = progress,
                    onSelectPrimary = onSelectBrigadier,
                    onSelectPartner = onSelectPartnerBrigadier,
                    onBuySuperpower = onBuySuperpower,
                    onUiClick = onUiClick
                )

                CollectionSubTab.CARDS -> CardCollectionGridView(
                    progress = progress,
                    sortMode = sortMode,
                    onCycleSort = {
                        onUiClick()
                        sortMode = when (sortMode) {
                            CardSortMode.LEVEL -> CardSortMode.DBM
                            CardSortMode.DBM -> CardSortMode.RARITY
                            CardSortMode.RARITY -> CardSortMode.LEVEL
                        }
                    },
                    onCardClick = { cid ->
                        onUiClick()
                        inspectedCardId = cid
                    }
                )
            }
        }

        // Card Detail / Upgrade / Swap Modal
        inspectedCardId?.let { cid ->
            val def = CardCatalog.get(cid)
            val cp = progress.cards[cid] ?: CardProgress(cid, 1, 0, false)
            val inDeck = progress.activeDeck.contains(cid)

            CardDetailDialog(
                card = def,
                cardProgress = cp,
                language = lang,
                euroBudget = progress.euroBudget,
                inDeck = inDeck,
                onUpgrade = { onUpgradeCard(cid) },
                onPutInDeck = {
                    swappingNewCardId = cid
                    inspectedCardId = null
                    subTab = CollectionSubTab.DECK
                },
                onDismiss = { inspectedCardId = null }
            )
        }
    }
}

@Composable
private fun DeckCompositionView(
    progress: PlayerProgress,
    swappingNewCardId: CardId?,
    onOpenHeroesTab: () -> Unit,
    onSelectDeckSlot: (Int) -> Unit,
    onApplyDeckArchetype: (DeckArchetype) -> Unit,
    onDeckSlotClick: (Int, CardId) -> Unit,
    onCancelSwap: () -> Unit
) {
    val lang = progress.language
    val avgDbm = progress.activeDeck.map { CardCatalog.get(it).costDbm }.average()
    val brig = progress.selectedBrigadier
    val partner = progress.partnerBrigadier
    val comboTitle = HeroSynergyCatalog.comboTitle(brig, partner, lang)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active Hero + Partner Synergy Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF4338CA), Color(0xFF1E1B4B))))
                .border(2.dp, GoldBright, RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenHeroesTab)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, GoldBright, RoundedCornerShape(12.dp))
            ) {
                BrigadierAvatarCanvas(id = brig)
            }
            if (partner != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, PurpleBright, RoundedCornerShape(10.dp))
                ) {
                    BrigadierAvatarCanvas(id = partner)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                CartoonText(
                    text = L10n.t(lang, "Тандем бригадиров", "Tandem Capi Squadra"),
                    fontSize = 11.sp,
                    color = GoldBright,
                    strokeWidthPx = 3f
                )
                CartoonText(
                    text = if (partner != null) "${brig.localizedTitle(lang)} + ${partner.localizedTitle(lang)}" else brig.localizedTitle(lang),
                    fontSize = 14.sp,
                    maxLines = 2,
                    strokeWidthPx = 4f
                )
                CartoonText(comboTitle, fontSize = 11.sp, color = GreenBright, strokeWidthPx = 3f)
            }
            CartoonText(L10n.t(lang, "Изм.", "Mod."), fontSize = 11.sp, color = BlueBright, strokeWidthPx = 3f)
        }

        // Swap prompt banner if user is replacing a card
        if (swappingNewCardId != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF15803D), RoundedCornerShape(12.dp))
                    .border(2.dp, GoldBright, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CartoonText(
                    L10n.t(
                        lang,
                        "Выберите слот для «${CardCatalog.get(swappingNewCardId).shortName}»",
                        "Scegli slot per «${CardCatalog.get(swappingNewCardId).shortName}»"
                    ),
                    fontSize = 13.sp,
                    strokeWidthPx = 3.5f
                )
                IconButton(onClick = onCancelSwap, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = Color.White)
                }
            }
        }

        // 4 Deck Slots Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (slot in 0..3) {
                val active = progress.selectedDeckIndex == slot
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0xFF2563EB) else Color(0xFF1E293B))
                        .border(2.dp, if (active) GoldBright else Color(0xFF334155), RoundedCornerShape(10.dp))
                        .testTag("deck_slot_$slot")
                        .clickable { onSelectDeckSlot(slot) },
                    contentAlignment = Alignment.Center
                ) {
                    CartoonText(
                        text = "${L10n.t(lang, "Колода", "Mazzo")} ${slot + 1}",
                        fontSize = 11.sp,
                        color = if (active) GoldBright else Color(0xFFCBD5E1),
                        strokeWidthPx = 3f
                    )
                }
            }
        }

        // Active 8-Card Deck Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CartoonText(
                L10n.t(lang, "Боевая колода (8 карт)", "Mazzo Attivo (8 carte)"),
                fontSize = 16.sp,
                strokeWidthPx = 4f
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                DbmDroplet(cost = avgDbm.toInt(), size = 20.dp)
                Spacer(Modifier.width(4.dp))
                CartoonText(
                    text = String.format(Locale.US, "%.1f dBm", avgDbm),
                    fontSize = 13.sp,
                    color = DbmGlow,
                    strokeWidthPx = 3.5f
                )
            }
        }

        // 4x2 Deck Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (rowIdx in 0..1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (colIdx in 0..3) {
                        val slotIdx = rowIdx * 4 + colIdx
                        val cid = progress.activeDeck[slotIdx]
                        val def = CardCatalog.get(cid)
                        val cp = progress.cards[cid] ?: CardProgress(cid, 1, 0, true)
                        FiberCardTile(
                            card = def,
                            progress = cp,
                            isSelected = swappingNewCardId != null,
                            language = lang,
                            onClick = { onDeckSlotClick(slotIdx, cid) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Auto-build Deck Archetypes (Clash Royale Battle Decks)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF15193B), RoundedCornerShape(14.dp))
                .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CartoonText(
                text = L10n.t(lang, "Авто-сборка колоды:", "Auto-Composizione Mazzo:"),
                fontSize = 12.sp,
                color = GoldBright,
                strokeWidthPx = 3f
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DeckArchetype.entries.chunked(2).forEach { pair ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { arch ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFF1E293B))
                                    .border(1.5.dp, BlueBright, RoundedCornerShape(9.dp))
                                    .testTag("archetype_${arch.name}")
                                    .clickable { onApplyDeckArchetype(arch) },
                                contentAlignment = Alignment.Center
                            ) {
                                CartoonText(
                                    text = arch.localizedTitle(lang),
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    strokeWidthPx = 2.5f
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HeroesAndSuperpowersView(
    progress: PlayerProgress,
    onSelectPrimary: (BrigadierId) -> Unit,
    onSelectPartner: (BrigadierId?) -> Unit,
    onBuySuperpower: (BrigadierId) -> Unit,
    onUiClick: () -> Unit
) {
    val lang = progress.language
    val unlockedCount = progress.unlockedHeroes.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Combo summary card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1B4B), RoundedCornerShape(14.dp))
                .border(2.dp, GoldBright, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CartoonText(
                text = L10n.t(
                    lang,
                    "Герои ($unlockedCount/${BrigadierId.entries.size}) • Комбо суперсил",
                    "Eroi ($unlockedCount/${BrigadierId.entries.size}) • Combo Superpoteri"
                ),
                fontSize = 15.sp,
                color = GoldBright,
                strokeWidthPx = 4f
            )
            CartoonText(
                text = HeroSynergyCatalog.comboTitle(progress.selectedBrigadier, progress.partnerBrigadier, lang),
                fontSize = 13.sp,
                color = GreenBright,
                strokeWidthPx = 3f
            )
            CartoonText(
                text = L10n.t(
                    lang,
                    "Открывайте новых героев из кейсов! Напарник совмещает свою суперсилу с лидером в бою.",
                    "Sblocca nuovi eroi dalle casse! Il partner combina il suo superpotere con il leader."
                ),
                fontSize = 11.sp,
                color = Color(0xFFCBD5E1),
                maxLines = 2,
                strokeWidthPx = 2f
            )
        }

        BrigadierId.entries.forEach { hero ->
            val isHeroUnlocked = progress.unlockedHeroes.contains(hero)
            val isPrimary = progress.selectedBrigadier == hero
            val isPartner = progress.partnerBrigadier == hero
            val hasPower = progress.unlockedSuperpowers.contains(hero)
            val useEuro = hero.superpowerPriceEuro > 0
            val priceText = if (useEuro) "${hero.superpowerPriceEuro} €" else "${hero.superpowerPriceCrystals} ◆"
            val canAffordPower = if (useEuro) progress.euroBudget >= hero.superpowerPriceEuro else progress.crystals >= hero.superpowerPriceCrystals

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isHeroUnlocked) 1f else 0.72f)
                    .background(
                        Brush.horizontalGradient(
                            if (isPrimary) listOf(Color(0xFF1D4ED8), Color(0xFF1E1B4B))
                            else if (isPartner) listOf(Color(0xFF6D28D9), Color(0xFF1E1B4B))
                            else listOf(Color(0xFF1A214D), Color(0xFF0F172A))
                        ),
                        RoundedCornerShape(16.dp)
                    )
                    .border(
                        width = if (isPrimary || isPartner) 2.5.dp else 1.5.dp,
                        color = when {
                            isPrimary -> GoldBright
                            isPartner -> PurpleBright
                            else -> Color(0xFF0A0D1C)
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.dp, GoldBright, RoundedCornerShape(12.dp))
                    ) {
                        BrigadierAvatarCanvas(id = hero)
                        if (!isHeroUnlocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xAA080B18)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = GoldBright)
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        CartoonText(hero.localizedTitle(lang), fontSize = 15.sp, strokeWidthPx = 4f)
                        CartoonText("${hero.rarity.label(lang)} • ${hero.localizedBonus(lang)}", fontSize = 11.sp, color = BlueBright, strokeWidthPx = 2.5f)
                        CartoonText(
                            if (isHeroUnlocked) hero.localizedSubtitle(lang) else L10n.t(lang, "Откройте в кейсах", "Sbloccabile nelle casse"),
                            fontSize = 11.sp,
                            color = if (isHeroUnlocked) Color(0xFFCBD5E1) else GoldBright,
                            strokeWidthPx = 2f
                        )
                    }
                }

                // Superpower info + Unlock / Buy CTA
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x660A0D1C), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldBright, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            CartoonText(hero.localizedPowerName(lang), fontSize = 12.sp, color = GoldBright, strokeWidthPx = 3f)
                        }
                        CartoonText(hero.localizedPowerDesc(lang), fontSize = 10.sp, color = Color(0xFFE2E8F0), maxLines = 2, strokeWidthPx = 2f)
                    }
                    Spacer(Modifier.width(8.dp))
                    if (hasPower) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GreenBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            CartoonText(L10n.t(lang, "Активна", "Attivo"), fontSize = 11.sp, color = GreenBright, strokeWidthPx = 3f)
                        }
                    } else {
                        GlossyButton(
                            text = priceText,
                            onClick = {
                                onUiClick()
                                onBuySuperpower(hero)
                            },
                            style = if (isHeroUnlocked && canAffordPower) GlossyStyle.GREEN else GlossyStyle.GRAY,
                            enabled = isHeroUnlocked && canAffordPower,
                            height = 36.dp,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .width(84.dp)
                                .testTag("buy_power_${hero.name}")
                        )
                    }
                }

                if (isHeroUnlocked) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlossyButton(
                            text = if (isPrimary) L10n.t(lang, "Лидер ✓", "Leader ✓") else L10n.t(lang, "Сделать лидером", "Imposta Leader"),
                            onClick = { onSelectPrimary(hero) },
                            style = if (isPrimary) GlossyStyle.YELLOW else GlossyStyle.BLUE,
                            height = 38.dp,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        GlossyButton(
                            text = if (isPartner) L10n.t(lang, "Убрать пару", "Rimuovi Partner") else L10n.t(lang, "+ Напарник", "+ Partner"),
                            onClick = {
                                if (isPartner) onSelectPartner(null) else onSelectPartner(hero)
                            },
                            style = if (isPartner) GlossyStyle.RED else GlossyStyle.PURPLE,
                            enabled = !isPrimary,
                            height = 38.dp,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun CardCollectionGridView(
    progress: PlayerProgress,
    sortMode: CardSortMode,
    onCycleSort: () -> Unit,
    onCardClick: (CardId) -> Unit
) {
    val lang = progress.language
    var filterMode by remember { mutableStateOf(CardFilterMode.ALL) }
    val filteredCards = remember(progress.cards, sortMode, filterMode) {
        val base = when (filterMode) {
            CardFilterMode.ALL -> CardCatalog.allCards
            CardFilterMode.TROOPS -> CardCatalog.allCards.filter { it.type == CardType.TROOP }
            CardFilterMode.SPELLS -> CardCatalog.allCards.filter { it.type == CardType.SPELL }
            CardFilterMode.HEROES -> CardCatalog.allCards.filter { it.linkedHero != null || it.id in setOf(CardId.VADIK_THUNDER_RIDER, CardId.ROMA_DEATH_SPLICER, CardId.VADIK_CRIMSON_PANDA, CardId.LESHA_PINK_PHANTOM, CardId.RICK_MORTY) }
            CardFilterMode.TACTICAL -> CardCatalog.allCards.filter { it.type == CardType.BUILDING }
        }
        when (sortMode) {
            CardSortMode.LEVEL -> base.sortedByDescending {
                val cp = progress.cards[it.id]
                if (cp?.unlocked == true) cp.level else -1
            }
            CardSortMode.DBM -> base.sortedBy { it.costDbm }
            CardSortMode.RARITY -> base.sortedByDescending { it.rarity.ordinal }
        }
    }
    val unlockedCount = progress.cards.values.count { it.unlocked }

    val rows = filteredCards.chunked(4)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    CartoonText(L10n.t(lang, "Коллекция карт", "Collezione Carte"), fontSize = 17.sp, strokeWidthPx = 4.5f)
                    CartoonText(
                        "${L10n.t(lang, "Открыто", "Sbloccate")}: $unlockedCount/${CardCatalog.allCards.size}",
                        fontSize = 12.sp,
                        color = Color(0xFFCBD5E1),
                        strokeWidthPx = 3f
                    )
                }
                GlossyButton(
                    text = sortMode.localizedTitle(lang),
                    onClick = onCycleSort,
                    style = GlossyStyle.BLUE,
                    height = 36.dp,
                    fontSize = 12.sp,
                    modifier = Modifier.width(136.dp)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CardFilterMode.entries.forEach { mode ->
                    val sel = filterMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) Color(0xFF2563EB) else Color(0xFF1E293B))
                            .border(1.5.dp, if (sel) GoldBright else Color(0xFF334155), RoundedCornerShape(9.dp))
                            .clickable { filterMode = mode },
                        contentAlignment = Alignment.Center
                    ) {
                        CartoonText(
                            text = mode.localizedTitle(lang),
                            fontSize = 10.sp,
                            color = if (sel) Color.White else Color(0xFFCBD5E1),
                            strokeWidthPx = 2.5f
                        )
                    }
                }
            }
        }

        items(rows, key = { row -> row.first().id.name }) { rowCards ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowCards.forEach { def ->
                    val cp = progress.cards[def.id] ?: CardProgress(def.id, 1, 0, false)
                    FiberCardTile(
                        card = def,
                        progress = cp,
                        language = lang,
                        onClick = { onCardClick(def.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(4 - rowCards.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CardDetailDialog(
    card: CardDefinition,
    cardProgress: CardProgress,
    language: AppLanguage,
    euroBudget: Int,
    inDeck: Boolean,
    onUpgrade: () -> Unit,
    onPutInDeck: () -> Unit,
    onDismiss: () -> Unit
) {
    val req = cardProgress.requiredShardsForNext()
    val cost = cardProgress.upgradeCostEuro()
    val canUpgrade = cardProgress.canUpgrade(euroBudget)

    ModalContainer(title = card.localizedName(language), onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(94.dp, 114.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.5.dp, GoldBright, RoundedCornerShape(12.dp))
                ) {
                    CardArtworkCanvas(cardId = card.id)
                    DbmDroplet(
                        cost = card.costDbm,
                        size = 26.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CartoonText("${card.rarity.label(language)} • ${card.type.label(language)}", fontSize = 12.sp, color = GoldBright, strokeWidthPx = 3f)
                    if (card.localizedArchetype(language).isNotBlank()) {
                        CartoonText(
                            text = "${L10n.t(language, "Архетип CR", "Archetipo CR")}: ${card.localizedArchetype(language)}",
                            fontSize = 11.sp,
                            color = Color(0xFF38BDF8),
                            strokeWidthPx = 2.5f
                        )
                    }
                    CartoonText(
                        if (cardProgress.unlocked) "${L10n.t(language, "Уровень", "Livello")}: ${cardProgress.level}"
                        else L10n.t(language, "Откройте в кейсах", "Trovala nelle casse"),
                        fontSize = 14.sp,
                        strokeWidthPx = 4f
                    )
                    CartoonText("${L10n.t(language, "Цели", "Bersagli")}: ${card.targetRule.label(language)}", fontSize = 11.sp, color = Color(0xFFCBD5E1), strokeWidthPx = 2.5f)
                    if (req > 0 && cardProgress.unlocked) {
                        CartoonText("${L10n.t(language, "Карточки", "Carte")}: ${cardProgress.shards}/$req", fontSize = 11.sp, color = GreenBright, strokeWidthPx = 3f)
                    }
                }
            }

            card.linkedHero?.let { hero ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E1B4B), RoundedCornerShape(10.dp))
                        .border(1.5.dp, GoldBright, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    CartoonText(
                        text = L10n.t(
                            language,
                            "Связь с героем «${hero.localizedTitle(language)}»: +12% HP и урона в бою!",
                            "Sinergia Eroe «${hero.localizedTitle(language)}»: +12% HP e Danno!"
                        ),
                        fontSize = 11.sp,
                        color = GoldBright,
                        maxLines = 2,
                        strokeWidthPx = 2.5f
                    )
                }
            }

            CartoonText(
                text = card.localizedDesc(language),
                fontSize = 12.sp,
                color = Color(0xFFE2E8F0),
                maxLines = 4,
                strokeWidthPx = 2f
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1428), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                if (card.baseHp > 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CartoonText(L10n.t(language, "Здоровье", "Salute"), fontSize = 10.sp, color = Color(0xFF94A3B8), strokeWidthPx = 2f)
                        CartoonText("${card.scaledHp(cardProgress.level)}", fontSize = 16.sp, color = GreenBright, strokeWidthPx = 3.5f)
                    }
                }
                if (card.baseDamage > 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CartoonText(L10n.t(language, "Урон", "Danno"), fontSize = 10.sp, color = Color(0xFF94A3B8), strokeWidthPx = 2f)
                        CartoonText("${card.scaledDamage(cardProgress.level)}", fontSize = 16.sp, color = GoldBright, strokeWidthPx = 3.5f)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CartoonText(L10n.t(language, "Стоимость", "Costo"), fontSize = 10.sp, color = Color(0xFF94A3B8), strokeWidthPx = 2f)
                    CartoonText("${card.costDbm} dBm", fontSize = 16.sp, color = DbmGlow, strokeWidthPx = 3.5f)
                }
            }

            if (cardProgress.unlocked) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (req > 0) {
                        GlossyButton(
                            text = "${L10n.t(language, "Улучшить", "Potenzia")} (${formatSpacedNumber(cost)} €)",
                            onClick = onUpgrade,
                            style = if (canUpgrade) GlossyStyle.GREEN else GlossyStyle.GRAY,
                            enabled = canUpgrade,
                            fontSize = 12.sp,
                            height = 46.dp,
                            modifier = Modifier.weight(1.25f)
                        )
                    }
                    if (!inDeck) {
                        GlossyButton(
                            text = L10n.t(language, "В состав", "Nel mazzo"),
                            onClick = onPutInDeck,
                            style = GlossyStyle.BLUE,
                            fontSize = 13.sp,
                            height = 46.dp,
                            leadingContent = { Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = Color.White) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
