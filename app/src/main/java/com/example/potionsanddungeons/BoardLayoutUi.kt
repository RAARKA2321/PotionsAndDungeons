package com.example.potionsanddungeons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun BoardLayoutsScreen(
    layouts: List<BoardLayout>, onChange: (List<BoardLayout>) -> Unit, onBack: () -> Unit
) {
    var editing by remember { mutableStateOf<Int?>(null) }
    val index = editing
    if (index != null) {
        BoardLayoutEditor(layouts.getOrNull(index), layouts.filterIndexed { i, _ -> i != index }.map { it.name },
            onSave = { layout ->
                onChange(if (index < 0) layouts + layout else layouts.toMutableList().apply { this[index] = layout })
                editing = null
            },
            onDelete = if (index >= 0) ({
                onChange(layouts.filterIndexed { i, _ -> i != index })
                editing = null
            }) else null,
            onBack = { editing = null }
        )
        return
    }
    var busy by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val files = rememberBoardFiles(onImport = { result ->
        busy = false
        result?.fold(onSuccess = { layout ->
            when {
                layout in layouts -> message = "Поле «${layout.name}» уже есть."
                layouts.size >= BoardLayout.MAX_LAYOUTS -> message = "Освободи место в списке полей перед импортом."
                else -> {
                    val imported = layout.withAvailableName(layouts)
                    onChange(layouts + imported)
                    message = "Импортировано поле «${imported.name}»."
                }
            }
        }, onFailure = { message = "Не удалось открыть поле. Выбери файл, экспортированный из игры." })
    }, onExport = { result ->
        busy = false
        result?.fold(onSuccess = { message = "Файл поля сохранён. Им можно поделиться." },
            onFailure = { message = "Не удалось сохранить файл поля." })
    })
    fun chooseBoardFile(action: () -> Unit) {
        message = null
        busy = true
        runCatching(action).onFailure {
            busy = false
            message = "Не удалось открыть окно выбора файла."
        }
    }
    val back = { if (!busy) onBack() }
    BackHandler(onBack = back)
    if (usesDesktopMenu) {
        DesktopMapArchive(layouts, busy, message, back, onCreate = { editing = -1 },
            onOpen = { editing = it }, onImport = { chooseBoardFile(files.pick) },
            onExport = { layout -> chooseBoardFile { files.save(layout) } })
        return
    }
    MenuPage("Мои поля", back, footer = {
        val hasSpace = layouts.size < BoardLayout.MAX_LAYOUTS
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PotionButton(onClick = { editing = -1 }, enabled = !busy && hasSpace,
                modifier = Modifier.weight(1f)) { Text("Создать поле") }
            PotionOutlinedButton(onClick = { chooseBoardFile(files.pick) }, enabled = !busy && hasSpace,
                modifier = Modifier.weight(1f)) { Text("Импорт") }
        }
    }) {
        message?.let { Text(it, color = AppColors.accent) }
        if (layouts.isEmpty()) MenuPanel {
            Text("Создай поле, чтобы выбрать его перед локальной или сетевой партией.", color = AppColors.textMuted)
        }
        if (layouts.size == BoardLayout.MAX_LAYOUTS) Text("Можно сохранить до ${BoardLayout.MAX_LAYOUTS} полей.")
        layouts.forEachIndexed { i, layout ->
            MenuPanel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MenuLink(layout.name, onClick = { if (!busy) editing = i }, modifier = Modifier.weight(1f),
                        detail = "${layout.size}×${layout.size} · Клеток: ${layout.tiles.size}")
                    PotionTextButton(enabled = !busy, onClick = { chooseBoardFile { files.save(layout) } }) {
                        Text("Экспорт")
                    }
                }
            }
        }
    }
}

private enum class MapTool(val label: String, val symbol: String) {
    TILE("Контур", "▦"), BOSS("Босс", "Б"), POTION("Зелье", ""), DOOR("Дверь", "Д"),
    PLAYER1("Игрок 1", "1"), PLAYER2("Игрок 2", "2"), PLAYER3("Игрок 3", "3"), PLAYER4("Игрок 4", "4"),
    PLAYER5("Игрок 5", "5"), PLAYER6("Игрок 6", "6"), PLAYER7("Игрок 7", "7"), PLAYER8("Игрок 8", "8");

    val tint: Color
        get() = when (this) {
            BOSS -> Color(0xFFF18C86)
            POTION -> AppColors.moveHighlight
            TILE, DOOR -> AppColors.accent
            else -> playerPalette[ordinal - PLAYER1.ordinal]
        }

