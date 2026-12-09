package com.example.potionsanddungeons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class BossRosterEffect(val label: String, val detail: String? = null, val condition: Boolean = false)

internal fun currentBossBuffs(engine: GameEngine): List<BossRosterEffect> = buildList {
    if (engine.bossSpeedBonus > 0) {
        add(BossRosterEffect("Скорость", "+${matchStepsCaption(engine.bossSpeedBonus)}"))
    }
    if (engine.bossAttackRadiusBonus > 0) {
        add(BossRosterEffect("Радиус атаки", "+${engine.bossAttackRadiusBonus}"))
    }
    if (engine.bossDiagonalMovement) add(BossRosterEffect("Ход по диагонали"))
    if (engine.bossChaosRoll) add(BossRosterEffect("Хаос-бросок", "шаги по д4"))
}

private fun bossTurnCount(count: Int): String = "$count ${when {
    count % 100 in 11..14 -> "ходов"
    count % 10 == 1 -> "ход"
    count % 10 in 2..4 -> "хода"
    else -> "ходов"
}}"

internal fun currentBossConditions(boss: BossUnit): List<BossRosterEffect> = buildList {
    // Blindness and direct hits use the same stun counter in the game engine.
    if (boss.stunnedTurns > 0) add(BossRosterEffect("Пропуск хода", bossTurnCount(boss.stunnedTurns), condition = true))
    boss.effects.filter {
        it.category == EffectCategory.PERMANENT || it.category == EffectCategory.TEMPORARY && it.turnsLeft > 0
    }.groupingBy {
        it.id to it.turnsLeft.takeIf { _ -> it.category == EffectCategory.TEMPORARY }
    }.eachCount().forEach { (key, count) ->
        val (id, remaining) = key
        val title = id.displayName() + if (count > 1) " ×$count" else ""
        add(BossRosterEffect(title, remaining?.let(::bossTurnCount), condition = !id.isPositive()))
    }
}

@Composable
internal fun BossStatusSummary(engine: GameEngine, modifier: Modifier = Modifier) {
    val global = currentBossBuffs(engine)
    val individual = engine.bosses.map { it to currentBossConditions(it) }.filter { it.second.isNotEmpty() }
    if (global.isEmpty() && individual.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        global.forEach { BossStatusLine(it) }
        for ((boss, effects) in individual) {
            if (engine.bosses.size > 1) {
                Text("Босс ${boss.slot} · ${boss.position.row + 1}, ${boss.position.col + 1}",
                    color = Color(0xFFD8BAB9), fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
            }
            effects.forEach { BossStatusLine(it) }
        }
    }
}

@Composable
private fun BossStatusLine(effect: BossRosterEffect) {
    val ink = if (effect.condition) Color(0xFFF2ABAC) else Color(0xFFECD09B)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(6.dp)) {
            val r = size.minDimension / 2f
            drawPath(Path().apply {
                moveTo(center.x, center.y - r); lineTo(center.x + r, center.y)
                lineTo(center.x, center.y + r); lineTo(center.x - r, center.y); close()
            }, ink.copy(alpha = .77f))
        }
        Text(effect.label, Modifier.weight(1f), color = ink, fontSize = 12.sp)
        effect.detail?.let { Text(it, color = ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
    }
}
