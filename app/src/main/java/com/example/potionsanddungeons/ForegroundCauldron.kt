package com.example.potionsanddungeons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Both the render and the drop target use the same opening. The iron body continues offscreen.
private const val mouthX = .5f
private const val mouthY = .36f
private const val mouthRadiusX = .408f
private const val mouthRadiusY = .285f

internal fun foregroundPotAccepts(point: Offset, bounds: Rect): Boolean {
    if (bounds.width <= 0f || bounds.height <= 0f) return false
    val dx = ((point.x - bounds.left) / bounds.width - mouthX) / mouthRadiusX
    val dy = ((point.y - bounds.top) / bounds.height - mouthY) / mouthRadiusY
    return dx * dx + dy * dy <= 1f
}

internal fun DrawScope.drawForegroundCauldron(
    liquid: Color, dropped: CardId?, progress: Float, animateFlight: Boolean, brewFraction: Float,
) {
    val (w, h) = size
    fun point(x: Float, y: Float) = Offset(x * w, y * h)
    val glow = point(.5f, .38f)
    drawOval(Brush.radialGradient(listOf(liquid.copy(alpha = .22f), Color.Transparent), glow, w * .50f),
        point(-.04f, -.65f), Size(w * 1.08f, h * 1.63f))

    // Forged handles silhouette both sides before the rim and shoulder cover their mounts.
    for (right in listOf(false, true)) {
        fun side(x: Float, y: Float) = point(if (right) 1f - x else x, y)
        val handle = Path().apply {
            val a = side(.16f, .43f)
            val b = side(-.017f, .37f)
            val c = side(-.025f, .65f)
            val d = side(.14f, .69f)
            moveTo(a.x, a.y)
            cubicTo(b.x, b.y, c.x, c.y, d.x, d.y)
        }
        drawPath(handle, Color(0xFF0F1417), style = Stroke(13.dp.toPx(), cap = StrokeCap.Round))
        drawPath(handle, Color(0xFF5F6159), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
        drawPath(handle, Color(0xFF303638), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    }

    val body = Path().apply {
        moveTo(w * .050f, h * .40f)
        cubicTo(w * .036f, h * .62f, w * .016f, h * .71f, w * .062f, h * .94f)
        cubicTo(w * .101f, h * 1.07f, w * .171f, h * 1.16f, w * .237f, h * 1.19f)
        lineTo(w * .763f, h * 1.19f)
        cubicTo(w * .829f, h * 1.16f, w * .899f, h * 1.07f, w * .938f, h * .94f)
        cubicTo(w * .984f, h * .71f, w * .964f, h * .62f, w * .950f, h * .40f)
        close()
    }
    drawPath(body, Brush.verticalGradient(listOf(Color(0xFF555653), Color(0xFF303737), Color(0xFF12181A)), .40f * h, h))
    clipPath(body) {
        drawOval(Brush.radialGradient(listOf(Color(0xFFB58B66).copy(alpha = .25f), Color.Transparent),
            point(.31f, .75f), w * .31f), point(.08f, .56f), Size(w * .55f, h * .50f))
        drawArc(Color(0xFF908273).copy(alpha = .26f), 19f, 146f, false,
            point(.047f, .28f), Size(w * .906f, h * .565f), style = Stroke(1.4.dp.toPx()))
        for (i in 0..78) {
            val x = .058f + ((i * 83) % 881) / 1000f
            val y = .63f + ((i * 67) % 360) / 1000f
            drawCircle(if (i % 2 == 0) Color.White.copy(alpha = .085f) else Color.Black.copy(alpha = .25f),
                (.55f + i % 5 * .30f).dp.toPx(), point(x, y))
        }
    }

    drawOval(Color(0xFF11191A), point(.040f, .061f), Size(w * .92f, h * .657f))
    drawOval(Brush.verticalGradient(listOf(Color(0xFF7A786B), Color(0xFF383C39), Color(0xFF666358)), .048f * h, .72f * h),
        point(.048f, .047f), Size(w * .904f, h * .648f))
    drawArc(Color(0xFFD0AF86).copy(alpha = .58f), 198f, 93f, false,
        point(.056f, .058f), Size(w * .888f, h * .61f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    val opening = point(mouthX - mouthRadiusX, mouthY - mouthRadiusY)
    val aperture = Size(w * 2f * mouthRadiusX, h * 2f * mouthRadiusY)
    drawOval(Brush.verticalGradient(listOf(Color(0xFF161D1D), Color(0xFF0D1918), Color(0xFF34423D)), .07f * h, .65f * h),
        opening, aperture)
    val surface = lerp(liquid, Color(0xFF0B2824), .49f)
    drawOval(Brush.verticalGradient(listOf(Color(0xFF091F1B), surface, lerp(surface, liquid, .49f)), .24f * h, .61f * h),
        point(.131f, .223f), Size(w * .738f, h * .400f))
    val glimmer = lerp(liquid, Color(0xFFC2E9CB), .37f)
    drawArc(glimmer.copy(alpha = .40f), 14f, 115f, false, point(.193f, .296f),
        Size(w * .615f, h * .275f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    drawArc(glimmer.copy(alpha = .30f), 192f, 57f, false, point(.280f, .345f),
        Size(w * .39f, h * .14f), style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
    for (i in 0..7) {
        val p = point(.30f + ((i * 137) % 390) / 1000f, .35f + ((i * 73) % 170) / 1000f)
        drawCircle(glimmer.copy(alpha = .28f), (1.5f + i % 3).dp.toPx(), p, style = Stroke(.7f.dp.toPx()))
    }
    if (brewFraction > 0f) {
        drawBrewVortex(point(.5f, .423f), w * .348f, h * .186f, liquid, brewFraction)
    }
    val impact = if (animateFlight) .31f else 0f
    if (dropped != null && progress < impact) {
        val t = progress / impact
        val p = point(.89f - .39f * t, -.42f + .80f * t * t)
        drawCircle(dropped.ingredientColor().copy(alpha = .28f), 16.dp.toPx(), p)
        drawCircle(dropped.ingredientColor(), 6.dp.toPx(), p)
    }
    if (dropped != null && progress in impact..<1f) {
        val t = (progress - impact) / (1f - impact)
        val tint = lerp(liquid, Color.White, .38f)
        drawOval(tint.copy(alpha = (1f - t) * .78f), point(.49f - .32f * t, .37f - .19f * t),
            Size(w * (.02f + .64f * t), h * (.025f + .38f * t)), style = Stroke(2.dp.toPx()))
        val splash = (t * 1.6f).coerceAtMost(1f)
        for (i in -3..3) {
            val p = point(.50f + i * (.015f + .059f * splash), .36f - (2.8f - .24f * kotlin.math.abs(i)) * splash * (1f - splash))
            drawCircle(tint.copy(alpha = (1f - splash) * .90f), (4f + (i + 3) % 3 * 2f).dp.toPx(), p)
        }
    }
}

internal fun DrawScope.drawBrewVortex(
    heart: Offset, radiusX: Float, radiusY: Float, liquid: Color, fraction: Float,
) {
    val force = (fraction * 3.5f).coerceIn(0f, 1f)
    val spin = fraction * (PI.toFloat() * 4.4f) + fraction * fraction * 4f
    val foam = lerp(liquid, Color(0xFFF1FFD9), .58f)
    val pool = Size(radiusX * 2, radiusY * 2)
    val corner = heart - Offset(radiusX, radiusY)
    drawOval(Brush.radialGradient(listOf(foam.copy(alpha = force * .27f), Color.Transparent), heart, radiusX),
        corner, pool)
    for (arm in 0..2) {
        val spiral = Path()
        for (step in 0..45) {
            val t = step / 45f
            val radius = .068f + .86f * t
            val angle = spin + arm * (2f * PI.toFloat() / 3f) - t * 4.7f
            val p = heart + Offset(cos(angle) * radiusX * radius, sin(angle) * radiusY * radius)
            if (step == 0) spiral.moveTo(p.x, p.y) else spiral.lineTo(p.x, p.y)
        }
        drawPath(spiral, foam.copy(alpha = force * if (arm == 0) .88f else .52f),
            style = Stroke((1.2f + force * 1.5f).dp.toPx(), cap = StrokeCap.Round))
    }
    for (i in 0..12) {
        val shift = i * .317f
        val wave = fraction * 2.65f + shift
        val life = wave % 1f
        val side = cos(i * 2.399f + spin * .37f)
        val lift = 4f * life * (1f - life)
        val altitude = lift * (28f + (i % 4) * 15f).dp.toPx() * force
        val p = heart + Offset(side * radiusX * (.22f + life * .78f),
            sin(i * 2.399f) * radiusY * .52f - altitude)
        val radius = (1.65f + i % 4 * .82f).dp.toPx() * (.56f + lift * .44f)
        val opacity = lift * force
        drawOval(liquid.copy(alpha = opacity * .66f),
            p - Offset(radius, radius * 1.27f), Size(radius * 2, radius * 2.54f))
        drawCircle(foam.copy(alpha = opacity * .90f), radius * .40f, p - Offset(radius * .27f, radius * .48f))
    }
}
