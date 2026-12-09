package com.example.potionsanddungeons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val brass = Color(0xFFEAC58A)
private val parchment = Color(0xFFD7BE95)
private val leatherEdge = Color(0xFF8B6550)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DesktopPartyTable(
    board: BoardOptions, rules: CustomRules, dlc: Boolean, participants: Int, botCount: Int,
    names: List<String>, problem: String?,
    savedLayouts: List<BoardLayout>, onSize: (Int) -> Unit, onLayout: (BoardLayout) -> Unit,
    onCount: (Int) -> Unit, onBotCount: (Int) -> Unit, onName: (Int, String) -> Unit,
    onStart: () -> Unit, onBack: () -> Unit,
    editingDeck: Boolean, onDeckBack: () -> Unit,
    advancedContent: @Composable () -> Unit, deckContent: @Composable () -> Unit,
) {
    var mapArchiveOpen by rememberSaveable { mutableStateOf(false) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    var pendingStart by remember { mutableStateOf<(() -> Unit)?>(null) }
    val departure = remember { Animatable(0f) }
    LaunchedEffect(pendingStart) {
        val launch = pendingStart
        if (launch == null) departure.snapTo(0f)
        else {
            departure.animateTo(1f, tween(185))
            launch()
        }
    }
    val closePanel = {
        if (pendingStart != null) pendingStart = null
        else if (editingDeck) onDeckBack()
        else if (advanced) advanced = false
        else if (mapArchiveOpen) mapArchiveOpen = false
        else onBack()
    }
    BackHandler(onBack = closePanel)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        Canvas(Modifier.matchParentSize()) { drawStudyDesk() }
        val wide = maxWidth >= 705.dp || (!supportsMovementKeys && maxWidth >= 590.dp && touchWideScene(maxWidth.value, maxHeight.value))
        val mapSize = if (wide) minOf(maxWidth * .29f, maxHeight * .40f, 315.dp).coerceAtLeast(155.dp) else 215.dp
        val panel = RoundedCornerShape(13.dp)
        val map: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier.border(1.dp, leatherEdge.copy(alpha = .65f), panel)
                .background(Color(0xFF302524).copy(alpha = .82f), panel).padding(15.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(board.layout?.name ?: "Карта подземелья", fontSize = 19.sp, color = brass,
                    fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif, maxLines = 2, overflow = TextOverflow.Ellipsis)
                PreparationPaper(board, mapSize, participants)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (side in listOf(BOARD_SIZE, 7)) FilterChip(
                        selected = board.size == side && board.layout == null,
                        onClick = { onSize(side); mapArchiveOpen = false }, label = { Text("$side×$side") })
                    FilterChip(
                        selected = mapArchiveOpen || board.layout != null,
                        onClick = { mapArchiveOpen = !mapArchiveOpen },
                        label = { Text(if (mapArchiveOpen) "Мои поля ▴" else "Мои поля ▾") },
                    )
                }
                BoardRulesSummary(board, dlc, choices = rules.choicePotions, duel = rules.bossDuel)
                ParchmentLegend(board.layout)
                AnimatedVisibility(mapArchiveOpen, enter = fadeIn(tween(160)), exit = fadeOut(tween(125))) {
                    PreparationMapArchive(savedLayouts, board.layout) { layout ->
                        onLayout(layout)
                        mapArchiveOpen = false
                    }
                }
            }
        }
        val seats: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier.border(1.dp, leatherEdge.copy(alpha = .65f), panel)
                .background(Color(0xFF282224).copy(alpha = .87f), panel).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (rules.bossDuel) "Дуэль с боссом" else "Кто за столом", color = brass, fontSize = 21.sp,
                        modifier = Modifier.align(Alignment.CenterVertically),
                        fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif)
                    if (!rules.bossDuel) PartyCountStepper(participants, 2..MAX_PLAYERS, CountedSeat.PLAYER,
                        onCount, Modifier.align(Alignment.CenterVertically))
                }
                if (!rules.bossDuel) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("Из них боты", color = parchment, fontSize = 13.sp)
                        PartyCountStepper(botCount, 0 until participants, CountedSeat.BOT, onBotCount)
                    }
                }
                for (i in 0 until MAX_PLAYERS) {
                    val bot = !rules.bossDuel && i >= participants - botCount
                    PreparationSeatTag(i < participants, if (bot) "Бот ${i + 1}" else "Игрок ${i + 1}",
                        names[i], playerPalette[i], onName = { onName(i, it) })
                }
            }
        }
        Column(Modifier.align(Alignment.Center).widthIn(max = 1080.dp).fillMaxSize().imePadding()
            .padding(horizontal = if (wide) 32.dp else 13.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PotionTextButton(onClick = onBack) { Text("‹  В меню") }
                Column(Modifier.weight(1f)) {
                    Text("СТОЛ ПОДГОТОВКИ", color = parchment, fontSize = 9.sp, letterSpacing = 2.2.sp)
                    Text("Новая игра", Modifier.semantics { heading() }, color = brass,
                        fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold, fontSize = if (wide) 36.sp else 27.sp, lineHeight = 37.sp)
                }
                if (wide) PotionOutlinedButton(onClick = { advanced = true }) { Text("Правила и колода") }
            }
            if (wide) {
                Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(16.dp), Alignment.Top) {
                    Box(Modifier.weight(1.08f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        map(Modifier.fillMaxWidth())
                    }
                    Box(Modifier.weight(.92f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        seats(Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    map(Modifier.fillMaxWidth())
                    seats(Modifier.fillMaxWidth())
                }
                PotionOutlinedButton(onClick = { advanced = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Правила и колода")
                }
            }
            if (problem != null) Text(problem, color = brass, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth().border(1.dp, leatherEdge.copy(alpha = .62f), panel)
                .background(Color(0xFF271F21), panel).padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (wide) Text(if (rules.bossDuel) "1 игрок · дуэль" else "$participants в партии · ботов: $botCount",
                    color = parchment, fontSize = 12.sp, modifier = Modifier.weight(1f).padding(start = 9.dp))
                PotionButton(onClick = { pendingStart = onStart }, enabled = problem == null && pendingStart == null,
                    modifier = if (wide) Modifier.width(228.dp) else Modifier.fillMaxWidth()) {
                    Text("Начать игру", fontSize = 17.sp)
                }
            }
        }

        if (pendingStart != null) Box(Modifier.matchParentSize().graphicsLayer { alpha = departure.value }
            .background(AppColors.screenBg).pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
            })

        AnimatedVisibility(visible = advanced || editingDeck, modifier = Modifier.matchParentSize(),
            enter = fadeIn(tween(160)), exit = fadeOut(tween(125))) {
            // One keyboard handler for the table and both panels: Escape closes exactly one layer.
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .58f)).pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent() }
            }, contentAlignment = Alignment.Center) {
                Surface(Modifier.widthIn(max = 710.dp).fillMaxWidth(.94f).fillMaxHeight(.90f),
                    color = AppColors.screenBg, shape = panel, border = androidx.compose.foundation.BorderStroke(1.dp, leatherEdge)) {
                    if (editingDeck) deckContent()
                    else MenuPage("Правила и колода", onBack = closePanel, footer = {
                        PotionButton(onClick = closePanel, modifier = Modifier.fillMaxWidth()) { Text("К столу") }
                    }) { advancedContent() }
                }
            }
        }
    }
}

