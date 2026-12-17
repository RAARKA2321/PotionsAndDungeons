package com.example.potionsanddungeons

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image

private const val VIEWED_PROLOGUE = "stranger-shop-v1"

internal class DesktopProloguePreferences(private val preferences: GamePreferences) {
    fun shouldPlay(): Boolean = runCatching { preferences.values()["seen"] != VIEWED_PROLOGUE }.getOrDefault(true)
    fun markSeen() {
        runCatching { preferences.put(mapOf("seen" to VIEWED_PROLOGUE)) }
    }
}

private val desktopStoryAssets = PrologueAssets(
    open = { path -> checkNotNull(PrologueAssets::class.java.getResourceAsStream("/prologue/$path")) },
    decode = { bytes -> Image.makeFromEncoded(bytes).toComposeImageBitmap() },
)

@Composable
internal fun DesktopPrologue(onExit: (seen: Boolean) -> Unit) =
    GamePrologue(desktopStoryAssets, onExit)

private val portraitCards = java.util.concurrent.ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()

@Composable
internal fun storyPortraitBitmap(path: String) = portraitCards.computeIfAbsent(path) {
    checkNotNull(PrologueAssets::class.java.getResourceAsStream("/$it")).use { stream ->
        desktopStoryAssets.decode(stream.readBytes())
    }
}
