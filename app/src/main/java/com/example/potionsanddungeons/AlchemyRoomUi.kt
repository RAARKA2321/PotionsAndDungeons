package com.example.potionsanddungeons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun AlchemyRoom(
    effects: List<CardId>,
    onEffectsChange: (List<CardId>) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    flavor: String,
    onFlavorChange: (String) -> Unit,
    duplicate: Boolean
) {
    var dropCount by remember { mutableIntStateOf(0) }
    var droppedIngredient by remember { mutableStateOf<CardId?>(null) }
    val cauldronTitle = "Котёл · ${effects.size} из ${CustomCard.MAX_EFFECTS}"
    val recipe: @Composable () -> Unit = {
        Text(
            if (effects.isEmpty()) "Добавь ингредиент с полки."
            else "Эффекты срабатывают сверху вниз.",
            color = AppColors.textMuted, fontSize = AppFonts.hint
        )
        effects.forEachIndexed { position, effect ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${position + 1}. ${effect.ingredientName()}", fontWeight = FontWeight.Medium)
                    Text(effect.displayName(), color = AppColors.textMuted, fontSize = AppFonts.legend)
                }
                IngredientAction("↑", "Поднять ${effect.ingredientName()}", position > 0) {
                    onEffectsChange(effects.toMutableList().apply { add(position - 1, removeAt(position)) })
                }
                IngredientAction("↓", "Опустить ${effect.ingredientName()}", position < effects.lastIndex) {
                    onEffectsChange(effects.toMutableList().apply { add(position + 1, removeAt(position)) })
                }
                IngredientAction("×", "Убрать ${effect.ingredientName()}") {
                    onEffectsChange(effects.toMutableList().apply { removeAt(position) })
                }
            }
        }
    }
    val label: @Composable () -> Unit = {
        MenuPanel("Этикетка") {
            OutlinedTextField(name, onNameChange, label = { Text("Название зелья") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), isError = duplicate)
            if (duplicate) Text("Зелье с таким названием уже есть.", color = AppColors.accent)
            OutlinedTextField(flavor, onFlavorChange, label = { Text("Текст карты (необязательно)") },
                modifier = Modifier.fillMaxWidth(), maxLines = 4)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        var query by rememberSaveable { mutableStateOf("") }
        val wide = maxWidth >= 640.dp
        val shelf: @Composable () -> Unit = {
            IngredientShelf(query, { query = it }, wide, effects.size < CustomCard.MAX_EFFECTS) { ingredient ->
                if (effects.size < CustomCard.MAX_EFFECTS) {
                    onEffectsChange(effects + ingredient)
                    droppedIngredient = ingredient
                    dropCount++
                }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MenuPanel(cauldronTitle) {
                        Cauldron(effects, droppedIngredient, dropCount, 158.dp)
                        recipe()
                    }
                    label()
                }
                Box(Modifier.weight(1f)) { shelf() }
            }
        } else {
            val pinCauldron = maxHeight >= 300.dp
            val compactCauldron: @Composable () -> Unit = {
                MenuPanel(cauldronTitle) { Cauldron(effects, droppedIngredient, dropCount, 106.dp) }
            }
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (pinCauldron) compactCauldron()
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!pinCauldron) compactCauldron()
                    shelf()
                    if (effects.isNotEmpty()) MenuPanel("Рецепт") { recipe() }
                    label()
                }
            }
        }
    }
}

@Composable
internal fun IngredientAction(symbol: String, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick, Modifier.semantics { contentDescription = description }, enabled = enabled) {
        Text(symbol, fontSize = 20.sp)
    }
}

