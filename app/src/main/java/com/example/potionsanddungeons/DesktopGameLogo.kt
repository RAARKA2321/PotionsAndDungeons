package com.example.potionsanddungeons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val paleGold = Color(0xFFFFE4AA)
private val oldGold = Color(0xFFD59B59)
private val glassGreen = Color(0xFF95DDC2)

/** A single wordmark: the potion and gate occupy actual letter positions. */
@Composable
internal fun DesktopGameLogo(modifier: Modifier = Modifier, maxMarkHeight: Dp = 132.dp) {
    BoxWithConstraints(modifier.clearAndSetSemantics {
        heading()
        contentDescription = "Potions and Dungeons"
    }, contentAlignment = Alignment.Center) {
        val main = minOf(64f, maxMarkHeight.value * .51f, maxWidth.value * .14f)
        val upper = main * .70f
        val style = TextStyle(
            color = paleGold, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
            shadow = Shadow(Color(0xFF090607), Offset(0f, 3f), 5f),
        )
        val potions = remember {
            buildAnnotatedString {
                append("P")
                appendInlineContent("vial", "O")
                append("TIONS")
                withStyle(SpanStyle(color = glassGreen, fontStyle = FontStyle.Italic, fontSize = .77.em)) {
                    append(" &")
                }
            }
        }
        val dungeons = remember {
            buildAnnotatedString {
                appendInlineContent("door", "D")
                append("UNGEONS")
            }
        }
        val vial = remember {
            mapOf("vial" to InlineTextContent(Placeholder(.85.em, .88.em, PlaceholderVerticalAlign.AboveBaseline)) { PotionLetter() })
        }
        val door = remember {
            mapOf("door" to InlineTextContent(Placeholder(.81.em, .74.em, PlaceholderVerticalAlign.AboveBaseline)) { DoorLetter() })
        }
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            // Optical spacing between visible capitals, without shrinking the custom glyphs.
            verticalArrangement = Arrangement.spacedBy((-main * .27f).dp),
        ) {
            Text(potions, inlineContent = vial, style = style.copy(color = Color(0xFFE9BB7C)),
                fontSize = upper.sp, lineHeight = (upper * 1.05f).sp, letterSpacing = (upper * .059f).sp,
                maxLines = 1, softWrap = false)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(dungeons, inlineContent = door, style = style,
                    fontSize = main.sp, lineHeight = (main * 1.01f).sp, letterSpacing = (main * .025f).sp,
                    maxLines = 1, softWrap = false)
                Canvas(Modifier.width((main * 3.8f).dp).height((main * .24f).dp)) {
                    val x = center.x
                    val y = center.y
                    drawLine(Brush.horizontalGradient(listOf(Color.Transparent, oldGold.copy(alpha = .85f), Color.Transparent)),
                        Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    val r = y * .63f
                    drawPath(Path().apply {
                        moveTo(x, y - r); lineTo(x + r, y); lineTo(x, y + r); lineTo(x - r, y); close()
                    }, oldGold)
                }
            }
        }
    }
}

@Composable
private fun PotionLetter() {
    Canvas(Modifier.fillMaxSize()) {
        scale(size.width / 70f, size.height / 80f, pivot = Offset.Zero) {
            val body = Path().apply {
                moveTo(25f, 15f); lineTo(45f, 15f); lineTo(45f, 22f)
                cubicTo(69f, 31f, 67f, 60f, 53f, 72f)
                cubicTo(44f, 80f, 26f, 80f, 17f, 72f)
                cubicTo(3f, 60f, 1f, 31f, 25f, 22f); close()
            }
            val liquid = Path().apply {
                moveTo(15f, 51f)
                cubicTo(30f, 40f, 40f, 58f, 55f, 48f)
                cubicTo(58f, 81f, 13f, 82f, 15f, 51f); close()
            }
            drawPath(body, Color(0xFF162D2E))
            drawPath(liquid, Brush.verticalGradient(listOf(glassGreen, Color(0xFF338D72)), 45f, 79f))
            drawPath(body, Color(0xFFE9BB7C), style = Stroke(5.5f))
            drawRoundRect(paleGold, Offset(22f, 4f), Size(26f, 11f), CornerRadius(2.5f))
            drawCircle(glassGreen, 2.5f, Offset(31f, 41f))
            drawCircle(glassGreen, 1.6f, Offset(41f, 35f))
        }
    }
}

@Composable
private fun DoorLetter() {
    Canvas(Modifier.fillMaxSize()) {
        scale(size.width / 80f, size.height / 74f, pivot = Offset.Zero) {
            val frame = Path().apply {
                fillType = PathFillType.EvenOdd
                moveTo(6f, 2f); lineTo(33f, 2f)
                cubicTo(61f, 2f, 74f, 14f, 74f, 36.5f)
                cubicTo(74f, 59f, 61f, 72f, 33f, 72f)
                lineTo(6f, 72f); close()
                addPath(doorCounter())
            }
            drawPath(doorCounter(), Color(0xFF1E3534))
            drawPath(frame, Brush.verticalGradient(listOf(paleGold, Color(0xFFFFD696), oldGold), 2f, 72f))
            drawLine(Color(0xFFA86F46), Offset(7f, 54f), Offset(23f, 54f), 1.25f)
            drawLine(Color(0xFFA86F46), Offset(7f, 63f), Offset(23f, 63f), 1.25f)
            drawLine(Color(0xFFA86F46), Offset(54f, 57f), Offset(66f, 61f), 1.25f)
            drawCircle(paleGold, 3f, Offset(47f, 50f))
            drawLine(oldGold, Offset(24f, 66f), Offset(54f, 66f), 1.35f)
        }
    }
}

private fun doorCounter() = Path().apply {
    moveTo(23f, 65f); lineTo(23f, 35f)
    cubicTo(23f, 27f, 30f, 21f, 38f, 15f)
    cubicTo(46f, 21f, 55f, 27f, 55f, 35f)
    lineTo(55f, 65f); close()
}
