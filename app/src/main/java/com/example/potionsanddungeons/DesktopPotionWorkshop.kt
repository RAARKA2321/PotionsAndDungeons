package com.example.potionsanddungeons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

private val bronze = Color(0xFFC69363)
private val mint = Color(0xFF93D1B1)

internal fun brewPotAccepts(pointer: Offset, canvas: Rect): Boolean {
    val reach = minOf(canvas.width * .49f, canvas.height * .47f)
    return abs(pointer.x - canvas.center.x) <= reach &&
        pointer.y >= canvas.top + canvas.height * .23f && pointer.y <= canvas.top + canvas.height * .80f
}

@Composable
internal fun DesktopPotionWorkshop(
    cards: List<CustomCard>, index: Int?, effects: List<CardId>, name: String, flavor: String,
    duplicate: Boolean, saved: Boolean, onBack: () -> Unit, onOpen: (Int) -> Unit,
    onName: (String) -> Unit, onFlavor: (String) -> Unit, onEffects: (List<CardId>) -> Unit,
    onTest: () -> Unit, onSave: () -> Unit, onDelete: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var held by remember(index) { mutableStateOf<CardId?>(null) }
    var dragPoint by remember { mutableStateOf<Offset?>(null) }
    var potArea by remember { mutableStateOf<Rect?>(null) }
    var rootAt by remember { mutableStateOf(Offset.Zero) }
    var dropped by remember(index) { mutableStateOf<CardId?>(null) }
    var dropCount by remember(index) { mutableIntStateOf(0) }
    var flyToPot by remember(index) { mutableStateOf(true) }
    var showRecipes by rememberSaveable { mutableStateOf(false) }
    var tray by rememberSaveable { mutableStateOf<BrewTray?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val brewProgress = remember { mutableFloatStateOf(0f) }
    var hint by remember(index) { mutableStateOf<String?>(null) }
    val canAdd = index != null && effects.size < CustomCard.MAX_EFFECTS
    val canSave = index != null && effects.isNotEmpty() && name.isNotBlank() && !duplicate
    val ingredients = remember(query) {
        val match = query.trim()
        CardId.entries.filter { !it.isActive &&
            (it.ingredientName().contains(match, ignoreCase = true) || it.displayName().contains(match, ignoreCase = true)) }
    }

    fun add(ingredient: CardId, animateFlight: Boolean) {
        if (!canAdd) return
        onEffects(effects + ingredient)
        dropped = ingredient
        flyToPot = animateFlight
        dropCount++
        held = null
        dragPoint = null
        hint = ingredient.ingredientName() + " в котле"
    }

    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { rootAt = it.positionInRoot() }) {
        val viewWidth = maxWidth
        val viewHeight = maxHeight
        val sideBySide = viewWidth >= 760.dp
        val shelves = usesWorkshopShelves(viewWidth, viewHeight)
        fun acceptsDrop(point: Offset) = potArea?.let {
            if (shelves) foregroundPotAccepts(point, it) else brewPotAccepts(point, it)
        } == true
        val stoveHeight = if (sideBySide) (maxHeight * .36f).coerceIn(186.dp, 292.dp) else 214.dp
        val floorDepth = if (sideBySide) (maxHeight * .105f).coerceIn(34.dp, 82.dp)
            else (maxHeight * .12f).coerceIn(50.dp, 96.dp)
        val shelf: @Composable () -> Unit = {
            WorkshopPanel("Полка ингредиентов", "01  /  СТОЛ") {
                OutlinedTextField(query, { query = it }, label = { Text("Поиск") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = if (sideBySide) 411.dp else 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ingredients, key = CardId::name) { effect ->
                        WorkshopIngredient(effect, canAdd, held == effect,
                            onSelect = { held = if (held == effect) null else effect; hint = null },
                            onDrag = { point -> held = effect; dragPoint = point; hint = null },
                            onRelease = {
                                val point = dragPoint
                                if (point != null && acceptsDrop(point)) add(effect, false)
                                else { held = null; hint = "Брось ингредиент в котёл" }
                                dragPoint = null
                            },
                            onCancel = { dragPoint = null; held = null }
                        )
                    }
                }
                if (ingredients.isEmpty()) Text("На полке ничего не нашлось.", color = AppColors.textMuted, fontSize = 12.sp)
            }
        }
        val potArt: @Composable (Modifier, Dp) -> Unit = { modifier, height ->
                val point = dragPoint
                val target = point != null && acceptsDrop(point)
                Box(modifier.onGloballyPositioned { potArea = it.boundsInRoot() }
                    .semantics { contentDescription = "Котёл. ${effects.size} ингредиентов" }
                    .clickable(enabled = canAdd && held != null, role = Role.Button, onClickLabel = "Бросить в котёл") {
                        held?.let { add(it, true) }
                    }) {
                    Cauldron(effects, dropped, dropCount, height,
                        background = false, animateFlight = flyToPot, foreground = shelves,
                        brewFraction = { brewProgress.floatValue })
                    if (target) Text("ОТПУСТИ", Modifier.align(Alignment.TopCenter).padding(top = if (shelves) height * .25f else 12.dp),
                        color = mint, fontSize = 12.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                }
        }
        val potHint: @Composable () -> Unit = {
                Text(when {
                    index == null -> "Выбери рецепт справа"
                    !canAdd -> "Котёл полон"
                    held != null -> "Теперь брось в котёл"
                    hint != null -> hint.orEmpty()
                    else -> if (shelves && tray != BrewTray.SHELF) "Открой полку ингредиентов" else "Перетащи ингредиент в котёл"
                }, color = if (held != null) mint else AppColors.textMuted, fontSize = 13.sp)
        }
        val mixture: @Composable () -> Unit = {
                WorkshopPanel("В котле · ${effects.size} / ${CustomCard.MAX_EFFECTS}", "02  /  СОСТАВ") {
                    if (effects.isEmpty()) Text("Пока пусто", color = AppColors.textMuted, fontSize = 12.sp)
                    effects.forEachIndexed { position, effect ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${position + 1}. ${effect.ingredientName()}", fontSize = 13.sp)
                                Text(effect.displayName(), fontSize = 11.sp, color = AppColors.textMuted)
                            }
                            IngredientAction("↑", "Поднять ${effect.ingredientName()}", position > 0) {
                                onEffects(effects.toMutableList().apply { add(position - 1, removeAt(position)) })
                            }
                            IngredientAction("↓", "Опустить ${effect.ingredientName()}", position < effects.lastIndex) {
                                onEffects(effects.toMutableList().apply { add(position + 1, removeAt(position)) })
                            }
                            IngredientAction("×", "Убрать ${effect.ingredientName()}") {
                                onEffects(effects.toMutableList().apply { removeAt(position) })
                            }
                        }
                    }
                }
        }
        val compactPot: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ЧУГУННЫЙ КОТЁЛ", color = bronze, fontSize = 11.sp, letterSpacing = 2.2.sp)
                Spacer(Modifier.height(floorDepth))
                potArt(Modifier.fillMaxWidth(), stoveHeight)
                potHint()
                mixture()
            }
        }
        val label: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                WorkshopPanel("Бирка зелья", "03  /  КАРТА") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        for (color in listOf(Color(0xFF8B6855), Color(0xFF576773), Color(0xFF806B7A), Color(0xFF777953))) {
                            Box(Modifier.weight(1f).height(24.dp).background(color, PotionTagShape)
                                .potionEyelet(AppColors.accent, AppColors.screenBg))
                        }
                    }
                    OutlinedTextField(name, onName, enabled = index != null, label = { Text("Название зелья") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(), isError = duplicate)
                    OutlinedTextField(flavor, onFlavor, enabled = index != null, label = { Text("Текст карты") },
                        modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 3)
                    if (name.isNotBlank() || effects.isNotEmpty()) {
                        Column(Modifier.fillMaxWidth().background(Color(0xFF39302F), RoundedCornerShape(7.dp)).padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(name.ifBlank { "Безымянное зелье" }, color = AppColors.accent, fontWeight = FontWeight.SemiBold,
                                fontFamily = LocalPersonalFont.current?.family, fontSize = 15.sp)
                            if (effects.isNotEmpty()) Text(effects.joinToString(" · ") { it.displayName() },
                                color = mint, fontSize = 11.sp)
                            if (flavor.isNotBlank()) Text(flavor, color = AppColors.textMuted, fontSize = 11.sp,
                                maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                    if (duplicate) Text("Такое название уже есть.", color = AppColors.accent, fontSize = 12.sp)
                    if (saved) Text("Рецепт сохранён.", color = mint, fontSize = 12.sp)
                }
                if (!shelves) WorkshopPanel("Рецепты на полке", "04  /  КНИГА") {
                    PotionOutlinedButton(onClick = { showRecipes = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Рецепты · ${cards.size}")
                    }
                    PotionTextButton(onClick = { onOpen(-1) }, enabled = cards.size < CustomCard.MAX_CARDS,
                        modifier = Modifier.fillMaxWidth()) { Text("Новый рецепт") }
                    if (index != null && index >= 0) PotionTextButton(onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth()) { Text("Удалить рецепт") }
                }
            }
        }
        if (shelves) {
            BrewWorkshopShelves(viewWidth, viewHeight, tray,
                effectCount = effects.size,
                canSave = canSave, saveLabel = if (index != null && index >= 0) "Сохранить рецепт" else "Сварить зелье",
                saved = saved, onTray = { tray = it }, onBack = onBack,
                onSave = onSave, onTest = onTest, cauldron = potArt, hint = potHint, brewProgress = brewProgress,
            ) { current ->
                when (current) {
                    BrewTray.SHELF -> shelf()
                    BrewTray.MIXTURE -> mixture()
                    BrewTray.LABEL -> label()
                    BrewTray.BOOK -> WorkshopPanel("Книга рецептов", "04  /  КНИГА") {
                        if (cards.isEmpty()) Text("Здесь появятся сваренные зелья.", color = AppColors.textMuted,
                            fontSize = 12.sp)
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 343.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(cards.size) { i ->
                                MenuLink(cards[i].name, { onOpen(i); tray = BrewTray.MIXTURE },
                                    detail = cards[i].effects.joinToString(" · ") { it.displayName() })
                            }
                        }
                        PotionTextButton(onClick = { onOpen(-1); tray = BrewTray.SHELF },
                            enabled = cards.size < CustomCard.MAX_CARDS, modifier = Modifier.fillMaxWidth()) {
                            Text("Новый рецепт")
                        }
                        if (index != null && index >= 0) PotionTextButton(onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth()) { Text("Удалить рецепт") }
                    }
                }
            }
        } else Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(15.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PotionOutlinedButton(onClick = onBack) { Text("‹  В меню") }
                Column {
                    Text("НИЖНИЙ ЯРУС  /  02", color = bronze, fontSize = 10.sp, letterSpacing = 2.sp)
                    Text("Алхимическая", Modifier.semantics { heading() }, color = AppColors.accent,
                        fontSize = 34.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold,
                        fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif)
                }
            }
            if (sideBySide) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.weight(.97f).fillMaxHeight().verticalScroll(rememberScrollState())) { shelf() }
                    Column(Modifier.weight(1.36f).fillMaxHeight().verticalScroll(rememberScrollState())) { compactPot() }
                    Column(Modifier.weight(.97f).fillMaxHeight().verticalScroll(rememberScrollState())) { label() }
                }
            } else {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) { compactPot(); shelf(); label() }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                PotionOutlinedButton(onClick = onTest, enabled = effects.isNotEmpty()) { Text("На полигон") }
                HoldToBrew(if (index != null && index >= 0) "Сохранить рецепт" else "Сварить зелье",
                    canSave, brewProgress, onSave, Modifier.width(205.dp))
            }
        }
        val picked = held
        if (picked != null && dragPoint != null) Canvas(Modifier.fillMaxSize()) {
            val here = (dragPoint ?: return@Canvas) - rootAt
            val color = picked.ingredientColor()
            val scale = 14.dp.toPx()
            drawCircle(color.copy(alpha = .23f), scale * 1.5f, here)
            drawPath(Path().apply {
                moveTo(here.x, here.y - scale)
                lineTo(here.x + scale * .71f, here.y)
                lineTo(here.x + scale * .18f, here.y + scale)
                lineTo(here.x - scale * .78f, here.y + scale * .41f)
                close()
            }, color)
        }
    }
    if (showRecipes) AlertDialog(onDismissRequest = { showRecipes = false },
        title = { Text("Книга рецептов") },
        text = {
            LazyColumn(Modifier.heightIn(max = 390.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (cards.isEmpty()) item { Text("Здесь появятся сваренные зелья.") }
                items(cards.size) { i ->
                    MenuLink(cards[i].name, { onOpen(i); showRecipes = false },
                        detail = cards[i].effects.joinToString(" · ") { it.displayName() })
                }
            }
        },
        confirmButton = { PotionTextButton(onClick = { showRecipes = false }) { Text("Закрыть") } }
    )
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false },
        title = { Text("Удалить рецепт?") }, text = { Text(name) },
        confirmButton = { PotionButton(onClick = { confirmDelete = false; onDelete() }) { Text("Удалить") } },
        dismissButton = { PotionTextButton(onClick = { confirmDelete = false }) { Text("Отмена") } }
    )
}

