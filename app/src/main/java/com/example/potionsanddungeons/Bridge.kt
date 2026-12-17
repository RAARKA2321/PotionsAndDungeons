package com.example.potionsanddungeons

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

internal enum class Crossing(val title: String, val hint: String, val delay: Int) {
    COIN("Отдать старую монету", "Дозорный пропустит первые два хода, пока проверяет чеканку.", 2),
    CART("Опрокинуть телегу", "Дозорный пропустит три хода. Когда вы подберёте застёжку, у арки появится второй разбойник.", 3),
    QUIET("Пройти под навесами", "Дозорный двинется сразу. Подмоги у арки не будет.", 0)
}

internal fun GameEngine.canCrossBridge(index: Int, inspected: Int): Boolean {
    val mission = chapterObjective ?: return false
    val route = Crossing.entries.getOrNull(index) ?: return false
    return mission.run.stage == 0 && mission.crossing == null && !mission.enteredShop &&
        !gameOver && !awaitingBossMove && bossMoveTrigger == 0 && pendingSteps == 0 && lastDiceRoll == 0 &&
        inspected in 0..1 && (route != Crossing.COIN || inspected == 1)
}

internal fun GameEngine.crossBridge(route: Crossing) {
    checkNotNull(chapterObjective).crossBridge(route)
    val guard = bosses.first()
    guard.stunnedTurns = maxOf(guard.stunnedTurns, route.delay)
    addLog("У моста · " + route.title + ". " + route.hint)
}

@Composable
internal fun BridgeDecision(coins: Boolean, room: LanRoom?, choose: (Crossing) -> Unit, leave: () -> Unit) {
    val menu = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (room == null && !menu.value) {
        BackHandler { menu.value = true }
        BridgeWalk(coins, choose) { menu.value = true }
        return
    }
    BackHandler { leave() }
    MenuPage("Мост у красильни", leave) {
        MenuPanel("Как пройти во двор?") {
            if (room != null && (!room.connected || room.paused)) {
                Text(room.status)
                if (!room.hosting) PotionButton(onClick = room::reconnect, enabled = !room.busy) { Text("Переподключиться") }
            } else if (room != null && !room.hosting) {
                Text("Ведущий выбирает путь для отряда. Дождись решения ведущего.")
            } else {
                if (room == null) PotionTextButton(onClick = { menu.value = false }) { Text("Вернуться на мост") }
                Crossing.entries.forEach { route ->
                    val locked = route == Crossing.COIN && !coins
                    PotionOutlinedButton(onClick = { choose(route) }, enabled = !locked, modifier = Modifier.fillMaxWidth()) {
                        Text(route.title)
                    }
                    Text(if (locked) "В таверне вы не осмотрели кошель." else route.hint,
                        color = if (locked) AppColors.textMuted else AppColors.textPrimary)
                }
            }
        }
    }
}
