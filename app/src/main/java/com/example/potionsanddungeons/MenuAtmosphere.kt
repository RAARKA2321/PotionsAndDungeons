package com.example.potionsanddungeons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.random.Random

internal data class MenuMotion(val opening: State<Float>, val ascent: State<Float>)
internal val LocalMenuMotion = staticCompositionLocalOf<MenuMotion?> { null }

private val ink = Color(0xFF070811)
private val gold = Color(0xFFFFC778)
private val ember = Color(0xFFB96C38)
private val haze = Color(0xFF544A84)

private data class Point(val x: Float, val y: Float, val brightness: Float, val size: Float)
private val stars = Random(50).run { List(145) { Point(nextFloat(), nextFloat(), nextFloat(), nextFloat()) } }
private val motes = Random(82).run { List(41) { Point(nextFloat(), nextFloat(), nextFloat(), nextFloat()) } }
private val constellation = listOf(.13f to .23f, .19f to .19f, .25f to .24f, .34f to .15f, .40f to .20f)
private val constellationRight = listOf(.65f to .25f, .71f to .19f, .76f to .22f, .80f to .13f, .92f to .18f)

/** Same coordinate space for the stone threshold and the stars above it. */
@Composable
internal fun MenuBackdrop(modifier: Modifier = Modifier) {
    val motion = LocalMenuMotion.current
    val preparationCamera = if (LocalSceneRoute.current == MenuScene.PREPARATION) LocalSceneCamera.current else null
    Canvas(modifier.fillMaxSize()) {
        val progress = motion?.ascent?.value ?: 0f
        drawSky(progress)
        if (progress < .96f) {
            translate(top = size.height * progress * 1.17f) { drawThreshold(progress, preparationCamera?.value ?: 0f) }
        }
    }
}

/** Black eyelids peel away from a soft, almond-shaped first glimpse of the room. */
@Composable
internal fun AwakeningLids() {
    val opening = LocalMenuMotion.current?.opening ?: return
    Canvas(Modifier.fillMaxSize()) {
        val amount = opening.value
        if (amount >= 1f) return@Canvas
        if (amount <= .001f) {
            drawRect(Color.Black)
            return@Canvas
        }
        val w = size.width
        val h = size.height
        val center = h * .47f
        val aperture = h * (.015f + .88f * amount)
        val corner = aperture * .56f
        val lid = Color(0xFF030207)
        drawPath(Path().apply {
            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, center - corner)
            quadraticTo(w / 2f, center - aperture * 1.48f, 0f, center - corner)
            close()
        }, lid)
        drawPath(Path().apply {
            moveTo(0f, h); lineTo(w, h); lineTo(w, center + corner)
            quadraticTo(w / 2f, center + aperture * 1.33f, 0f, center + corner)
            close()
        }, lid)
        drawRect(Color.Black.copy(alpha = .47f * (1f - amount)))
    }
}

private fun DrawScope.drawSky(progress: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF060814), Color(0xFF151628), Color(0xFF242039))))
    val parallax = (progress - 1f) * h * .26f
    drawCircle(
        Brush.radialGradient(listOf(haze.copy(alpha = .41f), Color.Transparent), Offset(w * .66f, h * .19f + parallax), w * .57f),
        radius = w * .57f, center = Offset(w * .66f, h * .19f + parallax)
    )
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFF354175).copy(alpha = .34f), Color.Transparent),
            Offset(w * .11f, h * .53f + parallax), w * .47f),
        radius = w * .47f, center = Offset(w * .11f, h * .53f + parallax)
    )
    for (star in stars) {
        val p = Offset(star.x * w, star.y * h + parallax * (.7f + star.size * .6f))
        val color = if (star.brightness > .70f) Color(0xFFFFDCAF) else Color(0xFFB6C9FF)
        val alpha = .24f + star.brightness * .53f
        val radius = dpPx(.36f + star.size * .89f)
        drawCircle(color.copy(alpha = alpha), radius = radius, center = p)
        if (star.size > .93f && star.brightness > .59f) {
            drawLine(color.copy(alpha = .73f), p - Offset(dpPx(3.1f), 0f), p + Offset(dpPx(3.1f), 0f), dpPx(.75f))
            drawLine(color.copy(alpha = .73f), p - Offset(0f, dpPx(4.2f)), p + Offset(0f, dpPx(4.2f)), dpPx(.75f))
        }
    }
    for (chain in listOf(constellation, constellationRight)) {
        val pts = chain.map { (x, y) -> Offset(x * w, y * h + parallax) }
        pts.zipWithNext().forEach { (p, q) -> drawLine(Color(0xFF8F97C4).copy(alpha = .28f), p, q, dpPx(.7f)) }
        pts.forEach { p -> drawCircle(Color(0xFFE3DCED).copy(alpha = .82f), dpPx(1.35f), p) }
    }
}

