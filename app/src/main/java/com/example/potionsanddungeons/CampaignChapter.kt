package com.example.potionsanddungeons

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/** The chapter owns objectives only. Movement, dice, potions and boss turns stay in GameEngine. */
internal class ChapterObjective(firstClasp: Cell?, val exit: Cell, val run: Descent = Descent()) {
    val scene = descentScenes[run.stage]
    val briefing get() = when (run.stage) {
        0 -> "Найди синюю застёжку ◆ и пронеси её через арку ⇧ у нижней стены."
        3 -> "Собери два реагента ◆, пройди через котёл ✦ и выйди через ⇧."
        1 -> "Зажги три светильника ◆ и пройди через ⇧ любым героем."
        2 -> "Осмотри три рюкзака ◆ и пройди через ⇧ любым героем."
        5 -> "Сорви четыре печати ◆ и беги к двери ⇧."
        6 -> "Собери обе половины кольца ◆ и выйди через ⇧."
        7 -> "Разомкни три узла ◆ и вернись к порогу ⇧."
        else -> "Сними обе печати ◆ и пройди через ⇧ любым героем."
    }
    var crossing by mutableStateOf(run.crossing)
        private set

    fun crossBridge(route: Crossing) {
        check(run.stage == 0 && crossing == null)
        crossing = route
    }

    var remaining by mutableStateOf(scene.marks.toSet())
        private set
    var foundPage by mutableStateOf(false)
        private set
    var brewed by mutableStateOf(false)
        private set
    var peekRound by mutableStateOf(-1)
    var shadowRound by mutableStateOf<Int?>(null)
    var companionUsed by mutableStateOf(false)
    var enteredShop by mutableStateOf(false)
        private set
    var returning by mutableStateOf(false)
        private set
    val explored = mutableStateMapOf<Cell,Boolean>()

    fun illuminate(origin: Cell) {
        for (row in 0..6) for (col in 0..6) {
            if (kotlin.math.abs(origin.row-row) + kotlin.math.abs(origin.col-col) <= 2)
                explored[Cell(row,col)] = true
        }
    }
    val noise = mutableMapOf<Player,Int>()
    val votes = mutableStateMapOf<Int,Int>()
    var rescueDone by mutableStateOf(false)
        private set
    val rescueCell get() = if (rescueDone || run.rescue + 1 != run.stage) null else when (run.stage) {
        1 -> Cell(1,1)
        2 -> Cell(3,5)
        3 -> if (brewed) Cell(1,5) else null
        else -> null
    }
    val rescueHint get() = when (run.stage) {
        1 -> "Найти ключ Эмиля"
        2 -> "Открыть тайник Эмиля"
        3 -> "Проявить чертёж Эмиля"
        else -> ""
    }
    val camp get() = run.copy(
        crossing = crossing,
        notes = if (foundPage) run.notes or (1 shl run.stage) else run.notes,
        rescue = if (rescueDone) run.stage else run.rescue
    )
    val agreed get() = votes[0]?.takeIf { it == votes[1] }
    val goal get() = when {
        outcome == ChapterResult.LOST -> "Никто не вышел"
        outcome == ChapterResult.ESCAPED -> "Глава пройдена"
        run.stage == 0 -> carrier?.let { it.name + " с застёжкой · пройди через ⇧ любым шагом" }
            ?: if (firstFind) "Подобрать застёжку ◆" else "Осмотреть синий отблеск ◆"
        remaining.isNotEmpty() -> scene.task + " ◆ · " + (scene.marks.size - remaining.size) + "/" + scene.marks.size
        run.stage == 3 && !brewed -> "Приготовить реактив в центре ✦"
        else -> "Пройди через ⇧ любым героем на любом шаге"
    }
    var ground by mutableStateOf<Cell?>(firstClasp)
        private set
    var carrier by mutableStateOf<Player?>(null)
        private set
    var firstFind by mutableStateOf(false)
        private set
    var outcome by mutableStateOf(ChapterResult.IN_PROGRESS)
        private set

    fun canExit(player: Player, cell: Cell): Boolean =
        cell == exit && player.alive && outcome == ChapterResult.IN_PROGRESS &&
            if (run.stage == 0) carrier === player
            else remaining.isEmpty() && (run.stage != 3 || brewed)

    fun land(player: Player): ChapterLanding {
        if (!player.alive || outcome != ChapterResult.IN_PROGRESS) return ChapterLanding.NONE
        if (canExit(player, player.position)) {
            outcome = ChapterResult.ESCAPED
            return ChapterLanding.ESCAPED
        }
        if (player.position == scene.page) foundPage = true
        if (player.position == rescueCell) rescueDone = true
        if (run.stage != 0) {
            remaining = remaining - player.position
            if (remaining.isEmpty() && run.stage == 3 && player.position == Cell(3,3)) brewed = true
            return ChapterLanding.NONE
        }
        enteredShop = true
        if (carrier === player && player.position.row >= 4) returning = true
        if (ground == player.position) {
            ground = null
            carrier = player
            if (!firstFind) {
                firstFind = true
                return ChapterLanding.FIRST_FIND
            }
            return ChapterLanding.RECOVERED
        }
        return ChapterLanding.NONE
    }

    fun observeSurvivors(living: List<Player>) {
        if (outcome != ChapterResult.IN_PROGRESS) return
        val holder = carrier
        if (holder != null && holder !in living) {
            ground = holder.position
            carrier = null
        }
        if (living.isEmpty()) outcome = ChapterResult.LOST
    }
}

internal enum class ChapterResult { IN_PROGRESS, ESCAPED, LOST }
internal enum class ChapterLanding { NONE, FIRST_FIND, RECOVERED, ESCAPED }

internal object CampaignChapterOne {
    val clasp = Cell(1, 1)
    val exit = Cell(6, 3)
    private val missing = setOf(Cell(0, 0), Cell(0, 6), Cell(6, 0), Cell(6, 6),
        Cell(2, 3), Cell(3, 3), Cell(4, 3), Cell(1, 3), Cell(2, 0))
    val layout = BoardLayout(
        "Двор красильни", 7,
        (0..6).flatMap { r -> (0..6).map { c -> Cell(r, c) } }.toSet() - missing,
        listOf(Cell(6, 2), Cell(6, 4), Cell(5, 1), Cell(5, 5)),
        bossStart = Cell(1, 5),
        potions = setOf(Cell(5, 2), Cell(5, 4), Cell(4, 1), Cell(4, 5), Cell(2, 2),
            Cell(2, 4), Cell(0, 2), Cell(0, 4))
    )

    fun match(seed: Int = Random.nextInt()): GameEngine = GameEngine(
        dlcEnabled = false, random = Random(seed), animateD4 = true, offerReroll = true,
        customRules = CustomRules(board = BoardOptions(size = layout.size, layout = layout))
    ).apply {
        setupGame(Descent().actors, emptySet(), fixedTurnOrder = true)
        bosses.first().storyName = "Дозорный"
        chapterObjective = ChapterObjective(clasp, exit)
        players.forEach { chapterObjective!!.illuminate(it.position) }
    }
}
