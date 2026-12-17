package com.example.potionsanddungeons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sin

internal enum class StorySpeaker(val title: String, val color: Color) {
    VIVIEN("Вивьен", Color(0xFF76CCCA)),
    FELIX("Феликс", Color(0xFFD7B883)),
    EDGAR("Эдгар Крейн", Color(0xFFFFADB4)),
    KONRAD("Конрад", Color(0xFFE2BA91)),
    EMIL("Эмиль", Color(0xFFBAD9BA)),
    ELIAS("Элиас Вейн", Color(0xFFBAD7EE)),
    YOUNG("Вальтер · 21 год", Color(0xFFC7B2EE)),
    WALTER("Вальтер Крейн", Color(0xFFC7B2EE)),
    EYE("Красный глаз", Color(0xFFF39791)),
    NARRATOR("", Color(0xFFCCBDAC)),
}
internal data class StoryLine(val speaker: StorySpeaker, val line: String, val eyeWatches: Boolean = false)

internal object FirstDescentStory {
    val opening = listOf(
        tale("На мосту у красильни двое в чужих мундирах собирают пошлину. У старшего на груди медная табличка с двери уборной."),
        felix("Простите, господин начальник. А за обратную дорогу вам платить или тому, у кого вторая половина двери?"),
        tale("Дозорный прикрывает табличку ладонью. «До заката идите куда хотите. После заката я мост не открою»."),
        vivien("Даже если вы нас узнаете?"),
        tale("«Зимой мы одному открыли. Голос его был. Даже шутку нашу про табличку помнил». Он смотрит под мост. Второй уходит к арке."),
        walter("Вон там, за телегой. В канаве что-то синее. Мне нужно рассмотреть поближе, а он глаз с нас не спускает.")
    )

    fun watcher(first: Boolean, second: Boolean, route: Crossing? = null) = buildList {
        add(tale(when (route) {
            Crossing.COIN -> "Феликс бросает монету на парапет. Дозорный трёт её о рукав, подносит к свету, снова трёт."
            Crossing.CART -> "Вальтер выбивает клин. Телега заваливается набок. Дозорный пытается вытащить сапог из-под колеса. Из-за арки свистят в ответ."
            else -> "Под навесом скрипит доска. Дозорный оборачивается и срывает с пояса свисток."
        }))
        if (second) add(felix(when (route) {
            Crossing.COIN -> "Дед такую монету в рамке держал. Хорошо бы у этого тоже нашлась рамка."
            Crossing.CART -> "В следующий раз, когда я попрошу отвлечь человека, попробуйте просто с ним заговорить."
            else -> "А ведь мы уже почти прошли. Как назло, единственная целая доска на всю улицу."
        }))
        if (first) add(vivien("Вальтер, вы руку ободрали. Дайте я посмотрю. Что вы там разглядели?"))
        add(walter("Иглу застёжки. Она у меня на плаще была. Осторожнее, под стеклом пружина."))
    }

    fun footsteps(first: Boolean, second: Boolean) = buildList {
        add(tale("С моста доносится звон. Дозорный натягивает поперёк дороги цепь."))
        if (first) add(vivien("Вы сказали, застёжка ваша. Когда же вы её здесь потеряли?"))
        if (second && !first) add(felix("Давно у вас здесь вещи по канавам лежат?"))
        add(walter("Тогда на углу продавали груши. Одну давали попробовать. Мы с братом ходили по очереди."))
    }

    fun discovery(first: Boolean, second: Boolean, foundBySecond: Boolean = !first, route: Crossing? = null) = listOf(
        if (second && foundBySecond) felix("Подержите меня за ворот. Ещё чуть-чуть… Есть! Эй, она у меня в руке щёлкнула.")
        else vivien("Застёжка. Под стеклом маленькие зубцы. Стойте, тут ещё и ампула…"),
        tale(if (route == Crossing.CART) "На грохот у арки появляется второй разбойник. Ампула лопается. Обоих на мгновение скрывает синий дым."
            else "Лопается крошечная ампула. По мостовой стелется синий дым. Со стороны моста слышен кашель."),
        walter("Плоской стороной к ладони! Видите над аркой вывеску с сердцем? Туда и вставьте иглу.")
    )

