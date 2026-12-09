package com.example.potionsanddungeons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopMatchFinaleTest {
    @Test
    fun resultDistinguishesSurvivorDrawAndBothDuelOutcomes() {
        val first = Player("Мира", Cell(0, 0))
        val second = Player("Рун", Cell(4, 4))
        assertNull(desktopFinale(false, false, listOf(first, second)))
        second.alive = false
        val win = desktopFinale(true, false, listOf(first, second))!!
        assertEquals(DesktopFinaleKind.WIN, win.kind)
        assertEquals(first, win.survivor)
        assertEquals(DesktopFinaleKind.ESCAPED, desktopFinale(true, true, listOf(first))?.kind)
        first.alive = false
        assertEquals(DesktopFinaleKind.DRAW, desktopFinale(true, false, listOf(first, second))?.kind)
        assertEquals(DesktopFinaleKind.CAUGHT, desktopFinale(true, true, listOf(first))?.kind)
    }

    @Test
    fun aRecordedBossMoveEndsAMatchWithASpotlightTarget() {
        val (before, finished) = (0..28).firstNotNullOfOrNull(::finishOnBossTurn)
            ?: error("No reproducible boss finale")
        assertNull(desktopFinale(MatchRecording.read(before)!!.engine))
        val final = desktopFinale(MatchRecording.read(finished)!!.engine)!!
        assertEquals(DesktopFinaleKind.WIN, final.kind)
        assertNotNull(final.survivor)
        if (System.getenv("POTIONS_PREVIEW_FINALE") == "1") {
            println("FINALE_BEFORE:$before")
            println("FINALE_AFTER:$finished")
        }
    }

    @Test
    fun tilePatternsAreStableAndVariedAtNormalBoardSizes() {
        val cells = (0 until 7).flatMap { r -> (0 until 7).map { c -> Cell(r, c) } }
        val patterns = cells.map(::dungeonStonePattern)
        assertEquals(patterns, cells.map(::dungeonStonePattern))
        assertTrue(patterns.distinct().size >= 7)
    }

    private fun finishOnBossTurn(seed: Int): Pair<String, String>? {
        val m = MatchRecording(listOf("Мира", "Рун"), setOf(0, 1), false, seed)
        val e = m.engine
        repeat(160) {
            if (e.gameOver) return null
            when {
                e.d4Rolls.isNotEmpty() -> m.perform(MatchAction.D4)
                e.cardReveal != null -> m.perform(MatchAction.POTION)
                e.awaitingBossMove -> {
                    val before = m.snapshot().toString()
                    m.perform(MatchAction.BOSS)
                    if (desktopFinale(e)?.kind == DesktopFinaleKind.WIN) return before to m.snapshot().toString()
                }
                else -> if (m.perform(MatchAction.BOT) == 1) m.perform(MatchAction.ROLL_INLINE)
            }
        }
        return null
    }
}
