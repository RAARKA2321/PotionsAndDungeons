package com.example.potionsanddungeons

import org.junit.Assert.*
import org.junit.Test

class CampaignChapterTest {
    @Test fun storyObjectsRegisterMidRollWithoutTakingPotionsOrEndingTheTurn() {
        for (route in listOf("", "0", "00", "010", "0101", "01010", "010100", "0101000")) {
            val game = Descent(route).match(83)
            val mission = game.chapterObjective!!
            val hero = game.players.first()
            fun cross(cell: Cell) {
                hero.position = cell.neighbors4(7).first { game.isBoardCell(it) && it !in game.doors }
                game.lastDirection = null
                game.pendingSteps = 5
                game.applyAction(MatchAction.CELL,cell.row,cell.col)
                assertEquals(cell,hero.position)
                assertEquals(4,game.pendingSteps)
                assertNull(game.cardReveal)
                assertTrue(game.isCurrentPlayer(hero))
                assertFalse(game.awaitingBossMove)
            }
            cross(mission.scene.page)
            assertTrue(mission.foundPage)
            if (route.isEmpty()) {
                cross(CampaignChapterOne.clasp)
                assertSame(hero,mission.carrier)
                assertEquals(1,game.bosses.single().stunnedTurns)
                val next = hero.position.neighbors4(7).first(game::isSelectableBoardCell)
                game.applyAction(MatchAction.CELL,next.row,next.col)
                assertEquals(3,game.pendingSteps)
                assertSame(hero,mission.carrier)
                cross(Cell(5,2))
            }
            mission.scene.marks.forEach { mark ->
                cross(mark)
                assertFalse(mark in mission.remaining)
            }
            if (mission.run.stage == 3) {
                cross(Cell(3,3))
                assertTrue(mission.brewed)
            }
        }
    }

    @Test fun dashCollectsClaspBeforeReachingTheWall() {
        val game = CampaignChapterOne.match(83)
        val hero = game.players.first()
        hero.position = Cell(1,2)
        game.taranMove(hero, Direction.LEFT)
        assertEquals(Cell(1,0),hero.position)
        assertSame(hero, game.chapterObjective!!.carrier)
    }

    @Test fun oneHeroCanLeadThePartyOutMidRollInEveryChapter() {
        for (route in listOf("", "0", "00", "010", "0101", "01010", "010100", "0101000")) {
            val engine = Descent(route).match(83)
            val mission = engine.chapterObjective!!
            val hero = engine.players.first()
            val partner = engine.players.last()
            partner.position = Cell(1,2)
            fun stepThroughDoor() {
                hero.position = Cell(6,2)
                engine.lastDirection = null
                engine.pendingSteps = 5
                engine.applyAction(MatchAction.CELL, mission.exit.row, mission.exit.col)
            }
            stepThroughDoor()
            assertFalse(engine.gameOver)
            assertEquals(4, engine.pendingSteps)
            mission.ground?.let { engine.teleportPlayer(hero,it) }
            mission.scene.marks.forEach { engine.teleportPlayer(hero,it) }
            if (mission.run.stage == 3) {
                stepThroughDoor()
                assertFalse(engine.gameOver)
                engine.teleportPlayer(hero,Cell(3,3))
            }
            hero.position = Cell(6,2)
            engine.lastDirection = null
            assertEquals(StepPreview(true,false,false,false), engine.previewStep(mission.exit))
            stepThroughDoor()
            assertTrue(engine.gameOver)
            assertEquals(ChapterResult.ESCAPED,mission.outcome)
            assertEquals(0,engine.pendingSteps)
            assertFalse(engine.awaitingBossMove)
            assertTrue(partner.alive)
            assertEquals(Cell(1,2),partner.position)
        }
    }

    @Test fun firstDescentRevealsCluesInOrderAndTheEyeNeverSpeaks() {
        val hero = Player("Вивьен", Cell(5,2))
        val chapter = ChapterObjective(CampaignChapterOne.clasp,CampaignChapterOne.exit)
        assertFalse(chapter.enteredShop)
        assertFalse(chapter.goal.contains("застёж"))
        chapter.land(hero)
        assertTrue(chapter.enteredShop)
        assertFalse(chapter.returning)
        hero.position = CampaignChapterOne.clasp
        chapter.land(hero)
        assertTrue(chapter.goal.contains("застёж"))
        hero.position = Cell(4,1)
        chapter.land(hero)
        assertTrue(chapter.returning)
        val scenes = with(FirstDescentStory) {
            opening + watcher(true,true) + footsteps(true,true) + discovery(true,true) +
                retreat(true,true) + escaped(hero,false) + lost
        }
        assertFalse(scenes.any { it.eyeWatches })
        assertTrue(Descent("0").chapterOpening().any { it.eyeWatches })
        assertFalse(scenes.any { it.speaker == StorySpeaker.EYE })
        assertTrue(scenes.filter { it.eyeWatches }.all { it.speaker == StorySpeaker.NARRATOR })
    }

    @Test fun teleportCanCollectClaspAndEscapeWithoutAnotherStep() {
        val engine = CampaignChapterOne.match(83)
        val mission = engine.chapterObjective!!
        val miron = engine.players[1]
        engine.teleportPlayer(miron, CampaignChapterOne.clasp)
        assertSame(miron, mission.carrier)
        assertEquals(1, engine.bosses.single().stunnedTurns)
        engine.teleportPlayer(engine.players[0], mission.exit)
        assertFalse(engine.gameOver)
        engine.teleportPlayer(miron, mission.exit)
        assertTrue(engine.gameOver)
        assertEquals(ChapterResult.ESCAPED, mission.outcome)
        assertFalse(engine.awaitingBossMove)
    }

