package com.example.potionsanddungeons

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp

private val deepInk = Color(0xFF1C1521)
private val gilding = Color(0xFFF3CF8C)
private val pale = Color(0xFFFFE5BF)

@Composable
internal fun DungeonAdventurer(color: Color, active: Boolean, stunned: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        figureStudio {
            drawPlinth(color, active, boss = false)
            val cape = Path().apply {
                moveTo(25.8f, 25f)
                cubicTo(18.5f, 27.5f, 15f, 35.5f, 14f, 43f)
                lineTo(10.8f, 50.8f)
                quadraticTo(22f, 57f, 32f, 54.1f)
                quadraticTo(44.7f, 56.8f, 53.0f, 49.4f)
                cubicTo(50.2f, 44.1f, 48.3f, 33.8f, 39.5f, 26.4f)
                close()
            }
            drawPath(cape, Brush.linearGradient(listOf(lerp(color, pale, .26f), lerp(color, deepInk, .20f),
                lerp(color, deepInk, .69f)), Offset(14f, 29f), Offset(44f, 55f)))
            edge(cape, lerp(deepInk, color, .18f), 1.4f)
            val fold = Path().apply {
                moveTo(31.4f, 28.2f); quadraticTo(27.2f, 41.1f, 26f, 52.8f)
                quadraticTo(21.8f, 51.6f, 19.0f, 53.0f)
                quadraticTo(21.0f, 36.8f, 31.4f, 28.2f); close()
                moveTo(36.3f, 29.1f); quadraticTo(42.3f, 39.1f, 47.1f, 50.8f)
                lineTo(41.0f, 53.6f); quadraticTo(39f, 39f, 36.3f, 29.1f); close()
            }
            drawPath(fold, deepInk.copy(alpha = .29f))
            val hood = Path().apply {
                moveTo(30.6f, 6.1f)
                cubicTo(23.1f, 9.7f, 20.5f, 15f, 20f, 22.2f)
                quadraticTo(19.1f, 31.3f, 31.6f, 33.1f)
                quadraticTo(44.3f, 33.8f, 44.0f, 23.8f)
                cubicTo(44.2f, 16.0f, 38.1f, 10.1f, 30.6f, 6.1f); close()
            }
            drawPath(hood, Brush.linearGradient(listOf(lerp(color, pale, .39f), lerp(color, deepInk, .08f),
                lerp(color, deepInk, .63f)), Offset(23f, 8f), Offset(42f, 35f)))
            edge(hood, lerp(deepInk, color, .24f), 1.3f)
            drawPath(Path().apply {
                moveTo(25.0f, 23.4f); quadraticTo(27.2f, 16.8f, 32.1f, 17.6f)
                quadraticTo(37.1f, 17.8f, 40.0f, 24.3f)
                quadraticTo(37.5f, 29.8f, 32.1f, 29.9f)
                quadraticTo(27.6f, 29.4f, 25.0f, 23.4f); close()
            }, Color(0xFF261927))
            drawLine(lerp(color, pale, .60f), Offset(29.3f, 16.6f), Offset(32.4f, 12.5f), 1.0f, StrokeCap.Round)
            drawCircle(gilding, 1.5f, Offset(31.5f, 35f))
            if (stunned) drawStunMarks()
        }
    }
}

