package com.example.potionsanddungeons

import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.*
import kotlin.math.*

@Composable
internal fun TavernWalk(onTable: () -> Unit, onAccept: () -> Unit, inspect: (InnSpot) -> Unit) {
    WalkScene(
        title = "Последний ночлег", shortcut = "К столу", onShortcut = onTable,
        start = Offset(454f,360f), floor = InnFloor, 
        nearest = { p -> InnFloor.nearest(p)?.let { spot ->
            WalkInteraction(spot.title,spot.text,if (spot == InnSpot.WALTER) "Принять заказ" else null,
                inspect = { inspect(spot) }, accept = onAccept)
        } },
        background = { InnArt() },
        actors = { zoom ->
            WalkingPawn(InnSpot.VIVIEN.point,Color(0xffcf7490),zoom)
            WalkingPawn(InnSpot.WALTER.point,Color(0xffad916b),zoom)
        }
    )
}

@Composable
internal fun WalkingPawn(point: Offset, color: Color, zoom: Float, stride: Float? = null, lean: Float = 0f) {
    val breath by rememberInfiniteTransition(label="Дыхание").animateFloat(
        0f,1f,infiniteRepeatable(tween(1650, easing=FastOutSlowInEasing),RepeatMode.Reverse),label="Плащ")
    DungeonAdventurer(color,stride != null,false,
        Modifier.offset(((point.x-33)*zoom).dp,((point.y-48)*zoom).dp).size((66*zoom).dp).graphicsLayer {
            val step = stride ?: 0f
            translationY = -size.height * (.062f*abs(sin(step))+.012f*breath)
            rotationZ = 3.4f*sin(step) + lean
            scaleY = 1f+.015f*breath
        })
}

internal data class WalkInteraction(
    val label: String, val detail: String, val action: String?,
    val inspect: ()->Unit = {}, val accept: ()->Unit
)

