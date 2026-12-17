package com.example.potionsanddungeons

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal data class WindowOptions(
    val fullscreen: Boolean = true,
    val pinned: Boolean = false,
    val textSize: Int = 100,
    val movementKeys: Boolean = true,
    val hints: Boolean = true
) {
    fun save() = mapOf("fullscreen" to fullscreen, "pinned" to pinned, "textSize" to textSize,
        "movementKeys" to movementKeys, "hints" to hints)

    companion object {
        val sizes = listOf(90,100,110,120)
        fun read(values: Map<String,String>) = WindowOptions(
            fullscreen = values["fullscreen"]?.toBooleanStrictOrNull() ?: true,
            pinned = values["pinned"]?.toBooleanStrictOrNull() ?: false,
            textSize = values["textSize"]?.toIntOrNull()?.takeIf { it in sizes } ?: 100,
            movementKeys = values["movementKeys"]?.toBooleanStrictOrNull() ?: true,
            hints = values["hints"]?.toBooleanStrictOrNull() ?: true
        )
    }
}

internal class WindowControls(val options: WindowOptions, val change: (WindowOptions) -> Unit, val quit: () -> Unit)
internal val LocalWindowControls = staticCompositionLocalOf<WindowControls?> { null }

@Composable
internal fun WindowSettings(controls: WindowControls) {
    val options = controls.options
    MenuPanel("Окно игры") {
        CustomRuleSwitch("На весь экран · F11",options.fullscreen) { controls.change(options.copy(fullscreen = it)) }
        CustomRuleSwitch("Всегда поверх окон",options.pinned) { controls.change(options.copy(pinned = it)) }
        Text("При запуске игра выходит на передний план. Закрепление оставляет её поверх других программ.",color = AppColors.textMuted)
    }
    MenuPanel("Текст и управление") {
        Text("Размер текста")
        Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WindowOptions.sizes.forEach { size ->
                FilterChip(selected = size == options.textSize,
                    onClick = { controls.change(options.copy(textSize = size)) }, label = { Text("$size%") })
            }
        }
        CustomRuleSwitch("Ходить клавишами WASD и стрелками",options.movementKeys) {
            controls.change(options.copy(movementKeys = it))
        }
        CustomRuleSwitch("Подсказки хода при наведении",options.hints) { controls.change(options.copy(hints = it)) }
        PotionTextButton(onClick = { controls.change(WindowOptions()) }) { Text("Вернуть стандартные настройки") }
    }
    PotionOutlinedButton(onClick = controls.quit, modifier = Modifier.fillMaxWidth()) { Text("Выйти из игры") }
}