private enum class CountedSeat(val accusative: String, val one: String, val few: String, val many: String) {
    PLAYER("игрока", "игрок", "игрока", "игроков"),
    BOT("бота", "бот", "бота", "ботов");

    fun caption(count: Int): String = "$count ${when (count) {
        1 -> one
        in 2..4 -> few
        else -> many
    }}"
}

@Composable
private fun PartyCountStepper(
    count: Int, range: IntRange, seat: CountedSeat, onCount: (Int) -> Unit, modifier: Modifier = Modifier,
) {
    val plate = RoundedCornerShape(8.dp)
    Row(modifier.clip(plate).background(Color(0xFF21191E))
        .border(1.dp, leatherEdge.copy(alpha = .82f), plate), verticalAlignment = Alignment.CenterVertically) {
        CountStepButton(increase = false, enabled = count > range.first, seat = seat) { onCount(count - 1) }
        Box(Modifier.width(83.dp).height(28.dp)
            .border(1.dp, leatherEdge.copy(alpha = .40f), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center) {
            Text(seat.caption(count), color = brass, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
        }
        CountStepButton(increase = true, enabled = count < range.last, seat = seat) { onCount(count + 1) }
    }
}

@Composable
private fun CountStepButton(increase: Boolean, enabled: Boolean, seat: CountedSeat, onClick: () -> Unit) {
    val action = if (increase) "Добавить ${seat.accusative}" else "Убрать ${seat.accusative}"
    val shape = RoundedCornerShape(7.dp)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    Box(Modifier.size(39.dp, 37.dp).clip(shape)
        .then(if (hovered && enabled) Modifier.background(brass.copy(alpha = .10f)) else Modifier)
        .then(if (focused) Modifier.border(1.dp, brass, shape) else Modifier)
        .semantics { contentDescription = action }
        .clickable(interactionSource = interaction, indication = null, enabled = enabled,
            role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(14.dp)) {
            val ink = if (enabled) brass else brass.copy(alpha = .28f)
            val radius = size.width * .39f
            drawLine(ink, center - Offset(radius, 0f), center + Offset(radius, 0f), 1.55.dp.toPx(), StrokeCap.Round)
            if (increase) drawLine(ink, center - Offset(0f, radius), center + Offset(0f, radius),
                1.55.dp.toPx(), StrokeCap.Round)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParchmentLegend(layout: BoardLayout?) {
    val shown = buildList {
        add(ParchmentMark.START)
        add(ParchmentMark.BOSS)
        if (layout?.potions?.isNotEmpty() == true) add(ParchmentMark.POTION)
        if (layout?.doors?.isNotEmpty() == true) add(ParchmentMark.DOOR)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (mark in shown) {
            Row(Modifier.background(parchment, RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Canvas(Modifier.size(15.dp)) { drawParchmentMark(mark, center, size.minDimension) }
                Text(mark.label, color = Color(0xFF3D2925), fontSize = 11.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreparationMapArchive(
    layouts: List<BoardLayout>, selected: BoardLayout?, onSelect: (BoardLayout) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("Сохранённые поля", color = brass, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        if (layouts.isEmpty()) {
            Text("Здесь появятся карты, сохранённые в разделе «Мои поля».",
                color = AppColors.textMuted, fontSize = 13.sp)
            return@Column
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (layout in layouts) {
                val active = selected == layout
                val frame = RoundedCornerShape(9.dp)
                Row(Modifier.width(184.dp).heightIn(min = 76.dp).clip(frame)
                    .background(if (active) Color(0xFF4B372E) else Color(0xFF241C20))
                    .border(1.dp, if (active) brass else leatherEdge, frame)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(layout) })
                    .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Canvas(Modifier.size(58.dp)) {
                        drawPreparationBoard(BoardOptions(layout.size, layout = layout), 0, detail = false)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(layout.name, color = brass, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${layout.size}×${layout.size}", color = parchment, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

internal fun DrawScope.drawPreparationBoard(
    board: BoardOptions, participants: Int, detail: Boolean = true, flags: List<State<Float>> = emptyList(),
) {
    drawCartographyParchment(detail = detail)
    val side = size.minDimension
    val edge = side * .095f
    val tile = (side - edge * 2f) / board.size
    val layout = board.layout
    val bosses = layout?.bossStarts ?: listOf(boardCenter(board.size))
    val starts = if (layout == null) boardPlayerStarts(board.size) else
        completePlayerStarts(board.size, layout.tiles.filterNot { it in layout.doors || it in bosses }
            .sortedWith(compareBy(Cell::row, Cell::col)), layout.starts)
    fun location(cell: Cell) = Offset(edge + cell.col * tile, edge + cell.row * tile)
    fun active(r: Int, c: Int): Boolean =
        r in 0 until board.size && c in 0 until board.size && (layout == null || Cell(r, c) in layout.tiles)

    val visibleStarts = starts.take(if (detail) participants else 2)
    val markedStarts = visibleStarts.toSet()
    val fine = Color(0xFF76513A).copy(alpha = .62f)
    val outline = Color(0xFF654532).copy(alpha = .82f)
    val thin = if (detail) .72.dp.toPx() else .5.dp.toPx()
    val thick = if (detail) 1.45.dp.toPx() else .95.dp.toPx()
    for (r in 0 until board.size) for (c in 0 until board.size) {
        if (!active(r, c)) continue
        val cell = Cell(r, c)
        val p = location(cell)
        val tr = p + Offset(tile, 0f)
        val bl = p + Offset(0f, tile)
        val br = p + Offset(tile, tile)
        // Each shared grid edge is inked just once. Missing cells stay blank.
        val topEdge = !active(r - 1, c)
        val leftEdge = !active(r, c - 1)
        drawLine(if (topEdge) outline else fine, p, tr, if (topEdge) thick else thin)
        drawLine(if (leftEdge) outline else fine, p, bl, if (leftEdge) thick else thin)
        if (!active(r + 1, c)) drawLine(outline, bl, br, thick)
        if (!active(r, c + 1)) drawLine(outline, tr, br, thick)
        val middle = p + Offset(tile / 2f, tile / 2f)
        if (cell in layout?.doors.orEmpty()) drawParchmentMark(ParchmentMark.DOOR, middle, tile * .76f)
        if (cell in layout?.potions.orEmpty()) {
            val shareCell = cell in bosses || cell in markedStarts
            val offset = if (shareCell) Offset(tile * .27f, tile * .26f) else Offset.Zero
            drawParchmentMark(ParchmentMark.POTION, middle + offset, tile * if (shareCell) .38f else .74f)
        }
    }
    for (cell in bosses) {
        val middle = location(cell) + Offset(tile / 2f, tile / 2f)
        val shareCell = cell in layout?.potions.orEmpty()
        val offset = if (shareCell) Offset(-tile * .13f, -tile * .11f) else Offset.Zero
        drawParchmentMark(ParchmentMark.BOSS, middle + offset, tile * if (shareCell) .60f else .78f)
    }
    visibleStarts.forEachIndexed { index, cell ->
        val middle = location(cell) + Offset(tile / 2f, tile / 2f)
        val shareCell = cell in layout?.potions.orEmpty()
        val offset = if (shareCell) Offset(-tile * .13f, -tile * .11f) else Offset.Zero
        val width = tile * if (shareCell) .60f else .76f
        val at = middle + offset
        val reveal = flags.getOrNull(index)?.value ?: 1f
        if (reveal > 0f) {
            clipRect(right = at.x + width * (reveal - .5f)) {
                drawParchmentMark(ParchmentMark.START, at, width, tint = playerPalette[index])
            }
        }
    }
}
