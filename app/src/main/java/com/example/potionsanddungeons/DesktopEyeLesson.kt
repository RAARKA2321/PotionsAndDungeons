package com.example.potionsanddungeons

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

internal object EyePass {
    private fun ease(x: Float, from: Float, to: Float): Float {
        val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
    fun eye(t: Float) = ease(t, .04f, .30f) * (1f - ease(t, .50f, .68f))
    fun light(t: Float) = ease(t, .33f, .65f) * (1f - ease(t, .79f, .985f))
    fun door(t: Float) = 1f - ease(t, .62f, .72f)
    fun lesson(t: Float) = ease(t, .68f, .88f)
}

private val ruby = Color(0xFFF46E6B)

internal fun DrawScope.drawRedEye(center: Offset, radius: Float, opacity: Float, open: Float, gaze: Offset = Offset.Zero) {
    if (opacity <= 0f) return
    val spread = radius * 1.85f
    drawCircle(Brush.radialGradient(
        0f to Color(0xFFED3F4D).copy(alpha = opacity * .40f),
        .44f to Color(0xFFC82442).copy(alpha = opacity * .28f),
        1f to Color.Transparent, center = center, radius = spread), spread, center)
    val height = radius * (.19f + .62f * open)
    val rim = Path().apply {
        moveTo(center.x - radius, center.y)
        quadraticTo(center.x, center.y - height, center.x + radius, center.y)
        quadraticTo(center.x, center.y + height, center.x - radius, center.y)
        close()
    }
    drawPath(rim, Color(0xFF2D0A20), alpha = opacity)
    drawPath(rim, ruby, alpha = opacity * .8f, style = Stroke((radius * .027f).coerceAtLeast(1f)))
    val iris = height * .44f
    val pupil = center + Offset(gaze.x * radius * .20f, gaze.y * height * .12f)
    clipPath(rim) {
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFBE91), Color(0xFFEF5359), Color(0xFF91152D)),
            pupil, iris), iris, pupil, alpha = opacity)
        drawOval(Color(0xFF2A1021), pupil - Offset(iris * .17f, iris * .82f),
            Size(iris * .34f, iris * 1.64f), alpha = opacity)
        drawCircle(Color(0xFFFFD4A9), iris * .16f, pupil - Offset(iris * .26f, iris * .38f), alpha = opacity)
    }
}

@Composable
internal fun EyeThreshold(camera: State<Float>) = Canvas(Modifier.fillMaxSize()) {
    val t = camera.value
    val focus = Offset(size.width * .50f, size.height * if (size.width > size.height * .83f) .58f else .47f)
    val light = EyePass.light(t)
    if (light > 0f) {
        drawRect(Brush.radialGradient(
            .0f to Color(0xFFFBA5A0), .40f to Color(0xFFE96360), 1f to Color(0xFF9F283F),
            center = focus, radius = size.maxDimension * .79f), alpha = light)
    }
    val eye = EyePass.eye(t)
    if (eye > 0f) {
        val radius = size.minDimension * (.075f + .085f * t)
        for (i in 0..15) {
            val angle = i * 2.399f
            val reach = radius * (1.04f + i % 4 * .24f + (1f - eye) * .30f)
            val point = focus + Offset(kotlin.math.cos(angle) * reach, kotlin.math.sin(angle) * reach * .63f)
            drawCircle(ruby.copy(alpha = eye * .62f), (.8f + i % 4 * .62f).dp.toPx(), point)
        }
        drawRedEye(focus, radius, eye, (t / .28f).coerceIn(0f, 1f))
    }
}

