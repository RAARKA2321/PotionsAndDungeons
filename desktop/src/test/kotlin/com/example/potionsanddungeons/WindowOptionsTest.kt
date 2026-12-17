package com.example.potionsanddungeons

import org.junit.Assert.*
import org.junit.Test
import javax.imageio.ImageIO

class WindowOptionsTest {
    @Test fun firstLaunchIsFullscreenWithoutPinning() {
        val options = WindowOptions.read(emptyMap())
        assertTrue(options.fullscreen)
        assertFalse(options.pinned)
        assertEquals(100,WindowOptions.read(mapOf("textSize" to "0")).textSize)
    }

    @Test fun windowSettingsSurviveRestart() {
        val options = WindowOptions(false,true,120,false,false)
        assertEquals(options,WindowOptions.read(options.save().mapValues { it.value.toString() }))
    }

    @Test fun windowIconIsIncluded() {
        val icon = ImageIO.read(checkNotNull(javaClass.getResource("/potion-eye.png")))
        assertEquals(256,icon.width)
        assertEquals(256,icon.height)
        assertTrue(icon.colorModel.hasAlpha())
    }
}
