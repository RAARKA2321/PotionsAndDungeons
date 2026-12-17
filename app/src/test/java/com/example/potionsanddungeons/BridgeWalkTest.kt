package com.example.potionsanddungeons

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class BridgeWalkTest {
    @Test fun allRoutesReachableFromSpawn() {
        val start = BridgeFloor.start
        assertNull(BridgeFloor.nearest(start))
        for ((direction,route) in listOf(Offset(0f,-1f) to Crossing.COIN,
                Offset(1f,-.2f) to Crossing.CART, Offset(-1f,-.5f) to Crossing.QUIET)) {
            val target = BridgeFloor.move(start,direction,190f)
            assertTrue(BridgeFloor.allowed(target))
            assertEquals(route,BridgeFloor.nearest(target))
        }
    }

    @Test fun cannotWalkThroughGuardOrOffBridge() {
        val p = BridgeFloor.move(BridgeFloor.start, Offset(0f,-1f),1000f)
        assertTrue(p.y > BridgeFloor.guard.y)
        for (x in listOf(-1f,1f)) {
            val edge = BridgeFloor.move(BridgeFloor.start,Offset(x,0f),1000f)
            assertTrue(edge.x in 236f..724f)
        }
    }
}
