using System;
using System.Collections.Generic;
using System.Linq;
using UnityEngine;

namespace FiberClash.Native
{
    [Serializable] public sealed class CardData
    {
        public string id,name,nameIt,shortName,rarity,type,targetRule,roleTag,description,descriptionIt;
        public string deathSpawnId,periodicSpawnId,clashArchetypeRu,clashArchetypeIt,linkedHero;
        public bool isFlying,canJumpTrench,canDeployAnywhere,isBiological;
        public int costDbm,baseHp,baseDamage,spawnCount,baseShieldHp,deathSpawnCount,deathExplosionDamage;
        public float attackSpeedSec,speedUnitsPerSec,rangeUnits,splashRadius,stunDurationSec,knockbackUnits,lifetimeSec,
            dbmBoostFactor,chargeMultiplier,deathExplosionRadius,periodicSpawnIntervalSec;
        public string Title(bool it) => it ? nameIt : name;
        public string Desc(bool it) => it ? descriptionIt : description;
        public bool Spell => type == "SPELL";
        public bool Building => type == "BUILDING";
        public int Scale(int value,int level) => Mathf.FloorToInt(value*Mathf.Pow(1.09f,Mathf.Clamp(level,1,14)-1));
    }
    [Serializable] public sealed class OfferData { public string id,titleRu,titleIt,glyph,tint; public int price; }
    [Serializable] public sealed class Prices { public int COMMON,RARE,EPIC,LEGENDARY; }
    [Serializable] public sealed class CatalogData
    {
        public int schemaVersion;
        public string[] starterDeck,starterUnlocked;
        public CardData[] cards;
        public Prices cardPrices;
        public OfferData[] premiumSkins,mods,emotes;
    }
    public sealed class Catalog
    {
        public readonly CatalogData Data;
        public readonly Dictionary<string,CardData> ById;
        public Catalog()
        {
            var asset=Resources.Load<TextAsset>("FiberClash/Catalog");
            if(asset==null) throw new InvalidOperationException("FiberClash/Catalog.json missing");
            Data=JsonUtility.FromJson<CatalogData>(asset.text);
            if(Data==null||Data.cards==null||Data.cards.Length!=126)throw new FormatException("Original 126-card catalog missing");
            ById=Data.cards.ToDictionary(c=>c.id,StringComparer.Ordinal);
            var portal=JsonUtility.FromJson<CardData>(JsonUtility.ToJson(ById["RICK_MORTY"]));
            portal.id="PORTAL_DUO";portal.name="Вадик и Лёша — Портальный дуэт";portal.nameIt="Vadik e Lesha — Duo del portale";
            portal.shortName="Portal Duo";portal.description="Вадик, Лёша и Брюс. Портальные залпы и призыв стаи Брюсов.";
            portal.descriptionIt="Vadik, Lesha e Bruce. Raffiche portali ed evocazione di Bruce.";
            Data.cards=Data.cards.Concat(new[]{portal}).ToArray();ById.Add(portal.id,portal);
        }
        public int Price(CardData c)=> c.rarity=="LEGENDARY"?Data.cardPrices.LEGENDARY:c.rarity=="EPIC"?Data.cardPrices.EPIC:c.rarity=="RARE"?Data.cardPrices.RARE:Data.cardPrices.COMMON;
        public Texture2D Art(string id)
        {
            var custom=Resources.Load<Texture2D>("FiberClash/CustomArt/"+id);if(custom!=null)return custom;
            var hero=Resources.Load<Texture2D>("HeroCards/"+id);
            return hero!=null?hero:Resources.Load<Texture2D>("FiberClash/Cards/"+id);
        }
    }
    [Serializable] public sealed class OwnedCard
    {
        public string id;public int level=1,shards;public bool unlocked;
        public string skin="",mod="";
        public List<string> skins=new List<string>(),mods=new List<string>();
    }
    [Serializable] public sealed class SaveData
    {
        public int schema=1,euros=1200,crystals=80,trophies,wins,losses,mission;
        public string playerName="Fiber Master";
        public bool italian,music=true,sound=true;
        public List<OwnedCard> cards=new List<OwnedCard>();
        public List<string> deck=new List<string>(),emotes=new List<string>();
    }
    public sealed class Progress
    {
        const string Key="FiberClash.Native.Progress.v1";
        public readonly Catalog Catalog;
        public SaveData Data {get;private set;}
        readonly Dictionary<string,OwnedCard> owned=new Dictionary<string,OwnedCard>();
        readonly bool transient;
        public Progress(Catalog catalog,bool transient=false)
        {
            Catalog=catalog;this.transient=transient;
            if(!transient){try{Data=JsonUtility.FromJson<SaveData>(PlayerPrefs.GetString(Key,""));}catch(Exception){Data=null;}}
            if(Data==null||Data.schema!=1)Data=new SaveData();
            if(Data.cards==null)Data.cards=new List<OwnedCard>();
            if(Data.deck==null)Data.deck=new List<string>();
            if(Data.emotes==null)Data.emotes=new List<string>();
            foreach(var o in Data.cards.Where(x=>x!=null&&catalog.ById.ContainsKey(x.id)))
                if(!owned.ContainsKey(o.id)){o.level=Mathf.Clamp(o.level,1,14);o.shards=Mathf.Clamp(o.shards,0,1000000);o.skins=o.skins??new List<string>();o.mods=o.mods??new List<string>();owned.Add(o.id,o);}
            var initial=new HashSet<string>(catalog.Data.starterUnlocked);
            initial.Add("PORTAL_DUO");
            foreach(var c in catalog.Data.cards)if(!owned.ContainsKey(c.id))owned[c.id]=new OwnedCard{id=c.id,unlocked=initial.Contains(c.id)};
            Data.cards=owned.Values.ToList();
            Data.deck=Data.deck.Where(x=>owned.ContainsKey(x)&&owned[x].unlocked).Distinct().Take(8).ToList();
            foreach(var id in catalog.Data.starterDeck)if(Data.deck.Count<8&&!Data.deck.Contains(id)){owned[id].unlocked=true;Data.deck.Add(id);}
            foreach(var e in catalog.Data.emotes)if(e.price==0&&!Data.emotes.Contains(e.id))Data.emotes.Add(e.id);
            Data.euros=Mathf.Clamp(Data.euros,0,100000000);Data.crystals=Mathf.Clamp(Data.crystals,0,100000000);Save();
        }
        public OwnedCard Get(string id)=>owned[id];
        public void Save(){if(transient)return;PlayerPrefs.SetString(Key,JsonUtility.ToJson(Data));PlayerPrefs.Save();}
        public bool Purchase(string id)
        {
            var p=Get(id);int price=Catalog.Price(Catalog.ById[id]);
            if(Data.euros<price)return false;Data.euros-=price;if(p.unlocked)p.shards=Math.Min(1000000,p.shards+5);else p.unlocked=true;Save();return true;
        }
        public bool Upgrade(string id)
        {
            var p=Get(id);int shards=p.level*5,price=p.level*100;
            if(!p.unlocked||p.level>=14||p.shards<shards||Data.euros<price)return false;
            p.shards-=shards;Data.euros-=price;p.level++;Save();return true;
        }
        public bool Replace(int slot,string id)
        {
            if(slot<0||slot>=8||!Get(id).unlocked||Data.deck.Contains(id))return false;
            Data.deck[slot]=id;Save();return true;
        }
        public bool Cosmetic(string id,OfferData offer,bool skin)
        {
            var p=Get(id);if(!p.unlocked)return false;var list=skin?p.skins:p.mods;
            if(!list.Contains(offer.id)){
                if(skin){if(Data.crystals<offer.price)return false;Data.crystals-=offer.price;}
                else {if(Data.euros<offer.price)return false;Data.euros-=offer.price;}
                list.Add(offer.id);
            }
            if(skin)p.skin=p.skin==offer.id?"":offer.id;else p.mod=p.mod==offer.id?"":offer.id;
            Save();return true;
        }
        public bool BuyEmote(OfferData offer)
        {
            if(Data.emotes.Contains(offer.id)||Data.crystals<offer.price)return false;
            Data.crystals-=offer.price;Data.emotes.Add(offer.id);Save();return true;
        }
        public bool Exchange(string from,string to)
        {
            if(from==to||!owned.ContainsKey(from)||!owned.ContainsKey(to)||Catalog.ById[from].rarity!=Catalog.ById[to].rarity)return false;
            var a=Get(from);var b=Get(to);if(!a.unlocked||a.shards<10)return false;
            a.shards-=10;if(b.unlocked)b.shards=Math.Min(1000000,b.shards+5);else{b.unlocked=true;b.shards+=4;}Save();return true;
        }
        public void Finish(int winner,bool campaign)
        {
            if(winner==0){Data.wins++;Data.euros+=180;Data.crystals+=3;Data.trophies+=25;if(campaign)Data.mission++;}
            else if(winner==1){Data.losses++;Data.euros+=45;Data.trophies=Mathf.Max(0,Data.trophies-12);}
            else Data.euros+=80;
            Save();
        }
    }
}