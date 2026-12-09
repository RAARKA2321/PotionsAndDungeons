package com.example.potionsanddungeons

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val warmGold = Color(0xFFB78D56)
private val bookLeather = Color(0xFF422A2A)

internal fun DrawScope.drawStudyDesk() {
    val (w, h) = size
    val lamp = Offset(w * .48f, h * .40f)
    drawRect(Brush.radialGradient(listOf(Color(0xFF45352D), Color(0xFF2A2121), Color(0xFF14151B)), lamp, maxOf(w, h) * .72f))
    for (i in 1..7) {
        val y = (h / 7f) * i
        drawLine(Color(0xFF08090E).copy(alpha = .34f), Offset(0f, y), Offset(w, y + 2.dp.toPx()), 2.dp.toPx())
        drawLine(Color(0xFFA98665).copy(alpha = .083f), Offset(0f, y + 4.dp.toPx()), Offset(w, y + 6.dp.toPx()), 1.dp.toPx())
    }
    for (i in 1..33) {
        val y = h * ((i * 41) % 97) / 98f
        val x = w * ((i * 53) % 97) / 98f
        drawLine(Color(0xFFB29172).copy(alpha = .042f), Offset(x, y), Offset(x + w * .15f, y - 1.dp.toPx()))
    }
}

internal fun DrawScope.drawPotionBookLeaves(open: Float, wide: Boolean) {
    val (w, h) = size
    val half = w / 2f
    val fan = ((open - .37f) / .43f).coerceIn(0f, 1f)
    val left = half * (1f - fan)
    val radius = CornerRadius(8.dp.toPx())
    drawRoundRect(Color(0xFF0F0D11).copy(alpha = .5f), Offset(left - 7.dp.toPx(), 9.dp.toPx()),
        Size(w - left + 16.dp.toPx(), h + 6.dp.toPx()), radius)
    drawRoundRect(bookLeather, Offset(left, 1.dp.toPx()), Size(w - left, h - 2.dp.toPx()), radius)
    drawRoundRect(warmGold.copy(alpha = .56f), Offset(left + 1.dp.toPx(), 1.dp.toPx()),
        Size(w - left - 2.dp.toPx(), h - 2.dp.toPx()), radius, style = Stroke(1.dp.toPx()))
    val inset = 8.dp.toPx()
    val paperLeft = left + inset
    val paperWidth = w - paperLeft - inset
    drawRoundRect(Color(0xFF9B7652), Offset(paperLeft, 9.dp.toPx()),
        Size(paperWidth, h - 14.dp.toPx()), CornerRadius(4.dp.toPx()))
    for (i in 0..3) {
        val y = h - (6 + i * 1.5f).dp.toPx()
        drawLine(Color(0xFFC9A77D), Offset(paperLeft + 2.dp.toPx(), y),
            Offset(w - inset - 2.dp.toPx(), y), .56f.dp.toPx())
    }
    val page = listOf(Color(0xFFDDC092), Color(0xFFEBD5AE), Color(0xFFE3CA9F))
    drawRoundRect(Brush.verticalGradient(page), Offset(paperLeft, 6.dp.toPx()),
        Size(paperWidth, h - 18.dp.toPx()), CornerRadius(5.dp.toPx()))
    if (wide && fan > .1f) {
        val span = 23.dp.toPx()
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF684932).copy(alpha = .32f * fan),
            Color(0xFFFFEDCA).copy(alpha = .38f), Color.Transparent), half - span, half + span),
            Offset(half - span, 7.dp.toPx()), Size(span * 2, h - 20.dp.toPx()))
        drawLine(Color(0xFF684932).copy(alpha = .36f * fan), Offset(half, 7.dp.toPx()), Offset(half, h - 11.dp.toPx()), 1.dp.toPx())
    }
    if (fan > .92f) {
        val border = Color(0xFF94704B).copy(alpha = .42f * fan)
        val margin = 15.dp.toPx()
        for (x in listOf(margin, w - margin)) {
            drawLine(border, Offset(x, margin), Offset(x, h - margin), .65f.dp.toPx())
            for (y in listOf(margin, h - margin)) drawCircle(border, 1.6.dp.toPx(), Offset(x, y))
        }
    }
}

internal fun DrawScope.drawSwingingBookCover(open: Float) {
    if (open >= 1f) return
    val (w, h) = size
    val hinge = w * .50f
    val theta = open * PI
    val face = cos(theta).toFloat()
    val projection = hinge * face
    val lip = sin(theta).toFloat() * minOf(h * .10f, w * .046f)
    val farX = hinge + projection
    val opacity = if (open < .80f) 1f else ((1f - open) / .20f).coerceIn(0f, 1f)
    val cover = Path().apply {
        moveTo(hinge, 1.dp.toPx())
        lineTo(farX, 2.dp.toPx() - lip)
        lineTo(farX, h - 2.dp.toPx() + lip)
        lineTo(hinge, h - 1.dp.toPx())
        close()
    }
    val front = face > 0
    val shades = if (front) listOf(Color(0xFF49312E), Color(0xFF6A483D), Color(0xFF33242A))
        else listOf(Color(0xFF8C6B51), Color(0xFFD1AD7E), Color(0xFFA98A66))
    drawPath(cover, Brush.verticalGradient(shades.map { it.copy(alpha = opacity) }, 0f, h))
    drawPath(cover, (if (front) warmGold else Color(0xFF906C45)).copy(alpha = opacity * .85f), style = Stroke(1.4.dp.toPx()))
    if (front && abs(projection) > 30.dp.toPx()) {
        val x = hinge + projection * .08f
        val inset = 14.dp.toPx()
        val stripe = Path().apply {
            moveTo(x, inset)
            lineTo(farX - projection * .075f, inset - lip * .85f)
            lineTo(farX - projection * .075f, h - inset + lip * .85f)
            lineTo(x, h - inset)
            close()
        }
        drawPath(stripe, warmGold.copy(alpha = .7f), style = Stroke(1.dp.toPx()))
        for (y in listOf(.15f, .85f)) {
            val c = Offset(hinge + projection * .50f, h * y)
            val r = minOf(12.dp.toPx(), projection * .14f)
            val seal = Path().apply {
                moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close()
            }
            drawPath(seal, warmGold.copy(alpha = .65f), style = Stroke(1.dp.toPx()))
        }
    }
}

internal fun DrawScope.drawBookPlate(dlc: Boolean) {
    val center = this.center
    val r = size.minDimension * .45f
    val color = if (dlc) Color(0xFF674F70) else Color(0xFF4B675B)
    drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = .85f), Color(0xFF29272C)), center, r), r, center)
    drawCircle(warmGold, r + 2.dp.toPx(), center, style = Stroke(1.dp.toPx()))
    drawCircle(Color(0xFFE5C99A).copy(alpha = .78f), r * .88f, center, style = Stroke(.65f.dp.toPx()))
    for (i in 0..11) {
        val a = (i * PI / 6).toFloat()
        val ray = Offset(cos(a) * r, sin(a) * r)
        drawLine(Color(0xFFE8CD9F).copy(alpha = .59f), center + ray * .77f, center + ray * .89f, .8f.dp.toPx())
    }
}