    val instruction: String
        get() = when (this) {
            TILE -> "Нажимай на клетки, чтобы выложить контур поля."
            BOSS -> "Нажимай на клетки, чтобы ставить и убирать боссов."
            POTION -> "Нажимай на клетки, чтобы ставить и убирать зелья."
            DOOR -> "Выбери свободную от стартовых меток клетку для двери."
            else -> "Выбери старт игрока. Несколько игроков могут начать на одной клетке."
        }
}

@Composable
private fun BoardLayoutEditor(
    initial: BoardLayout?, existingNames: List<String>, onSave: (BoardLayout) -> Unit,
    onDelete: (() -> Unit)?, onBack: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var size by remember { mutableIntStateOf(initial?.size ?: 7) }
    val grid = remember(size) { List(size * size) { Cell(it / size, it % size) } }
    var tiles by remember { mutableStateOf(initial?.tiles ?: grid.toSet()) }
    var starts by remember {
        mutableStateOf(playerTools.zip(initial?.starts.orEmpty()).toMap())
    }
    var bossStarts by remember { mutableStateOf(initial?.bossStarts.orEmpty()) }
    var potions by remember { mutableStateOf(initial?.potions.orEmpty()) }
    var doors by remember { mutableStateOf(initial?.doors.orEmpty()) }
    var tool by remember { mutableStateOf(MapTool.TILE) }
    var practice by remember { mutableStateOf<GameEngine?>(null) }
    fun changeSize(next: Int) {
        if (size == next) return
        val previous = size
        size = next
        tiles = tiles.filter { it.inBounds(next) }.toSet() +
            List(next * next) { Cell(it / next, it % next) }.filterNot { it.inBounds(previous) }
        starts = starts.filterValues { it in tiles }
        bossStarts = bossStarts.filter { it in tiles }
        potions = potions.intersect(tiles)
        doors = doors.intersect(tiles)
    }
    fun edit(cell: Cell) {
        when (tool) {
            MapTool.TILE -> if (cell in tiles) {
                tiles = tiles - cell
                starts = starts.filterValues { it != cell }
                bossStarts = bossStarts - cell
                potions = potions - cell
                doors = doors - cell
            } else tiles = tiles + cell
            MapTool.POTION -> if (cell in tiles && cell !in doors) {
                potions = if (cell in potions) potions - cell else potions + cell
            }
            MapTool.DOOR -> if (cell in tiles && cell !in starts.values && cell !in bossStarts) {
                doors = if (cell in doors) doors - cell else doors + cell
                potions = potions - cell
            }
            MapTool.BOSS -> if (cell in tiles && cell !in doors && cell !in starts.values) {
                bossStarts = if (cell in bossStarts) bossStarts - cell else bossStarts + cell
            }
            else -> if (cell in tiles && cell !in doors && cell !in bossStarts) {
                starts = if (starts[tool] == cell) starts - tool else starts + (tool to cell)
            }
        }
    }
    val open = grid.filter { it in tiles && it !in doors }
    val connected = tiles.firstOrNull()?.let { boardDistances(it, tiles, size).size == tiles.size } == true
    val duplicate = existingNames.any { it.equals(name.trim(), ignoreCase = true) }
    val geometryProblem = when {
        open.size < BoardLayout.MIN_TILES -> "Нужно минимум пять клеток без дверей."
        !connected -> "Соедини все клетки по сторонам."
        open.all { it in bossStarts } -> "Оставь хотя бы одну клетку для игроков."
        bossStarts.isEmpty() && open.all { it in starts.values } -> "Оставь хотя бы одну клетку для босса."
        else -> null
    }
    val problem = geometryProblem ?: if (duplicate) "Поле с таким названием уже есть." else null
    fun makeLayout(title: String): BoardLayout {
        fun List<Cell>.nearest(origin: Cell): Cell =
            minBy { kotlin.math.abs(it.row - origin.row) + kotlin.math.abs(it.col - origin.col) }

        val placedBosses = bossStarts.ifEmpty {
            listOf(open.filterNot { it in starts.values }.nearest(boardCenter(size)))
        }
        val available = open.filterNot { it in placedBosses }
        val placements = completePlayerStarts(size, available, playerTools.map { starts[it] })
        return BoardLayout(title, size, tiles, placements, placedBosses, potions, doors)
    }
    fun startPractice() {
        val layout = makeLayout(name.trim().ifEmpty { "Пробное поле" })
        val rules = CustomRules(board = BoardOptions(size = layout.size, layout = layout))
        practice = GameEngine(false, animateD4 = true, offerReroll = true, customRules = rules).apply {
            setupGame(listOf("Ты", "Бот 1", "Бот 2", "Бот 3"), setOf(1, 2, 3), fixedTurnOrder = true)
        }
    }
    practice?.let { engine ->
        val exit = { practice = null }
        BackHandler(onBack = exit)
        key(engine) {
            GameScreen(engine, onRestart = ::startPractice, onOpenSettings = exit, playtest = true)
        }
        return
    }
    BackHandler(onBack = onBack)
    val footer: @Composable () -> Unit = {
        if (problem != null) Text(problem, color = AppColors.accent, fontSize = AppFonts.legend)
        PotionOutlinedButton(onClick = ::startPractice, enabled = geometryProblem == null,
            modifier = Modifier.fillMaxWidth()) { Text("Проверить в игре") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onDelete != null) PotionTextButton(onClick = onDelete) { Text("Удалить") }
            PotionButton(enabled = name.isNotBlank() && problem == null, modifier = Modifier.weight(1f), onClick = {
                onSave(makeLayout(name.trim()))
            }) { Text("Сохранить поле") }
        }
    }
    val map: @Composable () -> Unit = {
        MenuPanel("Чертёж") {
            Text(tool.instruction, color = AppColors.textMuted, fontSize = AppFonts.hint)
            MapDraft(grid, size, tiles, starts, bossStarts, potions, doors, tool, ::edit)
        }
    }
    val tools: @Composable () -> Unit = {
        MapToolRack(tool) { tool = it }
    }
    val settings: @Composable () -> Unit = {
        MenuPanel("Размер и название") {
            OutlinedTextField(name, { name = it.take(BoardLayout.MAX_NAME) }, label = { Text("Название поля") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), isError = duplicate)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BoardLayout.SIZES.forEach { side ->
                    FilterChip(size == side, onClick = { changeSize(side) }, label = { Text("$side×$side") })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PotionTextButton(enabled = tiles.isNotEmpty(), onClick = {
                    tiles = emptySet()
                    starts = emptyMap()
                    bossStarts = emptyList()
                    potions = emptySet()
                    doors = emptySet()
                    tool = MapTool.TILE
                }) { Text("Очистить") }
                PotionTextButton(enabled = tiles.size < grid.size, onClick = { tiles = grid.toSet() }) { Text("Заполнить") }
            }
            Text("Пустые стартовые позиции и зелья игра расставит сама.",
                color = AppColors.textMuted, fontSize = AppFonts.legend)
        }
    }
    if (usesDesktopMenu) {
        DesktopCartographyEditor(name, size, onBack, map, tools, settings, footer)
        return
    }
    MenuPage("Мастерская полей", onBack, footer = footer) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 640.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1.6f)) { map() }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        tools()
                        settings()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    tools()
                    map()
                    settings()
                }
            }
        }
    }
}

