package com.example.potionsanddungeons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.first
import kotlin.math.cos
import kotlin.math.sin

/** Tags follow two mirrored arcs; their hit areas stay outside the door. */
@Composable
internal fun DoorOrbitMenu(
    viewportWidth: Dp, viewportHeight: Dp, doorCenter: Dp, doorWidth: Dp, doorHeight: Dp, floor: Dp,
    version: String, settingsLabel: String, hasSavedGame: Boolean, reportError: Boolean,
    onEnter: () -> Unit, onNewGame: () -> Unit, onNetwork: () -> Unit, onAppearance: () -> Unit,
    onRules: () -> Unit, onCatalog: () -> Unit, onLayouts: () -> Unit,
    onCards: () -> Unit, onReport: () -> Unit, onVersion: () -> Unit,
) {
    val crown = floor - doorHeight
    val tagWidth = (viewportWidth * .207f).coerceIn(146.dp, 184.dp)
    val tagHeight = 48.dp
    val nearRadius = doorWidth / 2 + tagWidth / 2 + 27.dp
    val furthestRadius = (nearRadius + 47.dp).coerceAtMost(viewportWidth / 2 - tagWidth / 2 - 24.dp)
    val heights = listOf(crown + doorHeight * .10f, crown + doorHeight * .44f, crown + doorHeight * .80f)
    val radii = listOf(nearRadius, furthestRadius, nearRadius + 12.dp)
    val settingsY = (crown - 53.dp).coerceAtLeast(117.dp)
    val bottomY = (floor + 51.dp).coerceAtMost(viewportHeight - 32.dp)
    val logoHeight = (settingsY - 60.dp).coerceIn(64.dp, 132.dp)
    val logoTop = ((settingsY - logoHeight - 36.dp) * .43f).coerceAtLeast(6.dp)

    val layout = orbitRevealOrder(hasSavedGame)
    val motion = LocalMenuMotion.current
    val sceneCamera = LocalSceneCamera.current
    val reveal = remember { Animatable(0f) }
    val timeline = remember(reveal) { reveal.asState() }
    val duration = ORBIT_TAG_DURATION_MS + (layout.size - 1) * ORBIT_TAG_STAGGER_MS
    LaunchedEffect(motion, sceneCamera, duration) {
        reveal.snapTo(0f)
        if (motion != null) {
            // Start only after the eyelids or the camera have nearly settled.
            snapshotFlow {
                motion.opening.value >= .96f && motion.ascent.value <= .075f &&
                    (sceneCamera?.value ?: 0f) <= .075f
            }.first { it }
        }
        reveal.animateTo(duration.toFloat(), tween(duration, easing = LinearEasing))
    }

    Box(Modifier.fillMaxSize()) {
        OrbitFineLines(doorCenter, settingsY, bottomY, doorHeight, radii, heights)
        DesktopGameLogo(
            Modifier.align(Alignment.TopCenter).padding(top = logoTop)
                .width(minOf(510.dp, viewportWidth - 48.dp)),
            maxMarkHeight = logoHeight,
        )
        for ((index, slot) in layout.withIndex()) {
            val tag = when (slot) {
                OrbitSlot.SETTINGS -> OrbitTag(settingsLabel, onAppearance, doorCenter, settingsY)
                OrbitSlot.NETWORK -> OrbitTag("Сетевая игра", onNetwork, doorCenter + radii[0], heights[0])
                OrbitSlot.CARDS -> OrbitTag("Мои зелья", onCards, doorCenter + radii[1], heights[1])
                OrbitSlot.CATALOG -> OrbitTag("Справочник зелий", onCatalog, doorCenter + radii[2], heights[2])
                OrbitSlot.RULES -> OrbitTag("Как играть", onRules,
                    if (hasSavedGame) doorCenter + 76.dp else doorCenter, bottomY, compact = true)
                OrbitSlot.NEW_GAME -> OrbitTag("Новая игра", onNewGame, doorCenter - 76.dp, bottomY, compact = true)
                OrbitSlot.LAYOUTS -> OrbitTag("Мои поля", onLayouts, doorCenter - radii[1], heights[1])
                OrbitSlot.ENTER -> OrbitTag(if (hasSavedGame) "Продолжить партию" else "Новая игра", onEnter,
                    doorCenter - radii[0], heights[0], primary = true)
            }
            OrbitButton(tag, if (tag.compact) 145.dp else tagWidth, tagHeight,
                doorCenter, floor - doorHeight * .49f, timeline, index)
        }
        PotionTextButton(onClick = onReport, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp, 9.dp)) {
            Text("Об ошибке", fontSize = 12.sp)
        }
        PotionTextButton(onClick = onVersion, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp, 9.dp)) {
            Text("v$version", fontSize = 11.sp)
        }
        if (reportError) {
            Text("Не удалось открыть GitHub.", modifier = Modifier.align(Alignment.BottomStart).padding(18.dp, 56.dp),
                color = AppColors.textMuted, fontSize = 12.sp)
        }
    }
}

