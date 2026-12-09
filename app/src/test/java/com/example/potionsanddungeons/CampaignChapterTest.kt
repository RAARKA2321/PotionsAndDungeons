package com.example.potionsanddungeons

import org.junit.Assert.*
import org.junit.Test

class CampaignChapterTest {
    @Test fun firstDescentIsANormalMatchOnAnAuthoredMap() {
        val engine = CampaignChapterOne.match(83)
        assertEquals(7, engine.boardSize)
        assertEquals(listOf("Лада","Мирон"), engine.turnOrder.map { it.name })
        assertTrue(engine.potions.isNotEmpty())
        assertFalse(engine.isBoardCell(Cell(3, 3)))
        assertEquals(CampaignChapterOne.clasp, engine.chapterObjective!!.ground)
        engine.applyAction(MatchAction.ROLL_INLINE, 0, 0)
        if (engine.awaitingRollDecision) engine.applyAction(MatchAction.ACCEPT, 0, 0)
        assertTrue(engine.lastDiceRoll in 1..6)
        val before = engine.turnOrder.first().position
        val legal = before.neighbors4(engine.boardSize).first { engine.isSelectableBoardCell(it) }
        engine.applyAction(MatchAction.CELL, legal.row, legal.col)
        assertEquals(legal, engine.turnOrder.first().position)
    }

    @Test fun endingATurnOnClaspOnlyStunsOnceAndTheCarrierMustEscape() {
        val engine = CampaignChapterOne.match(83)
        val lada = engine.players[0]
        val miron = engine.players[1]
        val objective = engine.chapterObjective!!
        fun land(p: Player, from: Cell, to: Cell) {
            engine.currentTurnIndex = engine.turnOrder.indexOf(p)
            engine.awaitingBossMove = false
            engine.lastDirection = null
            engine.pendingSteps = 1
            p.position = from
            engine.applyAction(MatchAction.CELL, to.row, to.col)
        }
        land(lada, Cell(1, 2), CampaignChapterOne.clasp)
        assertSame(lada, objective.carrier)
        assertEquals(1, engine.bosses.single().stunnedTurns)
        land(miron, Cell(6, 4), CampaignChapterOne.exit)
        assertFalse(engine.gameOver)
        miron.alive = false
        land(lada, Cell(6, 2), CampaignChapterOne.exit)
        assertTrue(engine.gameOver)
        assertEquals(ChapterResult.ESCAPED, objective.outcome)
        assertEquals(0, engine.pendingSteps)
    }

    @Test fun fullNaturalChapterCanBeWonWithRegularEngineActions() {
        val wins = (0..31).mapNotNull { seed ->
            val engine = CampaignChapterOne.match(seed)
            val mission = engine.chapterObjective!!
            fun act(kind: MatchAction, cell: Cell? = null) =
                engine.applyAction(kind, cell?.row ?: 0, cell?.col ?: 0)
            repeat(240) {
                if (!engine.gameOver) {
                    val current = engine.turnOrder[engine.currentTurnIndex]
                    when {
                        engine.d4Rolls.isNotEmpty() -> act(MatchAction.D4)
                        engine.cardReveal != null -> act(MatchAction.POTION)
                        engine.awaitingBossMove -> act(MatchAction.BOSS)
                        engine.pendingChoice != null ->
                            CampaignChapterOne.layout.tiles.firstOrNull(engine::isSelectableBoardCell)
                                ?.let { act(MatchAction.CELL, it) }
                        engine.awaitingRollDecision -> act(MatchAction.ACCEPT)
                        engine.pendingSteps == 0 && !engine.canMoveAsKnight() -> act(MatchAction.ROLL_INLINE)
                        else -> {
                            val goal = mission.ground ?: if (mission.carrier === current) mission.exit else Cell(6, 5)
                            val distance = boardDistances(goal, CampaignChapterOne.layout.tiles, engine.boardSize)
                            val choices = CampaignChapterOne.layout.tiles.filter(engine::isSelectableBoardCell)
                            choices.minByOrNull { cell ->
                                val preview = engine.previewStep(cell)
                                distance.getValue(cell) * 3 + (if (preview?.risksAttack == true) 7 else 0) +
                                    (if (cell == goal && preview?.endsMovement == false) 3 else 0)
                            }?.let { act(MatchAction.CELL, it) }
                        }
                    }
                }
            }
            seed.takeIf { mission.outcome == ChapterResult.ESCAPED }
        }
        assertTrue("No full natural playthrough could carry the clasp out", wins.isNotEmpty())
    }

    @Test fun deadCarrierDropsClaspForTheSurvivor() {
        val first = Player("Лада", Cell(1,1))
        val second = Player("Мирон", Cell(1,1))
        val objective = ChapterObjective(Cell(1,1), Cell(6,3))
        assertEquals(ChapterLanding.FIRST_FIND, objective.land(first))
        first.position = Cell(4,1)
        first.alive = false
        objective.observeSurvivors(listOf(second))
        assertNull(objective.carrier)
        assertEquals(Cell(4,1), objective.ground)
        second.position = Cell(4,1)
        assertEquals(ChapterLanding.RECOVERED, objective.land(second))
        assertSame(second, objective.carrier)
        objective.observeSurvivors(emptyList())
        assertEquals(ChapterResult.LOST, objective.outcome)
    }

    @Test fun anOrdinaryMatchStillEndsWithOneSurvivor() {
        val engine = GameEngine(false)
        engine.setupGame(listOf("А", "Б"), emptySet(), fixedTurnOrder = true)
        assertNull(engine.chapterObjective)
        val player = engine.players.first()
        engine.players.last().alive = false
        engine.pendingSteps = 1
        val next = player.position.neighbors4(engine.boardSize).first { engine.isSelectableBoardCell(it) }
        engine.applyAction(MatchAction.CELL, next.row, next.col)
        assertTrue(engine.gameOver)
        assertTrue(engine.statusText.startsWith("Победитель:"))
    }
}