@Composable
private fun WorkshopPanel(title: String, mark: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = Color(0xFF191C24).copy(alpha = .90f),
        border = BorderStroke(1.dp, Color(0xFF655043)), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(mark, color = bronze, letterSpacing = 1.55.sp, fontSize = 9.sp)
            Text(title, color = AppColors.accent, fontSize = 17.sp,
                fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun WorkshopIngredient(
    effect: CardId, enabled: Boolean, picked: Boolean, onSelect: () -> Unit,
    onDrag: (Offset) -> Unit, onRelease: () -> Unit, onCancel: () -> Unit,
) {
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val update by rememberUpdatedState(onDrag)
    val release by rememberUpdatedState(onRelease)
    val cancel by rememberUpdatedState(onCancel)
    val shape = RoundedCornerShape(7.dp)
    Surface(Modifier.fillMaxWidth()
        .onGloballyPositioned { coordinates = it }
        .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Взять ингредиент", onClick = onSelect)
        .pointerInput(effect, enabled) {
            if (enabled) detectDragGestures(
                onDragStart = { p -> coordinates?.takeIf { it.isAttached }?.localToRoot(p)?.let(update) },
                onDragEnd = { release() },
                onDragCancel = { cancel() }
            ) { change, _ ->
                change.consume()
                coordinates?.takeIf { it.isAttached }?.localToRoot(change.position)?.let(update)
            }
        }, color = if (picked) Color(0xFF345047) else Color(0xFF26212A), shape = shape,
        border = BorderStroke(1.dp, if (picked) mint else Color(0xFF554344))) {
        Row(Modifier.padding(horizontal = 7.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            WorkshopBottle(effect)
            Column {
                Text(effect.ingredientName(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(effect.displayName(), color = AppColors.textMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun WorkshopBottle(effect: CardId) {
    val tint = effect.ingredientColor()
    if (effect.ordinal % 3 == 1) {
        IngredientIcon(effect)
    } else Canvas(Modifier.size(32.dp)) {
        val u = size.width
        drawOval(tint.copy(alpha = .16f), Offset(u * .08f, u * .12f), Size(u * .84f, u * .80f))
        drawRoundRect(bronze, Offset(u * .39f, u * .10f), Size(u * .22f, u * .16f), CornerRadius(u * .04f))
        drawRoundRect(tint.copy(alpha = .81f), Offset(u * .40f, u * .26f), Size(u * .20f, u * .32f), CornerRadius(u * .04f))
        drawOval(tint, Offset(u * .24f, u * .42f), Size(u * .52f, u * .42f))
        drawLine(Color.White.copy(alpha = .65f), Offset(u * .39f, u * .55f), Offset(u * .34f, u * .64f), 1.dp.toPx())
    }
}
