// Portable catalog adapter. Place under Assets/Scripts/Migration if needed.
// It does not replace the target project's card classes, scenes or saved games.
using System;
using System.Collections.Generic;
using UnityEngine;

namespace FiberClash.LegacyMigration
{
    [Serializable]
    public sealed class LegacyCard
    {
        public bool isFlying;
        public bool canJumpTrench;
        public bool canDeployAnywhere;
        public float splashRadius;
        public float stunDurationSec;
        public float knockbackUnits;
        public int spawnCount;
        public float lifetimeSec;
        public float dbmBoostFactor;
        public float chargeMultiplier;
        public int baseShieldHp;
        public string deathSpawnId;
        public int deathSpawnCount;
        public int deathExplosionDamage;
        public float deathExplosionRadius;
        public string periodicSpawnId;
        public float periodicSpawnIntervalSec;
        public string clashArchetypeRu;
        public string clashArchetypeIt;
        public string linkedHero;
        public bool isBiological;
        public string id;
        public string name;
        public string nameIt;
        public string shortName;
        public int costDbm;
        public string rarity;
        public string type;
        public string targetRule;
        public int baseHp;
        public int baseDamage;
        public float attackSpeedSec;
        public float speedUnitsPerSec;
        public float rangeUnits;
        public string roleTag;
        public string description;
        public string descriptionIt;
        public string DisplayName(bool italian) => italian ? nameIt : name;
        public int ScaledHp(int level) => baseHp <= 0 ? 0 : (int)(baseHp * Mathf.Pow(1.09f, Mathf.Max(0, level - 1)));
        public int ScaledDamage(int level) => baseDamage <= 0 ? 0 : (int)(baseDamage * Mathf.Pow(1.09f, Mathf.Max(0, level - 1)));
    }
    [Serializable]
    public sealed class LegacyPrices
    {
        public int COMMON, RARE, EPIC, LEGENDARY;
    }
    [Serializable]
    public sealed class LegacyOffer
    {
        public string id, titleRu, titleIt, tint, glyph;
        public int price;
    }
    [Serializable]
    public sealed class LegacySource
    {
        public string branch, gameModelsBlob, extendedCatalogBlob, marketBlob;
    }
    [Serializable]
    public sealed class LegacyCatalog
    {
        public int schemaVersion;
        public LegacySource source;
        public float levelScale;
        public string[] starterDeck, starterUnlocked;
        public LegacyPrices cardPrices;
        public LegacyOffer[] premiumSkins, mods, emotes;
        public LegacyCard[] cards;

        public static LegacyCatalog Read(TextAsset asset)
        {
            if (asset == null) throw new ArgumentNullException(nameof(asset));
            return Read(asset.text);
        }
        public static LegacyCatalog Read(string json)
        {
            var result = JsonUtility.FromJson<LegacyCatalog>(json);
            if (result == null) throw new FormatException("Invalid catalog JSON.");
            result.Validate();
            return result;
        }
        public Dictionary<string, LegacyCard> BuildIndex()
        {
            var index = new Dictionary<string, LegacyCard>(StringComparer.Ordinal);
            foreach (var card in cards)
            {
                if (card == null || string.IsNullOrWhiteSpace(card.id) || index.ContainsKey(card.id))
                    throw new FormatException("Missing or duplicate card ID.");
                index.Add(card.id, card);
            }
            return index;
        }
        public void Validate()
        {
            if (schemaVersion != 1 || cards == null || cards.Length != 126)
                throw new FormatException("Expected version 1 and all 126 original cards.");
            var index = BuildIndex();
            foreach (var card in cards)
            {
                if (card.costDbm < 0 || card.baseHp < 0 || card.baseDamage < 0 ||
                    card.spawnCount < 1 || string.IsNullOrWhiteSpace(card.type))
                    throw new FormatException("Invalid card stats: " + card.id);
                if (!string.IsNullOrEmpty(card.deathSpawnId) && !index.ContainsKey(card.deathSpawnId))
                    throw new FormatException("Unknown death spawn: " + card.id);
                if (!string.IsNullOrEmpty(card.periodicSpawnId) && !index.ContainsKey(card.periodicSpawnId))
                    throw new FormatException("Unknown periodic spawn: " + card.id);
            }
            if (starterDeck == null || starterDeck.Length != 8 || starterUnlocked == null)
                throw new FormatException("Invalid starter deck or unlock list.");
            foreach (var id in starterDeck)
                if (!index.ContainsKey(id)) throw new FormatException("Unknown deck card: " + id);
            foreach (var id in starterUnlocked)
                if (!index.ContainsKey(id)) throw new FormatException("Unknown unlocked card: " + id);
            if (cardPrices == null || premiumSkins == null || mods == null || emotes == null)
                throw new FormatException("Market metadata missing.");
        }
    }
}
