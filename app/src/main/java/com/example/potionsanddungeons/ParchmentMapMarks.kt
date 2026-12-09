package com.example.potionsanddungeons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

internal enum class ParchmentMark(val label: String, val ink: Color) {
    START("Старт", Color(0xFF60413B)),
    BOSS("Босс", Color(0xFF733835)),
    POTION("Зелье", Color(0xFF365D48)),
    DOOR("Дверь", Color(0xFF755038)),
}

/** Flat, uneven pen strokes so the symbols read as part of the paper, not game pieces. */
internal fun DrawScope.drawParchmentMark(
    mark: ParchmentMark, at: Offset, side: Float, tint: Color? = null,
) {
    if (side <= 0f) return
    val ink = tint?.let(::cartographyInk) ?: mark.ink
    val unit = side / 24f
    translate(at.x - side / 2f, at.y - side / 2f) {
        scale(unit, unit, pivot = Offset.Zero) {
            fun stroke(path: Path, width: Float = 1.65f) =
                drawPath(path, ink, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
            fun wash(path: Path) = drawPath(path, ink.copy(alpha = .21f))
            fun scratch(x0: Float, y0: Float, x1: Float, y1: Float) {
                drawLine(ink.copy(alpha = .58f), Offset(x0, y0), Offset(x1, y1), 1f, StrokeCap.Round)
            }
            when (mark) {
                ParchmentMark.START -> {
                    val pennant = Path().apply {
                        moveTo(6.5f, 4.4f); quadraticTo(13f, 1.6f, 20.5f, 6f)
                        lineTo(16.2f, 8.4f); lineTo(20f, 12.1f)
                        quadraticTo(12.9f, 9.8f, 7f, 13.4f); close()
                    }
                    wash(pennant)
                    stroke(pennant)
                    drawLine(ink, Offset(6.4f, 2.5f), Offset(7.1f, 20.9f), 1.8f, StrokeCap.Round)
                    scratch(4.6f, 21.3f, 10.5f, 20.7f)
                    if (side >= 14f) scratch(9f, 7.1f, 14.8f, 5.8f)
                }
                ParchmentMark.BOSS -> {
                    val skull = Path().apply {
                        moveTo(7f, 7.9f); quadraticTo(4.1f, 7f, 3.5f, 2.8f)
                        quadraticTo(6.7f, 4.9f, 9.4f, 5.2f)
                        quadraticTo(12f, 4f, 14.6f, 5.3f)
                        quadraticTo(17.6f, 5.2f, 21f, 2.9f)
                        quadraticTo(20f, 7f, 17.5f, 8.2f)
                        quadraticTo(20.2f, 14.5f, 15.9f, 16.6f)
                        lineTo(15.2f, 20.5f); lineTo(9f, 20.8f); lineTo(8.4f, 16.5f)
                        quadraticTo(3.9f, 14.9f, 7f, 7.9f); close()
                    }
                    wash(skull)
                    stroke(skull)
                    drawLine(ink, Offset(7.8f, 10.9f), Offset(10.3f, 12.1f), 2.3f, StrokeCap.Round)
                    drawLine(ink, Offset(16.3f, 10.8f), Offset(14f, 12.2f), 2.3f, StrokeCap.Round)
                    if (side >= 14f) {
                        scratch(11.9f, 14.2f, 12.7f, 15.5f)
                        scratch(11.1f, 18.1f, 11.3f, 20.7f)
                        scratch(13.2f, 17.9f, 13.3f, 20.4f)
                    }
                }
                ParchmentMark.POTION -> {
                    val flask = Path().apply {
                        moveTo(9.1f, 3.8f); lineTo(15.3f, 3.6f); lineTo(15.2f, 8.4f)
                        cubicTo(23f, 12.2f, 21f, 21.1f, 12.3f, 21.2f)
                        cubicTo(3.1f, 21.4f, 1.7f, 13.2f, 9.1f, 8.6f); close()
                    }
                    wash(Path().apply {
                        moveTo(5.4f, 14.1f); cubicTo(9.8f, 10.2f, 15.2f, 17.4f, 18.7f, 13.2f)
                        quadraticTo(21.4f, 21.4f, 12.1f, 21f)
                        quadraticTo(4.2f, 20.8f, 5.4f, 14.1f); close()
                    })
                    stroke(flask)
                    drawLine(ink, Offset(8.5f, 3.7f), Offset(15.6f, 3.5f), 2.4f, StrokeCap.Round)
                    if (side >= 14f) {
                        scratch(7.4f, 16.3f, 9f, 17.9f)
                        drawCircle(ink.copy(alpha = .70f), .8f, Offset(13f, 11f))
                    }
                }
                ParchmentMark.DOOR -> {
                    val arch = Path().apply {
                        moveTo(4.4f, 20.3f); lineTo(4.7f, 11f)
                        quadraticTo(4.5f, 6.8f, 12.4f, 2.8f)
                        quadraticTo(19.2f, 6.6f, 19.1f, 10.6f); lineTo(19.6f, 20.3f)
                        lineTo(4.4f, 20.3f); close()
                    }
                    wash(arch)
                    stroke(arch)
                    if (side >= 14f) {
                        stroke(Path().apply {
                            moveTo(7.8f, 19.5f); lineTo(7.7f, 11.1f)
                            quadraticTo(7.8f, 8.8f, 12.3f, 6.4f)
                            quadraticTo(16f, 8.6f, 16.1f, 11.2f); lineTo(16.4f, 19.5f)
                        }, 1.1f)
                        drawCircle(ink, .9f, Offset(13.8f, 14.3f))
                    }
                    scratch(2.6f, 21.6f, 21f, 21.2f)
                }
            }
        }
    }
}
