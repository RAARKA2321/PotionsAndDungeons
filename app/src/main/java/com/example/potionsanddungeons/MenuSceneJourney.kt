package com.example.potionsanddungeons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

internal val LocalSceneCamera = staticCompositionLocalOf<State<Float>?> { null }
internal val LocalSceneRoute = staticCompositionLocalOf<MenuScene?> { null }

private fun blendBetween(value: Float, start: Float, end: Float): Float {
    val t = ((value - start) / (end - start)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Forward through the aperture first, then reveal the stationary preparation table. */
internal object PreparationPass {
    const val throughAt = .84f
    const val floodedAt = .35f
    fun swing(depth: Float) = blendBetween(depth, 0f, .34f)
    fun lamp(depth: Float) = blendBetween(depth, .025f, .30f)
    fun lightBridge(depth: Float) =
        blendBetween(depth, .095f, floodedAt) * (1f - blendBetween(depth, throughAt, .98f))
    fun zoom(depth: Float) = blendBetween(depth, .37f, throughAt)
    fun thresholdOpacity(depth: Float) = 1f - blendBetween(depth, .70f, throughAt)
    fun tableOpacity(depth: Float) = blendBetween(depth, throughAt, .95f)
    fun controlsOpacity(depth: Float) = 1f - blendBetween(depth, .015f, .22f)
}

// Feather the two moving edges, not the finished screens or their typography.
private fun Modifier.featherCameraEdge(camera: State<Float>, leading: Boolean) = drawWithContent {
    drawContent()
    val depth = camera.value
    val envelope = minOf(blendBetween(depth, 0f, .30f), blendBetween(1f - depth, 0f, .24f))
    val width = size.height * .25f * envelope
    if (width < 1f) return@drawWithContent
    val y = if (leading) 0f else size.height - width
    val edge = Color.Transparent
    val solid = Color.White
    val gradient = if (leading) {
        Brush.verticalGradient(
            0f to edge, .24f to solid.copy(alpha = .11f), .63f to solid.copy(alpha = .71f), 1f to solid,
            startY = y, endY = y + width
        )
    } else {
        Brush.verticalGradient(
            0f to solid, .37f to solid.copy(alpha = .71f), .76f to solid.copy(alpha = .11f), 1f to edge,
            startY = y, endY = y + width
        )
    }
    drawRect(gradient, topLeft = Offset(0f, y), size = Size(size.width, width), blendMode = BlendMode.DstIn)
}

internal enum class MenuScene(val direction: Float, val enterMillis: Int, val exitMillis: Int) {
    BOOK(1f, 690, 620),
    ALCHEMY(1f, 890, 710),
    CARTOGRAPHY(1f, 790, 680),
    SETTINGS(-1f, 890, 710),
    PREPARATION(1f, 1740, 920),
    LOBBY(1f, 620, 520),
    TUTORIAL(1f, 1850, 780);

    // The door phases already ease individually; a second easing made the walk bunch up too early.
    val timing get() = if (this == PREPARATION || this == TUTORIAL) LinearEasing else FastOutSlowInEasing
}

/** All cinematic routes from the desktop home use this host, with the same reversible soft edge. */
@Composable
internal fun MenuSceneJourney(
    target: MenuScene?,
    onDismiss: () -> Unit,
    home: @Composable () -> Unit,
    destination: @Composable (MenuScene, State<Float>, () -> Unit) -> Unit,
) {
    val travel = remember { Animatable(0f) }
    val camera = remember(travel) { travel.asState() }
    var lastScene by remember { mutableStateOf<MenuScene?>(null) }
    LaunchedEffect(target) {
        if (target != null) {
            lastScene = target
            travel.animateTo(1f, tween(target.enterMillis, easing = target.timing))
        } else if (lastScene != null) {
            val departing = checkNotNull(lastScene)
            travel.animateTo(0f, tween(departing.exitMillis, easing = departing.timing))
            lastScene = null
        }
    }
    val scene = target ?: lastScene
    val direction = scene?.direction ?: 1f
    val throughDoor = scene == MenuScene.PREPARATION
    val throughEye = scene == MenuScene.TUTORIAL
    val doorwayVisible by remember { derivedStateOf { camera.value < .96f } }
    val inTransit by remember { derivedStateOf { camera.value > 0f && camera.value < .97f } }

    Box(Modifier.fillMaxSize().background(Color(0xFF151219)).clipToBounds()) {
        if (doorwayVisible) {
            CompositionLocalProvider(LocalSceneCamera provides camera, LocalSceneRoute provides scene) {
                Box(Modifier.fillMaxSize().graphicsLayer {
                    val depth = camera.value
                    if (throughDoor && size.width > 0f && size.height > 0f) {
                        val wide = size.width > 715.dp.toPx()
                        val doorHeight = minOf(size.height * if (wide) .66f else .40f,
                            size.width * if (wide) .33f else .70f, 548.dp.toPx())
                        val floor = size.height * if (wide) .81f else .61f
                        val apertureCenter = (floor - doorHeight * .56f) / size.height
                        val closeUp = maxOf(6.8f, size.width / (doorHeight * .62f * .71f),
                            size.height / (doorHeight * .50f))
                        transformOrigin = TransformOrigin(if (wide) .497f else .50f, apertureCenter.coerceIn(0f, 1f))
                        scaleX = 1f + (closeUp - 1f) * PreparationPass.zoom(depth)
                        scaleY = scaleX
                        translationY = 0f
                        alpha = PreparationPass.thresholdOpacity(depth)
                    } else if (throughEye) {
                        alpha = EyePass.door(depth)
                    } else {
                        translationY = -size.height * .44f * depth * direction
                        scaleX = 1f + depth * .09f
                        scaleY = scaleX
                        alpha = 1f - blendBetween(depth, .27f, .92f)
                    }
                    compositingStrategy = if (depth > 0f && depth < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                }.then(if (throughDoor || throughEye) Modifier else Modifier.featherCameraEdge(camera, leading = direction < 0f))) { home() }
            }
        }
        if (scene != null) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                val depth = camera.value
                translationY = if (throughDoor || throughEye) 0f else size.height * .43f * (1f - depth) * direction
                // For the forward walk, the stationary table only appears beyond the jamb.
                alpha = when {
                    throughDoor -> PreparationPass.tableOpacity(depth)
                    throughEye -> EyePass.lesson(depth)
                    else -> blendBetween(depth, .11f, .94f)
                }
                compositingStrategy = if (depth > 0f && depth < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
            }.then(if (throughDoor || throughEye) Modifier else Modifier.featherCameraEdge(camera, leading = direction > 0f))) {
                destination(scene, camera, onDismiss)
            }
        }
        if (throughEye) EyeThreshold(camera)
        if (throughDoor) Canvas(Modifier.fillMaxSize()) {
            val depth = camera.value
            val wash = PreparationPass.lightBridge(depth)
            if (wash > 0f) {
                // This is over both scenes, so the corners fill before the lens moves.
                val passage = PreparationPass.zoom(depth)
                val focus = Offset(size.width * .50f, size.height * (.58f - passage * .07f))
                drawRect(Brush.radialGradient(
                    0f to Color(0xFFFFF3D6),
                    .49f to lerp(Color(0xFFFFD29B), Color(0xFFFFE6B5), passage),
                    1f to lerp(Color(0xFFD59357), Color(0xFFF4C287), passage),
                    center = focus, radius = size.maxDimension * (.58f + .28f * passage)),
                    alpha = wash)
                val drift = blendBetween(depth, .33f, .54f) * (1f - blendBetween(depth, .77f, .90f))
                if (drift > 0f) for (i in 0..13) {
                    val ray = Offset(size.width * (((i * 43 + 11) % 100) / 100f - .5f),
                        size.height * (((i * 29 + 21) % 94) / 100f - .46f))
                    val reach = .28f + passage * (1.25f + .12f * (i % 3))
                    drawCircle(Color(0xFFFFFCEF).copy(alpha = drift * wash * .44f),
                        (.7f + (i % 4) * .42f).dp.toPx() * (.8f + passage * .6f), focus + ray * reach)
                }
            }
        }
        if (inTransit || (target != null && doorwayVisible)) {
            // Neither scene should take clicks in flight.
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            })
        }
    }
}