internal enum class EyeCue(val step: Int, val heading: String, val line: String) {
    WELCOME(1, "Последний на поле", "Это твоя фишка. В настоящей партии побеждает последний, кто останется на поле. Здесь потренируемся пережить два раунда."),
    ROLL(1, "Кубик", "Брось кубик: он решает, сколько шагов у тебя будет."),
    ROLLING(1, "Кубик", "Дождись броска."),
    WALK(2, "Первый шаг", "Ходи по соседним клеткам, без диагоналей. Шагни на золотую клетку со склянкой."),
    POTION(2, "Зелье", "Склянка прерывает движение. Из неё выпала «Атака»: это активная карта, она останется в руке, пока ты её не сыграешь."),
    WAIT(2, "Чужой ход", "Дай напарнику сделать ход. Когда все игроки сделали ход, очередь босса."),
    GUARD(2, "Босс приближается", "Босс идёт за ближайшим игроком. Смотри, куда он встанет."),
    DANGER(3, "Зона атаки", "Красные клетки показывают, куда достаёт босс. Он атакует в свой ход, так что у тебя ещё есть время уйти."),
    HAND(3, "Карта в руке", "Открой руку. Активную карту лучше сыграть до броска."),
    PICK_CARD(3, "Выбери «Атаку»", "Нажми на карту. Выбор ещё не тратит её: сначала можно прочитать, что она делает."),
    PLAN_CARD(3, "Проверь цель", "Нажми «К выбору цели». На поле увидишь, до кого достанет карта."),
    CONFIRM(3, "Разыграть карту", "«Атака» действует на соседнюю клетку по прямой. Нажми «Сыграть карту», чтобы выбрать цель."),
    TARGET(3, "Твоя цель", "Нажми на клетку босса. Карта оглушит его, а ты сможешь продолжить ход."),
    STUN(4, "Босс оглушён", "В панели босса видно оглушение. Он пропустит следующий ход, но красная зона снова станет опасной, когда он очнётся."),
    ROLL_AWAY(4, "Пора отойти", "Теперь снова брось кубик и приготовься отступить."),
    ESCAPE(4, "Отойди от босса", "Выбери подсвеченную клетку вне зоны удара. Некоторые соседние клетки всё ещё рядом с боссом."),
    LAST(4, "Конец раунда", "Теперь напарник походит, а босс пропустит свой ход из-за оглушения."),
    DOOM(4, "Выход исчезает", "Страж пропустил ход. Но послушай: это уже не его шаги. Подземелье смыкается."),
    DONE(4, "Никто не выжил", "Ты всё сделал правильно. Так закончилась их вылазка: никому ещё не удалось покорить это подземелье."),
}

internal fun eyeCue(engine: GameEngine, rolling: Boolean = false, aiming: Boolean = false): EyeCue {
    if (engine.eyeLessonEnded) return EyeCue.DONE
    if (engine.eyeLessonFinalePending) return EyeCue.DOOM
    if (engine.cardReveal != null) return EyeCue.POTION
    if (engine.bossMoveTrigger >= 2 || engine.bossMoveTrigger == 1 && !engine.attackCardPlayed &&
        engine.players.firstOrNull()?.activeCards?.contains(CardId.ATTACK) == false) return EyeCue.LAST
    if (engine.awaitingBossMove) return EyeCue.GUARD
    if (engine.turnOrder.getOrNull(engine.currentTurnIndex)?.isBot == true) {
        return if (engine.bossMoveTrigger == 0) EyeCue.WAIT else EyeCue.LAST
    }
    if (aiming) return EyeCue.CONFIRM
    if (engine.pendingChoice != null) return EyeCue.TARGET
    if (engine.attackCardPlayed) return if (engine.pendingSteps > 0 && !rolling) EyeCue.ESCAPE else EyeCue.ROLL_AWAY
    if (engine.bossMoveTrigger == 1) return EyeCue.HAND
    if (rolling) return EyeCue.ROLLING
    return if (engine.pendingSteps > 0) EyeCue.WALK else EyeCue.ROLL
}

internal fun presentedEyeCue(base: EyeCue, briefed: Boolean, dangerSeen: Boolean, stunSeen: Boolean,
    handOpen: Boolean, planVisible: Boolean): EyeCue = when {
    !briefed && base == EyeCue.ROLL -> EyeCue.WELCOME
    !dangerSeen && base == EyeCue.HAND -> EyeCue.DANGER
    !stunSeen && base == EyeCue.ROLL_AWAY -> EyeCue.STUN
    base == EyeCue.HAND && handOpen -> if (planVisible) EyeCue.PLAN_CARD else EyeCue.PICK_CARD
    else -> base
}

internal fun eyeCells(engine: GameEngine, cue: EyeCue): Set<Cell> = when (cue) {
    EyeCue.WELCOME -> setOfNotNull(engine.players.firstOrNull()?.position)
    EyeCue.WALK -> engine.potions.filter { engine.isSelectableBoardCell(it.position) }.map { it.position }.toSet()
    EyeCue.WAIT -> setOfNotNull(engine.turnOrder.getOrNull(engine.currentTurnIndex)?.position)
    EyeCue.GUARD, EyeCue.LAST, EyeCue.DOOM -> engine.bosses.map { it.position }.toSet()
    EyeCue.DANGER -> engine.bossAttackZoneCells() + engine.bosses.map { it.position }
    EyeCue.TARGET -> engine.bosses.map { it.position }.filter(engine::isSelectableBoardCell).toSet()
    EyeCue.ESCAPE -> {
        val options = Direction.entries.mapNotNull(engine::directionalMoveTarget).toSet()
        val zone = engine.bossAttackZoneCells()
        val boss = engine.bosses.firstOrNull()
        val safe = options.filter { cell ->
            boss == null || cell !in zone &&
                kotlin.math.abs(cell.row - boss.position.row) + kotlin.math.abs(cell.col - boss.position.col) >
                engine.bossAttackRadiusBonus
        }.toSet()
        safe.ifEmpty { options }
    }
    else -> emptySet()
}