@Composable
internal fun WalkScene(
    title: String, shortcut: String, onShortcut: () -> Unit,
    start: Offset, floor: WalkFloor, nearest: (Offset)->WalkInteraction?,
    locked: Boolean = false, cameraAnchor: Float = .66f,
    background: @Composable ()->Unit, actors: @Composable (Float)->Unit
) {
    var position by remember { mutableStateOf(start) }
    var reading by remember { mutableStateOf<WalkInteraction?>(null) }
    var stride by remember { mutableFloatStateOf(0f) }
    var lean by remember { mutableFloatStateOf(0f) }
    val focused = LocalWindowInfo.current.isWindowFocused
    val focus = remember { FocusRequester() }
    val keys = remember { mutableSetOf<Key>() }
    var stick by remember { mutableStateOf(Offset.Zero) }
    var run by remember { mutableStateOf(false) }
    var quiet by remember { mutableStateOf(false) }
    val near = nearest(position)
    fun interact() {
        if (locked) return
        if (reading != null) reading = null
        else if (near != null) {
            near.inspect()
            reading = near
        }
        keys.clear()
        stick = Offset.Zero
    }
    LaunchedEffect(reading,focused) {
        keys.clear()
        stick = Offset.Zero
        lean = 0f
        stride = 0f
        if (reading != null) return@LaunchedEffect
        focus.requestFocus()
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now-last)/1e9f).coerceIn(0f,.06f)
            last = now
            fun held(a: Key, b: Key) = if (a in keys || b in keys) 1f else 0f
            val keyboard = Offset(held(Key.D,Key.DirectionRight)-held(Key.A,Key.DirectionLeft),
                held(Key.S,Key.DirectionDown)-held(Key.W,Key.DirectionUp))
            val direction = if (keyboard != Offset.Zero) keyboard else stick
            val speed = when {
                quiet || Key.CtrlLeft in keys || Key.CtrlRight in keys -> 70f
                run || Key.ShiftLeft in keys || Key.ShiftRight in keys -> 248f
                else -> 142f
            }
            val next = floor.move(position,direction,speed*dt)
            val travelled = (next-position).getDistance()
            if (travelled > 0f) {
                stride = (stride + travelled*.113f) % (2f*PI.toFloat())
                lean = (next.x-position.x)/travelled * 4f
                position = next
            } else {
                stride = 0f
                lean = 0f
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xff100d17)).clipToBounds()
        .focusRequester(focus).onFocusChanged { if (!it.isFocused) keys.clear() }
        .onPreviewKeyEvent { event ->
            if (event.key == Key.Enter && reading != null && !event.isAltPressed) {
                val item = reading
                if (!locked && event.type == KeyEventType.KeyUp && item?.action != null) item.accept()
                true
            } else if (event.key == Key.E || event.key == Key.Spacebar) {
                if (event.type == KeyEventType.KeyUp) interact()
                true
            } else if (event.key in listOf(Key.W,Key.A,Key.S,Key.D,Key.DirectionUp,Key.DirectionLeft,
                    Key.DirectionDown,Key.DirectionRight,Key.ShiftLeft,Key.ShiftRight,Key.CtrlLeft,Key.CtrlRight)) {
                if (event.type == KeyEventType.KeyDown) keys.add(event.key) else keys.remove(event.key)
                true
            } else false
        }.focusable()) {
        val zoom = max(maxWidth.value/960f,maxHeight.value/640f) * 1.08f
        val origin = Offset((maxWidth.value/2-position.x*zoom).coerceIn(min(0f,maxWidth.value-960*zoom),0f),
            (maxHeight.value*cameraAnchor-position.y*zoom).coerceIn(min(0f,maxHeight.value-640*zoom-(if (supportsMovementKeys) 52f else 102f)),0f))
        Box(Modifier.fillMaxSize().pointerInput(reading) {
            if (reading == null) awaitEachGesture {
                val down = awaitFirstDown()
                focus.requestFocus()
                down.consume()
                try {
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        val delta = change.position-down.position
                        stick = if (delta.getDistance() > 7.dp.toPx()) delta else Offset.Zero
                    }
                } finally { stick = Offset.Zero }
            }
        }) {
            Box(Modifier.wrapContentSize(Alignment.TopStart,unbounded=true)) {
                Box(Modifier.offset(origin.x.dp,origin.y.dp).requiredSize((960*zoom).dp,(640*zoom).dp)) {
                    background()
                    actors(zoom)
                    WalkingPawn(position,Color(0xff739cce),zoom,stride,lean)
                }
            }
        }
        val wide = maxWidth > 620.dp
        if (locked) return@BoxWithConstraints
        val panel = Modifier.background(Color(0xf0201825),RoundedCornerShape(12.dp)).border(1.dp,Color(0xff815854),RoundedCornerShape(12.dp))
        Row(Modifier.align(if (wide) Alignment.TopStart else Alignment.TopCenter).padding(8.dp).then(panel).padding(horizontal=12.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Text(if (wide) "$title · Феликс" else title, color=AppColors.accent, fontSize=16.sp)
            Spacer(Modifier.width(12.dp))
            PotionTextButton(onClick=onShortcut) { Text(shortcut) }
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(8.dp).then(panel).padding(8.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            if (near != null) PotionButton(onClick={ interact() }) {
                Text((if (supportsMovementKeys) "E  ·  " else "") + near.label)
            } else Text(if (supportsMovementKeys) "WASD · Shift — бег · Ctrl — тихий шаг"
                else "Веди пальцем, чтобы идти",color=Color(0xfff3d8b4),fontSize=14.sp)
            if (!supportsMovementKeys) Row {
                PotionTextButton(onClick={ run=!run; quiet=false }) { Text(if(run) "✓ Бег" else "Бег") }
                PotionTextButton(onClick={ quiet=!quiet; run=false }) { Text(if(quiet) "✓ Тихий шаг" else "Тихий шаг") }
            }
        }
        reading?.let { spot ->
            Box(Modifier.fillMaxSize().background(Color(0x850c0810)).clickable { reading=null },contentAlignment=Alignment.Center) {
                Column(Modifier.padding(14.dp).widthIn(max=440.dp).then(panel).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text(spot.label,color=AppColors.accent,fontSize=20.sp)
                    Text(spot.detail,color=Color(0xfff7e7d6),fontSize=17.sp)
                    spot.action?.let { caption -> PotionButton(onClick={ spot.accept() }) { Text(caption) } }
                    PotionOutlinedButton(onClick={ reading=null }) { Text("Продолжить осмотр") }
                }
            }
        }
    }
}