private val playerTools = MapTool.entries.drop(MapTool.PLAYER1.ordinal)

@Composable
private fun MapToolRack(selected: MapTool, onSelect: (MapTool) -> Unit) {
    MenuPanel("Инструменты") {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MapTool.entries.chunked(4).forEachIndexed { index, group ->
                if (index == 1) Text("Старт игроков", color = AppColors.textMuted, fontSize = AppFonts.legend)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    group.forEach { item ->
                        val active = selected == item
                        val shape = RoundedCornerShape(8.dp)
                        Column(Modifier.weight(1f).height(54.dp).clip(shape)
                            .background(if (active) item.tint.copy(alpha = 0.19f) else AppColors.boardBg)
                            .border(1.dp, item.tint.copy(alpha = if (active) 0.95f else 0.26f), shape)
                            .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(item) })
                            .semantics { contentDescription = item.label },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            MapMarker(item, Modifier.size(22.dp))
                            if (index == 0) Text(item.label, color = AppColors.textPrimary, fontSize = AppFonts.chipCounter, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapDraft(
    grid: List<Cell>, size: Int, tiles: Set<Cell>, starts: Map<MapTool, Cell>,
    bossStarts: List<Cell>, potions: Set<Cell>, doors: Set<Cell>, tool: MapTool, onEdit: (Cell) -> Unit
) {
    val paper = RoundedCornerShape(12.dp)
    val desktop = usesDesktopMenu
    val paperDecor = if (desktop) Modifier else Modifier
        .background(Brush.verticalGradient(listOf(Color(0xFF213E4D), Color(0xFF162B3B))), paper)
        .border(1.dp, Color(0xFF587C8C), paper)
    BoxWithConstraints(Modifier.fillMaxWidth().then(paperDecor)
        .padding(horizontal = 6.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
        if (desktop) Canvas(Modifier.matchParentSize()) { drawCartographyParchment() }
        val edge = if (desktop) 28.dp else 17.dp
        val step = minOf((maxWidth - edge * 2).coerceAtLeast(0.dp) / size, 56.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MapWall(Wall.TOP, Modifier.height(edge))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MapWall(Wall.LEFT, Modifier.width(edge))
                Column {
                    grid.chunked(size).forEach { row ->
                        Row {
                            row.forEach { cell ->
                                val active = cell in tiles
                                val hasPotion = cell in potions
                                val occupants = playerTools.filter { starts[it] == cell }
                                val boss = cell in bossStarts
                                val fixture = when {
                                    boss -> MapTool.BOSS
                                    cell in doors -> MapTool.DOOR
                                    else -> null
                                }
                                val canEdit = when (tool) {
                                    MapTool.TILE -> true
                                    MapTool.DOOR -> active && occupants.isEmpty() && !boss
                                    MapTool.BOSS -> active && occupants.isEmpty() && cell !in doors
                                    MapTool.POTION -> active && cell !in doors
                                    else -> active && !boss && cell !in doors
                                }
                                val accent = fixture?.tint ?: occupants.firstOrNull()?.tint
                                    ?: MapTool.POTION.tint.takeIf { hasPotion }
                                val shape = RoundedCornerShape(6.dp)
                                val surface = if (desktop) {
                                    val ghost = if (!active && tool == MapTool.TILE) remember { MutableInteractionSource() } else null
                                    val hovering = ghost?.collectIsHoveredAsState()?.value ?: false
                                    (if (ghost != null) Modifier.hoverable(ghost) else Modifier).inkedMapCell(
                                        active, accent,
                                        topEdge = Cell(cell.row - 1, cell.col) !in tiles,
                                        rightEdge = Cell(cell.row, cell.col + 1) !in tiles,
                                        bottomEdge = Cell(cell.row + 1, cell.col) !in tiles,
                                        leftEdge = Cell(cell.row, cell.col - 1) !in tiles,
                                        hovering = hovering)
                                }
                                else Modifier.padding(1.dp).clip(shape)
                                    .background(if (active) accent?.copy(alpha = 0.17f) ?: Color(0xFF2B4655) else AppColors.screenBg)
                                    .border(1.dp, accent?.copy(alpha = 0.75f)
                                        ?: AppColors.textMuted.copy(alpha = if (active) 0.37f else 0.18f), shape)
                                Box(Modifier.size(step).then(surface)
                                    .clickable(enabled = canEdit, onClick = { onEdit(cell) })
                                    .semantics {
                                        val contents = occupants.map { it.label } +
                                            listOfNotNull(fixture?.label, "Зелье".takeIf { hasPotion })
                                        contentDescription = "Ряд ${cell.row + 1}, столбец ${cell.col + 1}. " +
                                            if (contents.isNotEmpty()) contents.joinToString(", ")
                                            else if (active) "Клетка" else "Пусто"
                                    }, contentAlignment = Alignment.Center) {
                                    fixture?.let { MapMarker(it, Modifier.size(step * 0.62f), ink = desktop) }
                                    if (occupants.isNotEmpty()) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            val textSize = (step.value * 0.30f).coerceIn(7f, 13f).sp
                                            occupants.chunked(4).forEach { group ->
                                                Row {
                                                    group.forEach { player ->
                                                        Text(player.symbol, color = if (desktop) cartographyInk(player.tint) else player.tint, fontWeight = FontWeight.Bold,
                                                            fontSize = textSize, lineHeight = textSize)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (hasPotion) {
                                        val placement = if (fixture == null && occupants.isEmpty()) Modifier.align(Alignment.Center).size(step * 0.65f)
                                        else Modifier.align(Alignment.BottomEnd).size(step * 0.37f)
                                        MapMarker(MapTool.POTION, placement)
                                    }
                                }
                            }
                        }
                    }
                }
                MapWall(Wall.RIGHT, Modifier.width(edge))
            }
            MapWall(Wall.BOTTOM, Modifier.height(edge))
        }
    }
}

@Composable
private fun MapMarker(tool: MapTool, modifier: Modifier, ink: Boolean = false) {
    if (tool == MapTool.POTION) PotionIcon(DeckSource.BASE, 0, modifier)
    else Box(modifier, contentAlignment = Alignment.Center) {
        Text(tool.symbol, color = if (ink) cartographyInk(tool.tint) else tool.tint, fontWeight = FontWeight.Bold, fontSize = AppFonts.hint)
    }
}

@Composable
private fun MapWall(wall: Wall, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(wall.number.toString(), color = if (usesDesktopMenu) Color(0xFF302124) else AppColors.wallNumber, fontSize = AppFonts.chipCounter)
    }
}
