package com.example.potionsanddungeons

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/** The chapter owns objectives only. Movement, dice, potions and boss turns stay in GameEngine. */
internal class ChapterObjective(firstClasp: Cell, val exit: Cell) {
    var ground by mutableStateOf<Cell?>(firstClasp)
        private set
    var carrier by mutableStateOf<Player?>(null)
        private set
    var firstFind by mutableStateOf(false)
        private set
    var outcome by mutableStateOf(ChapterResult.IN_PROGRESS)
        private set

    fun land(player: Player): ChapterLanding {
        if (!player.alive || outcome != ChapterResult.IN_PROGRESS) return ChapterLanding.NONE
        if (carrier === player && player.position == exit) {
            outcome = ChapterResult.ESCAPED
            return ChapterLanding.ESCAPED
        }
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
        "Остатки лавки", 7,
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
        setupGame(listOf("Лада", "Мирон"), emptySet(), fixedTurnOrder = true)
        chapterObjective = ChapterObjective(clasp, exit)
    }
}