    fun retreat(first: Boolean, second: Boolean) = buildList {
        add(tale("На выцветшей вывеске проступает золотая надпись. «Элиас Вейн. Лекарства от забывчивости»."))
        if (first) add(vivien("У меня в академии за его книгу давали годовую стипендию. За один переплёт."))
        if (second) add(felix("Вот за этим сюда и стоило идти. В переплётах я кое-что понимаю."))
    }

    fun escaped(carrier: Player, solo: Boolean) = listOf(
        tale("${carrier.name} прижимает застёжку к вывеске. В стене поворачивается целая секция полок."),
        StoryLine(if (carrier.name == StorySpeaker.FELIX.title) StorySpeaker.FELIX else StorySpeaker.VIVIEN,
            if (solo) "Вальтер, прикройте меня! Я попробую удержать дверь." else "Скорее внутрь, пока за нами не ввалились остальные!"),
        tale("Полки сходятся. На прилавке тихо звякает колокольчик."),
        tale("Вальтер достаёт иголку. На разорванной перчатке Вивьен появляются два крошечных стежка крестом."),
        walter("Так до дома хватит. А дома подложите кусочек замши. Там, где рвётся один раз, потом рвётся всегда.")
    )

    val lost = listOf(tale("До двери никто не добрался. Под вечер трактирщик убирает с окна три нетронутые миски."))
}

internal fun clearCampaignProgress(prefs: GamePreferences) {
    prefs.put(mapOf("path" to null, "escaped_with_clasp" to null))
}

@Composable
internal fun CampaignMatchScreen(onExit: () -> Unit) {
    val prefs = rememberGamePreferences("campaign_immortal_debts")
    val saved = remember { prefs.values()["path"].orEmpty() }
    var hasProgress by remember { mutableStateOf(saved.isNotEmpty() || prefs.values()["escaped_with_clasp"] == "true") }
    var run by remember { mutableStateOf(runCatching { Descent.parse(saved.removePrefix("@"), saved.startsWith("@")) }.getOrDefault(Descent())) }
    var resting by remember { mutableStateOf(saved.startsWith("@") && !run.complete) }
    var playing by remember { mutableStateOf(false) }
    fun resetCampaign() {
        clearCampaignProgress(prefs)
        hasProgress = false
        run = Descent()
        resting = false
        playing = false
    }
    fun save(next: Descent, atFire: Boolean) {
        prefs.put(mapOf("path" to (if (atFire) "@" else "") + next.encode()))
        hasProgress = true
        run = next
        resting = atFire
    }
    BackHandler { onExit() }
    if (resting) {
        FireSide(run, null, null, onExit, reset = ::resetCampaign) { choice ->
            val next = run.choose(choice)
            save(next,false)
            playing = !next.complete
        }
        return
    }
    if (!playing || run.complete) {
        CampaignBook(run, onExit, { playing = true }, ::resetCampaign, hasProgress)
        return
    }
    var engine by remember(run) { mutableStateOf(run.match()) }
    val mission = checkNotNull(engine.chapterObjective)
    LaunchedEffect(mission.outcome) {
        if (mission.outcome == ChapterResult.ESCAPED) {
            prefs.put(mapOf("path" to "@" + mission.camp.encode(), "escaped_with_clasp" to true))
        }
    }
    CompositionLocalProvider(LocalDesktopMatchArt provides true) {
        key(engine) {
            GameScreen(engine, onRestart = { engine = run.match() }, onOpenSettings = onExit,
                onCamp = { save(mission.camp,true) })
        }
    }
}

