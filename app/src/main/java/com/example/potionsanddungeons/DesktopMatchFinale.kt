package com.example.potionsanddungeons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class DesktopFinaleKind(
    val heading: String, val note: String, val ink: Color,
) {
    WIN("Партия завершена", "На поле остался один игрок", Color(0xFFF5CF88)),
    DRAW("Ничья", "На поле никто не остался", Color(0xFFD1BEDC)),
    CAUGHT("Босс настиг тебя", "Дуэль завершена", Color(0xFFF0A59F)),
    ESCAPED("Побег удался", "Все ключи собраны, выход открыт", Color(0xFFF5CF88)),
}

internal data class DesktopFinale(val kind: DesktopFinaleKind, val survivor: Player?) {
    val caption: String
        get() = when (kind) {
            DesktopFinaleKind.WIN -> "Победитель: ${survivor?.name.orEmpty()}"
            else -> kind.note
        }
}

internal fun desktopFinale(finished: Boolean, duel: Boolean, players: List<Player>): DesktopFinale? {
    if (!finished) return null
    val survivor = players.singleOrNull { it.alive }
    val kind = when {
        duel && survivor != null -> DesktopFinaleKind.ESCAPED
        duel -> DesktopFinaleKind.CAUGHT
        survivor != null -> DesktopFinaleKind.WIN
        else -> DesktopFinaleKind.DRAW
    }
    return DesktopFinale(kind, survivor)
}

internal fun desktopFinale(engine: GameEngine): DesktopFinale? =
    desktopFinale(engine.gameOver, engine.duelExit != null, engine.players)

@Composable
internal fun FinaleFieldLight(
    survivor: Cell?, inset: Dp, step: Dp, cellSize: Dp, modifier: Modifier = Modifier,
) {
    val depth = remember { Animatable(0f) }
    LaunchedEffect(Unit) { depth.animateTo(1f, tween(720, delayMillis = 170, easing = FastOutSlowInEasing)) }
    Canvas(modifier) {
        val amount = depth.value
        if (amount <= 0f) return@Canvas
        val shadow = Color(0xFF110C19)
        if (survivor == null) {
            drawRect(Brush.radialGradient(
                0f to shadow.copy(alpha = .32f * amount),
                .58f to shadow.copy(alpha = .44f * amount),
                1f to shadow.copy(alpha = .74f * amount),
                center = center, radius = size.maxDimension * .70f,
            ))
        } else {
            val center = Offset(
                (inset + step * survivor.col + cellSize / 2).toPx(),
                (inset + step * survivor.row + cellSize / 2).toPx(),
            )
            val lightRadius = minOf(cellSize.toPx() * 2.1f, size.minDimension * .34f).coerceAtLeast(1f)
            drawRect(Brush.radialGradient(
                0f to shadow.copy(alpha = 0f), .24f to shadow.copy(alpha = .025f * amount),
                .52f to shadow.copy(alpha = .32f * amount), 1f to shadow.copy(alpha = .73f * amount),
                center = center, radius = lightRadius,
            ))
            val brass = Color(0xFFFFCC74)
            drawCircle(Brush.radialGradient(
                0f to brass.copy(alpha = .25f * amount),
                .28f to brass.copy(alpha = .13f * amount),
                1f to brass.copy(alpha = 0f),
                center = center, radius = lightRadius * .67f,
            ), lightRadius * .67f, center)
        }
    }
}

@Composable
internal fun DesktopFinalePanel(finale: DesktopFinale, onRecap: () -> Unit, onNewGame: () -> Unit) {
    val reveal = remember(finale) { Animatable(0f) }
    LaunchedEffect(finale) { reveal.animateTo(1f, tween(380, delayMillis = 280, easing = FastOutSlowInEasing)) }
    val accent = finale.kind.ink
    val plaque = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().graphicsLayer {
        alpha = reveal.value
        translationY = (1f - reveal.value) * 8.dp.toPx()
    }.background(Brush.verticalGradient(listOf(Color(0xFF352536), Color(0xFF201822))), plaque)
        .border(1.dp, accent.copy(alpha = .49f), plaque)
        .padding(horizontal = 11.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Canvas(Modifier.size(12.dp)) {
                val r = size.minDimension * .4f
                drawPath(Path().apply {
                    moveTo(center.x, center.y - r); lineTo(center.x + r, center.y)
                    lineTo(center.x, center.y + r); lineTo(center.x - r, center.y); close()
                }, accent, style = Stroke(1.dp.toPx()))
            }
            Text(if (finale.kind == DesktopFinaleKind.WIN) "ПОБЕДИТЕЛЬ" else "ИТОГ ПАРТИИ",
                color = accent, letterSpacing = 1.55.sp, fontSize = 10.sp)
        }
        Text(finale.survivor?.name ?: finale.kind.heading, color = accent,
            fontFamily = LocalPersonalFont.current?.family, fontWeight = FontWeight.SemiBold, fontSize = 23.sp)
        Text(finale.kind.note, color = Color(0xFFD7C2C9), fontSize = 12.sp)
        PotionButton(onClick = onRecap, modifier = Modifier.fillMaxWidth()) { Text("Разбор партии") }
        PotionOutlinedButton(onClick = onNewGame, modifier = Modifier.fillMaxWidth()) { Text("Новая игра") }
    }
}
