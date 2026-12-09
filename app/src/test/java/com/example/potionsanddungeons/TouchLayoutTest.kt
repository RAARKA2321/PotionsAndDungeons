package com.example.potionsanddungeons

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchLayoutTest {
    @Test fun usesCompactRailsAndSplitBoardOnLandscapePhones() {
        assertTrue(touchWideScene(738f, 350f))
        assertTrue(touchWideScene(568f, 306f))
    }

    @Test fun keepsStackedLayoutForPortraitAndVeryNarrowWindows() {
        assertFalse(touchWideScene(360f, 742f))
        assertFalse(touchWideScene(470f, 330f))
        assertFalse(touchWideScene(640f, 600f))
        assertFalse(touchWideScene(720f, 0f))
    }
}
