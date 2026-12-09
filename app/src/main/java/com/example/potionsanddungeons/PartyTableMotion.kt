package com.example.potionsanddungeons

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val TAG_IN_MS = 215
private const val ROLL_IN_MS = 310
private const val ROLL_OVERLAP_MS = 95

@Composable
internal fun PreparationPaper(board: BoardOptions, paperSize: Dp, participants: Int) {
    val flags = rememberPreparationFlags(participants)
    // Rules and deck edits don't replace the paper.
    val paper = remember(board.size, board.layout) { BoardOptions(size = board.size, layout = board.layout) }
    Box(Modifier.fillMaxWidth().height(paperSize).clipToBounds().semantics {
        contentDescription = "Схема поля: ${board.size} на ${board.size}"
    }, contentAlignment = Alignment.Center) {
        AnimatedContent(
            targetState = paper,
            modifier = Modifier.matchParentSize(),
            contentAlignment = Alignment.Center,
            transitionSpec = {
                fadeIn(tween(60, delayMillis = 75)) togetherWith
                    (slideOutHorizontally(tween(205, easing = FastOutSlowInEasing)) { -it * 3 / 5 } +
                        fadeOut(tween(186)))
            },
            label = "Смена листа",
        ) { content ->
            val reveal by transition.animateFloat(
                transitionSpec = { tween(ROLL_IN_MS, ROLL_OVERLAP_MS, FastOutSlowInEasing) },
                label = "Раскрытие свитка",
            ) { state -> if (state == EnterExitState.PreEnter) .055f else 1f }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(paperSize)) {
                    if (reveal >= .999f) drawPreparationBoard(content, participants, flags = flags)
                    else {
                        val front = size.width * reveal
                        clipRect(right = front) { drawPreparationBoard(content, participants, flags = flags) }
                        drawPaperRoll(front, reveal)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPaperRoll(front: Float, progress: Float) {
    val w = (size.width * .049f).coerceIn(4.dp.toPx(), 15.dp.toPx())
    val left = (front - w * .62f).coerceIn(0f, (size.width - w).coerceAtLeast(0f))
    val top = size.height * .019f
    val strength = ((1f - progress) / .12f).coerceIn(0f, 1f)
    val pigments = listOf(Color(0xFF69432F), Color(0xFFC09960), Color(0xFFF6DCAE), Color(0xFFB48B56))
        .map { it.copy(alpha = strength) }
    drawRoundRect(Color(0xFF20151B).copy(alpha = .40f * strength),
        Offset(left + 2.dp.toPx(), top + 2.dp.toPx()), Size(w, size.height - 2f * top),
        CornerRadius(w * .4f))
    drawRoundRect(Brush.horizontalGradient(pigments, startX = left, endX = left + w),
        Offset(left, top), Size(w, size.height - 2f * top), CornerRadius(w * .42f))
}

@Composable
private fun rememberPreparationFlags(participants: Int): List<State<Float>> {
    val animation = remember {
        List(MAX_PLAYERS) { Animatable(if (it < participants) 1f else 0f) }
    }
    val states = remember(animation) { animation.map { it.asState() } }
    LaunchedEffect(participants) {
        coroutineScope {
            animation.forEachIndexed { index, flag ->
                launch {
                    if (index >= participants) flag.snapTo(0f)
                    else if (flag.value < 1f) {
                        flag.animateTo(1f, tween(145, delayMillis = 65, easing = FastOutSlowInEasing))
                    }
                }
            }
        }
    }
    return states
}

@Composable
internal fun PreparationSeatTag(
    visible: Boolean, label: String, name: String, tint: Color, onName: (String) -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(tween(TAG_IN_MS, easing = FastOutSlowInEasing)) { it / 6 } +
            expandVertically(tween(TAG_IN_MS), expandFrom = Alignment.Top) + fadeIn(tween(160)),
        exit = shrinkVertically(tween(135), shrinkTowards = Alignment.Top) + fadeOut(tween(100)),
    ) {
        val source = remember { MutableInteractionSource() }
        val focused by source.collectIsFocusedAsState()
        val darkInk = Color(0xFF3C2825)
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(PotionTagShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFE9CC96), Color(0xFFBD9364))))
            .border(1.dp, if (focused) Color(0xFFFFE9B4) else Color(0xFF9B704B), PotionTagShape)
            .potionEyelet(Color(0xFF775138), Color(0xFF2D2121))
            .padding(start = 31.dp, end = 15.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(21.dp)) {
                val radius = size.minDimension * .39f
                drawCircle(Color(0xFF493028).copy(alpha = .45f), radius * 1.12f, center + Offset(0f, 1.dp.toPx()))
                drawCircle(cartographyInk(tint), radius * 1.10f)
                drawCircle(tint, radius * .80f)
                drawCircle(darkInk.copy(alpha = .49f), radius * .74f, style = Stroke(.75.dp.toPx()))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, color = darkInk.copy(alpha = .82f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                BasicTextField(name, onName,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 20.dp).semantics { contentDescription = label },
                    singleLine = true, interactionSource = source, cursorBrush = SolidColor(darkInk),
                    textStyle = TextStyle(color = darkInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                    decorationBox = { input ->
                        Box {
                            if (name.isEmpty()) Text("Имя", color = darkInk.copy(alpha = .58f), fontSize = 16.sp)
                            input()
                        }
                    })
            }
        }
    }
}