internal val LocalEyeSpots = staticCompositionLocalOf<EyeSpots?> { null }
internal enum class EyeMark { ROLL, HAND, ATTACK, PLAN, CONFIRM, BOSS_STATUS, FINISH }

internal class EyeSpots {
    val bounds = mutableStateMapOf<Any, Rect>()
}

@Composable
internal fun eyeSpot(mark: Any?): Modifier {
    val spots = LocalEyeSpots.current
    if (spots == null || mark == null) return Modifier
    DisposableEffect(spots, mark) { onDispose { spots.bounds.remove(mark) } }
    return Modifier.onGloballyPositioned { spots.bounds[mark] = it.boundsInRoot() }
}

internal fun eyeDialogPosition(view: Size, panel: Size, targets: List<Rect>, inset: Float): Offset {
    val mx = (view.width - panel.width - inset).coerceAtLeast(inset)
    val my = (view.height - panel.height - inset).coerceAtLeast(inset)
    val left = inset
    val upper = (view.height * .20f).coerceIn(inset, my)
    val centralX = ((view.width - panel.width) / 2f).coerceIn(inset, mx)
    val middleY = ((view.height - panel.height) / 2f).coerceIn(inset, my)
    val lowerY = (view.height * .73f - panel.height / 2f).coerceIn(inset, my)
    val candidates = listOf(Offset(left, upper), Offset(left, middleY), Offset(left, lowerY),
        Offset(centralX, upper), Offset(centralX, lowerY),
        Offset(mx, upper), Offset(mx, middleY), Offset(mx, lowerY),
        Offset(centralX, inset), Offset(centralX, my), Offset(left, inset), Offset(mx, my))
    return candidates.minBy { pos ->
        targets.sumOf { rect ->
            val r = rect.inflate(inset / 2f)
            val w = (minOf(r.right, pos.x + panel.width) - maxOf(r.left, pos.x)).coerceAtLeast(0f)
            val h = (minOf(r.bottom, pos.y + panel.height) - maxOf(r.top, pos.y)).coerceAtLeast(0f)
            (w * h).toDouble()
        }
    }
}

