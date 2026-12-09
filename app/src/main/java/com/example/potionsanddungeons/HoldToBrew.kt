package com.example.potionsanddungeons

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val BREW_NANOS = 1_500_000_000L
internal val recipeBottleActionHeight = 124.dp

@Composable
internal fun HoldToBrew(
    label: String, enabled: Boolean, progress: MutableFloatState, onBrew: () -> Unit,
    modifier: Modifier = Modifier, bottle: Boolean = false,
) {
    var mouseDown by remember { mutableStateOf(false) }
    var pressedKey by remember { mutableStateOf<Key?>(null) }
    var assisted by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val latestBrew by rememberUpdatedState(onBrew)
    val active = mouseDown || pressedKey != null || assisted

    LaunchedEffect(enabled, active) {
        if (!enabled) {
            pressedKey = null
            assisted = false
        }
        if (enabled && active) {
            try {
                val start = withFrameNanos { it }
                while (mouseDown || pressedKey != null || assisted) {
                    val now = withFrameNanos { it }
                    // A release between frames must not finish the recipe.
                    if (!mouseDown && pressedKey == null && !assisted) break
                    val fraction = ((now - start).toFloat() / BREW_NANOS).coerceIn(0f, 1f)
                    progress.floatValue = fraction
                    if (fraction >= 1f) {
                        latestBrew()
                        break
                    }
                }
            } finally {
                assisted = false
                progress.floatValue = 0f
            }
        }
    }

    val ink = if (enabled) AppColors.darkTextOnAccent else AppColors.textMuted
    val surface = if (enabled) Color(0xFFBB9965) else AppColors.raised
    val edge = if (enabled && focused) Color(0xFFFFECC6) else AppColors.rim
    Box(modifier.height(if (bottle) recipeBottleActionHeight else 48.dp)
        .semantics(mergeDescendants = true) {
            role = Role.Button
            if (!enabled) disabled()
            if (active) stateDescription = "Варится"
            if (enabled) onClick(label = "Начать варку без удержания") {
                if (mouseDown || pressedKey != null) false
                else { assisted = !assisted; true }
            }
        }
        .onFocusChanged { focused = it.isFocused; if (!focused) pressedKey = null }
        .onKeyEvent {
            if (!enabled || (it.key != Key.Spacebar && it.key != Key.Enter && it.key != Key.NumPadEnter)) {
                false
            } else {
                when (it.type) {
                    KeyEventType.KeyDown -> if (pressedKey == null) pressedKey = it.key
                    KeyEventType.KeyUp -> if (pressedKey == it.key) pressedKey = null
                }
                true
            }
        }.focusable(enabled)
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectTapGestures(onPress = {
                mouseDown = true
                try { tryAwaitRelease() }
                finally { mouseDown = false }
            })
        }
        .then(if (bottle) Modifier else Modifier.clip(PotionTagShape).background(surface)
        .drawBehind {
            val amount = progress.floatValue
            if (amount > 0f) drawRect(Brush.horizontalGradient(listOf(Color(0xFFD2AB67), Color(0xFFFFDB86))),
                size = Size(size.width * amount, size.height))
        }
        .border(if (focused) 1.5.dp else 1.dp, edge, PotionTagShape)
        .potionEyelet(ink.copy(alpha = .64f), AppColors.screenBg)),
        contentAlignment = Alignment.Center,
    ) {
        if (bottle) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(width = 66.dp, height = 91.dp).drawBehind {
                drawRecipeBottle(progress.floatValue, enabled, focused)
            })
            PersonalLabel {
                Text(label, color = if (enabled) Color(0xFFE6C88D) else Color(0xFFAAA39D),
                    fontSize = 17.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
            }
            if (enabled) Text("УДЕРЖИВАЙ", color = Color(0xFFC2AB8C), fontSize = 9.sp,
                lineHeight = 10.sp, letterSpacing = 1.35.sp)
        } else PersonalLabel {
            Text(label, Modifier.padding(start = 23.dp, end = 14.dp), color = ink, fontSize = 17.sp,
                textAlign = TextAlign.Center)
        }
    }
}
