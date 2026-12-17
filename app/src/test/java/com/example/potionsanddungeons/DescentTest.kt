package com.example.potionsanddungeons

import org.junit.Assert.*
import org.junit.Test

class DescentTest {
    @Test fun campaignKeepsRulesOutOfDialogueAndGivesEachChapterItsOwnBriefing() {
        for (route in listOf("", "0", "11", "010", "0101", "01010", "010100", "0101000")) {
            val run = Descent(route)
            val mission = run.match(42).chapterObjective!!
            assertTrue(mission.briefing.contains("◆") && mission.briefing.contains("⇧"))
            val scenes = run.chapterOpening() + run.campTalk() + run.departure()
            assertFalse(scenes.any { it.line == mission.scene.rule || it.line == mission.scene.synopsis })
            assertTrue(run.campTalk().map { it.speaker }.distinct().size >= 2)
            assertTrue(run.campTalk().none { it.speaker == StorySpeaker.NARRATOR || it.speaker == StorySpeaker.EYE })
            assertFalse(run.departure(false,true).any { it.speaker == StorySpeaker.VIVIEN })
            assertFalse(run.departure(true,false).any { it.speaker == StorySpeaker.FELIX })
        }
    }

    @Test fun resetClearsOnlyCampaignProgressIncludingFirstCampAndEnding() {
        for (path in listOf("@:1:0", "010:7:2", "01010002:255:3")) {
            val data = mutableMapOf("path" to path, "escaped_with_clasp" to "true", "match" to "saved", "textSize" to "110")
            val prefs = object : GamePreferences {
                override fun values() = data.toMap()
                override fun put(changes: Map<String,Any?>) {
                    changes.forEach { (key,value) ->
                        if (value == null) data.remove(key) else data[key] = value.toString()
                    }
                }
            }
            clearCampaignProgress(prefs)
            assertEquals(mapOf("match" to "saved", "textSize" to "110"),prefs.values())
        }
    }

    @Test fun abandonedCityStoryKeepsTheEyeSilentAndUsesSurvivingSpeakers() {
        for (route in listOf("", "0", "11", "010", "0101", "01010", "010100", "0101000")) {
            val run = Descent(route)
            val scenes = riverPrelude + run.chapterOpening() + run.turningPoint(true,true) +
                run.rescueScene(true,true) + run.departure()
            assertTrue(scenes.none { it.speaker == StorySpeaker.EYE })
            for (lada in listOf(false,true)) {
                val beats = run.turningPoint(lada,!lada) + run.rescueScene(lada,!lada)
                assertTrue(beats.none { it.speaker == if (lada) StorySpeaker.FELIX else StorySpeaker.VIVIEN })
            }
        }
    }

    @Test fun rescueIsOptionalAndSurvivesRestAndReplay() {
        assertEquals(Descent("0",1),Descent.parse("0:1"))
        assertNull(Descent("01").match().chapterObjective!!.rescueCell)
        var run = Descent("0")
        repeat(3) {
            val engine = run.match(5)
            val mission = engine.chapterObjective!!
            val hero = engine.players.first()
            if (run.stage == 3) {
                assertNull(mission.rescueCell)
                mission.scene.marks.forEach { engine.teleportPlayer(hero,it) }
                engine.teleportPlayer(hero,Cell(3,3))
            }
            val target = checkNotNull(mission.rescueCell)
            assertTrue(engine.isBoardCell(target))
            engine.teleportPlayer(hero,target)
            assertTrue(mission.rescueDone)
            assertNull(mission.rescueCell)
            val saved = Descent.parse(mission.camp.encode(),resting = true)
            assertEquals(run.stage,saved.rescue)
            run = saved.choose(0)
        }
        val recording = MatchRecording(listOf("А","Б"),emptySet(),false,5,descent = run)
        val restored = MatchRecording.restore(recording.snapshot()).engine
        assertEquals(run,restored.chapterObjective!!.run)
        assertTrue(restored.bosses.all { it.stunnedTurns == 1 })
        assertTrue(run.choose(0).choose(0).choose(0).choose(0).ending.contains("Эмиля"))
    }