@Composable
internal fun EyeGuide(cue: EyeCue, targets: Set<Any>, origin: Offset, advance: (() -> Unit)? = null) {
    val spots = LocalEyeSpots.current ?: return
    val motion = rememberInfiniteTransition(label = "Дыхание глаза")
    val pulse = motion.animateFloat(
        .44f, .94f, infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Красный контур")
    val phase = motion.animateFloat(0f, 1f, infiniteRepeatable(tween(4700, easing = LinearEasing)), label = "Моргание")
    val appear = remember { Animatable(0f) }
    LaunchedEffect(cue) { appear.snapTo(0f); appear.animateTo(1f, tween(230, easing = FastOutSlowInEasing)) }
    val shapes = targets.mapNotNull { spots.bounds[it]?.takeIf { rect -> rect.width > 0 && rect.height > 0 } }
        .map { it.translate(-origin) }
    val density = LocalDensity.current
    var panelSize by remember { mutableStateOf(Size(0f, 0f)) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panelWidth = (maxWidth * .36f).coerceIn(228.dp, 350.dp).coerceAtMost((maxWidth - 24.dp).coerceAtLeast(1.dp))
        val view = with(density) { Size(maxWidth.toPx(), maxHeight.toPx()) }
        val inset = with(density) { 12.dp.toPx() }
        val place = eyeDialogPosition(view,
            Size(with(density) { panelWidth.toPx() }, panelSize.height.takeIf { it > 0 } ?: with(density) { 231.dp.toPx() }),
            shapes, inset)
        Canvas(Modifier.matchParentSize()) {
            val path = Path()
            shapes.forEach { rect -> path.addRoundRect(RoundRect(rect.inflate(3.dp.toPx()), CornerRadius(8.dp.toPx()))) }
            clipPath(path, ClipOp.Difference) { drawRect(Color(0xFF100811).copy(alpha = if (shapes.isEmpty()) .12f else .30f)) }

            val drift = kotlin.math.sin(phase.value * 2f * kotlin.math.PI.toFloat()) * 4.dp.toPx()
            val eye = place + Offset(63.dp.toPx(), 35.dp.toPx() + drift + 10.dp.toPx() * (1f - appear.value))
            val focal = shapes.minByOrNull { (it.center - eye).getDistance() }?.center
            val delta = (focal ?: (eye + Offset(24.dp.toPx(), 25.dp.toPx()))) - eye
            val gaze = delta / delta.getDistance().coerceAtLeast(1f)
            shapes.take(5).forEach { target ->
                val ray = target.center - eye
                val length = ray.getDistance()
                if (length > 28.dp.toPx()) {
                    val unit = ray / length
                    val across = Offset(-unit.y, unit.x) * 19.dp.toPx()
                    val beam = Path().apply {
                        moveTo(eye.x, eye.y)
                        lineTo(target.center.x + across.x, target.center.y + across.y)
                        quadraticTo(target.center.x + unit.x * 15.dp.toPx(), target.center.y + unit.y * 15.dp.toPx(),
                            target.center.x - across.x, target.center.y - across.y)
                        close()
                    }
                    drawPath(beam, Brush.linearGradient(0f to Color(0xFFFF685E).copy(alpha = .23f),
                        .6f to Color(0xFFF74755).copy(alpha = .05f),
                        1f to Color(0xFFF74755).copy(alpha = .19f), start = eye, end = target.center),
                        alpha = appear.value * pulse.value)
                }
            }
            shapes.forEach { rect ->
                val rim = rect.inflate(3.dp.toPx())
                val corner = CornerRadius(8.dp.toPx())
                drawRoundRect(Brush.radialGradient(listOf(Color(0xFFFF5A66).copy(alpha = .20f * pulse.value), Color.Transparent),
                    rect.center, rect.size.maxDimension.coerceAtLeast(1f) * .72f), rim.topLeft, rim.size, corner)
                drawRoundRect(Color(0xFFFF5263).copy(alpha = .22f + .28f * pulse.value), rim.topLeft, rim.size, corner,
                    style = Stroke(6.dp.toPx()))
                drawRoundRect(Color(0xFFFFA092).copy(alpha = .48f + .44f * pulse.value), rim.topLeft, rim.size, corner,
                    style = Stroke(1.5.dp.toPx()))
            }

            val wink = (1f - kotlin.math.abs(phase.value - .79f) / .035f).coerceIn(0f, 1f)
            val open = (1f - wink) * (.24f + .76f * appear.value)
            val radius = 49.dp.toPx()
            repeat(10) { n ->
                val angle = n * 2.399f + phase.value * 2f * kotlin.math.PI.toFloat()
                val reach = radius * (1.05f + (n % 3) * .17f)
                val mote = eye + Offset(kotlin.math.cos(angle) * reach, kotlin.math.sin(angle) * reach * .35f)
                drawCircle(ruby.copy(alpha = appear.value * (.15f + .3f * pulse.value)), (1f + n % 3 * .4f).dp.toPx(), mote)
            }
            drawRedEye(eye, radius, appear.value, open, gaze)
        }
        val shape = RoundedCornerShape(16.dp)
        Box(Modifier.offset { IntOffset(place.x.roundToInt(), place.y.roundToInt()) }
            .width(panelWidth).heightIn(max = (maxHeight - 24.dp).coerceAtLeast(1.dp))
            .onGloballyPositioned { panelSize = Size(it.size.width.toFloat(), it.size.height.toFloat()) }
            .graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 8.dp.toPx() }) {
            Canvas(Modifier.padding(start = 53.dp, top = 56.dp).size(18.dp, 15.dp)) {
                val tail = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(size.width * .45f, 0f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(tail, Color(0xFFC76A76))
            }
            Column(Modifier.padding(top = 69.dp)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF301C2B), Color(0xFF1A111D))), shape)
                .border(1.dp, Color(0xFFC76A76), shape)
                .verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Красный глаз  /  ${cue.step} из 4", color = Color(0xFFF4A7A3), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(cue.heading, color = Color(0xFFFFDDC1), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(cue.line, color = Color(0xFFF2E4E3), fontSize = 14.sp, lineHeight = 19.sp)
                if (advance != null) PotionOutlinedButton(onClick = advance, modifier = Modifier.align(Alignment.End)) {
                    Text("Продолжить")
                }
            }
        }
    }
}

@Composable
internal fun EyeLessonCurtain(amount: State<Float>) = Canvas(Modifier.fillMaxSize()) {
    val t = amount.value
    if (t <= 0f) return@Canvas
    val focus = Offset(size.width * .43f, size.height * .42f)
    val radius = (size.maxDimension * (.16f + .98f * t)).coerceAtLeast(1f)
    val shadow = Color(0xFF190F1D)
    drawRect(shadow, alpha = t * .72f)
    drawCircle(Brush.radialGradient(
        0f to Color(0xFFCF4A57), .32f to Color(0xFF8E273D),
        .74f to Color(0xFF431827), 1f to shadow.copy(alpha = 0f), center = focus, radius = radius,
    ), radius, focus, alpha = t)
    // At full strength the silhouettes disappear under the red wash, not mid-frame.
    drawRect(shadow, alpha = ((t - .76f) / .24f).coerceIn(0f, 1f))
}

internal fun newEyeLesson() = GameEngine(true, random = kotlin.random.Random(1093)).apply {
    setupTutorial(scriptedFinale = true)
}
