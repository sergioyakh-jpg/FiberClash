package com.example

import com.example.model.CardCatalog
import com.example.model.CardId
import com.example.model.CardRarity
import com.example.model.CardType
import com.example.model.TargetRule
import com.example.model.defaultCardProgress
import org.junit.Assert.*
import org.junit.Test

class NextGenHeroCatalogTest {
    private val heroes = listOf(CardId.VADIK_THUNDER_RIDER, CardId.ROMA_DEATH_SPLICER, CardId.VADIK_CRIMSON_PANDA, CardId.LESHA_PINK_PHANTOM)

    @Test fun catalogCoversAllCardIdsExactlyOnce() {
        val ids = CardCatalog.allCards.map { it.id }
        assertEquals(CardId.entries.toSet(), ids.toSet())
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun newHeroesAreAvailableAndPlayable() {
        val progress = defaultCardProgress()
        heroes.forEach {
            val card = CardCatalog.get(it)
            assertEquals(CardRarity.LEGENDARY, card.rarity)
            assertEquals(CardType.TROOP, card.type)
            assertTrue(card.baseHp > 0 && card.baseDamage > 0 && card.costDbm in 1..10)
            assertTrue(progress.getValue(it).unlocked)
        }
    }

    @Test fun signatureAbilitiesHaveCorrectData() {
        assertTrue(CardCatalog.get(CardId.VADIK_THUNDER_RIDER).canJumpTrench)
        assertTrue(CardCatalog.get(CardId.ROMA_DEATH_SPLICER).splashRadius >= 3f)
        assertEquals(TargetRule.BUILDINGS_ONLY, CardCatalog.get(CardId.VADIK_CRIMSON_PANDA).targetRule)
        assertEquals(CardId.VADIK_THUNDER_RIDER, CardCatalog.get(CardId.VADIK_CRIMSON_PANDA).deathSpawnId)
        assertTrue(CardCatalog.get(CardId.LESHA_PINK_PHANTOM).deathExplosionDamage > 0)
    }
}
