package com.example.potionsanddungeons

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val bookInk = Color(0xFF392B28)
private val fadedInk = Color(0xFF635144)
private val gilding = Color(0xFFE7C181)
private const val OPEN_COVER_MS = 450
private const val REVEAL_INK_MS = 108

internal enum class BookRibbon(val title: String, val leather: Color) {
    INDEX("Оглавление", Color(0xFF8C5849)),
    BASE("Базовые", Color(0xFF4A6A60)),
    EXPANSION("DLC · зелья", Color(0xFF665477)),
    IN_HAND("Карты в руку", Color(0xFF8A6843));

    fun includes(card: CardId): Boolean = when (this) {
        INDEX -> true
        BASE -> !card.isDlc
        EXPANSION -> card.isDlc && !card.isActive
        IN_HAND -> card.isActive
    }
}

@Composable
internal fun DesktopPotionBook(arrival: State<Float>? = null, onDismiss: () -> Unit) {
    var ribbon by rememberSaveable { mutableStateOf(BookRibbon.INDEX) }
    var selected by rememberSaveable { mutableStateOf<CardId?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val cards = remember(ribbon, query) {
        CardId.entries.filter { ribbon.includes(it) && it.displayName().contains(query.trim(), ignoreCase = true) }
    }
    val entry = selected?.takeIf { it in cards } ?: cards.firstOrNull()
    val entryIndex = cards.indexOf(entry)
    val timeline = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(closing, arrival) {
        if (closing) {
            val from = minOf(timeline.value, OPEN_COVER_MS.toFloat())
            timeline.snapTo(from)
            timeline.animateTo(0f, tween((340 * from / OPEN_COVER_MS).toInt(), easing = LinearEasing))
            dismiss()
        } else {
            if (arrival != null) snapshotFlow { arrival.value >= .97f }.first { it }
            timeline.animateTo((OPEN_COVER_MS + REVEAL_INK_MS).toFloat(),
                tween(OPEN_COVER_MS + REVEAL_INK_MS, easing = LinearEasing))
        }
    }
    // Both effects share one clock. Ink begins in the same frame the leaf reaches the desk.
    val opening = remember { derivedStateOf { FastOutSlowInEasing.transform((timeline.value / OPEN_COVER_MS).coerceIn(0f, 1f)) } }
    val ink = remember { derivedStateOf {
        LinearOutSlowInEasing.transform(((timeline.value - OPEN_COVER_MS) / REVEAL_INK_MS).coerceIn(0f, 1f))
    } }
    val settled by remember { derivedStateOf { timeline.value >= OPEN_COVER_MS } }
    val interactive = settled && !closing
    val close: () -> Unit = { closing = true }
    BackHandler(onBack = close)

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF171519))) {
        Canvas(Modifier.matchParentSize()) { drawStudyDesk() }
        val wide = maxWidth >= 620.dp
        val compactHeight = maxHeight < 560.dp
        val bookWidth = minOf(maxWidth - if (wide) 70.dp else 24.dp, 990.dp)
        val bookHeight = minOf(maxHeight - if (compactHeight) 88.dp else 159.dp, 608.dp).coerceAtLeast(150.dp)
        PotionTextButton(onClick = close, enabled = interactive, modifier = Modifier.align(Alignment.TopStart)
            .padding(start = 17.dp, top = if (compactHeight) 5.dp else 16.dp)
            .graphicsLayer { alpha = if (closing) 0f else ink.value }) { Text("‹  Закрыть книгу") }

        Box(Modifier.align(Alignment.Center).offset(y = if (compactHeight) 13.dp else 27.dp)
            .size(bookWidth, bookHeight + 40.dp).graphicsLayer {
                translationX = -.25f * size.width * (1f - opening.value)
            }) {
            Box(Modifier.fillMaxWidth().padding(top = 40.dp).height(bookHeight)) {
                Canvas(Modifier.matchParentSize()) { drawPotionBookLeaves(opening.value, wide) }
                // Lay out the guide while the cover swings, so fonts and the list are warm when ink appears.
                val p = Modifier.fillMaxSize()
                    .padding(horizontal = if (wide) 33.dp else 21.dp, vertical = if (compactHeight) 20.dp else 27.dp)
                    .clipToBounds().graphicsLayer { alpha = if (closing) 0f else ink.value }
                val page = Modifier.clipToBounds()
                val reveal: () -> Float = { ink.value }
                if (wide) {
                    Row(p, horizontalArrangement = Arrangement.spacedBy(50.dp)) {
                        BookIndex(ribbon, cards, entry, query, { query = it }, { selected = it }, interactive,
                            Modifier.weight(1f).fillMaxHeight().then(page).inkFromSpine(reveal, leftPage = true))
                        BookEntry(entry, entryIndex, cards.size, { n -> cards.getOrNull(entryIndex + n)?.let { selected = it } }, interactive,
                            Modifier.weight(1f).fillMaxHeight().then(page).inkFromSpine(reveal, leftPage = false), compactHeight)
                    }
                } else {
                    Column(p, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        BookIndex(ribbon, cards, entry, query, { query = it }, { selected = it }, interactive,
                            Modifier.weight(.49f).fillMaxWidth().then(page), compact = true)
                        BookEntry(entry, entryIndex, cards.size, { n -> cards.getOrNull(entryIndex + n)?.let { selected = it } }, interactive,
                            Modifier.weight(.51f).fillMaxWidth().then(page), compactHeight = true)
                    }
                }
                Canvas(Modifier.matchParentSize()) { drawSwingingBookCover(opening.value) }
            }
            Row(Modifier.align(Alignment.TopCenter)
                .width(minOf(bookWidth - 26.dp, 560.dp)).height(41.dp)
                .graphicsLayer { alpha = if (closing) 0f else ink.value },
                horizontalArrangement = Arrangement.spacedBy(if (wide) 7.dp else 3.dp, Alignment.CenterHorizontally)) {
                for (tab in BookRibbon.entries) {
                    val shape = RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp)
                    val active = tab == ribbon
                    Box(Modifier.weight(1f).fillMaxHeight().clip(shape)
                        .background(tab.leather.copy(alpha = if (active) 1f else .82f))
                        .border(1.dp, if (active) gilding else Color(0xFFAA8B72).copy(alpha = .51f), shape)
                        .selectable(selected = active, enabled = interactive, role = Role.Tab, onClick = { ribbon = tab; selected = null }),
                        contentAlignment = Alignment.Center) {
                        Text(tab.title, color = if (active) Color(0xFFFFE5AC) else Color(0xFFF2DEC2),
                            textAlign = TextAlign.Center, fontSize = if (wide) 13.sp else 11.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 3.dp))
                    }
                }
            }
        }
    }
}

