package com.example.potionsanddungeons

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.*

private const val CITY_RATIO = 872f / 364f
private const val SCENE_RATIO = 516f / 145f

internal fun panoramaRatio(stage: Int?): Float? = when (stage) {
    0 -> CITY_RATIO
    1, 7 -> SCENE_RATIO
    else -> null
}
@Composable
internal fun ChapterPanorama(chapter: ChapterObjective) {
    val scene = when (chapter.run.stage) {
        0 -> return CapitalDoorPanorama(chapter.carrier != null)
        1 -> "shop"
        7 -> "eye"
        else -> return
    }
    val art = storyPortraitBitmap("panorama/$scene.png")
    val cycle = rememberInfiniteTransition(label = "Свет локации")
    val time by cycle.animateFloat(0f, 1f, infiniteRepeatable(tween(7200, easing = LinearEasing)), label = "Свет")
    val marks = chapter.scene.marks.map { cell ->
        animateFloatAsState(if (cell in chapter.remaining) 0f else 1f, tween(700), label = "Знак")
    }

    Canvas(Modifier.fillMaxWidth().aspectRatio(SCENE_RATIO).clipToBounds().border(1.dp, Color(0xFF926958))) {
        drawImage(art, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
        val phase = time * 2f * PI.toFloat()
        // Coordinates match the original illustration, including its outer margins.
        withTransform({
            scale(size.width / 516f, size.height / 145f, Offset.Zero)
            translate(-22f, -43f)
        }) {
            when (scene) {
                "shop" -> marks.forEachIndexed { i, light ->
                    val x = 198f + i * 82f
                    val y = if (i == 1) 62f else 101f
                    drawLine(bronze, Offset(x,43f), Offset(x,y-9), 1.5f)
                    val frame = Path().apply {
                        moveTo(x,y-13); lineTo(x+7,y-5); lineTo(x+5,y+9)
                        lineTo(x-5,y+9); lineTo(x-7,y-5); close()
                    }
                    drawPath(frame, Color(0xff302131))
                    drawPath(frame, bronze, style = Stroke(1.6f))
                    fire(x,y,light.value,phase+i)
                }
                "eye" -> ritualEye(marks.sumOf { it.value.toDouble() }.toFloat() / marks.size, phase, time)
            }
        }
    }
}

private val bronze = Color(0xffbf8865)
private fun DrawScope.halo(x: Float, y: Float, radius: Float, tint: Color) {
    val center = Offset(x,y)
    drawCircle(Brush.radialGradient(listOf(tint,tint.copy(alpha=0f)),center,radius), radius, center)
}

private fun DrawScope.fire(x: Float, y: Float, level: Float, phase: Float) {
    val flicker = .85f + .1f * sin(phase*8) + .05f * sin(phase*13)
    halo(x,y,58f,Color(0xffffad49).copy(alpha = level*flicker))
    drawOval(Color(0xffffedba).copy(alpha=level), Offset(x-3,y-5*flicker), androidx.compose.ui.geometry.Size(6f,11*flicker))
}

// Scenes VI and V share the same doorway in the 1152 × 648 film frame.
// Keep the overgrown facade in place while the door swings out to the left.
@Composable
private fun CapitalDoorPanorama(unlocked: Boolean) {
    val ruins = storyPortraitBitmap("panorama/ruins.webp")
    val stairs = storyPortraitBitmap("panorama/stairs.webp")
    val open by animateFloatAsState(if (unlocked) 1f else 0f, tween(1100), label = "Дверь в руинах")
    val light by rememberInfiniteTransition(label = "Руины").animateFloat(
        .06f, .25f, infiniteRepeatable(tween(2100), RepeatMode.Reverse), label = "Отблеск лестницы"
    )
    val door = remember {
        Path().apply {
            moveTo(518f,414f)
            lineTo(518f,292f)
            quadraticTo(518f,265f,566f,232f)
            quadraticTo(614f,265f,614f,292f)
            lineTo(614f,414f)
            close()
        }
    }
    Canvas(Modifier.fillMaxWidth().aspectRatio(CITY_RATIO).clipToBounds().border(1.dp, Color(0xFF926958))) {
        withTransform({
            scale(size.width / 872f, size.height / 364f, Offset.Zero)
            translate(-130f, -76f)
        }) {
            val frame = IntSize(1152,648)
            drawImage(ruins, dstSize = frame)
            val progress = open
            if (progress > 0f) {
                clipPath(door) { drawImage(stairs, dstSize = frame) }
                halo(566f,408f,110f,Color(0xffff6053).copy(alpha=light*progress))
                val width = cos(progress * 2.02f)
                if (abs(width) > .005f) {
                    scale(width, 1f + .08f * progress, Offset(518f,320f)) {
                        clipPath(door) {
                            drawImage(ruins, dstSize = frame)
                            drawPath(door, Color.Black.copy(alpha = .38f * progress))
                        }
                        drawPath(door, bronze.copy(alpha=.55f), style=Stroke(1.4f))
                    }
                }
            }
        }
    }
}
private fun DrawScope.ritualEye(progress: Float, phase: Float, t: Float) {
    for (x in listOf(125f,435f)) fire(x,164f,.65f,phase+x)
    val blink = (1f - abs(t-.73f)*42f).coerceAtLeast(0f)
    val height = (4f + 35f*progress) * (1f-blink)
    val eye = Path().apply {
        moveTo(222f,99f); quadraticTo(280f,99f-height,338f,99f)
        quadraticTo(280f,99f+height,222f,99f); close()
    }
    halo(280f,100f,91f,Color(0xffda254a).copy(alpha=progress*(.55f+.15f*sin(phase*3))))
    drawPath(eye,Color(0xff2a1026))
    clipPath(eye) {
        val x = 280f+sin(phase)*10f
        drawCircle(Color(0xff982034),17f,Offset(x,99f))
        halo(x,99f,17f,Color(0xffff927e))
        drawOval(Color(0xff1a0e20),Offset(x-3,83f),androidx.compose.ui.geometry.Size(6f,32f))
        drawCircle(Color(0xffffd0a7),3f,Offset(x-6,93f))
    }
    drawPath(eye,Color(0xffe88e91),style=Stroke(1.6f))
    repeat(6) { i ->
        val age = (t*3+i/6f)%1f
        drawCircle(Color(0xffffb18c).copy(alpha=1-age),2f,Offset(260f+i*8+sin(phase+i)*3,145f-age*24))
    }
}