internal enum class OrbitSlot { SETTINGS, NETWORK, CARDS, CATALOG, RULES, NEW_GAME, LAYOUTS, ENTER }

internal const val ORBIT_TAG_STAGGER_MS = 105
internal const val ORBIT_TAG_DURATION_MS = 305

internal fun orbitRevealOrder(hasSavedGame: Boolean): List<OrbitSlot> = buildList {
    add(OrbitSlot.SETTINGS)
    add(OrbitSlot.NETWORK)
    add(OrbitSlot.CARDS)
    add(OrbitSlot.CATALOG)
    add(OrbitSlot.RULES)
    if (hasSavedGame) add(OrbitSlot.NEW_GAME)
    add(OrbitSlot.LAYOUTS)
    add(OrbitSlot.ENTER)
}

internal fun orbitTagProgress(elapsedMillis: Float, index: Int): Float =
    ((elapsedMillis - index * ORBIT_TAG_STAGGER_MS) / ORBIT_TAG_DURATION_MS).coerceIn(0f, 1f)

private data class OrbitTag(
    val label: String, val action: () -> Unit, val x: Dp, val y: Dp,
    val compact: Boolean = false, val primary: Boolean = false,
)

@Composable
private fun OrbitButton(
    tag: OrbitTag, width: Dp, height: Dp, centerX: Dp, centerY: Dp,
    timeline: State<Float>, index: Int,
) {
    val appearing by remember(timeline, index) { derivedStateOf { orbitTagProgress(timeline.value, index) > 0f } }
    if (!appearing) return
    val modifier = Modifier
        .absoluteOffset(x = tag.x - width / 2, y = tag.y - height / 2)
        .width(width).heightIn(min = height)
        .graphicsLayer {
            val progress = orbitTagProgress(timeline.value, index)
            val eased = FastOutSlowInEasing.transform(progress)
            val angle = -.26f * (1f - eased)
            val radius = .69f + .31f * eased
            val dx = (tag.x - centerX).toPx()
            val dy = (tag.y - centerY).toPx()
            translationX = (dx * cos(angle) - dy * sin(angle)) * radius - dx
            translationY = (dx * sin(angle) + dy * cos(angle)) * radius - dy
            rotationZ = -12f * (1f - eased)
            scaleX = .74f + .26f * eased
            scaleY = scaleX
            alpha = (progress / .62f).coerceIn(0f, 1f)
        }
    when {
        tag.primary -> PotionButton(onClick = tag.action, modifier = modifier) { OrbitLabel(tag.label) }
        tag.compact -> PotionTextButton(onClick = tag.action, modifier = modifier) { OrbitLabel(tag.label) }
        else -> PotionOutlinedButton(onClick = tag.action, modifier = modifier) { OrbitLabel(tag.label) }
    }
}

@Composable
private fun OrbitLabel(label: String) {
    Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        fontSize = 15.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium)
}

@Composable
internal fun OrbitFineLines(center: Dp, crown: Dp, base: Dp, doorHeight: Dp, r: List<Dp>, y: List<Dp>) {
    Canvas(Modifier.fillMaxSize()) {
        val fine = Color(0xFFD1A361).copy(alpha = .23f)
        val x = center.toPx()
        val middleY = y[1].toPx()
        val top = crown.toPx()
        val bottom = base.toPx()
        val h = doorHeight.toPx()
        val gap = 9.dp.toPx()
        for (sign in listOf(-1, 1)) {
            val armX = x + (r[1].toPx() + gap) * sign
            drawPath(Path().apply {
                moveTo(x, top)
                cubicTo(x + r[1].toPx() * .67f * sign, top,
                    armX, middleY - h * .40f, armX, middleY)
                cubicTo(armX, middleY + h * .43f,
                    x + r[1].toPx() * .50f * sign, bottom, x, bottom)
            }, fine, style = Stroke(1.dp.toPx()))
            for (row in y.indices) {
                val point = Offset(x + (r[row].toPx() - 27.dp.toPx()) * sign, y[row].toPx() + 34.dp.toPx())
                drawPath(Path().apply {
                    moveTo(point.x, point.y - 3.dp.toPx())
                    lineTo(point.x + 3.dp.toPx(), point.y)
                    lineTo(point.x, point.y + 3.dp.toPx())
                    lineTo(point.x - 3.dp.toPx(), point.y)
                    close()
                }, Color(0xFFC29769).copy(alpha = .52f))
            }
        }
    }
}
