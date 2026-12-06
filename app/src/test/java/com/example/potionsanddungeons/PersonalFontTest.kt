package com.example.potionsanddungeons

import androidx.compose.ui.text.font.FontFamily
import java.io.ByteArrayInputStream
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PersonalFontTest {
    @get:Rule val files = TemporaryFolder()

    @Test fun importsOnlyAfterValidation() {
        val destination = files.root.resolve(PERSONAL_FONT_NAME)
        val data = byteArrayOf(0x4f, 0x54, 0x54, 0x4f) + ByteArray(16)
        val result = installPersonalFont(ByteArrayInputStream(data), destination, validate = { staged ->
            assertArrayEquals(data, staged.readBytes())
            assertFalse(destination.exists())
            FontFamily.Serif
        }, publish = { staged, final -> assertTrue(staged.renameTo(final)) })
        assertEquals(FontFamily.Serif, result)
        assertArrayEquals(data, destination.readBytes())
        assertEquals(listOf(PERSONAL_FONT_NAME), files.root.list()!!.toList())
    }

    @Test fun rejectsBadOrLargeFileWithoutChangingExistingFont() {
        val destination = files.root.resolve(PERSONAL_FONT_NAME).apply { writeText("keep me") }
        val large = byteArrayOf(0, 1, 0, 0) + ByteArray(4 * 1024 * 1024)
        for (bad in listOf(ByteArray(32), large)) {
            val result = runCatching {
                installPersonalFont(ByteArrayInputStream(bad), destination,
                    validate = { fail("Invalid data passed validation"); FontFamily.Serif },
                    publish = { _, _ -> fail("Invalid data would replace the current font") })
            }
            assertTrue(result.isFailure)
            assertEquals("keep me", destination.readText())
            assertEquals(listOf(PERSONAL_FONT_NAME), files.root.list()!!.toList())
        }
    }
}
