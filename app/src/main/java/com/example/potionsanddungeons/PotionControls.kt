package com.example.potionsanddungeons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

// All actions still use Material controls: focus, ripple, disabled state and semantics are unchanged.
internal val PotionTagShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val bevel = with(density) { 12.dp.toPx() }.coerceAtMost(size.width / 4f).coerceAtMost(size.height / 3f)
        val corner = with(density) { 4.dp.toPx() }.coerceAtMost(bevel)
        fun x(i: Float) = if (layoutDirection == LayoutDirection.Ltr) i else size.width - i
        return Outline.Generic(Path().apply {
            moveTo(x(bevel), 0f)
            lineTo(x(size.width - corner), 0f)
            quadraticTo(x(size.width), 0f, x(size.width), corner)
            lineTo(x(size.width), size.height - corner)
            quadraticTo(x(size.width), size.height, x(size.width - corner), size.height)
            lineTo(x(bevel), size.height)
            lineTo(x(0f), size.height - bevel)
            lineTo(x(0f), bevel)
            close()
        })
    }
}

internal fun Modifier.potionEyelet(ink: Color, hole: Color) = drawWithContent {
    drawContent()
    val inset = 13.dp.toPx()
    if (size.width < inset * 2 || size.height < 14.dp.toPx()) return@drawWithContent
    val center = Offset(if (layoutDirection == LayoutDirection.Ltr) inset else size.width - inset, size.height / 2)
    drawCircle(hole, radius = 2.8.dp.toPx(), center = center)
    drawCircle(ink, radius = 4.dp.toPx(), center = center, style = Stroke(1.dp.toPx()))
}

private val tagPadding = PaddingValues(start = 26.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
private val compactTagPadding = PaddingValues(start = 25.dp, end = 12.dp, top = 7.dp, bottom = 7.dp)

@Composable
internal fun PotionButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = AppColors.accent, contentColor = AppColors.darkTextOnAccent,
        disabledContainerColor = AppColors.raised, disabledContentColor = AppColors.textMuted
    ),
    content: @Composable RowScope.() -> Unit,
) {
    val eyeletInk = colors.contentColor.copy(alpha = if (enabled) .62f else .36f)
    Button(onClick = onClick, modifier = modifier.potionEyelet(eyeletInk, AppColors.boardBg),
        shape = PotionTagShape, enabled = enabled, colors = colors, contentPadding = tagPadding) { val row = this; PersonalLabel { row.content() } }
}

@Composable
internal fun PotionOutlinedButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(onClick = onClick,
        modifier = modifier.potionEyelet(AppColors.accent.copy(alpha = if (enabled) .84f else .32f), AppColors.screenBg),
        enabled = enabled, shape = PotionTagShape,
        border = BorderStroke(1.dp, if (enabled) AppColors.rim else AppColors.rim.copy(alpha = .45f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = AppColors.raised, contentColor = AppColors.textPrimary),
        contentPadding = compactTagPadding) { val row = this; PersonalLabel { row.content() } }
}

@Composable
internal fun PotionTextButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(onClick = onClick,
        modifier = modifier.potionEyelet(AppColors.accent.copy(alpha = if (enabled) .70f else .30f), AppColors.screenBg),
        enabled = enabled, shape = PotionTagShape,
        colors = ButtonDefaults.textButtonColors(containerColor = AppColors.boardBg, contentColor = AppColors.accent),
        contentPadding = compactTagPadding) { val row = this; PersonalLabel { row.content() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PotionSlider(
    value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    val span = valueRange.endInclusive - valueRange.start
    Slider(value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
        valueRange = valueRange,
        thumb = {
            Canvas(Modifier.size(18.dp, 27.dp)) {
                val amber = if (enabled) AppColors.accent else AppColors.textMuted
                drawRoundRect(AppColors.screenBg, cornerRadius = CornerRadius(5.dp.toPx()))
                drawRoundRect(
                    Brush.verticalGradient(listOf(amber, AppColors.potionBase)),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                val left = size.width * .34f
                for (i in 0..1) {
                    val x = left + i * size.width * .31f
                    drawLine(AppColors.darkTextOnAccent.copy(alpha = .64f),
                        Offset(x, size.height * .33f), Offset(x, size.height * .67f),
                        strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        },
        track = { state ->
            val fraction = if (span > 0f) ((state.value - valueRange.start) / span).coerceIn(0f, 1f) else 0f
            Canvas(Modifier.fillMaxWidth().height(23.dp)) {
                val w = size.width
                val h = size.height
                if (w < 20.dp.toPx()) return@Canvas
                val edge = 1.dp.toPx()
                val shoulder = (15.dp.toPx()).coerceAtMost(w * .30f)
                val neck = (6.dp.toPx()).coerceAtMost(shoulder / 2)
                val r = 5.dp.toPx()
                val glass = Path().apply {
                    moveTo(edge, r)
                    quadraticTo(edge, edge, r, edge)
                    lineTo(w - shoulder, edge)
                    lineTo(w - neck, h * .30f)
                    lineTo(w - edge, h * .30f)
                    lineTo(w - edge, h * .70f)
                    lineTo(w - neck, h * .70f)
                    lineTo(w - shoulder, h - edge)
                    lineTo(r, h - edge)
                    quadraticTo(edge, h - edge, edge, h - r)
                    close()
                }
                scale(scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, scaleY = 1f) {
                    drawPath(glass, AppColors.boardBg)
                    clipPath(glass) {
                        if (fraction > 0f) {
                            val bottom = if (enabled) AppColors.potionBase else AppColors.rim
                            val top = if (enabled) AppColors.accent else AppColors.textMuted
                            drawRect(Brush.verticalGradient(listOf(top, bottom)), size = Size(w * fraction, h))
                        }
                        drawLine(Color.White.copy(alpha = .30f), Offset(r + edge, h * .25f),
                            Offset(w - shoulder, h * .25f), 1.dp.toPx(), StrokeCap.Round)
                    }
                    drawPath(glass, AppColors.textMuted.copy(alpha = if (enabled) .82f else .42f),
                        style = Stroke(1.3.dp.toPx()))
                }
            }
        })
}