    @Test fun onlySurvivorsSpeakAndTheCarrierAppearsInTheFinale() {
        val engine = CampaignChapterOne.match(83)
        for ((index, hero) in engine.players.withIndex()) {
            val speaker = if (index == 0) StorySpeaker.VIVIEN else StorySpeaker.FELIX
            val lines = with(FirstDescentStory) {
                watcher(index == 0,index == 1) + footsteps(index == 0,index == 1) +
                    discovery(index == 0,index == 1) + retreat(index == 0,index == 1)
            }
            assertTrue(lines.filter { it.speaker in listOf(StorySpeaker.VIVIEN, StorySpeaker.FELIX) }
                .all { it.speaker == speaker })
            val ending = FirstDescentStory.escaped(hero, solo = true)
            assertTrue(ending.first().line.contains(hero.name))
            assertEquals(speaker, ending[1].speaker)
            assertTrue(ending[1].line.contains("меня"))
        }
    }

    @Test fun firstDescentIsANormalMatchOnAnAuthoredMap() {
        val engine = CampaignChapterOne.match(83)
        assertEquals(7, engine.boardSize)
        assertEquals(listOf("Вивьен","Феликс"), engine.turnOrder.map { it.name })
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
        for (route in listOf("", "0", "00", "01", "010", "0101", "01010", "010100", "0101000")) {
            assertTrue("No natural win on route $route", (0..63).any { winChapter(Descent(route),it) })
        }
    }

    @Test fun bridgeChoiceSurvivesReplayAndCannotBeChanged() {
        val record = MatchRecording(listOf("А","Б"),emptySet(),false,42,descent = Descent())
        record.perform(MatchAction.BRIDGE,Crossing.COIN.ordinal,0)
        assertNull(record.engine.chapterObjective!!.crossing)
        record.perform(MatchAction.BRIDGE,Crossing.COIN.ordinal,1)
        record.perform(MatchAction.BRIDGE,Crossing.CART.ordinal,1)
        val restored = MatchRecording.restore(record.snapshot()).engine
        assertEquals(Crossing.COIN,restored.chapterObjective!!.crossing)
        assertEquals(2,restored.bosses.single().stunnedTurns)
        restored.teleportPlayer(restored.players[0],CampaignChapterOne.clasp)
        assertEquals(2,restored.bosses.single().stunnedTurns)
        restored.teleportPlayer(restored.players[0],CampaignChapterOne.exit)
        val camp = restored.chapterObjective!!.camp
        assertEquals(camp,Descent.parse(camp.encode(),resting = true))
        val next = Descent.parse(camp.choose(0).encode()).match(3)
        assertEquals(Crossing.COIN,next.chapterObjective!!.crossing)
        assertFalse(next.canCrossBridge(Crossing.CART.ordinal,0))
        assertEquals(0,next.bosses.single().stunnedTurns)
    }

    @Test fun cartDelaysPatrolAndCallsOneBanditOnPickup() {
        val game = Descent().match(1)
        game.applyAction(MatchAction.BRIDGE,Crossing.CART.ordinal,0)
        assertEquals(3,game.bosses.single().stunnedTurns)
        game.players.last().position = Cell(5,6)
        game.teleportPlayer(game.players.first(),CampaignChapterOne.clasp)
        assertEquals(2,game.bosses.size)
        assertEquals(Cell(5,0),game.bosses.last().position)
        assertEquals(1,game.bosses.last().stunnedTurns)
        game.teleportPlayer(game.players.first(),CampaignChapterOne.clasp)
        assertEquals(2,game.bosses.size)
    }

    @Test fun allBridgePathsCanBeWonByWalking() {
        for (route in Crossing.entries) {
            assertTrue("No natural win on $route",(0..63).any { winChapter(Descent(),it,route) })
        }
    }

    private fun winChapter(run: Descent, seed: Int, route: Crossing? = null): Boolean {
            val engine = run.match(seed)
            if (route != null) engine.applyAction(MatchAction.BRIDGE,route.ordinal,1)
            val tiles = (0..6).flatMap { r -> (0..6).map { Cell(r,it) } }.filter(engine::isBoardCell).toSet()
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
                            tiles.firstOrNull(engine::isSelectableBoardCell)
                                ?.let { act(MatchAction.CELL, it) }
                        engine.awaitingRollDecision -> act(MatchAction.ACCEPT)
                        engine.pendingSteps == 0 && !engine.canMoveAsKnight() -> act(MatchAction.ROLL_INLINE)
                        else -> {
                            val goal = when {
                                run.stage == 0 -> mission.ground ?: if (mission.carrier === current) mission.exit else Cell(6, 5)
                                mission.remaining.isNotEmpty() -> mission.remaining.minBy {
                                    kotlin.math.abs(it.row-current.position.row) + kotlin.math.abs(it.col-current.position.col)
                                }
                                run.stage == 3 && !mission.brewed -> Cell(3,3)
                                else -> mission.exit
                            }
                            val distance = boardDistances(goal, tiles, engine.boardSize)
                            val choices = tiles.filter(engine::isSelectableBoardCell)
                            choices.minByOrNull { cell ->
                                val preview = engine.previewStep(cell)
                                distance.getValue(cell) * 3 + (if (preview?.risksAttack == true) 7 else 0) +
                                    (if (cell == goal && preview?.endsMovement == false) 3 else 0)
                            }?.let { act(MatchAction.CELL, it) }
                        }
                    }
                }
            }
            return mission.outcome == ChapterResult.ESCAPED
    }

    @Test fun deadCarrierDropsClaspForTheSurvivor() {
        val first = Player("Вивьен", Cell(1,1))
        val second = Player("Феликс", Cell(1,1))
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
