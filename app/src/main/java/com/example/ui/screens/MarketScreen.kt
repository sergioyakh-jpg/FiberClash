package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.art.CardArtworkCanvas
import com.example.ui.components.CartoonText

private enum class MarketTab { CARDS, PREMIUM, MODS, EXCHANGE, EMOTES }

@Composable
fun MarketScreen(progress: PlayerProgress, onAction: ((PlayerProgress) -> MarketResult) -> Unit, onUpgrade: (CardId) -> Unit) {
    val lang=progress.language
    var tab by remember { mutableStateOf(MarketTab.CARDS) }
    var query by remember { mutableStateOf("") }
    var selection by remember { mutableStateOf(CardId.RICK_MORTY) }
    var source by remember { mutableStateOf<CardId?>(null) }
    val card=CardCatalog.get(selection)
    val cp=progress.cards[selection]
    val accent=Color(0xFF6DDAFF)
    fun title(t: MarketTab)=when(t) {
        MarketTab.CARDS->L10n.t(lang,"Карты","Carte")
        MarketTab.PREMIUM->"Premium"
        MarketTab.MODS->L10n.t(lang,"Моды","Mod")
        MarketTab.EXCHANGE->L10n.t(lang,"Обмен","Scambio")
        MarketTab.EMOTES->L10n.t(lang,"Эмоции","Emote")
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF091525)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        CartoonText("FIBER MARKET",fontSize=24.sp,color=accent,strokeWidthPx=4f)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text("€ ${progress.euroBudget}",color=Color(0xFFFFCF61))
            Text("◆ ${progress.crystals}",color=accent)
        }
        Text(L10n.t(lang,"Только игровая валюта • без реальных платежей","Solo valuta di gioco • nessun pagamento reale"),color=Color(0xFFAAC2D4),fontSize=11.sp)
        ScrollableTabRow(selectedTabIndex=tab.ordinal,edgePadding=0.dp,containerColor=Color(0xFF132437)) {
            MarketTab.entries.forEach { t -> Tab(selected=t==tab,onClick={tab=t},text={Text(title(t),maxLines=1)}) }
        }
        if(tab!=MarketTab.EMOTES) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF223B51),Color(0xFF132437)))).padding(9.dp),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(76.dp,90.dp).clip(RoundedCornerShape(9.dp)).border(2.dp,cp?.activeSkin?.let{Color(it.tint)}?:accent,RoundedCornerShape(9.dp))) { CardArtworkCanvas(selection) }
                Column(Modifier.weight(1f).padding(start=12.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Text(card.localizedName(lang),color=Color.White,fontSize=15.sp)
                    Text("${card.rarity.name} • ${card.costDbm} dBm",color=accent,fontSize=11.sp)
                    Text(if(cp?.unlocked==true) "Lv ${cp.level} • ${cp.shards} ◆" else L10n.t(lang,"Не открыта","Bloccata"),color=Color(0xFFAAC2D4),fontSize=12.sp)
                }
            }
        }
        when(tab) {
            MarketTab.CARDS -> {
                Button(onClick={onAction{Market.buyCard(it,selection)}},enabled=progress.euroBudget>=Market.cardPrice(selection),modifier=Modifier.fillMaxWidth()) {
                    Text(L10n.t(lang,if(cp?.unlocked==true)"Купить 5 осколков" else "Открыть карту",if(cp?.unlocked==true)"Compra 5 frammenti" else "Sblocca carta")+" • € ${Market.cardPrice(selection)}")
                }
                OutlinedButton(onClick={onUpgrade(selection)},enabled=cp?.canUpgrade(progress.euroBudget)==true,modifier=Modifier.fillMaxWidth()) {
                    Text(L10n.t(lang,"Повысить уровень","Potenzia")+" • € ${cp?.upgradeCostEuro()?:0}")
                }
            }
            MarketTab.PREMIUM -> {
                PremiumSkin.entries.forEach { skin ->
                    val owned=skin in (cp?.ownedSkins?:emptySet())
                    OutlinedButton(onClick={onAction{Market.buySkin(it,selection,skin)}},enabled=cp?.unlocked==true&&(owned||progress.crystals>=skin.price),modifier=Modifier.fillMaxWidth()) {
                        Text("✦ "+skin.title(lang)+" • "+if(cp?.activeSkin==skin)L10n.t(lang,"Активна","Attiva") else if(owned)L10n.t(lang,"Надеть","Equipaggia") else "◆ ${skin.price}",color=Color(skin.tint))
                    }
                }
                TextButton(onClick={onAction{Market.clearSkin(it,selection)}}){Text(L10n.t(lang,"Обычная версия","Versione base"))}
            }
            MarketTab.MODS -> {
                Text(L10n.t(lang,"Один активный мод. Бонусы только в одиночных миссиях.","Una mod attiva. Bonus solo nelle missioni in solitaria."),fontSize=11.sp,color=accent)
                CardMod.entries.forEach { mod ->
                    val owned=mod in (cp?.ownedMods?:emptySet())
                    OutlinedButton(onClick={onAction{Market.buyMod(it,selection,mod)}},enabled=cp?.unlocked==true&&card.type==CardType.TROOP&&(owned||progress.euroBudget>=mod.price),modifier=Modifier.fillMaxWidth()) {
                        Text(mod.title(lang)+" • "+if(cp?.activeMod==mod)L10n.t(lang,"Активен","Attiva") else if(owned)L10n.t(lang,"Надеть","Equipaggia") else "€ ${mod.price}")
                    }
                }
                TextButton(onClick={onAction{Market.clearMod(it,selection)}}){Text(L10n.t(lang,"Снять мод","Rimuovi mod"))}
            }
            MarketTab.EXCHANGE -> {
                Text(L10n.t(lang,"Обмен с магазином: 10 осколков на 5 той же редкости (4 и открытие новой карты).","Scambio con il negozio: 10 frammenti per 5 della stessa rarità (4 e sblocco se nuova)."),fontSize=12.sp,color=accent)
                Text(L10n.t(lang,"Отдать: ","Dai: ")+(source?.let{CardCatalog.get(it).localizedName(lang)}?:"—"),color=Color.White)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick={source=selection},enabled=cp?.unlocked==true&&(cp.shards>=10)){Text(L10n.t(lang,"Отдать эту","Dai questa"))}
                    Button(onClick={source?.let{from->onAction{Market.exchange(it,from,selection)}}},enabled=source!=null&&source!=selection&&source?.let{CardCatalog.get(it).rarity==card.rarity&& (progress.cards[it]?.shards?:0)>=10}==true){Text(L10n.t(lang,"Обменять","Scambia"))}
                }
            }
            MarketTab.EMOTES -> Unit
        }
        if(tab==MarketTab.EMOTES) {
            LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                items(BattleEmote.entries,key={it.name}) { emote ->
                    val owned=emote.price==0||emote in progress.ownedEmotes
                    Row(Modifier.fillMaxWidth().background(Color(0xFF132437),RoundedCornerShape(10.dp)).padding(10.dp),verticalAlignment=Alignment.CenterVertically) {
                        Text(emote.glyph,fontSize=30.sp)
                        Text(emote.title(lang),modifier=Modifier.weight(1f).padding(horizontal=10.dp),color=Color.White)
                        Button(onClick={onAction{Market.buyEmote(it,emote)}},enabled=!owned&&progress.crystals>=emote.price) { Text(if(owned)L10n.t(lang,"Есть","Tua") else "◆ ${emote.price}") }
                    }
                }
            }
        } else {
            OutlinedTextField(value=query,onValueChange={query=it},singleLine=true,label={Text(L10n.t(lang,"Найти карту","Cerca carta"))},modifier=Modifier.fillMaxWidth())
            val visible=remember(query,lang){CardCatalog.allCards.filter{it.localizedName(lang).contains(query,true)||it.shortName.contains(query,true)}.sortedByDescending{it.id==CardId.RICK_MORTY}}
            LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                items(visible,key={it.id.name}) { item ->
                    val itemProgress=progress.cards[item.id]
                    TextButton(onClick={selection=item.id},modifier=Modifier.fillMaxWidth().background(if(selection==item.id)Color(0xFF234A64)else Color(0xFF132437),RoundedCornerShape(10.dp))) {
                        Box(Modifier.size(38.dp,46.dp).clip(RoundedCornerShape(5.dp))) { CardArtworkCanvas(item.id) }
                        Column(Modifier.weight(1f).padding(start=9.dp)) {
                            Text(item.localizedName(lang),color=Color.White,fontSize=13.sp)
                            Text("${item.rarity.name} • € ${Market.cardPrice(item.id)}",fontSize=10.sp,color=accent)
                        }
                        Text(if(itemProgress?.unlocked==true)"◆ ${itemProgress.shards}"else "🔒")
                    }
                }
            }
        }
    }
}