/** The training Eye drawing is shared; story conversations never highlight answers or issue commands. */
@Composable
internal fun CampaignDialogue(line: StoryLine, onNext: () -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
    val phase by rememberInfiniteTransition(label = "Взгляд").animateFloat(0f, 1f,
        infiniteRepeatable(tween(5100, easing = LinearEasing)), label = "Моргание в разговоре")
    BoxWithConstraints(Modifier.fillMaxSize()
        .background(Brush.verticalGradient(listOf(Color(0x510E0810),Color(0xDD110B17))))
        .clickable(interactionSource = null, indication = null, onClickLabel = "Следующая реплика", onClick = onNext),
        contentAlignment = Alignment.BottomCenter) {
        val compact = maxHeight < 500.dp || maxWidth < 600.dp
        val portrait = minOf(maxHeight * (if (compact) .47f else .50f),maxWidth * .62f,420.dp)
        val right = line.speaker == StorySpeaker.FELIX || line.speaker == StorySpeaker.EDGAR || line.speaker == StorySpeaker.KONRAD
        val eyeVisible = line.speaker == StorySpeaker.EYE || line.eyeWatches
        val hasCard = !eyeVisible && line.speaker != StorySpeaker.NARRATOR
        val wide = hasCard && maxWidth >= 560.dp && maxWidth >= maxHeight
        val frame = Modifier.widthIn(max = 1120.dp).fillMaxWidth()
            .padding(horizontal = if (compact) 12.dp else 30.dp, vertical = if (compact) 8.dp else 26.dp)
            .graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 16.dp.toPx() }
        if (wide) {
            val height = minOf(maxHeight - 76.dp, maxWidth * .64f, 620.dp).coerceAtLeast(1.dp)
            val card = Modifier.size(height / 2, height)
            Row(frame, verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 22.dp)) {
                if (!right) StoryPortrait(line.speaker, card)
                DialoguePanel(line, right, compact, onNext, Modifier.weight(1f))
                if (right) StoryPortrait(line.speaker, card)
            }
        } else {
            Column(frame, horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (eyeVisible) {
                    Canvas(Modifier.size(portrait, portrait * .65f)) {
                        val blink = (abs(phase - .83f) / .052f).coerceIn(0f, 1f)
                        val eye = center + Offset(0f, sin(phase * 6.283185f) * 4.dp.toPx())
                        drawRedEye(eye, size.width * .38f, 1f, blink, Offset(.17f, -.10f))
                    }
                } else if (hasCard) {
                    val height = minOf(this@BoxWithConstraints.maxHeight * .55f, this@BoxWithConstraints.maxWidth * 1.3f, 590.dp)
                    StoryPortrait(line.speaker, Modifier.size(height / 2, height))
                }
                DialoguePanel(line, right, compact, onNext, Modifier.fillMaxWidth().weight(1f, fill = false))
            }
        }
    }
}

@Composable
private fun DialoguePanel(line: StoryLine, right: Boolean, compact: Boolean, onNext: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(13.dp)
    Column(modifier
        .background(Brush.verticalGradient(listOf(Color(0xFF38212D), Color(0xFF1B131E))), shape)
        .border(1.dp, line.speaker.color.copy(alpha = .72f), shape)
        .padding(horizontal = if (compact) 14.dp else 26.dp, vertical = if (compact) 7.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (line.speaker.title.isNotBlank()) Text(line.speaker.title, color = line.speaker.color,
            modifier = Modifier.align(if (right) Alignment.End else Alignment.Start),
            fontSize = if (compact) 18.sp else 24.sp, fontWeight = FontWeight.Bold, letterSpacing = .45.sp)
        key(line) {
            Text(line.line, modifier = Modifier.weight(1f,fill = false).verticalScroll(rememberScrollState()),
                color = Color(0xFFFFE9DB), fontSize = if (compact) 17.sp else 21.sp,
                lineHeight = if (compact) 22.sp else 29.sp)
        }
        PotionTextButton(onClick = onNext, modifier = Modifier.align(Alignment.End)) { Text("Дальше") }
    }
}
