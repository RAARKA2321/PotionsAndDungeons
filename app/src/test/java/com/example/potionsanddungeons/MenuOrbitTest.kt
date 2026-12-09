package com.example.potionsanddungeons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuOrbitTest {
    @Test fun orderStartsAtTheCrownAndGoesDownTheRightSideFirst() {
        assertEquals(
            listOf(OrbitSlot.SETTINGS, OrbitSlot.NETWORK, OrbitSlot.CARDS, OrbitSlot.CATALOG, OrbitSlot.RULES,
                OrbitSlot.LAYOUTS, OrbitSlot.ENTER),
            orbitRevealOrder(false),
        )
        assertEquals(OrbitSlot.NEW_GAME, orbitRevealOrder(true)[5])
    }

    @Test fun everyTagStartsAfterThePreviousAndSettlesByTheEnd() {
        val count = orbitRevealOrder(true).size
        repeat(count) { i ->
            val start = i * ORBIT_TAG_STAGGER_MS.toFloat()
            assertEquals(0f, orbitTagProgress(start, i), 0f)
            assertTrue(orbitTagProgress(start + 1f, i) > 0f)
            if (i + 1 < count) assertEquals(0f, orbitTagProgress(start + 1f, i + 1), 0f)
            assertEquals(1f, orbitTagProgress(start + ORBIT_TAG_DURATION_MS, i), 0f)
        }
    }
}
