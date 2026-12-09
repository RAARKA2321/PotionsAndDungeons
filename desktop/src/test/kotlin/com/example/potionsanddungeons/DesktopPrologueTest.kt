package com.example.potionsanddungeons

import org.junit.Assert.*
import org.junit.Test

class DesktopPrologueTest {
    private fun timeline(): PrologueTimeline = checkNotNull(javaClass.getResourceAsStream("/prologue/timeline.tsv"))
        .bufferedReader(Charsets.UTF_8).use { PrologueTimeline.parse(it.readLines()) }

    @Test fun bundledCutHasAllScenesAndAccessibleDialogue() {
        val t = timeline()
        assertEquals(24, t.fps)
        assertEquals(2417, t.frames)
        assertEquals(8, t.chapters.size)
        assertEquals(listOf(0, 283, 582, 923, 1192, 1493, 1776, 2075), t.chapters.map { it.start })
        assertEquals(17, t.captions.size)
        assertNull(t.captionAt(0))
        assertTrue(t.captions.any { "Дверь распахнулась, и из лавки хлынули чудовища" in it.text })
        assertEquals("Лавка была моей.", t.captions.last().text)
        assertEquals("Красный глаз", t.captions.last().speaker)
        assertEquals("Страж и Красный глаз", t.chapterAt(t.frames - 1).title)
        assertEquals(0, t.frameAt(-1))
        assertEquals(24, t.frameAt(1_000_000_000))
        assertEquals(t.frames - 1, t.frameAt(Long.MAX_VALUE))
    }

    @Test fun approvedArtUsesContinuousIntervalsWithoutSkippingTheFinalBlink() {
        val timeline = timeline()
        val beats = timeline.beats()
        assertEquals(17, beats.size)
        assertEquals((0..7).toList(), beats.map { it.scene }.distinct())
        assertTrue(beats.all { it.to > it.from && it.caption.end - 1 <= it.to })
        assertEquals(0, beats.first().from)
        assertEquals(timeline.frames - 1, beats.last().to)
        assertTrue(beats.zipWithNext().all { (a,b) -> a.to + 1 == b.from })
        assertEquals("Лавка была моей.", beats.last().caption.text)
        val dimensions = mutableSetOf<Pair<Int, Int>>()
        for ((scene, frames) in prologueFilmFrameCounts.withIndex()) {
            val pack = checkNotNull(javaClass.getResourceAsStream("/prologue/film-${scene + 1}.pdc"))
            val panels = ProloguePanels.load(pack, frames)
            assertEquals(frames, panels.size)
            for (i in listOf(0, frames / 2, frames - 1)) {
                val image = org.jetbrains.skia.Image.makeFromEncoded(panels.encoded(i))
                dimensions.add(image.width to image.height)
                image.close()
            }
            if (scene == 7) {
                assertFalse(panels.encoded(frames / 2).contentEquals(panels.encoded(frames - 1)))
            }
        }
        assertEquals(1, dimensions.size)
        assertNull(prologueDestination(0, -1))
        assertEquals(6, prologueDestination(7, -1))
        assertEquals(7, prologueDestination(6, 1))
        assertNull(prologueDestination(7, 1))
    }

    @Test fun firstVisitPlaysAndCompletionOrSkipPersistsWithoutTouchingMatchData() {
        val saved = mutableMapOf("match" to "keep")
        val storage = object : GamePreferences {
            override fun values(): Map<String, String> = saved.toMap()
            override fun put(changes: Map<String, Any?>) {
                changes.forEach { (key, value) -> saved[key] = value.toString() }
            }
        }
        assertTrue(DesktopProloguePreferences(storage).shouldPlay())
        DesktopProloguePreferences(storage).markSeen()
        assertFalse(DesktopProloguePreferences(storage).shouldPlay())
        assertEquals("keep", saved["match"])
    }
}
