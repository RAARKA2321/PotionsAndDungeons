package com.example.potionsanddungeons

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopHandTrayTest {
    @Test
    fun privateHandCannotFollowATurnChange() {
        val red = Player("A", Cell(0, 0))
        val blue = Player("B", Cell(4, 4))
        red.activeCards.add(CardId.ATTACK)
        blue.activeCards.add(CardId.MAGNET)
        assertTrue(mayShowDesktopHand(red, red, blocked = false))
        assertFalse(mayShowDesktopHand(red, blue, blocked = false))
        assertFalse(mayShowDesktopHand(red, red, blocked = true))
        assertFalse(mayShowDesktopHand(null, red, blocked = false))
        assertTrue(mayShowDesktopHand(blue, blue, blocked = false))
        blue.alive = false
        assertFalse(mayShowDesktopHand(blue, blue, blocked = false))
    }

    @Test
    fun genuineTwoCardHandRetainsTargetingAfterReplay() {
        val m = (0..150).firstNotNullOfOrNull(::findHand) ?: error("No two-card hand was collected")
        if (System.getenv("POTIONS_PREVIEW_HAND") == "1") println("HAND_PREVIEW:${m.snapshot()}")
        val restored = MatchRecording.restore(m.snapshot())
        val e = restored.engine
        val seat = e.turnOrder[e.currentTurnIndex]
        assertEquals(2, seat.activeCards.distinct().size)
        assertTrue(mayShowDesktopHand(seat, seat, blocked = false))
        assertTrue(e.canPlayActiveCard(seat, CardId.ATTACK))
        restored.perform(MatchAction.CARD, e.players.indexOf(seat), CardId.ATTACK.ordinal)
        assertTrue(e.pendingChoice is PendingChoice.ChooseCell)
        assertTrue(e.isSelectableBoardCell(seat.position.neighbors4(e.boardSize).first(e::isBoardCell)))
        assertFalse(mayShowDesktopHand(seat, seat, blocked = e.hasPendingAction))
    }

    private fun findHand(seed: Int): MatchRecording? {
        val deck = DeckRecipe(CARD_QUANTITIES.mapValues { (card, _) ->
            when (card) { CardId.SHIELD, CardId.ATTACK, CardId.MAGNET -> 20; else -> 0 }
        })
        val match = MatchRecording(listOf("Игрок 1", "Игрок 2"), emptySet(), true, seed,
            customRules = CustomRules(board = BoardOptions(7, PotionPlacement.EVERY_CELL, deckRecipe = deck)))
        val e = match.engine
        repeat(120) {
            if (e.gameOver) return null
            when {
                e.d4Rolls.isNotEmpty() -> match.perform(MatchAction.D4)
                e.cardReveal != null -> match.perform(MatchAction.POTION)
                e.awaitingBossMove -> match.perform(MatchAction.BOSS)
                e.pendingSteps > 0 -> {
                    val seat = e.turnOrder[e.currentTurnIndex]
                    val candidates = seat.position.neighbors4(e.boardSize).filter(e::isSelectableBoardCell)
                    val cell = candidates.maxByOrNull { c ->
                        val distance = e.bosses.minOf { b -> abs(b.position.row - c.row) + abs(b.position.col - c.col) }
                        val potion = e.potions.firstOrNull { it.position == c }?.cardId
                        distance * 5 + (if (potion?.isActive == true && potion !in seat.activeCards) 3 else 0) -
                            (if (e.previewStep(c)?.risksAttack == true) 40 else 0)
                    } ?: return null
                    match.perform(MatchAction.CELL, cell.row, cell.col)
                }
                e.turnOrder.isNotEmpty() -> {
                    val seat = e.turnOrder[e.currentTurnIndex]
                    if (seat.activeCards.distinct().size == 2 && e.canPlayActiveCard(seat, CardId.ATTACK)) return match
                    match.perform(MatchAction.ROLL_INLINE)
                }
            }
        }
        return null
    }
}
