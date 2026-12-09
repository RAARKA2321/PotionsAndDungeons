package com.example.potionsanddungeons

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class EyeLessonTest {
    @Test fun eyeMaterializesBeforeLightAndLessonOnlyAppearsUnderTheWash() {
        assertEquals(0f, EyePass.eye(0f), 0f)
        assertTrue(EyePass.eye(.26f) > .85f)
        assertEquals(0f, EyePass.light(.26f), 0f)
        assertEquals(1f, EyePass.light(.67f), 0f)
        assertEquals(0f, EyePass.lesson(.67f), 0f)
        assertEquals(0f, EyePass.door(.75f), 0f)
        assertEquals(1f, EyePass.lesson(1f), 0f)
        assertEquals(0f, EyePass.light(1f), 0f)
    }

    @Test fun lessonPromptsFollowTheActionAndWaitForExplanations() {
        fun prompt(base: EyeCue, briefed: Boolean = true, danger: Boolean = true, stun: Boolean = true,
            hand: Boolean = false, selected: Boolean = false) = presentedEyeCue(base, briefed, danger, stun, hand, selected)
        assertEquals(EyeCue.WELCOME, prompt(EyeCue.ROLL, briefed = false))
        assertEquals(EyeCue.ROLL, prompt(EyeCue.ROLL))
        assertEquals(EyeCue.DANGER, prompt(EyeCue.HAND, danger = false))
        assertEquals(EyeCue.HAND, prompt(EyeCue.HAND))
        assertEquals(EyeCue.PICK_CARD, prompt(EyeCue.HAND, hand = true))
        assertEquals(EyeCue.PLAN_CARD, prompt(EyeCue.HAND, hand = true, selected = true))
        assertEquals(EyeCue.STUN, prompt(EyeCue.ROLL_AWAY, stun = false))
        assertEquals(EyeCue.ROLL_AWAY, prompt(EyeCue.ROLL_AWAY))
    }

    @Test fun dialogueDoesNotCoverItsHighlightedTargetWhenThereIsSpace() {
        val view = Size(800f, 760f)
        val panel = Size(290f, 223f)
        for (target in listOf(Rect(730f, 100f, 780f, 150f), Rect(20f, 180f, 180f, 315f),
            Rect(16f, 470f, 310f, 730f), Rect(300f, 290f, 495f, 475f))) {
            val location = eyeDialogPosition(view, panel, listOf(target), 12f)
            assertFalse(Rect(location, panel).overlaps(target))
            assertTrue(location.x >= 12f && location.y >= 12f)
            assertTrue(location.x + panel.width <= view.width && location.y + panel.height <= view.height)
        }
    }

    @Test fun lessonUsesTheRealRollPotionHandBossAndMovementActions() {
        val game = newEyeLesson()
        playToLastBossTurn(game)
        assertEquals(EyeCue.DOOM, eyeCue(game))
        assertTrue(game.players.all { it.alive })
        assertEquals(0, game.applyAction(MatchAction.BOSS, 0, 0))
        assertEquals(EyeCue.DONE, eyeCue(game))
        assertTrue(game.gameOver)
        assertFalse(game.awaitingBossMove)
        assertEquals(0, game.pendingSteps)
        assertTrue(game.players.none { it.alive })
        assertEquals(1, game.bosses.size)
        assertEquals(0, game.bosses.single().stunnedTurns)
        assertEquals(game.players, game.eliminations.map { it.player })
        assertTrue(game.eliminations.all { it.cause == EliminationCause.DungeonSeal })
        assertEquals(0, game.applyAction(MatchAction.ROLL_INLINE, 0, 0))
        assertEquals(0, game.applyAction(MatchAction.BOSS, 0, 0))
        assertEquals(2, game.eliminations.size)
    }

    @Test fun legacyTutorialStillLetsThePlayersSurvive() {
        val game = GameEngine(true, random = Random(1093)).apply { setupTutorial() }
        playToLastBossTurn(game)
        assertFalse(game.eyeLessonFinalePending)
        assertEquals(0, game.applyAction(MatchAction.BOSS, 0, 0))
        assertFalse(game.eyeLessonEnded)
        assertFalse(game.gameOver)
        assertFalse(game.awaitingBossMove)
        assertTrue(game.players.all { it.alive })
    }

    private fun playToLastBossTurn(game: GameEngine) {
        fun act(action: MatchAction, a: Int = 0, b: Int = 0) = game.applyAction(action, a, b)
        fun finishOtherTurns() {
            repeat(8) {
                if (game.awaitingBossMove) act(MatchAction.BOSS)
                else if (game.turnOrder[game.currentTurnIndex].isBot) {
                    if (act(MatchAction.BOT) == 1) act(MatchAction.ROLL_INLINE)
                } else return
            }
            fail("The other turns did not finish: ${game.statusText}")
        }
        assertEquals(EyeCue.ROLL, eyeCue(game))
        act(MatchAction.ROLL_INLINE)
        assertEquals(EyeCue.WALK, eyeCue(game))
        assertEquals(setOf(Cell(0, 1)), eyeCells(game, EyeCue.WALK))
        assertTrue(game.isSelectableBoardCell(Cell(0, 1)))
        assertFalse(game.isSelectableBoardCell(Cell(1, 0)))
        act(MatchAction.CELL, 0, 1)
        assertEquals(EyeCue.POTION, eyeCue(game))
        act(MatchAction.POTION)
        finishOtherTurns()
        assertEquals(EyeCue.HAND, eyeCue(game))
        assertTrue(game.players[0].activeCards.contains(CardId.ATTACK))
        act(MatchAction.CARD, 0, CardId.ATTACK.ordinal)
        assertEquals(EyeCue.TARGET, eyeCue(game))
        val boss = game.bosses.single()
        assertEquals(setOf(boss.position), eyeCells(game, EyeCue.TARGET))
        assertTrue(game.isSelectableBoardCell(boss.position))
        act(MatchAction.CELL, boss.position.row, boss.position.col)
        assertTrue(boss.stunnedTurns > 0)
        assertEquals(EyeCue.ROLL_AWAY, eyeCue(game))
        act(MatchAction.ROLL_INLINE)
        assertEquals(EyeCue.ESCAPE, eyeCue(game))
        val target = Cell(0, 0)
        assertTrue(game.isSelectableBoardCell(target))
        assertTrue(target in eyeCells(game, EyeCue.ESCAPE))
        assertTrue(eyeCells(game, EyeCue.ESCAPE).all(game::isSelectableBoardCell))
        act(MatchAction.CELL, target.row, target.col)
        repeat(8) {
            if (game.awaitingBossMove) return
            assertTrue(game.turnOrder[game.currentTurnIndex].isBot)
            if (act(MatchAction.BOT) == 1) act(MatchAction.ROLL_INLINE)
        }
        fail("The last boss turn did not start")
    }
}
