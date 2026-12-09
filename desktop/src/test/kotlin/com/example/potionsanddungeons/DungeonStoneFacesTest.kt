package com.example.potionsanddungeons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DungeonStoneFacesTest {
    @Test
    fun theMapHasDistinctAuthoredFacesAndKeepsThemOnEachCell() {
        val cells = (0..6).flatMap { r -> (0..6).map { c -> Cell(r, c) } }
        val faces = cells.map(::dungeonStoneFace)
        assertEquals(faces, cells.map(::dungeonStoneFace))
        assertTrue(faces.distinct().size >= 7)
    }
}
