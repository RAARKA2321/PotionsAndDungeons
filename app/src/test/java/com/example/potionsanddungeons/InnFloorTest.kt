package com.example.potionsanddungeons

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class InnFloorTest {
    private val start = Offset(454f,360f)

    @Test fun everyInteractionCanBeReachedFromSpawn() {
        val seen = mutableSetOf(start)
        val queue = ArrayDeque(listOf(start))
        val spots = mutableSetOf<InnSpot>()
        while (queue.isNotEmpty()) {
            val p = queue.removeFirst()
            InnFloor.nearest(p)?.let { spots.add(it) }
            for (dir in listOf(Offset(1f,0f),Offset(-1f,0f),Offset(0f,1f),Offset(0f,-1f))) {
                val next = InnFloor.move(p,dir,6f)
                if (seen.add(next)) queue.addLast(next)
            }
        }
        assertEquals(InnSpot.entries.toSet(),spots)
    }

    @Test fun cannotRunThroughTheTable() {
        val p = InnFloor.move(start,Offset(0f,-1f),600f)
        assertTrue(p.y >= InnFloor.table.bottom + 15f)
        assertEquals(InnSpot.MAP,InnFloor.nearest(p))
    }

    @Test fun diagonalSpeedMatchesStraightLine() {
        val p = InnFloor.move(start,Offset(1f,1f),60f)
        assertEquals(60f,(p-start).getDistance(),.001f)
    }
}
