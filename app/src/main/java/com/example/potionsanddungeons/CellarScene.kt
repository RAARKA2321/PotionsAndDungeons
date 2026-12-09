package com.example.potionsanddungeons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

@Composable
internal fun DesktopCellarScene(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) { drawCellarRoom() }
        content()
    }
}

private val glass = listOf(Color(0xFF4E9B83), Color(0xFFAC754F), Color(0xFF766FA8), Color(0xFF849646))
private val ash = Color(0xFF080B12)
private val shelfWood = Color(0xFF59402E)
private val bottles = Random(272).run { List(16) { nextFloat() } }

internal fun usesWorkshopShelves(width: Dp, height: Dp) =
    (width >= 760.dp && height >= 555.dp) ||
        (!supportsMovementKeys && width >= 610.dp && height >= 305.dp && touchWideScene(width.value, height.value))

internal fun cellarBaseDepth(height: Dp) = minOf(height * .48f, 410.dp)

internal fun DrawScope.drawCellarRoom() {
    val w = size.width
    val h = size.height
    val shelfLayout = usesWorkshopShelves(w.toDp(), h.toDp())
    val hearth = Offset(w * .50f, h * if (shelfLayout) .67f else .53f)
    drawRect(Brush.verticalGradient(listOf(ash, Color(0xFF131921), Color(0xFF1D181C), ash)))
    val light = minOf(w * .44f, h * .63f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF36534B), Color(0xFF1C292A), Color.Transparent), hearth, light),
        light, hearth)
    val baseDepth = cellarBaseDepth(h.toDp())
    val floorY = if (shelfLayout) h * .959f else baseDepth.toPx()
    val perspective = if (shelfLayout) 1.14f else 1f
    val flagstone = Color(0xFF8A7463).copy(alpha = .20f)
    val side = w * .058f
    val backWidth = w - side * 2
    val rowHeight = minOf(h * .133f, 106.dp.toPx()) * perspective
    val stoneWidth = minOf(backWidth / 5f, 175.dp.toPx()) * perspective
    for (row in 0..(floorY / rowHeight).toInt()) {
        val y = row * rowHeight
        val bottom = minOf(y + rowHeight, floorY)
        for (column in -1..(backWidth / stoneWidth).toInt() + 1) {
            val x = side + stoneWidth * (column + if (row % 2 == 0) 0f else .53f)
            val left = maxOf(side, x)
            val right = minOf(w - side, x + stoneWidth)
            if (right > left && bottom > y + 1.dp.toPx()) {
                val tone = if ((row * 3 + column + 1) % 3 == 0) Color(0xFFABA097) else Color(0xFF647777)
                drawRect(tone.copy(alpha = .065f), Offset(left, y), Size(right - left, bottom - y))
                drawLine(Color(0xFF0C1216).copy(alpha = .65f), Offset(right, y), Offset(right, bottom), 1.65.dp.toPx())
                drawLine(flagstone, Offset(left + 1.dp.toPx(), y + 1.dp.toPx()),
                    Offset(right, y + 1.dp.toPx()), .8f.dp.toPx())
            }
        }
        drawLine(Color(0xFF0B1015).copy(alpha = .55f), Offset(side, y), Offset(w - side, y), 1.8.dp.toPx())
    }
    // Narrow angled returns emphasize how close the back wall is to the frame.
    for (sign in listOf(-1, 1)) {
        val outside = if (sign < 0) 0f else w
        val joint = outside - sign * side
        drawPath(Path().apply {
            moveTo(outside, 0f); lineTo(joint, 0f); lineTo(joint, floorY)
            lineTo(outside, floorY + h * .107f); close()
        }, ash.copy(alpha = .31f))
        drawLine(flagstone, Offset(joint, 0f), Offset(joint, floorY), 1.5.dp.toPx())
    }
    drawRect(Brush.verticalGradient(listOf(Color(0xFF26292B), ash), floorY, h),
        topLeft = Offset(0f, floorY), size = Size(w, h - floorY))
    val floorGlow = Offset(w * .50f, floorY + 49.dp.toPx())
    drawRect(Brush.radialGradient(listOf(Color(0xFF4B4339).copy(alpha = .72f), Color.Transparent),
        floorGlow, minOf(w, h) * .34f), topLeft = Offset(0f, floorY), size = Size(w, h - floorY))
    for (i in -7..7) {
        drawLine(flagstone, Offset(w * .5f + i * w * .045f, floorY),
            Offset(w * .5f + i * w * .16f, h), 1.dp.toPx())
    }
    for (i in listOf(.11f, .26f, .53f, .81f)) {
        drawLine(flagstone, Offset(0f, floorY + (h - floorY) * i), Offset(w, floorY + (h - floorY) * i), 1.dp.toPx())
    }

    val sideWidth = minOf(backWidth * .303f, h * .285f * perspective)
    if (shelfLayout) {
        for (shelf in BrewTray.entries) {
            val (stock, height, seed) = when (shelf) {
                BrewTray.MIXTURE -> Triple(ShelfStock.GLASS, .094f, 0)
                BrewTray.LABEL -> Triple(ShelfStock.TAGS, .097f, 8)
                BrewTray.SHELF -> Triple(ShelfStock.INGREDIENTS, .104f, 4)
                BrewTray.BOOK -> Triple(ShelfStock.TOOLS, .092f, 12)
            }
            val base = h * shelf.shelfY
            drawWallShelf(w * shelf.shelfX, base, w * shelf.shelfWidth, h * height, seed, stock)
            val clasp = 20.dp.toPx()
            for (side in listOf(-1f, 1f)) {
                val anchor = Offset(w * shelf.centerX + side * clasp, base + 2.dp.toPx())
                drawLine(Color(0xFF997754), anchor, anchor + Offset(0f, 14.dp.toPx()), 1.5.dp.toPx())
            }
        }
    } else if (w > 610.dp.toPx()) {
        val upperY = floorY * .53f
        val lowerY = floorY - (47.dp * perspective).toPx()
        val leftShelf = side + 12.dp.toPx()
        val rightShelf = w - leftShelf - sideWidth
        drawWallShelf(leftShelf, upperY, sideWidth, h * .078f, 0)
        drawWallShelf(rightShelf, upperY, sideWidth, h * .078f, 8)
        drawWallShelf(leftShelf, lowerY, sideWidth, h * .083f, 4)
        drawWallShelf(rightShelf, lowerY, sideWidth, h * .083f, 12)
    }
    for (x in if (shelfLayout) listOf(w * .441f, w * .559f) else listOf(w * .30f, w * .70f)) {
        val y = h * if (shelfLayout) .34f else .235f
        val r = h * .14f
        drawCircle(Brush.radialGradient(listOf(Color(0xFFCB8B57).copy(alpha = .28f), Color.Transparent), Offset(x,y), r),
            r, Offset(x, y))
        drawLine(shelfWood, Offset(x - 3.dp.toPx(), y + 4.dp.toPx()), Offset(x + 3.dp.toPx(), y + 21.dp.toPx()), 4.dp.toPx())
        drawOval(Color(0xFFF2B475).copy(alpha = .76f), Offset(x - 2.5f.dp.toPx(), y - 7.dp.toPx()),
            Size(5.dp.toPx(), 14.dp.toPx()))
    }
    drawRect(Brush.horizontalGradient(listOf(ash.copy(alpha = .74f), Color.Transparent, Color.Transparent, ash.copy(alpha = .74f))))
}

