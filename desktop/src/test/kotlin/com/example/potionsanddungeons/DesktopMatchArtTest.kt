package com.example.potionsanddungeons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopMatchArtTest {
    @Test
    fun previewsAndSpecialSelectionsReadDifferentlyFromWalking() {
        assertEquals(MatchCellCue.WALK, matchCellCue(selectable = true, special = false, attackPreview = false))
        assertEquals(MatchCellCue.TARGET, matchCellCue(selectable = true, special = true, attackPreview = false))
        assertEquals(MatchCellCue.TARGET, matchCellCue(selectable = false, special = false, attackPreview = true))
        assertEquals(MatchCellCue.QUIET, matchCellCue(selectable = false, special = true, attackPreview = false))
    }

    @Test
    fun stepCounterReadsNaturally() {
        assertEquals("1 шаг", matchStepsCaption(1))
        assertEquals("3 шага", matchStepsCaption(3))
        assertEquals("5 шагов", matchStepsCaption(5))
        assertEquals("12 шагов", matchStepsCaption(12))
    }
    @Test
    fun dungeonGlowLoopsWithoutAJumpAndOffsetsAdjacentTiles() {
        assertEquals(dungeonGlowWave(0f, 2, 3), dungeonGlowWave(1f, 2, 3), .0001f)
        assertTrue(dungeonGlowWave(.5f, 0, 0) > dungeonGlowWave(0f, 0, 0))
        assertTrue(dungeonGlowWave(.5f, 0, 0) > dungeonGlowWave(.5f, 1, 0))
    }

}
