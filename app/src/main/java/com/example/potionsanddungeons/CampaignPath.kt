package com.example.potionsanddungeons

import androidx.compose.runtime.*
import kotlin.random.Random
import kotlin.math.abs

internal data class Descent(
    val choices: String = "",
    val notes: Int = 0,
    val rescue: Int = 0,
    val crossing: Crossing? = null
) {
    val stage get() = choices.length
    val complete get() = stage == descentScenes.size
    val rescued get() = choices.firstOrNull() == '0'
    val secret get() = rescued && notes == 255 && choices.getOrNull(3) == '1' &&
        choices.getOrNull(5) == '0' && choices.getOrNull(6) == '0'
    val actors get() = if (stage == 5) listOf("Вальтер","Эдгар") else listOf("Вивьен","Феликс")
    val ending get() = when (choices.lastOrNull()) {
        '2' -> "Братья. Вивьен читает последнюю строку задом наперёд. Приказ больше не держит Эдгара. Он снова стал человеком. Вальтер протягивает руку. На этот раз он ждёт, пока брат сам за неё возьмётся. На рассвете у дороги остаются две могилы."
        '1' -> "Заказ оплачен. Феликс отдаёт покупателю тетрадь Вейна. Золота хватает на все долги. Через год в соседнем княжестве открывается первая лавка. За неделю до открытия там перестают узнавать родных."
        else -> "Тихая смерть. Вивьен возвращает котлу память Вальтера. Старик умирает, держа брата за руку. У двери остаётся Страж. Теперь ему каждую ночь снится, как двое мальчишек бегут босиком вдоль реки."
    } + "\n\n" + when (rescue) {
        3 -> "В тайнике Эмиля остался конверт с адресом. Неделю спустя туда приходит письмо без подписи. «Я знаю, где спрятан второй котёл»."
        2 -> "Из книги Эмиля выпадает портрет Марты. На обороте одной рукой десятки раз написано её имя."
        1 -> "Ключ Эмиля так и остался в сумке. На нём проступают буквы, которых раньше не было."
        else -> "Под пеплом старой лавки остались следы человека, который спустился туда уже после катастрофы."
    }
    val options get() = when (stage) {
        0 -> listOf("Доверить щит Вальтеру · прикрытие раз за главу", "Разделить доспехи · два щита", "Войти через подвал · Слепец пропустит ход")
        1 -> listOf("Искать след в оранжерее · больше зелий", "Пройти по каналу · Кукловод пропустит ход")
        2 -> listOf("Сварить настой щита", "Сварить настой скорости")
        3 -> listOf("Пропитать щиты составом", "Сберечь состав для обратного опыта")
        4 -> listOf("Войти в память через кольцо · щиты", "Проследить за ключом · лишний шаг")
        5 -> listOf("Потребовать от Вальтера правды", "Дать старику время · Страж замешкается")
        6 -> listOf("Доверить записи Вивьен", "Передать тетрадь Феликсу · два щита")
        7 -> listOf("Вернуть котлу память Вальтера", "Продать записи заказчику") +
            if (secret) listOf("Обратить приказ Вейна и освободить братьев") else emptyList()
        else -> emptyList()
    }
    fun choose(index: Int): Descent {
        require(index in options.indices)
        return copy(choices = choices + index)
    }
    fun encode() = choices + ":" + notes + ":" + rescue + (crossing?.let { ":" + it.name } ?: "")
    companion object {
        fun parse(raw: String, resting: Boolean = false): Descent {
            val parts = raw.split(':')
            require(parts.size in 2..4)
            val route = parts[0]
            val notes = parts[1].toInt()
            val rescue = parts.getOrNull(2)?.toInt() ?: 0
            require(rescue in 0..(route.length - if (resting) 0 else 1).coerceIn(0,3))
            require(route.length <= (if (resting) descentScenes.lastIndex else descentScenes.size))
            require(notes in 0 until (1 shl (route.length + if (resting) 1 else 0)))
            val crossing = parts.getOrNull(3)?.let { Crossing.valueOf(it) }
            require(crossing == null || resting || route.isNotEmpty())
            return route.fold(Descent(notes = notes, rescue = rescue, crossing = crossing)) { run, ch -> run.choose(ch.digitToInt()) }
        }
    }
}

internal data class DescentScene(val title: String, val enemy: String, val task: String,
    val rule: String, val synopsis: String, val note: String, val marks: List<Cell>, val page: Cell)

