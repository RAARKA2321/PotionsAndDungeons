package com.example.potionsanddungeons

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import java.io.InputStream

internal const val PERSONAL_FONT_NAME = "personal-display-font.otf"
private const val MAX_FONT_SIZE = 4 * 1024 * 1024

internal data class PersonalFontControls(
    val family: FontFamily?,
    val busy: Boolean,
    val error: String?,
    val pick: () -> Unit,
    val reset: () -> Unit,
)

internal val LocalPersonalFont = staticCompositionLocalOf<PersonalFontControls?> { null }

@Composable
internal fun PersonalLabel(content: @Composable () -> Unit) {
    val family = LocalPersonalFont.current?.family
    if (family == null) content()
    else ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = family), content)
}

@Composable
internal fun PersonalFontSettings(controls: PersonalFontControls) {
    MenuPanel("Личный шрифт") {
        Text("Можно выбрать Langa Modern (.ttf или .otf). Шрифт меняет заголовки и надписи на бирках только на этом устройстве.")
        PotionButton(onClick = controls.pick, enabled = !controls.busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (controls.family == null) "Выбрать файл шрифта" else "Заменить шрифт")
        }
        if (controls.family != null) {
            PotionOutlinedButton(onClick = controls.reset, enabled = !controls.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Вернуть обычный шрифт")
            }
        }
        controls.error?.let { Text(it, color = AppColors.accent) }
    }
}

@Composable
internal fun rememberPersonalFontState(
    file: File, validate: (File) -> FontFamily, replace: (File, File) -> Unit,
): PersonalFontState {
    val scope = rememberCoroutineScope()
    return remember(file) { PersonalFontState(file, validate, replace, scope) }
}

internal class PersonalFontState(
    private val file: File,
    private val validate: (File) -> FontFamily,
    private val replace: (File, File) -> Unit,
    private val scope: kotlinx.coroutines.CoroutineScope,
) {
    private var family by mutableStateOf(if (file.isFile) runCatching { validate(file) }.getOrNull() else null)
    private var busy by mutableStateOf(false)
    private var error by mutableStateOf<String?>(null)

    fun import(open: () -> InputStream) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    runCatching { open().use { installPersonalFont(it, file, validate, replace) } }
                }.onSuccess { family = it }.onFailure { error = "Не удалось открыть шрифт. Нужен файл .ttf или .otf до 4 МБ." }
            } finally {
                busy = false
            }
        }
    }

    fun controls(pick: () -> Unit) = PersonalFontControls(family, busy, error, pick) {
        if (!busy) {
            if (!file.exists() || file.delete()) {
                family = null
                error = null
            } else {
                error = "Не удалось сбросить шрифт."
            }
        }
    }
}

/** Keep the previous font if copying, validating or replacing it fails. */
internal fun installPersonalFont(
    source: InputStream, destination: File,
    validate: (File) -> FontFamily, publish: (File, File) -> Unit,
): FontFamily {
    val folder = checkNotNull(destination.parentFile)
    check(folder.isDirectory || folder.mkdirs())
    val temp = File.createTempFile("import-font-", ".otf", folder)
    try {
        temp.outputStream().use { out ->
            val buffer = ByteArray(8192)
            var size = 0
            while (true) {
                val count = source.read(buffer)
                if (count == -1) break
                size += count
                require(size <= MAX_FONT_SIZE) { "File is too large" }
                out.write(buffer, 0, count)
            }
            require(size >= 12) { "File is too short" }
        }
        temp.inputStream().use { stream ->
            check(java.io.DataInputStream(stream).readInt().let { it == 0x00010000 || it == 0x4F54544F }) {
                "Expected a TrueType or OpenType font"
            }
        }
        val family = validate(temp)
        publish(temp, destination)
        return family
    } finally {
        temp.delete()
    }
}