    @Test fun completeRouteRequiresEveryObjectiveAndRestoresEachCamp() {
        var run = Descent()
        for (choice in listOf(0,1,0,1,0,0,0,2)) {
            val engine = run.match(99)
            val chapter = engine.chapterObjective!!
            val expected = if (run.stage == 5) listOf("Вальтер","Эдгар") else listOf("Вивьен","Феликс")
            assertEquals(expected,engine.players.map { it.name })
            assertTrue(chapter.scene.marks.none { mark -> engine.potions.any { it.position == mark } })
            val hero = engine.players[0]
            fun arrive(cell: Cell) {
                assertTrue(engine.isBoardCell(cell))
                engine.teleportPlayer(hero,cell)
            }
            arrive(chapter.exit)
            assertFalse(engine.gameOver)
            arrive(chapter.scene.page)
            assertTrue(chapter.foundPage)
            chapter.ground?.let(::arrive)
            chapter.scene.marks.forEach(::arrive)
            if (run.stage == 3) {
                arrive(chapter.exit)
                assertFalse(engine.gameOver)
                arrive(Cell(3,3))
                assertTrue(chapter.brewed)
            }
            arrive(chapter.exit)
            assertTrue(engine.gameOver)
            assertEquals(ChapterResult.ESCAPED,chapter.outcome)
            val rest = Descent.parse(chapter.camp.encode(),true)
            assertEquals(chapter.camp,rest)
            run = rest.choose(choice)
            assertEquals(run,Descent.parse(run.encode()))
        }
        assertTrue(run.complete && run.secret)
        assertEquals(255,run.notes)
        assertTrue(run.ending.contains("человеком"))
    }

    @Test fun secretRequiresRescueAllPagesAndHiddenElixir() {
        assertEquals(2,Descent("1001000",255).options.size)
        assertEquals(2,Descent("0001000",254).options.size)
        assertEquals(2,Descent("0000000",255).options.size)
        assertEquals(3,Descent("0001000",255).options.size)
        assertEquals(2,Descent("0001010",255).options.size)
        assertEquals(2,Descent("0001001",255).options.size)
        assertTrue(runCatching { Descent.parse("00012:30") }.isFailure)
        assertTrue(runCatching { Descent.parse("333:0") }.isFailure)
    }

    @Test fun talentsRespectTurnsAndShadowExpires() {
        val engine = Descent().match(0)
        val potion = engine.potions.first { it.position == Cell(5,2) }
        engine.useTalent(potion.position)
        assertTrue(potion.revealed)
        assertEquals(0,engine.chapterObjective!!.peekRound)
        potion.revealed = false
        assertFalse(engine.canUseTalent(0,potion.position))
        engine.currentTurnIndex = 1
        engine.useTalent(Cell(0,0))
        engine.awaitingBossMove = true
        engine.bossMoveTrigger++
        val miron = engine.players[1]
        engine.bosses[0].position = miron.position
        assertTrue(engine.hiddenFromGuardian(miron))
        engine.triggerBossMove()
        assertTrue(miron.alive)
        assertFalse(engine.hiddenFromGuardian(miron))
        engine.currentTurnIndex = 1
        assertFalse(engine.canUseTalent(1,miron.position))
    }

    @Test fun snapshotRetainsRouteAndChoiceOfPotion() {
        val run = Descent("010",3)
        val record = MatchRecording(listOf("Ира","Лев"), emptySet(),false,42,descent = run)
        record.perform(MatchAction.TALENT,5,1)
        record.perform(MatchAction.ROLL_INLINE)
        val copy = MatchRecording.restore(record.snapshot()).engine
        assertEquals(run,copy.chapterObjective!!.run)
        assertEquals(record.engine.lastDiceRoll,copy.lastDiceRoll)
        assertTrue(copy.players.all { it.effects.has(CardId.SHIELD) })
        assertEquals(2,Descent("0101").match().bosses.size)
    }

    @Test fun companionCanOnlyProtectOneHeroPerChapter() {
        val record = MatchRecording(listOf("А","Б"),emptySet(),false,42,descent = Descent("0"))
        record.perform(MatchAction.TALENT,-1,-1)
        val game = MatchRecording.restore(record.snapshot()).engine
        assertTrue(game.players[0].effects.has(CardId.SHIELD))
        game.currentTurnIndex = 1
        assertFalse(game.canUseTalent(1,companionAction))
        assertFalse(Descent("2").match().canUseTalent(0,companionAction))
    }

    @Test fun blindGuardianFollowsNoiseAndTwinsTargetOppositeDistances() {
        val blind = Descent("0").match()
        blind.chapterObjective!!.noise[blind.players[0]] = 4
        assertEquals(listOf(blind.players[0]),blind.bossTargetCandidates(blind.bosses.first()))
        val twins = Descent("0101").match()
        twins.players[0].position = Cell(0,3)
        twins.players[1].position = Cell(6,3)
        assertEquals(listOf(twins.players[0]),twins.bossTargetCandidates(twins.bosses[0]))
        assertEquals(listOf(twins.players[1]),twins.bossTargetCandidates(twins.bosses[1]))
    }
}