private fun DrawScope.drawThreshold(progress: Float, swing: Float) {
    val w = size.width
    val h = size.height
    val touchDoor = !supportsMovementKeys && usesDesktopMenu && touchWideScene(w / density, h / density)
    val wide = w > dpPx(715f) || touchDoor
    val doorwayHeight = minOf(h * (if (touchDoor) .62f else if (wide) .66f else .40f), w * (if (wide) .33f else .70f), dpPx(548f))
    val doorwayWidth = doorwayHeight * .62f
    val x = w * (if (wide) .497f else .50f)
    val floor = h * (if (touchDoor) .88f else if (wide) .81f else .61f)
    val top = floor - doorwayHeight
    val depth = Offset(x, floor - doorwayHeight * .15f)
    val roomTop = Color(0xFF080912)
    drawRect(Brush.verticalGradient(
        0f to roomTop.copy(alpha = (1f - progress * 4f).coerceIn(0f, 1f)),
        .16f to roomTop, .65f to Color(0xFF0C0A12), 1f to ink))

    val radius = doorwayHeight * 1.22f
    drawCircle(Brush.radialGradient(listOf(Color(0xFF494059), Color(0xFF1C1828), Color.Transparent), depth, radius), radius, depth)
    drawPath(polygon(0f, h, w, h, x + doorwayWidth * .66f, floor - 7f, x - doorwayWidth * .66f, floor - 7f),
        Brush.verticalGradient(listOf(Color(0xFF392A2D), ink), startY = floor, endY = h))
    val perspective = (if (wide) 2.1f else 1.3f) * doorwayWidth
    for (i in -6..6) {
        drawLine(Color(0xFF89717A).copy(alpha = .14f), Offset(x + i * doorwayWidth * .10f, floor),
            Offset(x + i * perspective * .27f, h), dpPx(1f))
    }
    for (fraction in listOf(.04f, .11f, .22f, .40f, .66f)) {
        val y = floor + (h - floor) * fraction
        val spread = doorwayWidth * (.65f + fraction * 1.8f)
        drawLine(Color(0xFFA58B91).copy(alpha = .13f), Offset(x - spread, y), Offset(x + spread, y), dpPx(1f))
    }
    // Receding, barely lit masonry, not walls right against the player's eyes.
    val stone = Color(0xFF080912).copy(alpha = .59f)
    val wallWidth = doorwayWidth * 1.05f
    for (side in listOf(-1, 1)) {
        for (row in 0..8) {
            val y = top - doorwayHeight * .28f + row * doorwayHeight * .141f
            val left = x + side * wallWidth
            val right = x + side * (wallWidth + doorwayWidth * 1.57f)
            drawLine(stone, Offset(left, y), Offset(right, y - doorwayHeight * .05f), dpPx(1.15f))
            val offset = (if (row % 2 == 0) .30f else .61f) * (right - left)
            drawLine(stone, Offset(left + offset, y), Offset(left + offset, y + doorwayHeight * .128f), dpPx(1.15f))
        }
    }
    val doorLight = PreparationPass.lamp(swing)
    if (doorLight > 0f) {
        val beam = Offset(x + doorwayWidth * .23f, top + doorwayHeight * .56f)
        val bloomRadius = maxOf(doorwayHeight * .88f, doorwayWidth * 1.4f)
        drawCircle(Brush.radialGradient(
            0f to Color(0xFFFFD198).copy(alpha = .73f * doorLight),
            .32f to Color(0xFFFFBA6F).copy(alpha = .31f * doorLight),
            .67f to Color(0xFFC78153).copy(alpha = .15f * doorLight), 1f to Color.Transparent,
            center = beam, radius = bloomRadius), bloomRadius, beam)
        val pool = Offset(x + doorwayWidth * .10f, floor + (h - floor) * .22f)
        val lightWidth = doorwayWidth * (2.6f + .75f * doorLight)
        val lightHeight = (h - floor) * 1.24f
        val poolRadius = lightWidth / 2f
        scale(scaleX = 1f, scaleY = lightHeight / lightWidth, pivot = pool) {
            drawCircle(Brush.radialGradient(
                0f to Color(0xFFFFD89F).copy(alpha = .66f * doorLight),
                .53f to Color(0xFFE59F5F).copy(alpha = .28f * doorLight), 1f to Color.Transparent,
                center = pool, radius = poolRadius), poolRadius, pool)
        }
    }
    translate(left = x - doorwayWidth / 2f, top = top) {
        drawDoor(doorwayWidth, doorwayHeight, swing)
    }
    val spillWidth = doorwayWidth * 1.46f
    val spillHeight = doorwayHeight * .045f
    val spillCenter = Offset(x, floor + spillHeight * .37f)
    drawOval(
        Brush.radialGradient(listOf(gold.copy(alpha = .74f), ember.copy(alpha = .26f), Color.Transparent),
            center = spillCenter, radius = spillWidth * .48f),
        topLeft = spillCenter - Offset(spillWidth / 2f, spillHeight / 2f),
        size = Size(spillWidth, spillHeight)
    )
    for (particle in motes) {
        val position = Offset(x + (particle.x - .5f) * doorwayWidth * 1.52f, floor - particle.y * doorwayHeight * 1.08f)
        drawCircle(gold.copy(alpha = particle.brightness * .42f), dpPx(.35f + .75f * particle.size), position)
    }
    if (progress < .16f) {
        val edge = ink.copy(alpha = 1f - progress / .16f)
        drawRect(Brush.horizontalGradient(listOf(edge, Color.Transparent, Color.Transparent, edge)))
    }
}

