package com.example.potionsanddungeons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreparationPassTest {
    @Test fun tableDoesNotAppearBeforeTheCameraClearsTheDoor() {
        for (i in 0..84) assertEquals(0f, PreparationPass.tableOpacity(i / 100f), .0001f)
        assertEquals(1f, PreparationPass.zoom(PreparationPass.throughAt), .0001f)
        assertEquals(0f, PreparationPass.thresholdOpacity(PreparationPass.throughAt), .0001f)
        assertTrue(PreparationPass.tableOpacity(.90f) > 0f)
        assertEquals(1f, PreparationPass.tableOpacity(1f), .0001f)
    }

    @Test fun doorOpensBeforeTheCameraPassesThrough() {
        assertEquals(0f, PreparationPass.swing(0f), .0001f)
        assertEquals(1f, PreparationPass.swing(.45f), .0001f)
        assertEquals(0f, PreparationPass.controlsOpacity(.45f), .0001f)
    }

    @Test fun doorMovesBeforeTheForwardWalkAndTheWalkTakesItsTime() {
        val scene = MenuScene.PREPARATION
        fun at(millis: Int) = scene.timing.transform(millis.toFloat() / scene.enterMillis)
        assertTrue(PreparationPass.swing(at(220)) > 0f)
        assertEquals(0f, PreparationPass.zoom(at(220)), .0001f)
        assertTrue(PreparationPass.zoom(at(1030)) in .25f..0.75f)
        assertEquals(0f, PreparationPass.tableOpacity(at(1000)), .0001f)
        assertEquals(1f, PreparationPass.tableOpacity(at(1690)), .002f)
    }

    @Test fun doorwayLightsBeforeTheApproachAndFadesIntoTheTable() {
        assertEquals(0f, PreparationPass.lamp(0f), .0001f)
        assertTrue(PreparationPass.lamp(.18f) > 0f)
        assertEquals(0f, PreparationPass.zoom(.18f), .0001f)
        assertEquals(1f, PreparationPass.lightBridge(PreparationPass.floodedAt), .0001f)
        assertEquals(0f, PreparationPass.zoom(PreparationPass.floodedAt), .0001f)
        assertEquals(1f, PreparationPass.lightBridge(.48f), .0001f)
        assertEquals(1f, PreparationPass.lightBridge(PreparationPass.throughAt), .0001f)
        assertEquals(0f, PreparationPass.tableOpacity(PreparationPass.throughAt), .0001f)
        assertEquals(0f, PreparationPass.lightBridge(1f), .0001f)
    }
}
