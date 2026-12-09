package com.example.potionsanddungeons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.first

/** Phones in landscape use a short layout; portrait/foldable windows can still use the existing stacked layout. */
internal fun touchWideScene(widthDp: Float, heightDp: Float): Boolean =
    widthDp >= 500f && heightDp > 0f && widthDp / heightDp >= 1.25f

private data class TouchTag(
    val text: String, val action: () -> Unit, val reveal: Int, val primary: Boolean = false,
)

@Composable
internal fun TouchDoorRails(
    hasResume: Boolean,
    onEnter: () -> Unit, onNewGame: () -> Unit, onNetwork: () -> Unit,
    onRules: () -> Unit, onCatalog: () -> Unit, onLayouts: () -> Unit,
    onCards: () -> Unit, onSettings: () -> Unit,
) {
    val menuMotion = LocalMenuMotion.current
    val camera = LocalSceneCamera.current
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(menuMotion, camera, hasResume) {
        reveal.snapTo(0f)
        snapshotFlow {
            (menuMotion?.opening?.value ?: 1f) >= .96f && (menuMotion?.ascent?.value ?: 0f) <= .08f &&
                (camera?.value ?: 0f) <= .08f
        }.first { it }
        reveal.animateTo(1f, tween(725, easing = LinearEasing))
    }
    val left = buildList {
        add(TouchTag(if (hasResume) "Продолжить" else "Новая игра", onEnter, 5, primary = true))
        if (hasResume) add(TouchTag("Новая игра", onNewGame, 6))
        add(TouchTag("Сетевая игра", onNetwork, 4))
        add(TouchTag("Как играть", onRules, 3))
    }
    val right = listOf(
        TouchTag("Настройки", onSettings, 0),
        TouchTag("Мои зелья", onCards, 1),
        TouchTag("Справочник зелий", onCatalog, 2),
        TouchTag("Мои поля", onLayouts, 3),
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rail = (maxWidth * .28f).coerceIn(126.dp, 224.dp)
        val logoWidth = (maxWidth - rail * 2 - 28.dp).coerceIn(116.dp, 300.dp)
        DesktopGameLogo(
            Modifier.align(Alignment.TopCenter).padding(top = 7.dp).width(logoWidth),
            maxMarkHeight = minOf(56.dp, maxHeight * .16f),
        )
        val height = (maxHeight - 20.dp).coerceAtLeast(80.dp)
        @Composable fun rail(tags: List<TouchTag>, alignment: Alignment, side: Int) {
            Column(
                Modifier.align(alignment).padding(horizontal = 11.dp).width(rail)
                    .heightIn(max = height).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tags.forEach { tag ->
                    val show by remember(reveal, tag.reveal) {
                        derivedStateOf { reveal.value > tag.reveal * .095f }
                    }
                    val item = Modifier.fillMaxWidth().heightIn(min = 48.dp).graphicsLayer {
                        val stage = ((reveal.value - tag.reveal * .095f) / .35f).coerceIn(0f, 1f)
                        alpha = stage
                        translationX = (1f - stage) * side * 16.dp.toPx()
                    }
                    val label: @Composable RowScope.() -> Unit = { Text(tag.text, textAlign = TextAlign.Center, fontSize = 13.sp) }
                    if (tag.primary) PotionButton(onClick = tag.action, enabled = show, modifier = item, content = label)
                    else PotionOutlinedButton(onClick = tag.action, enabled = show, modifier = item, content = label)
                }
            }
        }
        rail(left, Alignment.CenterStart, 1)
        rail(right, Alignment.CenterEnd, -1)
    }
}
