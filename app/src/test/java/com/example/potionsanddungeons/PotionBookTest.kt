package com.example.potionsanddungeons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PotionBookTest {
    @Test fun everyEntryAppearsInTheIndexAndExactlyOneBookmark() {
        val sections = BookRibbon.entries.filter { it != BookRibbon.INDEX }
        assertTrue(sections.all { section -> CardId.entries.any(section::includes) })
        for (card in CardId.entries) {
            assertTrue(BookRibbon.INDEX.includes(card))
            assertEquals(card.name, 1, sections.count { it.includes(card) })
        }
    }

    @Test fun playableCardsKeepTheirOwnBookmark() {
        assertTrue(BookRibbon.IN_HAND.includes(CardId.ATTACK))
        assertTrue(BookRibbon.EXPANSION.includes(CardId.TELEPORT))
        assertTrue(BookRibbon.BASE.includes(CardId.SPEED))
    }
}
