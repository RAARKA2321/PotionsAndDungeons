package com.example.potionsanddungeons

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/** An upright apothecary vial. The transparent body doubles as the hold timer. */
internal fun DrawScope.drawRecipeBottle(fraction: Float, enabled: Boolean, focused: Boolean) {
    val (w, h) = size
    fun p(x: Float, y: Float) = Offset(x * w, y * h)
    val glass = Path().apply {
        moveTo(w * .342f, h * .155f)
        lineTo(w * .658f, h * .155f)
        lineTo(w * .658f, h * .327f)
        cubicTo(w * .658f, h * .414f, w * .914f, h * .421f, w * .915f, h * .57f)
        lineTo(w * .915f, h * .853f)
        quadraticTo(w * .915f, h * .956f, w * .784f, h * .969f)
        quadraticTo(w * .50f, h * .994f, w * .215f, h * .969f)
        quadraticTo(w * .085f, h * .956f, w * .085f, h * .853f)
        lineTo(w * .085f, h * .57f)
        cubicTo(w * .086f, h * .421f, w * .342f, h * .414f, w * .342f, h * .327f)
        close()
    }
    val reflection = Color(0xFFDFEDD5).copy(alpha = if (enabled) .66f else .33f)
    drawPath(glass, Color(0xFF10191C), style = Stroke(4.dp.toPx()))
    drawPath(glass, Brush.horizontalGradient(
        if (enabled) listOf(Color(0xFF536E65), Color(0xFF283D3C), Color(0xFF304842), Color(0xFF61796E))
        else listOf(Color(0xFF49605F), Color(0xFF273538), Color(0xFF334746), Color(0xFF50625E))))
    clipPath(glass) {
        if (fraction > 0f) {
            val level = h * (.980f - .765f * fraction)
            val swing = sin(fraction * 19f) * 3.dp.toPx() * (fraction * 3.5f).coerceAtMost(1f)
            val potion = Path().apply {
                moveTo(0f, level)
                cubicTo(w * .27f, level + swing, w * .62f, level - swing, w, level + swing * .10f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(potion, Brush.verticalGradient(listOf(Color(0xFFC7F4CB), Color(0xFF69BA9B), Color(0xFF2F6A5A)),
                startY = level, endY = h))
            drawPath(potion, Color(0xFFDCFDE0).copy(alpha = .62f), style = Stroke(1.dp.toPx()))
            for (i in 0..4) {
                val y = .935f - ((fraction * .46f + i * .119f) % .56f)
                if (y * h > level + 3.dp.toPx()) drawCircle(Color(0xFFDEFFE1).copy(alpha = .45f),
                    (1.15f + i % 3 * .45f).dp.toPx(), p(.30f + ((i * 19) % 41) / 100f, y),
                    style = Stroke(.68f.dp.toPx()))
            }
        }
        val sheen = Path().apply {
            moveTo(w * .304f, h * .448f)
            quadraticTo(w * .163f, h * .499f, w * .163f, h * .591f)
            lineTo(w * .163f, h * .784f)
        }
        drawPath(sheen, reflection, style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round))
        drawLine(reflection.copy(alpha = reflection.alpha * .65f), p(.836f, .57f), p(.836f, .817f),
            1.3.dp.toPx(), StrokeCap.Round)
        drawLine(reflection, p(.393f, .208f), p(.393f, .313f), 1.1.dp.toPx(), StrokeCap.Round)
        drawOval(reflection.copy(alpha = reflection.alpha * .62f), p(.169f, .887f), Size(w * .66f, h * .067f),
            style = Stroke(.9f.dp.toPx()))
    }
    val edge = if (focused && enabled) Color(0xFFFFDA96)
        else if (enabled) Color(0xFFB2C7AE) else Color(0xFF788B81)
    drawPath(glass, edge, style = Stroke(if (focused) 1.9.dp.toPx() else 1.25.dp.toPx()))

    val cork = if (enabled) listOf(Color(0xFFDAB281), Color(0xFF7D5436))
        else listOf(Color(0xFF96785D), Color(0xFF614B3D))
    drawRoundRect(Brush.verticalGradient(cork, 0f, h * .174f), p(.306f, .018f),
        Size(w * .388f, h * .160f), CornerRadius(3.2f.dp.toPx()))
    drawLine(Color(0xFFEFC191).copy(alpha = if (enabled) .74f else .34f), p(.36f, .042f), p(.642f, .042f),
        1.dp.toPx(), StrokeCap.Round)
    for (i in 0..4) drawLine(Color(0xFF51392C).copy(alpha = .32f),
        p(.34f + i * .069f, .084f), p(.361f + i * .067f, .142f), .7f.dp.toPx())
}
