package com.example.potionsanddungeons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopBrewDropTest {
    private val pot = Rect(250f, 100f, 650f, 400f)

    @Test fun acceptsTheCauldronButNotTheShelfOrFloor() {
        assertTrue(brewPotAccepts(Offset(450f, 220f), pot))
        assertTrue(brewPotAccepts(Offset(394f, 288f), pot))
        assertFalse(brewPotAccepts(Offset(145f, 220f), pot))
        assertFalse(brewPotAccepts(Offset(450f, 376f), pot))
    }

    @Test fun accountsForTheWorkshopsOffsetInTheWindow() {
        val moved = Rect(310f, 180f, 710f, 480f)
        assertTrue(brewPotAccepts(Offset(510f, 300f), moved))
        assertFalse(brewPotAccepts(Offset(510f, 185f), moved))
        assertFalse(brewPotAccepts(Offset(696f, 300f), moved))
    }

    @Test fun acceptsTheForegroundOpeningButNotTheIronBodyOrCorners() {
        val closeup = Rect(100f, 580f, 800f, 820f)
        assertTrue(foregroundPotAccepts(Offset(450f, 666f), closeup))
        assertTrue(foregroundPotAccepts(Offset(195f, 665f), closeup))
        assertFalse(foregroundPotAccepts(Offset(145f, 608f), closeup))
        assertFalse(foregroundPotAccepts(Offset(450f, 783f), closeup))
        assertFalse(foregroundPotAccepts(Offset(450f, 572f), closeup))
    }
}
