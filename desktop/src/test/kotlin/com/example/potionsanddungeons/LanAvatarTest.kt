package com.example.potionsanddungeons

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class LanAvatarTest {
    @Test fun descentVotesRequireAgreementAndKeepBothSeats() = runBlocking {
        withContext(Dispatchers.Main) {
            val host = LanRoom { InetAddress.getByName("127.0.0.1") }
            val guest = LanRoom { InetAddress.getByName("127.0.0.1") }
            try {
                host.host("А")
                awaitState { host.connected }
                guest.join(host.hostAddress,host.roomCode,"Б")
                awaitState { guest.names.size == 2 }
                host.startDescent()
                awaitState { guest.engine?.chapterObjective != null }
                host.perform(MatchAction.BRIDGE,Crossing.COIN.ordinal,1)
                awaitState { guest.engine!!.chapterObjective!!.crossing == Crossing.COIN }
                assertEquals(2,guest.engine!!.bosses.single().stunnedTurns)
                host.perform(MatchAction.TALENT,5,2)
                awaitState { guest.engine!!.chapterObjective!!.peekRound == 0 }
                for (room in listOf(host,guest)) {
                    val engine = room.engine!!
                    engine.teleportPlayer(engine.players[0],CampaignChapterOne.clasp)
                    engine.teleportPlayer(engine.players[0],CampaignChapterOne.exit)
                }
                host.perform(MatchAction.CAMP_VOTE,0,0)
                awaitState { guest.engine!!.chapterObjective!!.votes[0] == 0 }
                guest.perform(MatchAction.CAMP_VOTE,1,1)
                awaitState { host.engine!!.chapterObjective!!.votes[1] == 1 }
                host.advanceDescent()
                assertTrue(host.engine!!.gameOver)
                host.perform(MatchAction.CAMP_VOTE,0,1)
                host.advanceDescent()
                awaitState { guest.engine?.chapterObjective?.run?.stage == 1 }
                assertEquals(Descent("1",crossing = Crossing.COIN),guest.engine!!.chapterObjective!!.run)
                assertEquals(host.roomCode,guest.roomCode)
                assertTrue(guest.engine!!.players.all { it.effects.has(CardId.SHIELD) })
            } finally {
                guest.close()
                host.close()
            }
        }
    }

    @Test
    fun thumbnailPixelsSurviveSerializationAndBitmapCreation() {
        val pixels = IntArray(LAN_AVATAR_SIZE * LAN_AVATAR_SIZE) { 0xff356000.toInt() + it }
        val avatar = LanAvatar.fromPixels(pixels)
        val restored = checkNotNull(LanAvatar.parse(avatar.encoded))
        val bitmap = lanAvatarBitmap(restored.pixels())
        val rendered = IntArray(pixels.size)
        bitmap.readPixels(rendered)
        assertArrayEquals(pixels, rendered)
        assertNull(LanAvatar.parse(avatar.encoded.dropLast(1)))
        assertNull(LanAvatar.parse("g" + avatar.encoded.drop(1)))
    }

    @Test
    fun roomKeepsAvatarsDlcAndBoardRulesThroughRematch() = runBlocking {
        withContext(Dispatchers.Main) {
            val host = LanRoom({ InetAddress.getByName("127.0.0.1") })
            val guest = LanRoom({ InetAddress.getByName("127.0.0.1") })
            val hostAvatar = LanAvatar.fromPixels(IntArray(LAN_AVATAR_SIZE * LAN_AVATAR_SIZE) { 0xff992244.toInt() })
            val guestAvatar = LanAvatar.fromPixels(IntArray(LAN_AVATAR_SIZE * LAN_AVATAR_SIZE) { 0xff228833.toInt() })
            val expected = mapOf(0 to hostAvatar, 1 to guestAvatar)
            val tiles = List(100) { Cell(it / 10, it % 10) }.toSet() - Cell(3, 2)
            val starts = listOf(Cell(0, 0), Cell(0, 0), Cell(0, 9), Cell(9, 0))
            val bosses = listOf(Cell(5, 5), Cell(5, 4), Cell(4, 5))
            val layout = BoardLayout("Проход", 10, tiles, starts, bosses)
            val special = CustomCard("Флакон ветра", listOf(CardId.SPEED, CardId.SHIELD))
            val recipe = DeckRecipe(mapOf(CardId.SLOWDOWN to 0, CardId.SHIELD to 6), mapOf(special.name to 2))
            val board = BoardOptions(10, PotionPlacement.EVERY_CELL, listOf(special), layout, recipe, bossUpgrades = true)
            try {
                host.host("Ведущий", avatar = hostAvatar)
                awaitState { !host.busy }
                assertTrue(host.status, host.connected)
                guest.join(host.hostAddress, host.roomCode, "Гость", avatar = guestAvatar)
                awaitState { guest.names.size == 2 || !guest.busy && !guest.connected }
                assertTrue("${guest.status} [${host.status}]", guest.connected)
                assertEquals(expected, host.avatars)
                assertEquals(expected, guest.avatars)
                assertFalse(host.dlcEnabled)
                assertFalse(guest.dlcEnabled)
                guest.configureDlc(true)
                assertFalse(guest.dlcEnabled)
                val preset = PartyPreset("Сетевая партия", true, CustomRules(board = board))
                val saved = readPartyPresets(encodePartyPresets(listOf(preset))).single()
                host.configureOptions(saved.dlc, saved.rules.board)
                awaitState { guest.dlcEnabled && guest.boardOptions == board }
                guest.configureBots(1)
                assertEquals(0, guest.botCount)
                host.configureBots(6)
                awaitState { guest.botCount == 6 }
                assertEquals(listOf("Ведущий", "Гость") + (1..6).map { "Бот $it" }, guest.names)
                host.configureBots(7)
                assertEquals(6, host.botCount)
                host.start()
                awaitState { guest.engine != null }
                val first = checkNotNull(guest.engine)
                assertEquals(guest.names, first.players.map { it.name })
                assertEquals(10, first.boardSize)
                assertEquals(starts, first.players.take(4).map { it.position })
                assertEquals(listOf(false, false) + List(6) { true }, first.players.map { it.isBot })
                assertEquals(MAX_PLAYERS, first.turnOrder.size)
                assertTrue(first.d4Rolls.isEmpty())
                assertEquals(bosses, first.bosses.map { it.position })
                assertTrue(first.bossUpgradesEnabled)
                assertEquals(tiles, first.potions.map { it.position }.toSet())
                assertTrue(first.potions.none { it.cardId == CardId.SLOWDOWN })
                assertEquals(checkNotNull(host.engine).potions.map { it.card }, first.potions.map { it.card })
                assertTrue(first.potions.any { it.source == DeckSource.DLC })
                host.configureDlc(false)
                host.configureBots(0)
                assertTrue(host.dlcEnabled)
                assertEquals(6, host.botCount)
                checkNotNull(host.engine).gameOver = true
                host.rematch()
                awaitState { guest.engine !== first }
                assertEquals(board, guest.boardOptions)
                assertEquals(first.players.map { it.position }, checkNotNull(guest.engine).players.map { it.position })
                assertEquals(listOf(false, false) + List(6) { true }, checkNotNull(guest.engine).players.map { it.isBot })
                assertEquals(bosses, checkNotNull(guest.engine).bosses.map { it.position })
                assertEquals(tiles, checkNotNull(guest.engine).potions.map { it.position }.toSet())
                assertTrue(checkNotNull(guest.engine).potions.any { it.source == DeckSource.DLC })
                assertEquals(expected, guest.avatars)
                assertEquals(expected, host.avatars)
            } finally {
                guest.close()
                host.close()
            }
        }
    }

    @Test
    fun roomAdmitsSevenGuestsAndStartsEightHumanPlayers() = runBlocking {
        withContext(Dispatchers.Main) {
            val host = LanRoom({ InetAddress.getByName("127.0.0.1") })
            val guests = List(MAX_PLAYERS) { LanRoom({ InetAddress.getByName("127.0.0.1") }) }
            try {
                host.host("Ведущий")
                awaitState { host.connected }
                guests.take(MAX_PLAYERS - 1).forEachIndexed { index, guest ->
                    guest.join(host.hostAddress, host.roomCode, "Гость ${index + 1}")
                    awaitState { guest.names.size == index + 2 }
                    assertEquals(index + 1, guest.seat)
                }
                val extra = guests.last()
                extra.join(host.hostAddress, host.roomCode, "Лишний гость")
                awaitState { !extra.busy }
                assertFalse(extra.connected)
                assertEquals(MAX_PLAYERS, host.names.size)
                host.start()
                val lastSeat = guests[MAX_PLAYERS - 2]
                awaitState { lastSeat.engine != null }
                val remote = checkNotNull(lastSeat.engine)
                assertEquals(MAX_PLAYERS, remote.players.size)
                assertEquals(MAX_PLAYERS, remote.players.map { it.position }.toSet().size)
                assertEquals(host.engine?.turnOrder?.map { it.name }, remote.turnOrder.map { it.name })
                assertTrue(remote.d4Rolls.isEmpty())
            } finally {
                guests.forEach(LanRoom::close)
                host.close()
            }
        }
    }

    @Test
    fun hostDrivesBotRollMovementAndPotionOnBothClients() = runBlocking {
        withContext(Dispatchers.Main) {
            val host = LanRoom({ InetAddress.getByName("127.0.0.1") })
            val guest = LanRoom({ InetAddress.getByName("127.0.0.1") })
            try {
                host.host("Ведущий")
                awaitState { host.connected }
                host.configureBots(1)
                guest.join(host.hostAddress, host.roomCode, "Гость")
                awaitState { guest.names.size == 3 }
                assertEquals(1, guest.seat)
                host.configureBots(0)
                awaitState { guest.names.size == 2 }
                host.configureBots(1)
                awaitState { guest.names.size == 3 }

                val potion = Cell(0, 8)
                val starts = listOf(Cell(0, 0), Cell(0, 0), Cell(0, 9), Cell(2, 0))
                val doors = setOf(Cell(0, 1), Cell(1, 0), Cell(0, 7), Cell(1, 8), Cell(1, 9))
                val layout = BoardLayout("Коридор", 10, List(100) { Cell(it / 10, it % 10) }.toSet(),
                    starts, Cell(9, 9), setOf(potion), doors)
                val onlySpeed = DeckRecipe(stockOverrides = CARD_QUANTITIES.keys
                    .filterNot { it == CardId.SPEED }.associateWith { 0 })
                host.configureBoard(BoardOptions(10, layout = layout, deckRecipe = onlySpeed))
                host.start()
                val game = checkNotNull(host.engine)
                awaitState { guest.engine?.turnOrder?.isNotEmpty() == true }
                val guestGame = checkNotNull(guest.engine)
                while (!game.turnOrder[game.currentTurnIndex].isBot) {
                    val current = game.turnOrder[game.currentTurnIndex]
                    val room = if (current === game.players.first()) host else guest
                    awaitState { room.canAct }
                    room.perform(MatchAction.ROLL_INLINE, 0, 0)
                    awaitState { room.canAct && room.engine?.awaitingRollDecision == true }
                    room.perform(MatchAction.ACCEPT, 0, 0)
                    awaitState { game.turnOrder[game.currentTurnIndex] !== current }
                }
                awaitState { guestGame.players.last().effects.any { it.id == CardId.SPEED } }
                assertEquals(potion, guestGame.players.last().position)
                assertEquals(game.players.last().position, guestGame.players.last().position)
                assertEquals(1, game.movementEffectCount(game.players.last(), CardId.SPEED))
                assertEquals(host.lastRoll, guest.lastRoll)
                assertEquals(6, guest.lastRoll?.sides)
            } finally {
                guest.close()
                host.close()
            }
        }
    }

    private suspend fun awaitState(ready: () -> Boolean) {
        withTimeout(10000) {
            while (!ready()) delay(25)
        }
    }
}
