package com.example.potionsanddungeons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

private val handGold = Color(0xFFF1CD8E)

internal fun mayShowDesktopHand(requested: Player?, current: Player?, blocked: Boolean): Boolean =
    !blocked && requested != null && requested === current && requested.alive &&
        !requested.isBot && requested.activeCards.isNotEmpty()

@Composable
internal fun DesktopHandTray(engine: GameEngine, owner: Player, onDismiss: () -> Unit, onPlay: (CardId) -> Unit) {
    val appearing = remember(owner) { Animatable(0f) }
    LaunchedEffect(owner) { appearing.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
    BackHandler(onBack = onDismiss)
    var selected by remember(owner) { mutableStateOf<CardId?>(null) }
    var hovered by remember(owner) { mutableStateOf<CardId?>(null) }
    val hand = owner.activeCards.groupingBy { it }.eachCount()
    val preview = hovered?.takeIf { it in hand } ?: selected?.takeIf { it in hand } ?: hand.keys.firstOrNull()
    val frame = RoundedCornerShape(topStart = 17.dp, topEnd = 17.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        val compressed = maxHeight < 545.dp
        val horizontal = maxWidth >= 770.dp
        Box(Modifier.matchParentSize().graphicsLayer { alpha = .22f * appearing.value }
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClickLabel = "Убрать руку", onClick = onDismiss))
        Column(
            Modifier.widthIn(max = 1020.dp).fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp)
                .graphicsLayer { translationY = size.height * (1f - appearing.value); alpha = appearing.value }
                .heightIn(max = (maxHeight - 22.dp).coerceAtLeast(72.dp))
                .clip(frame).background(Brush.verticalGradient(listOf(Color(0xFF352638), Color(0xFF1D1623))))
                .border(1.dp, Color(0xFF9A6E52), frame).verticalScroll(rememberScrollState())
                .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Рука · ${owner.name}", Modifier.weight(1f), color = handGold, fontSize = 20.sp,
                    fontFamily = LocalPersonalFont.current?.family, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                PotionTextButton(onClick = onDismiss) { Text("Убрать") }
            }
            val cards: @Composable (Modifier) -> Unit = { modifier ->
                Row(modifier.horizontalScroll(rememberScrollState()).padding(top = 15.dp, bottom = 7.dp, start = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (compressed) (-7).dp else (-10).dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    hand.entries.forEachIndexed { index, (card, count) ->
                        key(card) {
                            FanCard(card, count, index, hand.size, selected == card, compressed,
                                canPlay = engine.activeCardUnavailableReason(owner, card) == null,
                                onHover = { over ->
                                    if (over) hovered = card else if (hovered == card) hovered = null
                                },
                                onSelect = { selected = card })
                        }
                    }
                }
            }
            val notes: @Composable (Modifier) -> Unit = { modifier ->
                preview?.let { card ->
                    val reason = engine.activeCardUnavailableReason(owner, card)
                    val isSelected = selected == card
                    val movement = ActiveCardResolver.allowsMovementAfterUse(card)
                    Column(modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(card.displayName(), color = handGold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(CARD_DESCRIPTIONS.getValue(card), color = AppColors.textPrimary, fontSize = 13.sp)
                        Text(reason ?: if (movement) "После карты можно двигаться" else "Карта завершает ход",
                            color = if (reason == null) AppColors.textMuted else handGold, fontSize = 11.sp)
                        if (isSelected) PotionButton(
                            enabled = reason == null,
                            modifier = eyeSpot(EyeMark.PLAN),
                            onClick = { if (engine.activeCardUnavailableReason(owner, card) == null) onPlay(card) },
                        ) {
                            Text(when {
                                card == CardId.ATTACK || card == CardId.THIEF -> "К выбору цели"
                                movement -> "Посмотреть на поле"
                                else -> "Сыграть карту"
                            })
                        }
                        else if (reason == null) Text("Нажми на карту, чтобы выбрать", color = AppColors.textMuted, fontSize = 11.sp)
                    }
                }
            }
            if (horizontal) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { cards(Modifier) }
                    notes(Modifier.width(264.dp))
                }
            } else {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { cards(Modifier) }
                notes(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun FanCard(
    card: CardId, count: Int, index: Int, total: Int, selected: Boolean, compact: Boolean,
    canPlay: Boolean, onHover: (Boolean) -> Unit, onSelect: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    val source = remember { MutableInteractionSource() }
    val over by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    LaunchedEffect(over, focused) { onHover(over || focused) }
    DisposableEffect(Unit) { onDispose { onHover(false) } }
    val lift by animateFloatAsState(if (over || focused || selected) 1f else 0f, tween(150), label = "Подъём карты")
    val fromMiddle = index - (total - 1) / 2f
    val tilt = (fromMiddle * 5.4f).coerceIn(-10f, 10f)
    val ink = when (card) {
        CardId.ATTACK, CardId.TARAN -> Color(0xFFD98275)
        CardId.MAGNET -> Color(0xFF83D2C4)
        CardId.PIXIE -> Color(0xFFBDA1E9)
        CardId.BANANA_PEEL -> Color(0xFFECC279)
        else -> Color(0xFF99A8DC)
    }
    Box(
        Modifier.size(if (compact) 80.dp else 95.dp, if (compact) 96.dp else 133.dp)
            .zIndex(if (over || focused) 3f else if (selected) 2f else 0f)
            .graphicsLayer {
                transformOrigin = TransformOrigin(.5f, .92f)
                rotationZ = tilt * (1f - lift)
                translationY = (kotlin.math.abs(fromMiddle) * 2.3f).dp.toPx() * (1f - lift) - 12.dp.toPx() * lift
            }
            .then(eyeSpot(EyeMark.ATTACK.takeIf { card == CardId.ATTACK }))
            .clip(shape).background(Brush.verticalGradient(listOf(lerp(Color(0xFF4A314B), ink, .19f), Color(0xFF201725))))
            .border(if (selected) 2.dp else 1.dp, if (selected || focused) handGold else ink.copy(alpha = .56f), shape)
            .semantics { contentDescription = card.displayName() + if (count > 1) ", $count карты" else "" }
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onSelect)
            .padding(horizontal = 5.dp, vertical = 6.dp),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Canvas(Modifier.size(if (compact) 32.dp else 49.dp)) {
                val r = size.minDimension * .43f
                drawCircle(Brush.radialGradient(listOf(ink.copy(alpha = .29f), ink.copy(alpha = 0f)), center, r), r)
                val x = center.x
                val y = center.y
                val path = Path().apply {
                    when (card) {
                        CardId.MAGNET -> {
                            moveTo(x - r * .54f, y - r * .50f); lineTo(x - r * .54f, y + r * .03f)
                            cubicTo(x - r * .54f, y + r * .80f, x + r * .54f, y + r * .80f, x + r * .54f, y + r * .03f)
                            lineTo(x + r * .54f, y - r * .50f)
                        }
                        CardId.PIXIE -> {
                            moveTo(x, y - r * .77f); quadraticTo(x + r * .12f, y - r * .14f, x + r * .68f, y)
                            quadraticTo(x + r * .16f, y + r * .11f, x, y + r * .77f)
                            quadraticTo(x - r * .12f, y + r * .14f, x - r * .68f, y)
                            quadraticTo(x - r * .12f, y - r * .13f, x, y - r * .77f); close()
                        }
                        CardId.BANANA_PEEL -> {
                            moveTo(x - r * .62f, y - r * .30f)
                            quadraticTo(x - r * .15f, y + r * .65f, x + r * .59f, y - r * .28f)
                            quadraticTo(x + r * .38f, y + r * .77f, x - r * .21f, y + r * .54f)
                            quadraticTo(x - r * .59f, y + r * .34f, x - r * .62f, y - r * .30f); close()
                        }
                        CardId.THIEF -> {
                            moveTo(x - r * .67f, y - r * .27f)
                            quadraticTo(x, y + r * .03f, x + r * .67f, y - r * .27f)
                            quadraticTo(x + r * .38f, y + r * .69f, x, y + r * .34f)
                            quadraticTo(x - r * .37f, y + r * .64f, x - r * .67f, y - r * .27f); close()
                        }
                        CardId.TARAN -> {
                            moveTo(x - r * .67f, y - r * .44f); lineTo(x + r * .09f, y)
                            lineTo(x - r * .67f, y + r * .44f)
                            moveTo(x - r * .14f, y - r * .44f); lineTo(x + r * .63f, y)
                            lineTo(x - r * .14f, y + r * .44f)
                        }
                        else -> {
                            moveTo(x - r * .59f, y + r * .53f); lineTo(x + r * .36f, y - r * .69f)
                            lineTo(x + r * .47f, y - r * .31f); lineTo(x - r * .37f, y + r * .54f); close()
                            moveTo(x - r * .47f, y - r * .46f); lineTo(x + r * .44f, y + r * .47f)
                        }
                    }
                }
                drawCircle(ink.copy(alpha = .48f), r, style = Stroke(.8.dp.toPx()))
                drawPath(path, ink, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
            }
            Spacer(Modifier.height(6.dp))
            Text(card.displayName(), color = if (canPlay) handGold else AppColors.textMuted,
                fontSize = if (compact) 11.sp else 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
        if (count > 1) Text("×$count", Modifier.align(Alignment.TopEnd), color = ink, fontSize = 10.sp)
    }
}