private enum class ShelfStock { GLASS, TAGS, INGREDIENTS, TOOLS }

private fun DrawScope.drawWallShelf(x: Float, y: Float, w: Float, h: Float, start: Int, stock: ShelfStock = ShelfStock.GLASS) {
    drawRect(Color(0xFF0C1016).copy(alpha = .48f), Offset(x + 3.dp.toPx(), y + 5.dp.toPx()),
        Size(w, 13.dp.toPx()))
    for (fraction in listOf(.17f, .81f)) {
        val anchor = x + fraction * w
        drawRoundRect(Color(0xFF3B3236), Offset(anchor - 5.dp.toPx(), y),
            Size(10.dp.toPx(), 29.dp.toPx()), CornerRadius(2.dp.toPx()))
        drawPath(Path().apply {
            moveTo(anchor, y + 26.dp.toPx())
            lineTo(anchor + 19.dp.toPx(), y + 5.dp.toPx())
            lineTo(anchor - 3.dp.toPx(), y + 5.dp.toPx())
            close()
        }, Color(0xFF58413A))
        drawCircle(Color(0xFFC79866).copy(alpha = .72f), 1.6.dp.toPx(), Offset(anchor + .6f.dp.toPx(), y + 22.dp.toPx()))
    }
    if (stock != ShelfStock.GLASS) drawShelfStock(stock, x, y, w, h)
    else for (i in 0..3) {
        val position = x + (i * .224f + .10f) * w
        val tall = h * (.59f + bottles[(start + i) % bottles.size] * .37f)
        val b = w * .091f
        val top = y - tall
        val color = glass[(i + start / 4) % glass.size]
        drawRoundRect(shelfWood, Offset(position + b * .32f, top), Size(b * .36f, h * .23f), CornerRadius(2.dp.toPx()))
        val outline = Path().apply {
            moveTo(position + b * .22f, top + h * .12f)
            lineTo(position + b * .78f, top + h * .12f)
            lineTo(position + b * .78f, top + h * .35f)
            quadraticTo(position + b, top + h * .43f, position + b, y)
            lineTo(position, y)
            quadraticTo(position, top + h * .43f, position + b * .22f, top + h * .35f)
            close()
        }
        drawPath(outline, Brush.verticalGradient(listOf(color.copy(alpha = .41f), color.copy(alpha = .78f)), top, y))
        drawLine(color.copy(alpha = .9f), Offset(position + b * .24f, y - h * .22f), Offset(position + b * .24f, y - h * .43f), 1.dp.toPx())
    }
    drawRect(shelfWood, Offset(x, y), Size(w, 7.dp.toPx()))
    drawRect(Color(0xFF272025), Offset(x, y + 7.dp.toPx()), Size(w, 4.dp.toPx()))
    drawLine(Color(0xFFA78564).copy(alpha = .43f), Offset(x + 1.dp.toPx(), y + 1.dp.toPx()),
        Offset(x + w - 1.dp.toPx(), y + 1.dp.toPx()), 1.dp.toPx())
}