// A quick wash from the binding, clipped again to the printable area.
private fun Modifier.inkFromSpine(progress: () -> Float, leftPage: Boolean) = drawWithContent {
    val amount = progress()
    if (amount >= 1f) drawContent()
    else if (amount > 0f) {
        val width = size.width * (.30f + .70f * amount)
        clipRect(left = if (leftPage) size.width - width else 0f, right = if (leftPage) size.width else width) {
            this@drawWithContent.drawContent()
        }
    }
}

@Composable
private fun BookIndex(
    ribbon: BookRibbon, cards: List<CardId>, entry: CardId?, query: String,
    onQuery: (String) -> Unit, choose: (CardId) -> Unit, interactive: Boolean, modifier: Modifier,
    compact: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!compact) {
            Text("СПРАВОЧНИК ЗЕЛИЙ", color = fadedInk, fontSize = 10.sp, letterSpacing = 2.2.sp)
            Text(ribbon.title, Modifier.semantics { heading() }, color = bookInk, fontSize = 29.sp,
                fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif)
        }
        OutlinedTextField(query, onQuery, placeholder = { Text("Поиск по названию", fontSize = 12.sp) },
            singleLine = true, enabled = interactive, modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = bookInk, unfocusedTextColor = bookInk,
                focusedPlaceholderColor = fadedInk, unfocusedPlaceholderColor = fadedInk,
                cursorColor = bookInk, focusedBorderColor = Color(0xFF876242), unfocusedBorderColor = Color(0xFFAA8D72),
            ))
        if (cards.isEmpty()) Text("Таких записей нет.", color = bookInk, fontSize = 14.sp)
        key(ribbon, query) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth().clipToBounds(), userScrollEnabled = interactive, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(cards, key = { it.name }) { card ->
                    val picked = card == entry
                    val shape = RoundedCornerShape(6.dp)
                    Row(Modifier.fillMaxWidth().clip(shape)
                        .background(if (picked) Color(0xFFC6A171).copy(alpha = .48f) else Color.Transparent)
                        .selectable(selected = picked, enabled = interactive, role = Role.Button, onClick = { choose(card) })
                        .padding(horizontal = 9.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (picked) "◆" else "·", color = Color(0xFF8B6443), fontSize = 10.sp)
                        Text(card.displayName(), Modifier.weight(1f), color = bookInk, fontSize = 14.sp,
                            fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (card.isDlc) Text("DLC", color = fadedInk, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun BookEntry(
    entry: CardId?, position: Int, count: Int, step: (Int) -> Unit, interactive: Boolean, modifier: Modifier, compactHeight: Boolean,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Crossfade(entry, modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(), animationSpec = tween(190), label = "Перелистывание") { card ->
            if (card != null) key(card) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState(), enabled = interactive).padding(horizontal = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 5.dp else 12.dp)) {
                    val source = if (card.isDlc) DeckSource.DLC else DeckSource.BASE
                    val usage = when {
                        ActiveCardResolver.allowsMovementAfterUse(card) -> "Разыгрывается перед движением"
                        card.isActive -> "Разыгрывается вместо движения"
                        else -> "Действует сразу при подборе"
                    }
                    if (!compactHeight) {
                        Box(Modifier.size(97.dp).align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.matchParentSize()) { drawBookPlate(card.isDlc) }
                            PotionIcon(source, card.ordinal % 4, Modifier.size(65.dp))
                        }
                    }
                    Text(if (card.isDlc) "ДОПОЛНЕНИЕ" else "ОСНОВНАЯ КОЛОДА", color = fadedInk,
                        fontSize = 10.sp, letterSpacing = 1.7.sp)
                    Text(card.displayName(), Modifier.semantics { heading() }, color = bookInk,
                        fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                        fontSize = if (compactHeight) 23.sp else 30.sp, lineHeight = if (compactHeight) 26.sp else 33.sp)
                    Text(usage, color = fadedInk, fontStyle = FontStyle.Italic, fontSize = 13.sp)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFAF8C64).copy(alpha = .69f)))
                    Text(CARD_DESCRIPTIONS.getValue(card), color = bookInk, fontSize = 15.sp, lineHeight = 22.sp)
                }
            } else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Выбери другую закладку или измени поиск", color = fadedInk, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
        }
        if (entry != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            PotionTextButton(onClick = { step(-1) }, enabled = interactive && position > 0, modifier = Modifier.height(36.dp)) { Text("‹", fontSize = 20.sp) }
            Text("${position + 1} / $count", color = fadedInk, fontSize = 11.sp)
            PotionTextButton(onClick = { step(1) }, enabled = interactive && position + 1 < count, modifier = Modifier.height(36.dp)) { Text("›", fontSize = 20.sp) }
        }
    }
}