@Composable
private fun IngredientShelf(
    query: String,
    onQueryChange: (String) -> Unit,
    wide: Boolean,
    canAdd: Boolean,
    onAdd: (CardId) -> Unit
) {
    val ingredients = remember(query) {
        val search = query.trim()
        CardId.entries.filter {
            !it.isActive && (it.ingredientName().contains(search, ignoreCase = true) ||
                it.displayName().contains(search, ignoreCase = true))
        }
    }
    MenuPanel("Полка ингредиентов") {
        OutlinedTextField(query, onQueryChange, label = { Text("Поиск по имени или эффекту") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        if (!canAdd) Text("Котёл полон. Убери ингредиент, чтобы добавить другой.", color = AppColors.accent)
        if (ingredients.isEmpty()) {
            Text("Ингредиенты не найдены.", color = AppColors.textMuted)
        } else {
            LazyColumn(Modifier.fillMaxWidth().height(if (wide) 400.dp else 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ingredients, key = { it.name }) { effect ->
                    val ingredient = effect.ingredientName()
                    Column(
                        Modifier.fillMaxWidth().background(AppColors.boardBg, RoundedCornerShape(12.dp)).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IngredientIcon(effect)
                            Column(Modifier.weight(1f)) {
                                Text(ingredient, fontWeight = FontWeight.Bold)
                                Text(effect.displayName(), color = AppColors.textMuted, fontSize = AppFonts.legend)
                            }
                            PotionButton(onClick = { onAdd(effect) }, enabled = canAdd,
                                modifier = Modifier.semantics { contentDescription = "Добавить $ingredient в котёл" }) {
                                Text("+", fontSize = 20.sp)
                            }
                        }
                        Text(CARD_DESCRIPTIONS.getValue(effect), color = AppColors.textMuted, fontSize = AppFonts.legend)
                    }
                }
            }
        }
    }
}

@Composable
internal fun IngredientIcon(effect: CardId) {
    Canvas(Modifier.size(32.dp)) {
        val w = size.width
        val tint = effect.ingredientColor()
        drawCircle(tint.copy(alpha = 0.16f))
        drawPath(ingredientShard(center, w), Brush.linearGradient(listOf(lerp(tint, Color.White, 0.5f), tint, AppColors.boardBg)))
        drawLine(tint.copy(alpha = 0.85f), Offset(w * 0.51f, w * 0.30f), Offset(w * 0.39f, w * 0.67f), w * 0.04f)
    }
}

private fun ingredientShard(center: Offset, span: Float) = Path().apply {
    moveTo(center.x + span * 0.02f, center.y - span * 0.36f)
    lineTo(center.x + span * 0.28f, center.y - span * 0.11f)
    lineTo(center.x + span * 0.15f, center.y + span * 0.27f)
    lineTo(center.x - span * 0.20f, center.y + span * 0.35f)
    lineTo(center.x - span * 0.28f, center.y + span * 0.01f)
    close()
}

@Composable
internal fun Cauldron(
    effects: List<CardId>, droppedIngredient: CardId?, dropCount: Int, height: Dp,
    background: Boolean = true, animateFlight: Boolean = true, foreground: Boolean = false,
    brewFraction: () -> Float = { 0f },
) {
    val animation = remember { Animatable(1f) }
    LaunchedEffect(dropCount) {
        if (dropCount > 0) {
            animation.snapTo(0f)
            animation.animateTo(1f, tween(1280, easing = LinearEasing))
        }
    }
    val liquid = effects.foldIndexed(Color(0xFF467F76)) { index, mix, effect ->
        lerp(mix, effect.ingredientColor(), 1f / (index + 1))
    }
    Canvas(Modifier.fillMaxWidth().height(height).then(
        if (background) Modifier.background(AppColors.screenBg, RoundedCornerShape(12.dp)) else Modifier
    )) {
        if (foreground) {
            drawForegroundCauldron(liquid, droppedIngredient, animation.value, animateFlight, brewFraction())
            return@Canvas
        }
        val unit = size.height
        val left = (size.width - unit) / 2f
        fun point(x: Float, y: Float) = Offset(left + x * unit, y * unit)

        drawCircle(
            Brush.radialGradient(listOf(liquid.copy(alpha = 0.25f), Color.Transparent), point(0.5f, 0.44f), unit * 0.61f),
            radius = unit * 0.61f, center = point(0.5f, 0.44f)
        )
        if (background) {
            drawOval(Color(0xFF0C151E), point(0.15f, 0.79f), Size(unit * 0.70f, unit * 0.11f))
            drawOval(Color(0xFF754632), point(0.36f, 0.79f), Size(unit * 0.28f, unit * 0.064f))
            drawOval(Color(0xFFF3A44C), point(0.43f, 0.785f), Size(unit * 0.14f, unit * 0.035f))
        } else {
            drawOval(Color(0xFF080B12).copy(alpha = .43f), point(0.18f, 0.81f), Size(unit * 0.64f, unit * 0.075f))
            for (foot in listOf(.30f, .70f)) {
                drawOval(Color(0xFF08090D).copy(alpha = .79f), point(foot - .045f, 0.841f),
                    Size(unit * .09f, unit * .028f))
            }
            drawOval(Color(0xFFB56532).copy(alpha = .70f), point(0.41f, 0.827f), Size(unit * 0.18f, unit * 0.030f))
            drawOval(Color(0xFFF3A44C), point(0.46f, 0.826f), Size(unit * 0.08f, unit * 0.015f))
        }
        val footY = if (background) 0.81f else 0.849f
        drawLine(Color(0xFF4E6571), point(0.35f, 0.70f), point(0.30f, footY), unit * 0.059f)
        drawLine(Color(0xFF4E6571), point(0.65f, 0.70f), point(0.70f, footY), unit * 0.059f)
        val pot = Path().apply {
            val rimLeft = point(0.19f, 0.44f)
            moveTo(rimLeft.x, rimLeft.y)
            cubicTo(point(0.12f, 0.65f).x, unit * 0.65f, point(0.25f, 0.77f).x, unit * 0.77f, point(0.50f, 0.77f).x, unit * 0.77f)
            cubicTo(point(0.75f, 0.77f).x, unit * 0.77f, point(0.88f, 0.65f).x, unit * 0.65f, point(0.81f, 0.44f).x, unit * 0.44f)
            close()
        }
        drawPath(pot, Brush.verticalGradient(listOf(Color(0xFF58707D), Color(0xFF283946)), unit * 0.44f, unit * 0.77f))
        drawRoundRect(Color(0xFF6C8592), point(0.16f, 0.40f), Size(unit * 0.68f, unit * 0.095f), CornerRadius(unit * 0.043f))
        drawOval(Color(0xFF172530), point(0.18f, 0.365f), Size(unit * 0.64f, unit * 0.117f))
        drawOval(liquid, point(0.22f, 0.39f), Size(unit * 0.56f, unit * 0.071f))
        val fraction = brewFraction()
        if (fraction > 0f) drawBrewVortex(point(.50f, .427f), unit * .273f, unit * .034f, liquid, fraction)
        val progress = animation.value
        val impact = if (animateFlight) 0.34f else 0f
        if (droppedIngredient != null && progress < impact) {
            val flight = progress / impact
            val position = point(0.92f - flight * 0.42f, 0.21f - flight * 0.52f + flight * flight * 0.72f)
            val tint = droppedIngredient.ingredientColor()
            drawCircle(tint.copy(alpha = 0.23f), unit * 0.105f, position)
            drawPath(ingredientShard(position, unit * 0.23f), lerp(tint, Color.White, 0.24f))
        }
        if (effects.isNotEmpty() && progress in impact..<1f) {
            val afterImpact = (progress - impact) / (1f - impact)
            if (afterImpact < 0.55f) {
                val splash = afterImpact / 0.55f
                val tint = lerp(liquid, Color.White, 0.38f)
                for (drop in 0..6) {
                    val spread = (drop - 3) / 3f
                    val height = (0.26f + (1f - kotlin.math.abs(spread)) * 0.14f)
                    val position = point(0.50f + spread * (0.03f + splash * 0.38f),
                        0.42f - height * 4f * splash * (1f - splash) + splash * 0.08f)
                    drawCircle(tint.copy(alpha = (1f - splash) * 0.95f),
                        radius = unit * (0.014f + (drop % 3) * 0.007f), center = position)
                }
            }
            for (index in 0..3) {
                val rise = (afterImpact * 1.55f - index * 0.13f - 0.18f).coerceIn(0f, 1f)
                if (rise == 0f) continue
                drawCircle(
                    lerp(liquid, Color.White, 0.38f).copy(alpha = (1f - rise) * 0.85f),
                    radius = unit * (0.013f + rise * 0.026f),
                    center = point(0.33f + index * 0.11f, 0.41f - rise * 0.30f)
                )
            }
        }
    }
}

internal fun CardId.ingredientColor() = when (ordinal % 5) {
    0 -> Color(0xFF72DAB7)
    1 -> Color(0xFFFCB660)
    2 -> Color(0xFF70BFF1)
    3 -> Color(0xFFA798F6)
    else -> Color(0xFFEF8FA4)
}

internal fun CardId.ingredientName() = when (this) {
    CardId.SPEED -> "Перо ветра"
    CardId.SLOWDOWN -> "Липкая смола"
    CardId.SHIELD -> "Кусочек панциря"
    CardId.BROKEN_SHIELD -> "Осколок щита"
    CardId.INVISIBILITY -> "Лепесток призрака"
    CardId.STENCH -> "Болотный трутовик"
    CardId.STUN -> "Громовой камень"
    CardId.WEREWOLF -> "Шерсть оборотня"
    CardId.TIME_REWIND -> "Песок из часов"
    CardId.BOSS_SPEED_UP -> "Жгучий перец"
    CardId.BOSS_ATTACK_UP -> "Клык хищника"
    CardId.BODY_SWAP -> "Зеркальная пыль"
    CardId.EFFECT_SWAP -> "Переливчатая соль"
    CardId.REPEL -> "Иголка дикобраза"
    CardId.HYPNOSIS -> "Глаз василиска"
    CardId.IMMUNITY -> "Капля янтаря"
    CardId.BOSS_DUPLICATION -> "Двойной корень"
    CardId.BOSS_BLINDNESS -> "Чёрная сажа"
    CardId.TELEPORT -> "Осколок портала"
    CardId.DAUN -> "Туманный мох"
    CardId.ATTRACTION -> "Магнитная руда"
    CardId.HORSE -> "Конский волос"
    CardId.BFF -> "Клевер дружбы"
    CardId.DISABILITY -> "Свинцовая крошка"
    CardId.LET_THERE_BE_LIGHT -> "Пыль светлячка"
    CardId.CURSE -> "Прах ведьмы"
    CardId.POTION_BOX -> "Споры грибницы"
    CardId.FREEDOM -> "Звено цепи"
    CardId.CUCKOLD -> "Обломок рога"
    CardId.PUPPETEER -> "Нить марионетки"
    CardId.ROAR_OF_ALPHA -> "Коготь вожака"
    CardId.CHAOS_ROLL -> "Пыль случайности"
    CardId.CLEANSE -> "Родниковая вода"
    CardId.CHOICE_SHIELD -> "Серебряная чешуйка"
    CardId.CHOICE_SPEED -> "Семечко вихря"
    else -> displayName()
}