private fun DrawScope.drawShelfStock(stock: ShelfStock, x: Float, y: Float, w: Float, h: Float) {
    fun p(u: Float, v: Float) = Offset(x + w * u, y + h * v)
    fun poly(points: List<Offset>) = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (point in points.drop(1)) lineTo(point.x, point.y)
        close()
    }
    when (stock) {
        ShelfStock.TAGS -> {
            val colors = listOf(Color(0xFFBB8466), Color(0xFF8F9B85), Color(0xFF9692B4), Color(0xFFCAA16F))
            drawLine(Color(0xFF876751), p(.06f, -.79f), p(.93f, -.74f), 2.dp.toPx())
            colors.forEachIndexed { i, color ->
                val a = .105f + .211f * i
                val b = if (i % 2 == 0) -.62f else -.55f
                drawLine(Color(0xFFC9B79A), p(a + .036f, -.78f), p(a + .03f, b + .06f), 1.2.dp.toPx())
                drawPath(poly(listOf(p(a, b + .09f), p(a + .055f, b), p(a + .157f, b + .08f),
                    p(a + .145f, b + .51f), p(a - .024f, b + .47f))), color)
                drawCircle(Color(0xFF443638), 2.dp.toPx(), p(a + .036f, b + .10f))
                for (j in 0..1) drawLine(Color(0xFF453C43).copy(alpha = .66f),
                    p(a + .017f, b + .25f + j * .08f), p(a + .11f - j * .028f, b + .26f + j * .08f), 1.dp.toPx())
            }
        }
        ShelfStock.INGREDIENTS -> {
            drawOval(Color(0xFF554137), p(.065f, -.13f), Size(w * .32f, h * .15f))
            val leaves = listOf(Color(0xFF7B9966), Color(0xFF9AA678), Color(0xFF687F59))
            for (i in 0..4) {
                val u = .083f + .066f * i
                val tip = -.48f - (i % 3) * .12f
                drawLine(Color(0xFFAEA472), p(.21f, -.063f), p(u, tip), 1.4.dp.toPx())
                drawPath(poly(listOf(p(u, tip - .1f), p(u + .047f, tip + .075f),
                    p(u + .009f, tip + .28f), p(u - .039f, tip + .15f))), leaves[i % 3])
            }
            drawPath(poly(listOf(p(.43f, -.01f), p(.49f, -.39f), p(.555f, -.57f), p(.617f, -.28f), p(.65f, 0f))), Color(0xFF7D79A3))
            drawPath(poly(listOf(p(.555f, -.57f), p(.573f, -.24f), p(.52f, -.025f), p(.49f, -.39f))), Color(0xFFA6AECF))
            drawPath(poly(listOf(p(.69f, 0f), p(.73f, -.23f), p(.70f, -.47f), p(.73f, -.69f),
                p(.837f, -.68f), p(.874f, -.45f), p(.836f, -.21f), p(.90f, 0f))), Color(0xFFAE8B5D))
            drawLine(Color(0xFFE0B981), p(.73f, -.37f), p(.85f, -.37f), 2.dp.toPx())
        }
        ShelfStock.TOOLS -> {
            for (i in 0..2) {
                val u = .05f + i * .085f
                val top = -.49f - i * .11f
                drawRoundRect(listOf(Color(0xFF6E574A), Color(0xFF506B6B), Color(0xFF815F72))[i],
                    p(u, top), Size(w * .076f, h * -top), CornerRadius(2.dp.toPx()))
                drawLine(Color(0xFFE0B77B).copy(alpha = .55f), p(u + .013f, top + .11f), p(u + .062f, top + .11f), 2.dp.toPx())
            }
            drawLine(Color(0xFF9C8D7F), p(.74f, -.19f), p(.91f, -.77f), 8.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawPath(poly(listOf(p(.46f, -.38f), p(.87f, -.38f), p(.79f, -.03f), p(.55f, -.03f))), Color(0xFF6F777C))
            drawOval(Color(0xFF343942), p(.46f, -.47f), Size(w * .41f, h * .17f))
            drawLine(Color(0xFF9C9690), p(.49f, -.35f), p(.83f, -.35f), 1.5.dp.toPx())
        }
        ShelfStock.GLASS -> Unit
    }
}
