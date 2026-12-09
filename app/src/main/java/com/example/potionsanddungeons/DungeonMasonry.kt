package com.example.potionsanddungeons

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.min

/** Stylized top-down masonry rather than a texture over a set of UI buttons. */
internal fun Modifier.desktopDungeonFrame(inset: Dp): Modifier = drawBehind {
    val t = min(inset.toPx(), size.minDimension * .18f)
    if (t < 4.dp.toPx() || size.minDimension <= t * 2.1f) return@drawBehind
    val w = size.width
    val h = size.height
    val mortar = Color(0xFF19141E)
    val lamp = Color(0xFFF2A34F)
    drawRect(mortar)
    fun brick(at: Offset, bounds: Size, tint: Color, horizontal: Boolean) {
        val (bw, bh) = bounds
        val clippedFace = Path().apply {
            fun p(x: Float, y: Float) = lineTo(at.x + bw * x, at.y + bh * y)
            moveTo(at.x + bw * .08f, at.y + bh * .06f)
            p(.91f, .04f); p(.99f, .25f); p(.97f, .80f)
            p(.87f, .95f); p(.12f, .96f); p(.02f, .77f); p(.03f, .21f); close()
        }
        drawPath(clippedFace, Brush.verticalGradient(
            listOf(lerp(tint, Color(0xFF9C8390), .19f), tint, lerp(tint, mortar, .57f)),
            startY = at.y, endY = at.y + bh,
        ))
        val seam = Color(0xFFA58A8C).copy(alpha = .31f)
        drawLine(seam, at + Offset(bw * .14f, bh * .13f), at + Offset(bw * .84f, bh * .12f),
            .8.dp.toPx(), StrokeCap.Round)
        val split = if (horizontal) Offset(bw * .27f, bh * .36f) else Offset(bw * .69f, bh * .59f)
        drawLine(mortar.copy(alpha = .33f), at + split, at + split + Offset(bw * .20f, bh * .19f), .6.dp.toPx())
    }
    val cols = ceil(w / (t * 2.1f)).toInt().coerceAtLeast(1)
    val rows = ceil((h - t * 2f) / (t * 1.9f)).toInt().coerceAtLeast(1)
    val bw = w / cols
    val rh = (h - t * 2) / rows
    val wall = Color(0xFF514651)
    val shade = Color(0xFF272130)
    for (i in 0 until cols) {
        val tint = lerp(wall, shade, ((i * 11) % 6) * .065f)
        brick(Offset(i * bw, 1f), Size(bw, t - 2f), tint, horizontal = true)
        brick(Offset(i * bw, h - t + 1f), Size(bw, t - 2f), lerp(tint, shade, .22f), horizontal = true)
    }
    for (i in 0 until rows) {
        val tint = lerp(wall, shade, ((i * 7 + 2) % 6) * .071f)
        brick(Offset(1f, t + i * rh), Size(t - 2f, rh), tint, horizontal = false)
        brick(Offset(w - t + 1f, t + i * rh), Size(t - 2f, rh), lerp(tint, shade, .18f), horizontal = false)
    }
    val seam = Color(0xFF0B0812)
    drawRect(seam, Offset(t - 1f, t - 1f), Size(w - (t - 1f) * 2, h - (t - 1f) * 2),
        style = Stroke(3.dp.toPx()))
    drawLine(Color(0xFFB38F71).copy(alpha = .37f), Offset(t, t - 1f), Offset(w - t, t - 1f), 1.dp.toPx())
    for (sconce in listOf(Offset(t * .53f, t * .56f), Offset(w - t * .53f, t * .56f),
        Offset(t * .53f, h - t * .56f), Offset(w - t * .53f, h - t * .56f))) {
        drawCircle(Brush.radialGradient(
            0f to lamp.copy(alpha = .65f), .32f to lamp.copy(alpha = .23f), 1f to lamp.copy(alpha = 0f),
            center = sconce, radius = t * 2.65f,
        ), t * 2.65f, sconce)
        val r = t * .26f
        drawCircle(Color(0xFF291E26), r * 1.12f, sconce + Offset(0f, r * .14f))
        drawCircle(Color(0xFF6E483A), r, sconce, style = Stroke(1.dp.toPx()))
        val flame = Path().apply {
            moveTo(sconce.x - r * .58f, sconce.y + r * .20f)
            quadraticTo(sconce.x - r * .65f, sconce.y - r * .30f, sconce.x + r * .26f, sconce.y - r * .81f)
            quadraticTo(sconce.x + r * .17f, sconce.y - r * .31f, sconce.x + r * .60f, sconce.y + r * .09f)
            quadraticTo(sconce.x + r * .38f, sconce.y + r * .63f, sconce.x - r * .23f, sconce.y + r * .52f)
            close()
        }
        drawPath(flame, Color(0xFFFFCF79))
        drawCircle(Color(0xFFFFE2A1), r * .23f, sconce + Offset(0f, r * .19f))
    }
}