internal val descentScenes = listOf(
    DescentScene("I · Мёртвая столица", "Дозорный", "Подобрать застёжку",
        "Синий дым при первом подборе застёжки задержит погоню на ход. К арке должен подойти тот, кто несёт застёжку. Если он погибнет, её можно подобрать снова.",
        "Тридцать семь лет спустя. В таверне у старой дороги незнакомец предлагает тысячу золотых за один день работы в развалинах столицы.",
        "Из описи лавки. «Элиас Вейн, алхимик. Жилой этаж, торговый зал. Подвала нет». Ниже другой рукой приписано «А лестницу куда записать?»", emptyList(), Cell(2,5)),
    DescentScene("II · Добро пожаловать", "Слепец", "Зажечь светильники",
        "Слепец слышит шаги и преследует самого шумного героя раунда.",
        "На пороге старой лавки сухо. Кто-то только что подмёл пол и перевернул табличку на «Открыто».",
        "«Прочти перед работой. Тебя зовут Элиас Вейн. Ключ у помощника. Его зовут Эмиль. Не увольняй его опять».", listOf(Cell(3,1),Cell(1,3),Cell(3,5)), Cell(0,5)),
    DescentScene("III · Чужие следы", "Кукловод", "Осмотреть рюкзаки",
        "Каждый третий раунд Кукловод тянет ближайшего героя к себе на клетку.",
        "За лавкой — сад под стеклом. Среди корней видны пряжки дорожных сумок. Сюда уже приходили за бессмертием.",
        "«Сегодня я вспомнил голос Марты. Мальчику четыре года. Завтра попробую всё вернуть».", listOf(Cell(1,1),Cell(2,5),Cell(4,3)), Cell(0,3)),
    DescentScene("IV · Старые знакомые", "Алхимик", "Собрать реагенты",
        "Алхимик меняет содержимое колб. Пройди через котёл после сбора обоих реагентов.",
        "На дне одного из рюкзаков лежит долговая расписка. Феликс узнаёт печать человека, который нанял его тайком от остальных.",
        "«Конрад найден на третьи сутки. По документам ему двадцать шесть. Лекарь дал ему за сто».", listOf(Cell(2,1),Cell(2,5)), Cell(0,1)),
    DescentScene("V · Анатомия чуда", "Близнецы", "Снять печати",
        "Один близнец ищет ближайшего героя, другой идёт к дальнему.",
        "В лаборатории Вейна стоят весы. На левой чаше колба с надписью «Скорость». На правой — больничная ведомость целой улицы.",
        "«Котёл ничего не даёт даром. Если не указать источник, он выберет его сам».",listOf(Cell(1,1),Cell(1,5)),Cell(0,3)),
    DescentScene("VI · Четверо", "Нечто за котлом", "Сорвать печати",
        "В воспоминании ты управляешь молодым Вальтером и Эдгаром. Сорви четыре печати и доберись до порога.",
        "Лавка мага, за час до полуночи. За окнами ещё горят огни столицы. Сегодня здесь четверо воров.",
        "«Одна колба. Одна попытка. Тело всё равно умрёт. Останется лишь то, что человек помнит».",listOf(Cell(1,2),Cell(1,4),Cell(4,1),Cell(4,5)),Cell(0,3)),
    DescentScene("VII · Брат", "Страж", "Собрать обломки кольца",
        "Собери обе половины кольца и пройди через дверь. Противник идёт к ближайшему герою.",
        "Вальтер приходит в себя у ног Стража. Тот уже занёс руку, но медлит, разглядывая старика.",
        "«Никого не выпускай». Ниже рукой Эмиля приписано «Он не уточнил, кого считать чудовищем».",listOf(Cell(2,1),Cell(2,5)),Cell(0,3)),
    DescentScene("VIII · Цена бессмертия", "Хранитель", "Разомкнуть круг",
        "Пройди через три узла и вернись к порогу. Там отряд решит судьбу котла.",
        "Алхимик, должник и старый вор пришли за одной колбой. На постаменте остался только круглый след в пыли.",
        "«Для отмены приказа нужен нетронутый состав, свидетель и имя того, кто остался за дверью. Последнюю строку прочесть в обратном порядке».",listOf(Cell(1,1),Cell(1,5),Cell(3,3)),Cell(0,5))
)

