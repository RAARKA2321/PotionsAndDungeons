package com.example.potionsanddungeons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

internal enum class DungeonStoneFace {
    BROAD_LEDGE, TRIANGULAR_SPLIT, STEPPED_LAYERS, WIDE_WEAR,
    BROKEN_RIDGE, MINERAL_BAND, SIDE_CHIPS, FLAT_SLAB,
}

internal fun dungeonStoneFace(cell: Cell): DungeonStoneFace {
    val n = ((cell.row + 11) * 15473) xor ((cell.col + 5) * 94649)
    val style = ((n xor (n ushr 9)) * 0x45d9f3b ushr 13) and 7
    return DungeonStoneFace.entries[style]
}

/**
 * Painted faces of the same stone. Each silhouette is authored in place rather
 * than sharing a rotated texture. The slab outline, palette and gameplay ink are separate.
 */
internal fun DrawScope.drawDungeonStoneFace(face: DungeonStoneFace, light: Color, shadow: Color) {
    val (w, h) = size
    // Soft washes read as tonal changes in the slab rather than surface markings.
    fun wash(path: Path, ink: Color, opacity: Float) {
        drawPath(path, Brush.linearGradient(
            0f to ink.copy(alpha = opacity),
            .58f to ink.copy(alpha = opacity * .65f),
            1f to ink.copy(alpha = opacity * .25f),
            start = Offset.Zero, end = Offset(w, h),
        ))
    }
    fun plane(ink: Color, opacity: Float, vararg points: Float) {
        val path = Path().apply {
            moveTo(points[0] * w, points[1] * h)
            for (i in 2 until points.size step 2) lineTo(points[i] * w, points[i + 1] * h)
            close()
        }
        wash(path, ink, opacity)
    }
    when (face) {
        DungeonStoneFace.BROAD_LEDGE -> {
            plane(light, .061f, .02f, .03f, .77f, .04f, .69f, .19f, .42f, .21f, .31f, .34f, .04f, .37f)
        }
        DungeonStoneFace.TRIANGULAR_SPLIT -> {
            plane(light, .061f, .19f, .06f, .94f, .04f, .65f, .50f, .46f, .36f, .26f, .44f)
        }
        DungeonStoneFace.STEPPED_LAYERS -> {
            plane(shadow, .115f, .00f, .54f, .31f, .63f, .54f, .59f, .73f, .74f, 1f, .78f,
                1f, .91f, .70f, .86f, .49f, .69f, .26f, .73f, .00f, .64f)
        }
        DungeonStoneFace.WIDE_WEAR -> {
            val wear = Path().apply {
                moveTo(w * .02f, h * .23f)
                cubicTo(w * .16f, h * .07f, w * .51f, h * .11f, w * .82f, h * .21f)
                quadraticTo(w * .97f, h * .35f, w * .88f, h * .51f)
                quadraticTo(w * .72f, h * .67f, w * .45f, h * .64f)
                quadraticTo(w * .18f, h * .73f, w * .03f, h * .57f); close()
            }
            wash(wear, light, .046f)
        }
        DungeonStoneFace.BROKEN_RIDGE -> {
            plane(shadow, .115f, .35f, .44f, .52f, .22f, .67f, .18f, .60f, .53f, .44f, .78f, .28f, .63f)
        }
        DungeonStoneFace.MINERAL_BAND -> {
            plane(light, .061f, .00f, .49f, .23f, .44f, .38f, .20f, .63f, .24f, .78f, .08f, 1f, .05f,
                1f, .20f, .79f, .24f, .65f, .39f, .43f, .32f, .28f, .57f, .00f, .64f)
        }
        DungeonStoneFace.SIDE_CHIPS -> {
            plane(shadow, .115f, .00f, .08f, .17f, .18f, .16f, .42f, .27f, .55f, .13f, .73f, .20f, .96f, .0f, 1f)
        }
        DungeonStoneFace.FLAT_SLAB -> {
            plane(light, .061f, .05f, .06f, .90f, .06f, .86f, .19f, .63f, .24f, .46f, .19f, .19f, .24f, .05f, .20f)
        }
    }
}