internal data class StoneSlab(val shell: Path, val face: Path, val cut: Float)
internal fun dungeonSlab(cell: Cell, size: Size): StoneSlab {
    val (w, h) = size
    val cut = size.minDimension * (.052f + ((cell.row * 13 + cell.col * 7) % 6) * .010f)
    val d = size.minDimension * .050f
    val right = cut * (.64f + ((cell.row + cell.col * 3) % 4) * .19f)
    val shell = Path().apply {
        moveTo(cut, 0f); lineTo(w - right, 0f); lineTo(w, right)
        lineTo(w - cut * .20f, h - cut * .97f); lineTo(w - cut * 1.30f, h)
        lineTo(cut * .85f, h - cut * .14f); lineTo(0f, h - cut * 1.15f)
        lineTo(cut * .13f, cut); close()
    }
    val face = Path().apply {
        moveTo(cut + d * .59f, d * .58f); lineTo(w - right - d, d * .56f); lineTo(w - d, right + d * .29f)
        lineTo(w - d * 1.19f, h - cut - d); lineTo(w - cut - d, h - d * 1.67f)
        lineTo(cut * .88f + d, h - d * 1.72f); lineTo(d * .77f, h - cut - d * .98f)
        lineTo(d * .71f, cut + d * .39f); close()
    }
    return StoneSlab(shell, face, cut)
}

internal fun DrawScope.drawDungeonSlab(slab: StoneSlab, cell: Cell, boardSize: Int, tint: Color) {
    val (w, h) = size
    val cut = slab.cut
    val shade = Color(0xFF17121B)
    val warm = Color(0xFFD5A27A)
    val nearestCorner = min(cell.row, boardSize - 1 - cell.row) + min(cell.col, boardSize - 1 - cell.col)
    val warmAmount = when (nearestCorner) { 0 -> .14f; 1 -> .078f; 2 -> .037f; else -> 0f }
    val faceTint = lerp(tint, warm, warmAmount)
    drawPath(slab.shell, Brush.verticalGradient(listOf(
        lerp(faceTint, Color(0xFFAC989F), .22f), lerp(faceTint, shade, .21f), lerp(faceTint, shade, .66f),
    ), endY = h))
    drawPath(slab.face, Brush.linearGradient(listOf(
        lerp(faceTint, Color(0xFFBDACAF), .17f), faceTint, lerp(faceTint, shade, .24f),
    ), start = Offset(cut, 0f), end = Offset(w * .64f, h)))
    val thin = .8.dp.toPx()
    drawPath(slab.face, Color(0xFF121017).copy(alpha = .60f), style = Stroke(thin))
    clipPath(slab.face) {
        val isMirror = (cell.row + cell.col * 3) % 2 == 0
        fun x(v: Float) = w * if (isMirror) v else 1f - v
        val accent = if (nearestCorner <= 1) warm else Color(0xFFB8A9B4)
        drawDungeonStoneFace(dungeonStoneFace(cell), accent, shade)
        val pattern = dungeonStonePattern(cell)
        // A few edge chips are enough; do not lay a second pattern over every face.
        val chip = when (pattern) {
            0 -> listOf(.74f to -.02f, .59f to .17f, .64f to .24f, .56f to .34f)
            2 -> listOf(.99f to .69f, .81f to .62f, .75f to .70f, .65f to .69f)
            else -> emptyList()
        }
        if (chip.isNotEmpty()) {
            val edge = Path().apply {
                moveTo(x(chip[0].first), h * chip[0].second)
                chip.drop(1).forEach { (px, py) -> lineTo(x(px), h * py) }
            }
            drawPath(edge, shade.copy(alpha = .39f), style = Stroke(thin))
        }
    }
}

internal fun dungeonStonePattern(cell: Cell): Int {
    val n = (cell.row + 7) * 59393 xor (cell.col + 11) * 19391
    return ((n xor (n ushr 7)) * 0x45d9f3b ushr 13) and 7
}