private fun DrawScope.drawDoor(w: Float, h: Float, camera: Float) {
    fun arch(left: Float, top: Float, right: Float, bottom: Float): Path {
        val center = (left + right) / 2f
        val width = right - left
        val shoulder = top + width * .47f
        return Path().apply {
            moveTo(left, bottom)
            lineTo(left, shoulder)
            cubicTo(left, top + width * .17f, center - width * .12f, top + width * .08f, center, top)
            cubicTo(center + width * .12f, top + width * .08f, right, top + width * .17f, right, shoulder)
            lineTo(right, bottom)
            close()
        }
    }
    val outer = arch(-w * .10f, -h * .047f, w * 1.10f, h * 1.01f)
    val inner = arch(w * .04f, h * .049f, w * .96f, h * .985f)
    val door = arch(w * .063f, h * .06f, w * .937f, h * .98f)
    drawPath(outer, Brush.verticalGradient(listOf(Color(0xFF877086), Color(0xFF4A3B50), Color(0xFF191520)), 0f, h))
    drawPath(outer, Color(0xFFAE8B94).copy(alpha = .38f), style = Stroke(dpPx(1.4f)))
    drawPath(arch(-w * .04f, -h * .003f, w * 1.04f, h), Color(0xFF26202C), style = Stroke(dpPx(2f)))
    drawPath(inner, Brush.verticalGradient(listOf(ember.copy(alpha = .50f), Color(0xFF824726), gold), 0f, h))
    val swing = PreparationPass.swing(camera)
    val lamp = PreparationPass.lamp(camera)
    if (swing > 0f) {
        drawPath(door, Color(0xFF5E382D))
        drawPath(door, Brush.radialGradient(
            0f to Color(0xFFFFF4D5), .36f to Color(0xFFFFDCA2),
            .70f to Color(0xFFE7A86F), 1f to Color(0xFFA9633E),
            center = Offset(w * .63f, h * .48f), radius = h * .63f), alpha = lamp)
        drawPath(door, Color(0xFFFDCB84).copy(alpha = lamp * .68f), style = Stroke(dpPx(1.5f)))
    }
    scale(scaleX = 1f - .91f * swing, scaleY = 1f, pivot = Offset(w * .065f, h * .93f)) {
        drawPath(door, Brush.horizontalGradient(listOf(Color(0xFF211D29), Color(0xFF3D2A34), Color(0xFF1A171F)), 0f, w))
        clipPath(door) {
            for (i in 1..6) {
                val line = w * (i / 7f)
                drawLine(Color(0xFF17141B), Offset(line, 0f), Offset(line, h), dpPx(1.5f))
                drawLine(Color(0xFF896056).copy(alpha = .23f), Offset(line + dpPx(1.7f), 0f), Offset(line + dpPx(1.7f), h), dpPx(.8f))
            }
            for (y in listOf(h * .43f, h * .77f)) {
                drawRect(Color(0xFF16151D), Offset(w * .04f, y), Size(w * .92f, h * .029f))
                drawLine(Color(0xFFB98B6E).copy(alpha = .55f), Offset(0f, y), Offset(w, y), dpPx(1f))
                for (i in 1..5) drawCircle(ember.copy(alpha = .73f), dpPx(1.22f), Offset(w * i / 6f, y + h * .014f))
            }
            val y = h * .295f
            val r = w * .108f
            drawCircle(gold.copy(alpha = .61f), r, Offset(w * .5f, y), style = Stroke(dpPx(1.08f)))
            drawPath(polygon(w * .50f, y - r * .69f, w * .60f, y, w * .50f, y + r * .69f, w * .40f, y),
                gold.copy(alpha = .72f), style = Stroke(dpPx(1f)))
            drawCircle(gold.copy(alpha = .84f), dpPx(1.7f), Offset(w * .5f, y))
            drawCircle(Color(0xFF17141D), w * .039f, Offset(w * .78f, h * .58f))
            drawCircle(gold, w * .026f, Offset(w * .78f, h * .58f), style = Stroke(dpPx(1.5f)))
        }
    }
}

private fun polygon(vararg points: Float) = Path().apply {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
    close()
}

private fun DrawScope.dpPx(value: Float): Float = value * density

internal val LocalStarSettings = staticCompositionLocalOf { false }

@Composable
internal fun DesktopSkyScene(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) { drawSky(1f) }
        CompositionLocalProvider(LocalStarSettings provides true) { content() }
    }
}

@Composable
internal fun StarSettingsScene(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val altitude = LocalMenuMotion.current?.ascent
    val visible by remember(altitude) { derivedStateOf { (altitude?.value ?: 1f) > .65f } }
    BackHandler(enabled = !visible, onBack = onDismiss)
    Box(Modifier.fillMaxSize()) {
        MenuBackdrop()
        if (visible) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                val reveal = (((altitude?.value ?: 1f) - .65f) / .35f).coerceIn(0f, 1f)
                alpha = reveal
                translationY = (1f - reveal) * 28.dp.toPx()
            }) {
                CompositionLocalProvider(LocalStarSettings provides true) { content() }
            }
        }
    }
}
