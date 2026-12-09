package com.example.potionsanddungeons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BossRosterStatusTest {
    @Test
    fun permanentBuffsAndAStunAreReadFromDifferentEngineState() {
        val engine = GameEngine(true).apply { setupGame(listOf("A", "B")) }
        val boss = engine.bosses.single()
        assertTrue(currentBossBuffs(engine).isEmpty())
        assertTrue(currentBossConditions(boss).isEmpty())
        for (card in listOf(CardId.BOSS_SPEED_UP, CardId.BOSS_ATTACK_UP, CardId.FREEDOM,
            CardId.CHAOS_ROLL, CardId.BOSS_BLINDNESS)) {
            checkNotNull(EffectRegistry.get(card)).onPickup(engine, engine.players.first())
        }
        assertEquals(listOf("Скорость", "Радиус атаки", "Ход по диагонали", "Хаос-бросок"),
            currentBossBuffs(engine).map { it.label })
        assertEquals("+1 шаг", currentBossBuffs(engine).first().detail)
        assertEquals(listOf(BossRosterEffect("Пропуск хода", "1 ход", condition = true)), currentBossConditions(boss))
        boss.stunnedTurns = 0
        assertTrue(currentBossConditions(boss).isEmpty())
        assertEquals(4, currentBossBuffs(engine).size)
    }

    @Test
    fun aRealBossPotionIsShownAfterReplay() {
        val match = (0..500).firstNotNullOfOrNull(::pickupBossPotion)
            ?: error("No seeded boss potion was reachable")
        val buff = currentBossBuffs(match.engine).single()
        assertEquals(listOf(buff), currentBossBuffs(MatchRecording.restore(match.snapshot()).engine))
        if (System.getenv("POTIONS_PREVIEW_FIXTURE") == "1") println("BOSS_PREVIEW:${match.snapshot()}")
    }

    private fun pickupBossPotion(seed: Int): MatchRecording? {
        val match = MatchRecording(listOf("Игрок 1", "Игрок 2"), emptySet(), false, seed)
        val e = match.engine
        repeat(20) {
            if (e.d4Rolls.isNotEmpty()) match.perform(MatchAction.D4)
        }
        val from = e.turnOrder.getOrNull(e.currentTurnIndex)?.position ?: return null
        val target = diagonalCellsFromCorner(from).firstOrNull() ?: return null
        val card = e.potions.firstOrNull { it.position == target }?.cardId
        if (card != CardId.BOSS_SPEED_UP && card != CardId.BOSS_ATTACK_UP) return null
        if (match.perform(MatchAction.ROLL_INLINE) != 2) return null
        match.perform(MatchAction.CELL, target.row, from.col)
        match.perform(MatchAction.CELL, target.row, target.col)
        if (e.cardReveal != null) match.perform(MatchAction.POTION)
        return match.takeIf { currentBossBuffs(e).size == 1 }
    }
}
