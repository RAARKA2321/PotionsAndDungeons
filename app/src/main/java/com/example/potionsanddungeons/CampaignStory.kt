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
    LADA("Лада", Color(0xFF76CCCA)),
    MIRON("Мирон", Color(0xFFD7B883)),
    EYE("Красный глаз", Color(0xFFF39791)),
    NARRATOR("", Color(0xFFCCBDAC)),
}
internal data class StoryLine(val speaker: StorySpeaker, val line: String, val eyeWatches: Boolean = false)

internal object FirstDescentStory {
    private val l = StorySpeaker.LADA
    private val m = StorySpeaker.MIRON
    private val e = StorySpeaker.EYE
    private val n = StorySpeaker.NARRATOR
    val opening = listOf(
        StoryLine(n, "Из-под камней выкатывается фонарь. Стекло цело. На ручке всё ещё завязан дорожный узел пропавшего отряда."),
        StoryLine(l, "Это мой фонарь. Я дала его тем, кто спустился до нас. Если он здесь, кто-то донёс его до двери."),
        StoryLine(m, "Они искали зелье бессмертия. Так и знал, что у этой истории будет продолжение."),
        StoryLine(l, "Я иду за людьми, Мирон. Если дверь захлопнется, возвращаемся сюда. Ни шагу глубже, пока не найдём след."),
        StoryLine(n, "Где-то за прилавком звякает колокольчик. Под потолком открывается красный глаз. Он ничего не говорит.", eyeWatches = true),
    )
    val discovery = listOf(
        StoryLine(l, "Бирюза. Не камень даже, просто цветное стекло. Застёжка такая же, как у вора, который не вышел."),
        StoryLine(e, "Подними её, когда он будет смотреть."),
        StoryLine(m, "И он нас пропустит?"),
        StoryLine(e, "Не знаю. Хочу увидеть, узнает ли он её."),
        StoryLine(n, "Страж смотрит на бирюзу дольше, чем на людей. Пока он медлит, у отряда есть время отойти."),
    )
    val escaped = listOf(
        StoryLine(n, "За порогом Лада разжимает кулак. Сквозь щель видно, как Страж тянется к застёжке, а потом убирает руку."),
        StoryLine(l, "Он хотел её вернуть. На нас даже не посмотрел."),
        StoryLine(n, "Глаз остаётся по ту сторону двери. Ему важнее рука Стража, чем то, что отряд выбрался.", eyeWatches = true),
    )
    val lost = listOf(
        StoryLine(n, "Фонарь гаснет. У двери спустя несколько минут снова звенит колокольчик."),
        StoryLine(n, "Никто из отряда не возвращается."),
    )
}

@Composable
internal fun CampaignMatchScreen(onExit: () -> Unit) {
    val prefs = rememberGamePreferences("campaign_first_descent")
    var engine by remember { mutableStateOf(CampaignChapterOne.match()) }
    val outcome = engine.chapterObjective?.outcome
    LaunchedEffect(outcome) {
        if (outcome == ChapterResult.ESCAPED) prefs.put(mapOf("escaped_with_clasp" to true))
    }
    CompositionLocalProvider(LocalDesktopMatchArt provides true) {
        key(engine) {
            GameScreen(engine, onRestart = { engine = CampaignChapterOne.match() }, onOpenSettings = onExit)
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
    Box(Modifier.fillMaxSize()
        .background(Color(0xFF0E0810).copy(alpha = .62f * appear.value))
        .clickable(interactionSource = null, indication = null, onClickLabel = "Следующая реплика", onClick = onNext),
        contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.fillMaxWidth().widthIn(max = 760.dp).padding(horizontal = 27.dp, vertical = 20.dp)
            .graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 16.dp.toPx() },
            horizontalAlignment = Alignment.Start) {
            if (line.speaker == StorySpeaker.EYE || line.eyeWatches) {
                Canvas(Modifier.padding(start = 26.dp).size(144.dp, 82.dp)) {
                    val blink = (abs(phase - .83f) / .052f).coerceIn(0f, 1f)
                    val eye = center + Offset(0f, sin(phase * 6.283185f) * 4.dp.toPx())
                    drawRedEye(eye, 54.dp.toPx(), 1f, blink, Offset(.17f, -.10f))
                }
            } else if (line.speaker != StorySpeaker.NARRATOR) {
                DungeonAdventurer(line.speaker.color, active = true, stunned = false,
                    modifier = Modifier.padding(start = 34.dp).size(80.dp))
            }
            val shape = RoundedCornerShape(13.dp)
            Column(Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF38212D), Color(0xFF1B131E))), shape)
                .border(1.dp, line.speaker.color.copy(alpha = .72f), shape)
                .padding(horizontal = 20.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (line.speaker.title.isNotBlank()) Text(line.speaker.title, color = line.speaker.color,
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = .45.sp)
                Text(line.line, color = Color(0xFFFFE9DB), fontSize = 17.sp, lineHeight = 23.sp)
                PotionTextButton(onClick = onNext, modifier = Modifier.align(Alignment.End)) { Text("Дальше") }
            }
        }
    }
}
