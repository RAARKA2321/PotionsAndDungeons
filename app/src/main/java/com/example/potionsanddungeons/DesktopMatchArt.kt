package com.example.potionsanddungeons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos

/** Local desktop match only; lobby, playtest, tutorial and phone retain their own UI. */
internal val LocalDesktopMatchArt = staticCompositionLocalOf { false }

private val gold = Color(0xFFECC17F)
internal val matchMoveInk = Color(0xFF8DECD6)
internal val matchTargetInk = Color(0xFFFFDB99)
private val dangerInk = Color(0xFFEF9389)

internal enum class MatchCellCue(val ink: Color) {
    QUIET(Color.Transparent), WALK(matchMoveInk), TARGET(matchTargetInk)
}

internal fun matchCellCue(selectable: Boolean, special: Boolean, attackPreview: Boolean): MatchCellCue = when {
    attackPreview || selectable && special -> MatchCellCue.TARGET
    selectable -> MatchCellCue.WALK
    else -> MatchCellCue.QUIET
}

internal fun matchStepsCaption(steps: Int): String = "$steps ${when {
    steps % 100 in 11..14 -> "шагов"
    steps % 10 == 1 -> "шаг"
    steps % 10 in 2..4 -> "шага"
    else -> "шагов"
}}"

@Composable
internal fun DesktopTurnPlaque(
    heading: String, instruction: String, steps: Int?, tokenColor: Color,
    upgrade: String?, modifier: Modifier = Modifier,
) {
    val frame = RoundedCornerShape(10.dp)
    Row(modifier.clip(frame)
        .background(Brush.horizontalGradient(listOf(
            lerp(Color(0xFF261B29), tokenColor, .14f), Color(0xFF261E29), Color(0xFF1D1721))))
        .border(1.dp, gold.copy(alpha = .38f), frame)
        .heightIn(min = 69.dp)
        .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Canvas(Modifier.size(27.dp)) {
            val r = size.minDimension * .39f
            val jewel = Path().apply {
                moveTo(center.x, center.y - r); lineTo(center.x + r, center.y)
                lineTo(center.x, center.y + r); lineTo(center.x - r, center.y); close()
            }
            drawCircle(Brush.radialGradient(listOf(tokenColor.copy(alpha = .39f), Color.Transparent),
                center, r * 1.30f), r * 1.30f)
            drawPath(jewel, tokenColor)
            drawPath(jewel, gold.copy(alpha = .78f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(heading, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Color(0xFFFFDFA8),
                fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                fontWeight = FontWeight.Bold, fontSize = 21.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(instruction, color = Color(0xFFE4D5CF), fontSize = 13.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (upgrade != null) Text(upgrade, color = AppColors.textMuted,
                maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = AppFonts.legend)
        }
        if (steps != null) {
            Text(matchStepsCaption(steps), color = matchMoveInk, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.background(Color(0xFF182D2D), RoundedCornerShape(7.dp))
                    .border(1.dp, matchMoveInk.copy(alpha = .42f), RoundedCornerShape(7.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DesktopMatchLegend() {
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        MatchLegendMark("Можно пойти", matchMoveInk)
        MatchLegendMark("Цель или зелье", matchTargetInk)
        MatchLegendMark("Зона босса", dangerInk)
    }
}

@Composable
private fun MatchLegendMark(label: String, ink: Color) {
    Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(14.dp)) {
            val r = size.minDimension * .5f
            drawCircle(Brush.radialGradient(
                0f to ink, .38f to ink.copy(alpha = .62f), 1f to ink.copy(alpha = 0f),
                center = center, radius = r,
            ), r)
        }
        Text(label, color = Color(0xFFDFD0C7), fontSize = 12.sp)
    }
}

@Composable
internal fun rememberBoardGlow(): State<Float> {
    val clock = rememberInfiniteTransition(label = "Перелив подсветки")
    return clock.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart),
        label = "Свет на поле",
    )
}

// The offset is deterministic, so adjacent tiles don't brighten at precisely the same time.
internal fun dungeonGlowWave(progress: Float, row: Int, col: Int): Float =
    ((1.0 - cos((progress + row * .063 + col * .087) * PI * 2.0)) * .5).toFloat()

@Composable
internal fun Modifier.desktopMatchTile(
    cell: Cell, boardSize: Int, tint: Color, cue: MatchCellCue, dangerous: Boolean, glow: State<Float>?,
): Modifier {
    val lightInk by animateColorAsState(cue.ink, tween(160, easing = FastOutSlowInEasing), label = "Свет клетки")
    return drawWithCache {
        val slab = dungeonSlab(cell, size)
        onDrawBehind {
            val w = size.width
            val h = size.height
            if (size.minDimension <= 1f) return@onDrawBehind
            drawDungeonSlab(slab, cell, boardSize, tint)
            clipPath(slab.face) {
                if (dangerous) {
                    drawRect(Brush.verticalGradient(
                        0f to dangerInk.copy(alpha = .48f), .25f to dangerInk.copy(alpha = .12f),
                        .72f to dangerInk.copy(alpha = 0f), endY = h,
                    ))
                }
                val ink = lightInk
                if (ink.alpha > .002f) {
                    val wave = dungeonGlowWave(glow?.value ?: .4f, cell.row, cell.col)
                    val opacity = ink.alpha
                    val c = Offset(w * (.36f + wave * .22f), h * (.56f - wave * .16f))
                    drawRect(Brush.radialGradient(
                        0f to ink.copy(alpha = opacity * (.35f + wave * .17f)),
                        .48f to ink.copy(alpha = opacity * (.23f + wave * .085f)),
                        1f to ink.copy(alpha = 0f),
                        center = c, radius = size.maxDimension * .73f,
                    ))
                }
            }
        }
    }
}
