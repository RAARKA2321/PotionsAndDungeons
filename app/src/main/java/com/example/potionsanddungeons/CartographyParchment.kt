package com.example.potionsanddungeons

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private data class PaperGrain(val x: Float, val y: Float, val weight: Float)
private val fibers = Random(8194).run { List(520) { PaperGrain(nextFloat(), nextFloat(), nextFloat()) } }

internal fun DrawScope.drawCartographyParchment(detail: Boolean = true) {
    val (w, h) = size
    if (w < 4f || h < 4f) return
    val sheet = Path().apply {
        fun point(x: Float, y: Float) { lineTo(x * w, y * h) }
        moveTo(.022f * w, .032f * h)
        point(.056f, .020f); point(.107f, .029f); point(.163f, .014f); point(.201f, .021f); point(.241f, .012f)
        point(.315f, .031f); point(.415f, .019f); point(.486f, .024f); point(.554f, .013f); point(.617f, .023f)
        point(.718f, .015f); point(.799f, .028f); point(.853f, .016f); point(.936f, .022f); point(.974f, .036f)
        point(.985f, .097f); point(.979f, .179f); point(.991f, .265f); point(.981f, .347f); point(.989f, .442f)
        point(.976f, .513f); point(.989f, .630f); point(.979f, .721f); point(.986f, .814f); point(.972f, .878f); point(.982f, .950f)
        point(.941f, .976f); point(.889f, .967f); point(.812f, .980f); point(.743f, .970f); point(.625f, .984f)
        point(.545f, .972f); point(.467f, .988f); point(.412f, .978f); point(.341f, .987f); point(.254f, .972f)
        point(.194f, .985f); point(.119f, .969f); point(.075f, .980f); point(.028f, .960f); point(.016f, .926f)
        point(.025f, .840f); point(.012f, .755f); point(.019f, .663f); point(.009f, .585f); point(.026f, .493f)
        point(.013f, .421f); point(.021f, .324f); point(.010f, .230f); point(.024f, .146f); point(.013f, .085f)
        close()
    }
    translate(top = 3.dp.toPx(), left = 1.dp.toPx()) {
        drawPath(sheet, Color(0xFF130F15).copy(alpha = .72f))
    }
    drawPath(sheet, Brush.verticalGradient(
        0f to Color(0xFFC39B66), .17f to Color(0xFFDFBD87), .56f to Color(0xFFE9CD9D), .83f to Color(0xFFD8B586),
        1f to Color(0xFFBB925F), endY = h))
    clipPath(sheet) {
        val sepia = Color(0xFF7C452F)
        for ((at, radius) in listOf(
            Offset(.10f * w, .15f * h) to .34f,
            Offset(.93f * w, .88f * h) to .37f,
            Offset(.74f * w, .16f * h) to .25f,
            Offset(.09f * w, .77f * h) to .24f)) {
            val r = size.maxDimension * radius
            drawCircle(Brush.radialGradient(listOf(sepia.copy(alpha = .21f), sepia.copy(alpha = .07f), Color.Transparent), at, r), r, at)
        }
        if (detail) {
            for ((x, y, weight) in fibers) {
                val a = Offset(x * w, y * h)
                val lengths = .9.dp.toPx() + 3.0.dp.toPx() * weight
                drawLine((if (weight < .60f) Color(0xFF744E32) else Color(0xFFFFEEC7))
                    .copy(alpha = .055f + weight * .082f), a, a + Offset(lengths, lengths * (.32f - weight)),
                    (.5f + weight * .30f).dp.toPx())
            }
            for ((a, b) in listOf(.326f to .336f, .687f to .677f)) {
                drawLine(sepia.copy(alpha = .085f), Offset(a * w, 0f), Offset(b * w, h), .65.dp.toPx())
                drawLine(Color(0xFFFCE5B7).copy(alpha = .32f), Offset(a * w + 1.dp.toPx(), 0f),
                    Offset(b * w + 1.dp.toPx(), h), .68.dp.toPx())
            }
        }
    }
    drawPath(sheet, Color(0xFF7B5036).copy(alpha = .69f), style = Stroke(.9.dp.toPx()))
}

internal fun cartographyInk(color: Color) = lerp(color, Color(0xFF34212A), .53f)

internal fun Modifier.inkedMapCell(
    active: Boolean, accent: Color?, topEdge: Boolean, rightEdge: Boolean, bottomEdge: Boolean, leftEdge: Boolean,
    hovering: Boolean,
) = drawBehind {
    val (w, h) = size
    val outer = Color(0xFF654532).copy(alpha = .78f)
    if (!active) {
        // Outside the map is unmarked paper. The contour tool hints only the cell under the cursor.
        if (hovering) {
            drawRect(outer.copy(alpha = .07f))
            drawRect(outer.copy(alpha = .45f), style = Stroke(1.dp.toPx()))
        }
        return@drawBehind
    }
    val inner = Color(0xFF76513A).copy(alpha = .62f)
    val thin = .72.dp.toPx()
    val thick = 1.15.dp.toPx()
    val half = thick / 2f
    if (accent != null) drawRect(cartographyInk(accent).copy(alpha = .13f))
    drawLine(if (bottomEdge) outer else inner, Offset(0f, h - half), Offset(w, h - half), if (bottomEdge) thick else thin)
    drawLine(if (rightEdge) outer else inner, Offset(w - half, 0f), Offset(w - half, h), if (rightEdge) thick else thin)
    if (topEdge) drawLine(outer, Offset(0f, half), Offset(w, half), thick)
    if (leftEdge) drawLine(outer, Offset(half, 0f), Offset(half, h), thick)
}
