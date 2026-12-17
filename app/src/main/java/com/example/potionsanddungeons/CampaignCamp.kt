package com.example.potionsanddungeons

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin

@Composable
internal fun ChapterGuide(mission: ChapterObjective, reopened: Boolean, close: () -> Unit) {
    BackHandler { close() }
    val run = mission.run
    AlertDialog(
        onDismissRequest = close,
        title = { Text(mission.scene.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (reopened) mission.goal else mission.briefing, color = AppColors.accent)
                Text(mission.scene.rule)
                if (run.stage == 0) mission.crossing?.let { Text(it.hint, color = AppColors.accent) }
                if (run.stage == 0 || reopened) {
                    Text("Цели и страницы ✧ засчитываются на ходу. Чтобы взять зелье, остановись на нём.")
                    Text("${run.actors[0]} распознаёт соседнее зелье раз за раунд. ${run.actors[1]} может скрыться на один ход врага раз за главу.")
                }
                if (run.stage != 5 && run.rescued && !mission.companionUsed) Text("Вальтер может дать одному герою щит раз за главу.")
                if (run.rescue + 1 == run.stage && run.stage in 1..3 && !mission.rescueDone) {
                    Text("◇ По желанию · " + mission.rescueHint +
                        if (run.stage == 3) ". Метка появится после варки." else ".",color = AppColors.accent)
                }
                if (run.stage == 4 && run.rescue == 3) Text("Механизм Эмиля отвлёк Близнецов на первый ход.")
                if (!reopened) Text("Повторить можно в меню паузы. Прогресс сохраняется у костра.",color = AppColors.textMuted)
            }
        },
        confirmButton = { PotionButton(onClick = close) { Text(if (reopened) "Вернуться" else "К игре") } }
    )
}

@Composable
private fun CampFire() {
    val time = rememberInfiniteTransition(label = "Костёр").animateFloat(0f, 1f,
        infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "Искры")
    Canvas(Modifier.fillMaxWidth().height(112.dp)) {
        val t = time.value
        val y = size.height * .81f
        val x = center.x
        val unit = size.height / 100f
        drawRect(Brush.radialGradient(listOf(Color(0x885B2734), Color.Transparent), Offset(x,y), 192*unit))
        for (side in listOf(-1,1)) {
            drawLine(Color(0xFF6C4030),Offset(x-35*unit,y+side*8*unit),Offset(x+35*unit,y-side*8*unit),
                10*unit,StrokeCap.Round)
        }
        for (i in 0..36) {
            val rise = (t * 3 + i * .618f) % 1f
            val dx = ((i%7-3)*6*(1-rise)+sin(6.283f*(rise+t)+i)*4)*unit
            val pos = Offset(x+dx,y-rise*(45+i%4*9)*unit)
            drawCircle(if (rise < .34f) Color(0x99FFDA83) else Color(0x77EF724A),
                unit*(1-rise)*9f,pos)
        }
        repeat(21) {
            val f = (t + it*.37f)%1f
            drawCircle(Color(0xFFFFBA79).copy(alpha = 1-f),unit,Offset(x+unit*(it%5-2)*16*f,y-f*77*unit))
        }
    }
}

@Composable
private fun FieldJournal(path: Descent) {
    var open by remember { mutableStateOf(false) }
    PotionTextButton(onClick = { open = !open }) {
        Text("Дневник · " + path.notes.countOneBits() + "/8 " + if (open) "▴" else "▾")
    }
    if (open) MenuPanel("Записи из лавки") {
        path.crossing?.let { Text("У моста · " + it.title, color = AppColors.accent) }
        Text("След Эмиля · " + path.rescue + "/3", color = AppColors.accent)
        if (path.rescue >= 1) Text("Найден ключ с именем помощника Вейна.")
        if (path.rescue >= 2) Text("В тайнике Эмиля лежала тетрадь с выцветшим чертежом.")
        if (path.rescue >= 3) Text("На чертеже виден механизм, который отвлекает Близнецов.")
        descentScenes.take(path.stage + 1).forEachIndexed { i, scene ->
            if (path.notes and (1 shl i) != 0) Text(scene.title + "   ·   " + scene.note)
            else Text(scene.title + "   ·   Страница не найдена", color = AppColors.textMuted)
            path.choices.getOrNull(i)?.let {
                Text(Descent(path.choices.take(i),path.notes).options[it.digitToInt()].substringBefore(" ·"), color = AppColors.accent)
            }
        }
    }
}

@Composable
internal fun CampaignBook(run: Descent, leave: () -> Unit, play: () -> Unit, reset: () -> Unit, hasProgress: Boolean) {
    MenuPage("Долги бессмертных", leave) {
        CampFire()
        MenuPanel(if (run.complete) "Эпилог" else descentScenes[run.stage].title) {
            if (run.complete) Text(run.ending) else {
                Text(descentScenes[run.stage].synopsis, fontSize = 18.sp)
                PotionButton(onClick = play, modifier = Modifier.fillMaxWidth()) {
                    Text(if (run.stage == 0) "Начать с пролога" else "Продолжить с начала главы")
                }
            }
        }
        FieldJournal(run)
        CampaignReset(reset, enabled = hasProgress)
    }
}

