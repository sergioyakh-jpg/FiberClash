package com.example.model

enum class PremiumSkin(val price: Int, val titleRu: String, val titleIt: String, val tint: Long) {
    GOLD(35, "Золотая", "Oro", 0xFFFFCF61),
    STORM(55, "Шторм", "Tempesta", 0xFF52DFFF),
    VOID(75, "Пустота", "Vuoto", 0xFFCC83FF);
    fun title(lang: AppLanguage) = if (lang == AppLanguage.IT) titleIt else titleRu
}
enum class CardMod(val price: Int, val titleRu: String, val titleIt: String) {
    ARMOR(450, "Броня +12% HP", "Corazza +12% HP"),
    TURBO(450, "Турбо +10% скорости", "Turbo +10% velocità"),
    POWER(650, "Усилитель +8% урона", "Amplificatore +8% danni");
    fun title(lang: AppLanguage) = if (lang == AppLanguage.IT) titleIt else titleRu
}
enum class BattleEmote(val glyph: String, val ru: String, val it: String, val price: Int) {
    GG("🤝", "Хороший бой!", "Bella partita!", 0),
    LAUGH("😂", "Ха-ха!", "Ah ah!", 0),
    BRUCE("🐶", "Гав!", "Bau!", 0),
    NO_SIGNAL("📡", "Нет сигнала!", "Nessun segnale!", 15),
    SPLICE("⚡", "Сварка готова!", "Giunzione pronta!", 15),
    PORTAL("🌀", "Портал открыт!", "Portale aperto!", 20),
    PINK("💨", "Пшшш!", "Prrrt!", 20),
    VICTORY("🏆", "Победа!", "Vittoria!", 25);
    fun title(lang: AppLanguage) = if (lang == AppLanguage.IT) it else ru
}
data class MarketResult(val progress: PlayerProgress, val ok: Boolean, val reason: String)
object Market {
    fun cardPrice(id: CardId): Int = when (CardCatalog.get(id).rarity) {
        CardRarity.COMMON -> 80
        CardRarity.RARE -> 180
        CardRarity.EPIC -> 400
        CardRarity.LEGENDARY -> 900
    }
    private fun fail(p: PlayerProgress, ru: String, it: String) = MarketResult(p,false,L10n.t(p.language,ru,it))
    private fun ok(p: PlayerProgress) = MarketResult(p,true,L10n.t(p.language,"Готово!","Fatto!"))
    private fun funds(p: PlayerProgress) = fail(p,"Недостаточно игровой валюты","Valuta di gioco insufficiente")
    fun buyCard(p: PlayerProgress,id: CardId): MarketResult {
        val cp=p.cards[id] ?: return fail(p,"Карта не найдена","Carta non trovata")
        val price=cardPrice(id)
        if(p.euroBudget<price) return funds(p)
        if(cp.unlocked && cp.shards>Int.MAX_VALUE-5) return fail(p,"Лимит осколков","Limite frammenti")
        return ok(p.copy(euroBudget=p.euroBudget-price,cards=p.cards+(id to cp.copy(unlocked=true,shards=cp.shards+if(cp.unlocked)5 else 0))))
    }
    fun buySkin(p: PlayerProgress,id: CardId,skin: PremiumSkin): MarketResult {
        val cp=p.cards[id]?.takeIf{it.unlocked} ?: return fail(p,"Сначала открой карту","Sblocca prima la carta")
        if(skin in cp.ownedSkins) return ok(p.copy(cards=p.cards+(id to cp.copy(activeSkin=skin))))
        if(p.crystals<skin.price) return funds(p)
        return ok(p.copy(crystals=p.crystals-skin.price,cards=p.cards+(id to cp.copy(ownedSkins=cp.ownedSkins+skin,activeSkin=skin))))
    }
    fun clearSkin(p: PlayerProgress,id: CardId): MarketResult {
        val cp=p.cards[id] ?: return fail(p,"Карта не найдена","Carta non trovata")
        return ok(p.copy(cards=p.cards+(id to cp.copy(activeSkin=null))))
    }
    fun buyMod(p: PlayerProgress,id: CardId,mod: CardMod): MarketResult {
        val cp=p.cards[id]?.takeIf{it.unlocked} ?: return fail(p,"Сначала открой карту","Sblocca prima la carta")
        if(CardCatalog.get(id).type!=CardType.TROOP) return fail(p,"Только боевые юниты","Solo truppe")
        if(mod in cp.ownedMods) return ok(p.copy(cards=p.cards+(id to cp.copy(activeMod=mod))))
        if(p.euroBudget<mod.price) return funds(p)
        return ok(p.copy(euroBudget=p.euroBudget-mod.price,cards=p.cards+(id to cp.copy(ownedMods=cp.ownedMods+mod,activeMod=mod))))
    }
    fun clearMod(p: PlayerProgress,id: CardId): MarketResult {
        val cp=p.cards[id] ?: return fail(p,"Карта не найдена","Carta non trovata")
        return ok(p.copy(cards=p.cards+(id to cp.copy(activeMod=null))))
    }
    fun exchange(p: PlayerProgress,from: CardId,to: CardId): MarketResult {
        if(from==to || CardCatalog.get(from).rarity!=CardCatalog.get(to).rarity)
            return fail(p,"Выбери другую карту той же редкости","Scegli una carta diversa della stessa rarità")
        val a=p.cards[from] ?: return fail(p,"Карта не найдена","Carta non trovata")
        val b=p.cards[to] ?: return fail(p,"Карта не найдена","Carta non trovata")
        if(!a.unlocked || a.shards<10) return fail(p,"Нужно 10 осколков","Servono 10 frammenti")
        if(b.shards>Int.MAX_VALUE-5) return fail(p,"Лимит осколков","Limite frammenti")
        return ok(p.copy(cards=p.cards+(from to a.copy(shards=a.shards-10))+(to to b.copy(unlocked=true,shards=b.shards+if(b.unlocked)5 else 4))))
    }
    fun buyEmote(p: PlayerProgress,emote: BattleEmote): MarketResult {
        if(emote.price==0 || emote in p.ownedEmotes) return ok(p)
        if(p.crystals<emote.price) return funds(p)
        return ok(p.copy(crystals=p.crystals-emote.price,ownedEmotes=p.ownedEmotes+emote))
    }
}