@Composable
internal fun DungeonGuardian(stunned: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        figureStudio {
            val wine = Color(0xFF9D4B47)
            drawPlinth(wine, active = false, boss = true)
            val shoulders = Path().apply {
                moveTo(22f, 26.5f); lineTo(15.1f, 29.6f); lineTo(8f, 35.7f)
                lineTo(6.8f, 47.8f); lineTo(15.2f, 53.8f)
                lineTo(30.6f, 52.1f); lineTo(47.8f, 54.3f)
                lineTo(56.9f, 47.1f); lineTo(54.5f, 35.1f); lineTo(47f, 29.8f)
                lineTo(40.0f, 26.5f); close()
            }
            drawPath(shoulders, Brush.verticalGradient(listOf(Color(0xFF74616C),
                Color(0xFF4C3749), Color(0xFF241A2B)), 26f, 54f))
            edge(shoulders, Color(0xFF261C29), 1.7f)
            val plates = Path().apply {
                moveTo(8.7f, 36.4f); lineTo(17f, 30.8f); lineTo(22.7f, 35.7f); lineTo(18.1f, 43.5f)
                lineTo(8.7f, 44.7f); close()
                moveTo(55.4f, 37f); lineTo(47.2f, 30.7f); lineTo(41.2f, 36f)
                lineTo(46.9f, 43.5f); lineTo(55.6f, 44.3f); close()
            }
            drawPath(plates, Color(0xFF665461))
            edge(plates, Color(0xFF362737), 1.25f)
            val horns = Path().apply {
                moveTo(24.0f, 24.2f)
                cubicTo(13.5f, 24.0f, 7.5f, 14.9f, 7.0f, 4.5f)
                cubicTo(12.5f, 10.4f, 15.9f, 14.0f, 24.2f, 13.9f)
                lineTo(27.2f, 17.6f); close()
                moveTo(40f, 24.5f)
                cubicTo(51.7f, 23.8f, 56.3f, 14.2f, 57.5f, 4.2f)
                cubicTo(51.8f, 10.2f, 47.6f, 14.2f, 39.6f, 13.6f)
                lineTo(36.9f, 18.2f); close()
            }
            drawPath(horns, Brush.verticalGradient(listOf(Color(0xFFD7BD91), Color(0xFF81686B), Color(0xFF46303F)), 4f, 26f))
            edge(horns, Color(0xFF332434), 1.24f)
            val mask = Path().apply {
                moveTo(32f, 11.0f); lineTo(42.2f, 15f); lineTo(46f, 24.3f)
                lineTo(43.3f, 34.5f); lineTo(36.7f, 40.0f); lineTo(27.1f, 39.4f)
                lineTo(20f, 34.5f); lineTo(18.4f, 25.5f); lineTo(22f, 15.5f); close()
            }
            drawPath(mask, Brush.linearGradient(listOf(Color(0xFF968390), Color(0xFF654B61), Color(0xFF352538)),
                Offset(21f, 15f), Offset(43f, 40f)))
            edge(mask, deepInk, 1.6f)
            val visor = Path().apply {
                moveTo(21.8f, 23.0f); lineTo(32.1f, 25.1f); lineTo(42.0f, 22.4f)
                lineTo(39.1f, 31.0f); lineTo(35.3f, 31.0f); lineTo(32f, 35.0f)
                lineTo(28.2f, 31.3f); lineTo(24.8f, 31.1f); close()
            }
            drawPath(visor, Color(0xFF211724))
            val eyes = if (stunned) Color(0xFF78636D) else Color(0xFFFF9E74)
            drawLine(eyes, Offset(24.8f, 25.7f), Offset(29.5f, 27.4f), 1.8f, StrokeCap.Round)
            drawLine(eyes, Offset(39.2f, 25.6f), Offset(34.8f, 27.4f), 1.8f, StrokeCap.Round)
            if (stunned) drawStunMarks()
        }
    }
}

private inline fun DrawScope.figureStudio(crossinline art: DrawScope.() -> Unit) {
    val side = size.minDimension
    if (side < 1f) return
    translate((size.width - side) / 2f, (size.height - side) / 2f) {
        scale(side / 64f, side / 64f, pivot = Offset.Zero) { art() }
    }
}

private fun DrawScope.edge(path: Path, tint: Color, width: Float) =
    drawPath(path, tint, style = Stroke(width, join = StrokeJoin.Round))

private fun DrawScope.drawPlinth(color: Color, active: Boolean, boss: Boolean) {
    val left = if (boss) 3.5f else 7.0f
    val w = 64f - left * 2
    drawOval(Color.Black.copy(alpha = .47f), Offset(left - 1.5f, 47f), Size(w + 3, 14.5f))
    if (active) {
        drawOval(gilding.copy(alpha = .23f), Offset(2f, 44.4f), Size(60f, 17.2f))
        drawOval(gilding, Offset(2f, 44.4f), Size(60f, 17.2f), style = Stroke(1.45f))
    }
    drawOval(lerp(color, deepInk, .67f), Offset(left, 46.3f), Size(w, 10.6f))
    drawOval(lerp(color, pale, .27f), Offset(left + .8f, 45.3f), Size(w - 1.6f, 10.0f),
        style = Stroke(.85f))
}

private fun DrawScope.drawStunMarks() {
    for ((x, y) in listOf(9f to 15f, 51f to 12f, 49f to 22f)) {
        drawPath(Path().apply {
            moveTo(x, y - 3f); lineTo(x + 2f, y); lineTo(x, y + 3f); lineTo(x - 2f, y); close()
        }, Color(0xFFFFD898))
    }
}
