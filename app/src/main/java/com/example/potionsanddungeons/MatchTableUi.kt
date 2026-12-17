package com.example.potionsanddungeons

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun DesktopMatchTable(
    header: @Composable () -> Unit,
    legend: Boolean,
    ratio: Float?,
    panorama: (@Composable () -> Unit)?,
    board: @Composable () -> Unit,
    roster: @Composable (Boolean) -> Unit,
    controls: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        header()
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val maxControlsHeight = (maxHeight - 84.dp).coerceAtLeast(0.dp)
            val sidebar = (maxWidth * .32f).coerceIn(184.dp, 252.dp).coerceAtMost(maxWidth * .48f)
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    // Header and legend have already been measured. Fit the artwork and square together.
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        val gap = if (ratio == null) 0.dp else 4.dp
                        val side = minOf(maxWidth, (maxHeight - gap).coerceAtLeast(0.dp) /
                            (1f + (ratio?.let { 1f / it } ?: 0f)))
                        Column(Modifier.width(side), verticalArrangement = Arrangement.spacedBy(gap)) {
                            panorama?.invoke()
                            Box(Modifier.size(side)) { board() }
                        }
                    }
                    if (legend) DesktopMatchLegend()
                }
                Column(Modifier.width(sidebar).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Reserve room for the roster even when a card opens a long choice panel.
                    Column(Modifier.fillMaxWidth().heightIn(max = maxControlsHeight)
                        .verticalScroll(rememberScrollState())) { controls() }
                    Surface(Modifier.weight(1f, fill = false).fillMaxWidth(),
                        color = AppColors.panelBg, shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AppColors.rim)) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Участники", color = AppColors.accent, fontWeight = FontWeight.SemiBold)
                            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) { roster(true) }
                        }
                    }
                }
            }
        }
    }
}
@Composable
internal fun MatchTableLayout(
    modifier: Modifier,
    header: @Composable () -> Unit,
    showDesktopLegend: Boolean = false,
    chapter: ChapterObjective? = null,
    board: @Composable () -> Unit,
    roster: @Composable (Boolean) -> Unit,
    controls: @Composable () -> Unit
) {
    val ratio = panoramaRatio(chapter?.run?.stage)
    val panorama: (@Composable () -> Unit)? = if (chapter != null && ratio != null) {
        { ChapterPanorama(chapter) }
    } else null
    BoxWithConstraints(modifier) {
        if (supportsMovementKeys) {
            DesktopMatchTable(header, showDesktopLegend, ratio, panorama, board, roster, controls)
            return@BoxWithConstraints
        }
        if (touchWideScene(maxWidth.value, maxHeight.value)) {
            // Keep the board planted while a long roster scrolls independently.
            // It gives a phone all available board height, even on a short display.
            val sidebar = (maxWidth * .34f).coerceIn(174.dp, 248.dp)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                header()
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight()) { board() }
                    Column(Modifier.width(sidebar).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        panorama?.invoke()
                        controls()
                        Surface(color = AppColors.panelBg, shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AppColors.rim)) {
                            Column(Modifier.fillMaxWidth().padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Участники", color = AppColors.accent, fontWeight = FontWeight.SemiBold)
                                roster(true)
                            }
                        }
                    }
                }
            }
            return@BoxWithConstraints
        }
        val wide = maxWidth >= 720.dp
        val sidebarWidth = 232.dp
        val gap = 16.dp
        val tableWidth = if (wide) maxWidth - sidebarWidth - gap else maxWidth
        val tableSide = minOf(tableWidth, (maxHeight * when {
            wide && panorama != null -> .67f
            wide -> .82f
            else -> .57f
        }).coerceAtLeast(220.dp))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            header()
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (panorama != null) Box(Modifier.width(tableSide).align(Alignment.CenterHorizontally)) { panorama() }
                        Box(Modifier.fillMaxWidth().height(tableSide)) { board() }
                        if (showDesktopLegend) DesktopMatchLegend()
                    }
                    Column(Modifier.width(sidebarWidth), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        controls()
                        Surface(
                            color = AppColors.panelBg, shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AppColors.rim)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (showDesktopLegend) "Участники" else "Игроки", color = AppColors.accent, fontWeight = FontWeight.SemiBold)
                                roster(true)
                            }
                        }
                    }
                }
            } else {
                roster(false)
                if (panorama != null) Box(Modifier.width(tableSide).align(Alignment.CenterHorizontally)) { panorama() }
                Box(Modifier.fillMaxWidth().height(tableSide)) { board() }
                if (showDesktopLegend) DesktopMatchLegend()
                controls()
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
internal fun MatchRoster(
    engine: GameEngine, avatars: Map<Int, LanAvatar>?, detailed: Boolean, onPlayerClick: (Player) -> Unit
) {
    val desktopArt = LocalDesktopMatchArt.current
    val current = engine.turnOrder.getOrNull(engine.currentTurnIndex).takeUnless { engine.awaitingBossMove || engine.gameOver }
    val choice = engine.pendingChoice as? PendingChoice.ChoosePlayer
    val entry: @Composable (Int, Player, Dp) -> Unit = { index, player, width ->
        val targeted = choice?.allowed?.invoke(player) == true
        val active = player === current
        val color by animateColorAsState(if (targeted) AppColors.accent
            else if (active && desktopArt) playerPalette[index] else if (active) AppColors.moveHighlight else AppColors.rim)
        val shape = RoundedCornerShape(12.dp)
        Column(
            (if (detailed) Modifier.fillMaxWidth() else Modifier.width(width))
                .background(if (active) AppColors.raised else AppColors.boardBg, shape).border(1.dp, color, shape)
                .clickable(enabled = choice == null || targeted) { onPlayerClick(player) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = if (detailed) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val name = if (player.isBot) "${player.name} · бот" else player.name
            val portrait: @Composable () -> Unit = {
                Box(Modifier.size(28.dp).background(playerPalette[index], CircleShape), contentAlignment = Alignment.Center) {
                    Text(player.name.take(1), color = AppColors.darkTextOnAccent, fontWeight = FontWeight.Bold)
                    if (avatars == null) AvatarImage("player$index", Modifier.fillMaxSize())
                    else avatars[index]?.let { LanAvatarImage(it, Modifier.fillMaxSize()) }
                }
            }
            if (detailed) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    portrait()
                    Text(name, color = if (player.alive) AppColors.textPrimary else AppColors.textMuted,
                        modifier = if (desktopArt) Modifier.weight(1f) else Modifier,
                        fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (desktopArt && active) Text("Ход", color = AppColors.accent, fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold)
                }
                PlayerEffectSummary(player)
            } else {
                Box(contentAlignment = Alignment.TopEnd) {
                    Box(Modifier.padding(horizontal = 5.dp)) { portrait() }
                    val count = player.effects.size + if (player.stunnedTurns > 0 || player.skipNextTurn) 1 else 0
                    if (count > 0 && player.alive) {
                        Text("$count", color = AppColors.darkTextOnAccent, fontSize = AppFonts.chipCounter,
                            fontWeight = FontWeight.Bold, modifier = Modifier.background(AppColors.accent, CircleShape)
                                .padding(horizontal = 4.dp).semantics { contentDescription = "Эффектов: $count" })
                    }
                }
                Text(if (player.alive) player.name else "${player.name} · выбыл",
                    color = if (player.alive) AppColors.textPrimary else AppColors.textMuted,
                    fontSize = AppFonts.chipCounter, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    val bossStatus = desktopArt && engine.bosses.isNotEmpty()
    if (detailed) {
        engine.players.forEachIndexed { index, player -> entry(index, player, Dp.Unspecified) }
        if (bossStatus) BossRosterPortrait(engine, Modifier.fillMaxWidth(), detailed = true)
    } else BoxWithConstraints(Modifier.fillMaxWidth()) {
        val count = (engine.players.size + if (bossStatus) 1 else 0).coerceAtLeast(1)
        val spacing = 6.dp
        val width = ((maxWidth - spacing * (count - 1)) / count).coerceIn(58.dp, 86.dp)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                engine.players.forEachIndexed { index, player -> entry(index, player, width) }
                if (bossStatus) BossRosterPortrait(engine, Modifier.width(width), detailed = false)
            }
            if (bossStatus) BossStatusSummary(engine, Modifier.fillMaxWidth().padding(horizontal = 8.dp))
        }
    }
}

@Composable
private fun BossRosterPortrait(engine: GameEngine, modifier: Modifier, detailed: Boolean) {
    val active = engine.awaitingBossMove && !engine.gameOver
    val rim = if (active) Color(0xFFF2A083) else Color(0xFF73505D)
    val shape = RoundedCornerShape(12.dp)
    val portrait: @Composable () -> Unit = {
        Box(Modifier.size(28.dp).background(Color(0xFF492E40), CircleShape), contentAlignment = Alignment.Center) {
            DungeonGuardian(stunned = false, Modifier.size(23.dp))
            AvatarImage("boss", Modifier.fillMaxSize())
        }
    }
    val name = if (engine.bosses.size > 1) "Боссы · ${engine.bosses.size}" else "Босс"
    val panel = modifier.then(eyeSpot(EyeMark.BOSS_STATUS)).background(Color(0xFF2E202C), shape).border(1.dp, rim, shape)
        .padding(horizontal = 8.dp, vertical = 6.dp)
    if (detailed) {
        Column(panel, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                portrait()
                Text(name, Modifier.weight(1f), color = Color(0xFFF8C5AA), fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (active) Text("Ход", color = rim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            BossStatusSummary(engine, Modifier.fillMaxWidth().padding(start = 4.dp))
        }
    } else {
        Column(panel, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            portrait()
            Text(name, color = Color(0xFFF8C5AA), fontSize = AppFonts.chipCounter, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PlayerEffectSummary(player: Player, showEmpty: Boolean = false) {
    if (!player.alive) {
        Text("Выбыл", color = AppColors.textMuted, fontSize = AppFonts.legend)
        return
    }
    if (player.stunnedTurns > 0 || player.skipNextTurn) {
        Text("Пропуск хода", color = AppColors.accent, fontSize = AppFonts.legend)
    }
    val effects = player.effects.groupingBy { effect ->
        effect.id to effect.turnsLeft.takeIf { effect.category == EffectCategory.TEMPORARY }
    }.eachCount()
    effects.forEach { (effect, count) ->
        val (id, turns) = effect
        val name = id.displayName() + if (count > 1) " ×$count" else ""
        Text(if (turns == null) name else "$name · ходов: $turns", color = AppColors.textMuted, fontSize = AppFonts.legend)
    }
    if (showEmpty && effects.isEmpty() && player.stunnedTurns == 0 && !player.skipNextTurn) {
        Text("Нет активных эффектов", color = AppColors.textMuted, fontSize = AppFonts.legend)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MatchPlayerSheet(player: Player, onDismiss: () -> Unit, onOpenHand: (() -> Unit)?) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = AppColors.panelBg) {
        Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(player.name, fontSize = AppFonts.title, fontWeight = FontWeight.Bold)
            PlayerEffectSummary(player, showEmpty = true)
            if (onOpenHand != null) {
                PotionOutlinedButton(onClick = onOpenHand) { Text("Карты в руке (${player.activeCards.size})") }
            }
            PotionTextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    }
}