internal fun Descent.match(seed: Int = Random.nextInt()): GameEngine {
    if (stage == 0) return CampaignChapterOne.match(seed)
    val scene = descentScenes[stage]
    val blocked = when (stage) {
        1 -> setOf(Cell(2,2),Cell(2,4),Cell(4,2),Cell(4,4))
        2 -> if (choices[1] == '0') setOf(Cell(2,2),Cell(3,4),Cell(4,4)) else setOf(Cell(1,2),Cell(3,2),Cell(4,4))
        3 -> setOf(Cell(1,3),Cell(3,1),Cell(3,5),Cell(5,3))
        5 -> setOf(Cell(2,1),Cell(2,5),Cell(4,3))
        6 -> setOf(Cell(1,1),Cell(1,5),Cell(3,2),Cell(3,4))
        7 -> setOf(Cell(2,2),Cell(2,4),Cell(4,2),Cell(4,4),Cell(5,3))
        else -> setOf(Cell(2,3),Cell(4,3),Cell(3,1),Cell(3,5))
    }
    val tiles = (0..6).flatMap { r -> (0..6).map { Cell(r,it) } }.toSet() - blocked
    val potions = setOf(Cell(5,1),Cell(5,5),Cell(2,0),Cell(2,6),Cell(0,2),Cell(0,4)) +
        if (stage == 2 && choices[1] == '0') setOf(Cell(4,1),Cell(4,5),Cell(1,4)) else emptySet()
    val layout = BoardLayout(scene.enemy,7,tiles,CampaignChapterOne.layout.starts,
        if (stage == 4) listOf(Cell(0,0),Cell(0,6)) else listOf(Cell(0,6)),potions)
    return GameEngine(false,random = Random(seed),animateD4 = true,offerReroll = true,
        customRules = CustomRules(board = BoardOptions(size = 7, layout = layout))).apply {
        setupGame(actors,emptySet(),fixedTurnOrder = true)
        chapterObjective = ChapterObjective(null, CampaignChapterOne.exit, this@match)
        players.forEach { chapterObjective!!.illuminate(it.position) }
        if (stage == 4 && rescue == 3) {
            bosses.forEach { it.stunnedTurns = 1 }
            addLog("Механизм Эмиля отвлекает Близнецов. Оба пропускают первый ход.")
        }
        if (stage == 6 && choices[5] == '1' || stage == 1 && choices[0] == '2' || stage == 2 && choices[1] == '1') bosses.first().stunnedTurns = 1
        val boon = when {
            stage == 1 && choices[0] == '1' || stage == 4 && choices[3] == '0' -> CardId.SHIELD
            stage == 7 && choices[6] == '1' -> CardId.SHIELD
            stage == 5 -> if (choices[4] == '0') CardId.SHIELD else CardId.SPEED
            stage == 3 -> if (choices[2] == '0') CardId.SHIELD else CardId.SPEED
            else -> null
        }
        if (boon != null) players.forEach { it.effects.add(ActiveEffect(boon, EffectCategory.PERMANENT)) }
    }
}

internal val companionAction = Cell(-1,-1)

internal fun GameEngine.canUseTalent(index: Int, cell: Cell): Boolean {
    val mission = chapterObjective ?: return false
    val hero = players.getOrNull(index) ?: return false
    if (!isCurrentPlayer(hero) || !hero.alive || gameOver || awaitingBossMove || hasPendingAction || mustSkipCurrentTurn()) return false
    if (cell == companionAction) return mission.run.stage != 5 && mission.run.rescued && !mission.companionUsed && !hero.effects.has(CardId.SHIELD)
    return if (index == 0) mission.peekRound != bossMoveTrigger && potions.any {
        it.position == cell && !it.revealed && abs(cell.row-hero.position.row)+abs(cell.col-hero.position.col) == 1
    } else mission.shadowRound == null
}

internal fun GameEngine.useTalent(cell: Cell) {
    val mission = chapterObjective ?: return
    val index = players.indexOf(turnOrder.getOrNull(currentTurnIndex))
    if (!canUseTalent(index,cell)) return
    if (cell == companionAction) {
        val hero = players[index]
        mission.companionUsed = true
        hero.effects.add(ActiveEffect(CardId.SHIELD,EffectCategory.PERMANENT))
        addLog("Вальтер прикрывает героя: " + hero.name)
    } else if (index == 0) {
        val potion = potions.first { it.position == cell }
        potion.revealed = true
        mission.peekRound = bossMoveTrigger
        addLog(players[0].name + " узнаёт зелье: " + potion.card.name)
    } else {
        mission.shadowRound = bossMoveTrigger + 1
        addLog(players[1].name + " скрывается в тени до конца хода противника.")
    }
}

internal fun GameEngine.hiddenFromGuardian(hero: Player) =
    chapterObjective?.shadowRound?.let { hero === players[1] && it == bossMoveTrigger && awaitingBossMove } == true