@Composable
private fun CampaignReset(reset: () -> Unit, enabled: Boolean = true) {
    var confirm by remember { mutableStateOf(false) }
    PotionTextButton(onClick = { confirm = true }, enabled = enabled) {
        Text("Сбросить прогресс кампании")
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Сбросить прогресс кампании?") },
        text = { Text("Пройденные главы, решения, страницы дневника и улики по следу Эмиля будут удалены на этом устройстве. Отменить сброс нельзя. Обычные партии и настройки сохранятся.") },
        confirmButton = { PotionButton(onClick = { confirm = false; reset() }) { Text("Сбросить прогресс") } },
        dismissButton = { PotionTextButton(onClick = { confirm = false }) { Text("Отмена") } }
    )
}

@Composable
internal fun FireSide(path: Descent, room: LanRoom?, mission: ChapterObjective?, leave: () -> Unit,
    reset: (() -> Unit)? = null, choose: (Int) -> Unit) {
    var talk by remember(path) { mutableIntStateOf(0) }
    val conversation = remember(path) { path.campTalk() }
    val agreed = mission?.agreed
    val finale = if (path.stage == descentScenes.lastIndex && agreed != null) path.choose(agreed) else null
    if (finale == null && talk < conversation.size) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.align(androidx.compose.ui.Alignment.Center)) { CampFire() }
            CampaignDialogue(conversation[talk]) { talk++ }
            PotionTextButton(onClick = { talk = conversation.size }, modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd)) {
                Text("К выбору")
            }
        }
        return
    }
    MenuPage(if (finale == null) "Привал · " + descentScenes[path.stage].title else "Эпилог", leave) {
        CampFire()
        MenuPanel(if (finale == null) "У костра" else "Последняя дверь") {
            Text(finale?.ending ?: path.question, fontSize = 18.sp)
            if (finale == null) {
                PotionTextButton(onClick = { talk = 0 }) { Text("Повторить разговор") }
            }
        }
        FieldJournal(finale ?: path)
        if (finale == null) {
            if (room != null) Text("Выберите один вариант вдвоём. Голос можно изменить.")
            path.options.forEachIndexed { i, option ->
                val voters = mission?.votes?.filterValues { it == i }?.keys?.sorted()?.map { path.actors[it] }.orEmpty()
                PotionOutlinedButton(onClick = { choose(i) }, modifier = Modifier.fillMaxWidth(),
                    enabled = room == null || room.connected && !room.paused) {
                    Text(option + if (voters.isEmpty()) "" else "   ·   " + voters.joinToString())
                }
            }
            if (room != null && room.hosting && agreed != null)
                PotionButton(onClick = room::advanceDescent, enabled = room.canRematch) { Text("Следующая глава") }
        }
        if (room != null && !room.connected && !room.hosting)
            PotionButton(onClick = room::reconnect, enabled = !room.busy) { Text("Переподключиться") }
        if (room?.paused == true) Text(room.status)
        if (finale != null) PotionButton(onClick = leave) { Text("К двери") }
        if (room == null && reset != null) CampaignReset(reset)
    }
}

@Composable
internal fun TalentPanel(game: GameEngine, perform: (MatchAction, Int, Int) -> Int) {
    val mission = game.chapterObjective ?: return
    val hero = game.turnOrder[game.currentTurnIndex]
    if (game.canUseTalent(game.players.indexOf(hero),companionAction)) {
        PotionOutlinedButton(onClick = { perform(MatchAction.TALENT,-1,-1) }) { Text("Щит Вальтера · раз за главу") }
    }
    if (hero === game.players[0]) {
        game.potions.filter { game.canUseTalent(0,it.position) }.forEach { potion ->
            val p = potion.position
            val side = when {
                p.row < hero.position.row -> "сверху"
                p.row > hero.position.row -> "снизу"
                p.col < hero.position.col -> "слева"
                else -> "справа"
            }
            PotionOutlinedButton(onClick = { perform(MatchAction.TALENT,p.row,p.col) }) { Text("Изучить зелье " + side) }
        }
        if (mission.peekRound == game.bossMoveTrigger) Text(
            if (supportsMovementKeys) "Наведи курсор на отмеченный флакон" else "Удерживай отмеченный флакон",
            color = AppColors.textMuted, fontSize = 14.sp)
    } else if (game.canUseTalent(1,hero.position)) {
        PotionOutlinedButton(onClick = { perform(MatchAction.TALENT,0,0) }) { Text("Скрыться · раз за главу") }
    } else if (mission.shadowRound == game.bossMoveTrigger + 1) Text("${game.players[1].name} в тени",color = AppColors.accent)
}
