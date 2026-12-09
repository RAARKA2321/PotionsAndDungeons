package com.example.potionsanddungeons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val lobbyBrass = Color(0xFFE9B979)
private val lobbyFrame = Color(0xFF574032)
private val lobbyBox = RoundedCornerShape(13.dp)

private val deskInk = Color(0xFF35271F)
private val deskInkSoft = Color(0xFF614537)
private val seal = Color(0xFF743D40)
private val roughPaper = GenericShape { size, _ ->
    val (w, h) = size
    moveTo(w * .007f, 0f)
    lineTo(w * .97f, h * .007f)
    lineTo(w, h * .035f)
    lineTo(w * .994f, h * .51f)
    lineTo(w, h * .976f)
    lineTo(w * .77f, h * .991f)
    lineTo(w * .38f, h * .984f)
    lineTo(w * .017f, h)
    lineTo(0f, h * .966f)
    lineTo(w * .004f, h * .39f)
    close()
}

private fun Modifier.lobbyAtmosphere() = drawBehind {
    drawRect(Brush.radialGradient(
        listOf(Color(0xFF483026), Color(0xFF211923), Color(0xFF17131E)),
        center = Offset(size.width * .28f, size.height * .23f),
        radius = size.maxDimension * .86f,
    ))
}

private fun Modifier.questPaper() = shadow(5.dp, roughPaper).clip(roughPaper).drawBehind {
    drawRect(Brush.linearGradient(listOf(Color(0xFFF0DBB2), Color(0xFFE6C99C), Color(0xFFD5AA79))))
    val seam = Color(0xFF785034).copy(alpha = .15f)
    drawLine(seam, Offset(size.width - 12.dp.toPx(), 13.dp.toPx()),
        Offset(size.width - 12.dp.toPx(), size.height - 14.dp.toPx()), 1.dp.toPx())
}

@Composable
private fun FormLine(
    label: String, value: String, onChange: (String) -> Unit, enabled: Boolean, numeric: Boolean = false,
) {
    TextField(value, onChange, label = { Text(label) }, enabled = enabled, singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
        colors = TextFieldDefaults.colors(
            focusedTextColor = deskInk, unfocusedTextColor = deskInk, disabledTextColor = deskInkSoft,
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent, cursorColor = seal,
            focusedLabelColor = seal, unfocusedLabelColor = deskInkSoft, disabledLabelColor = deskInkSoft,
            focusedIndicatorColor = seal, unfocusedIndicatorColor = deskInkSoft.copy(alpha = .45f),
            disabledIndicatorColor = deskInkSoft.copy(alpha = .25f)))
}

@Composable
internal fun DesktopLobbyBoard(
    internet: Boolean, joining: Boolean, busy: Boolean,
    name: String, code: String, address: String, listed: Boolean,
    rooms: List<ListedRoom>, loading: Boolean, failed: Boolean,
    canEnter: Boolean, canSubmit: Boolean, status: String,
    onMode: (Boolean) -> Unit, onName: (String) -> Unit, onCode: (String) -> Unit,
    onAddress: (String) -> Unit, onListed: (Boolean) -> Unit,
    onRefresh: () -> Unit, onRoom: (ListedRoom) -> Unit, onGetReady: (Boolean) -> Unit,
    onSubmit: () -> Unit, onBack: () -> Unit,
    relayField: (@Composable () -> Unit)?, avatarPicker: @Composable () -> Unit,
) {
    LobbyDesk(internet, !busy, onMode, onBack) {
        val entrance: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth().questPaper().padding(start = 19.dp, end = 24.dp, top = 17.dp, bottom = 13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ПОДЗЕМЕЛЬЕ  /  СЕТЕВАЯ ПАРТИЯ", color = deskInkSoft,
                    fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold)
                Text(if (joining) "Войти по коду" else "Создать комнату",
                    Modifier.semantics { heading() }, fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                    fontSize = 23.sp, fontWeight = FontWeight.Bold, color = deskInk)
                HorizontalDivider(color = deskInkSoft.copy(alpha = .35f))
                if (!joining) Text(if (internet) "По умолчанию только по приглашению."
                    else "Участникам нужна одна сеть Wi‑Fi.", color = deskInkSoft, fontSize = 12.sp)
                FormLine("Имя участника", name, onName, !busy)
                relayField?.invoke()
                if (joining) {
                    if (!internet) FormLine("IP ведущего", address, onAddress, !busy)
                    FormLine("Код комнаты · 6 цифр", code, onCode, !busy, numeric = true)
                } else if (internet) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Показать на доске", Modifier.weight(1f), color = deskInk)
                        Switch(checked = listed, onCheckedChange = onListed, enabled = !busy)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Button(onClick = onSubmit, enabled = canSubmit, modifier = Modifier.fillMaxWidth(),
                    shape = PotionTagShape, colors = ButtonDefaults.buttonColors(
                        containerColor = seal, contentColor = Color(0xFFFFE8C5),
                        disabledContainerColor = seal.copy(alpha = .18f), disabledContentColor = deskInkSoft)) {
                    Text(if (joining) "Подключиться" else "Создать комнату")
                }
                TextButton(onClick = { onGetReady(!joining) }, enabled = !busy, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = seal)) {
                    Text(if (joining) "Создать комнату" else "Войти по коду")
                }
                if (status.isNotBlank()) Text(status, color = deskInkSoft, fontSize = 13.sp)
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(lobbyBox).background(Color(0xFF251D2A))
                .border(BorderStroke(1.dp, Color(0xFF594252)), lobbyBox).padding(horizontal = 14.dp, vertical = 7.dp)) {
                avatarPicker()
            }
        }
        val board: @Composable () -> Unit = {
            NoticeBoard(internet, busy, rooms, loading, failed, canEnter, onRefresh, onRoom)
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= 675.dp) Row(Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(Modifier.weight(1.5f).fillMaxHeight()) { board() }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { entrance() }
            } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                entrance()
                Box(Modifier.heightIn(max = 520.dp)) { board() }
            }
        }
    }
}

/** The header occupies the same slot before and after the server admits the player. */
@Composable
private fun LobbyDesk(
    internet: Boolean, modeEnabled: Boolean, onMode: (Boolean) -> Unit,
    onBack: () -> Unit, content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().lobbyAtmosphere(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 1050.dp).fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PotionOutlinedButton(onClick = onBack) { Text("‹  Назад") }
                Column(Modifier.weight(1f)) {
                    Text("Сетевая игра", Modifier.semantics { heading() },
                        fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                        color = lobbyBrass, fontWeight = FontWeight.Bold, fontSize = 27.sp, lineHeight = 31.sp)
                    Text("Доска у порога подземелья", color = AppColors.textMuted, fontSize = 12.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = internet, enabled = modeEnabled, onClick = { onMode(true) },
                    label = { Text("Интернет") })
                FilterChip(selected = !internet, enabled = modeEnabled, onClick = { onMode(false) },
                    label = { Text("Wi‑Fi") })
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}

@Composable
private fun NoticeBoard(
    internet: Boolean, busy: Boolean, rooms: List<ListedRoom>, loading: Boolean, failed: Boolean,
    canEnter: Boolean, onRefresh: (() -> Unit)?, onRoom: ((ListedRoom) -> Unit)?,
    ownRoom: PinnedLobbyRoom? = null,
) {
    Column(Modifier.fillMaxSize().clip(lobbyBox).drawBehind {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3B2926), Color(0xFF2A2022), Color(0xFF231A20))))
        for (i in 0..7) {
            val y = size.height * i / 8f
            drawLine(Color(0xFF1E161C), Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
            drawLine(Color(0xFF6A4934).copy(alpha = .35f), Offset(0f, y + 2.dp.toPx()),
                Offset(size.width, y + 2.dp.toPx()), 1.dp.toPx())
            val grain = Color(0xFFAA754D).copy(alpha = .10f)
            val x = size.width * if (i % 2 == 0) .12f else .45f
            drawLine(grain, Offset(x, y + size.height * .071f),
                Offset(x + size.width * .39f, y + size.height * .074f), .85.dp.toPx())
        }
    }.border(BorderStroke(3.dp, lobbyFrame), lobbyBox).padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(if (internet) "Доска заданий" else "Локальная сеть",
                    Modifier.semantics { heading() }, fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                    fontSize = 22.sp, fontWeight = FontWeight.Bold, color = lobbyBrass)
                if (internet) Text("Открытые комнаты", color = AppColors.textMuted, fontSize = 12.sp)
            }
            if (internet && onRefresh != null)
                PotionTextButton(onClick = onRefresh, enabled = !loading && !busy) { Text("Обновить") }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (ownRoom != null) {
                AnimatedOwnNotice(ownRoom)
                if (internet && rooms.isNotEmpty()) Text("Другие объявления", color = AppColors.textMuted, fontSize = 12.sp)
            }
            if (ownRoom == null && (!internet || loading || failed || rooms.isEmpty())) {
                val (title, detail) = when {
                    !internet -> "В одной сети" to "Введи IP ведущего и код комнаты или создай свою."
                    loading -> "Ищем открытые комнаты…" to "Если знаешь код, ждать список не нужно."
                    failed -> "Доска пока недоступна" to "По коду комнаты всё равно можно попробовать войти."
                    else -> "Пока ни одной записки" to "Можешь создать комнату или войти по коду."
                }
                RoomNotice(title, detail)
            } else rooms.filter { it.code != ownRoom?.code }.forEach { room ->
                RoomNotice(room.title, "Игроки: ${room.players} из ${room.capacity}", canEnter,
                    onClick = onRoom?.let { action -> { action(room) } })
            }
        }
    }
}

internal data class PinnedLobbyRoom(val code: String, val players: Int, val listed: Boolean)

@Composable
internal fun DesktopJoinedBoard(
    room: PinnedLobbyRoom?, rooms: List<ListedRoom>, internet: Boolean,
    onBack: () -> Unit, content: @Composable () -> Unit,
) {
    LobbyDesk(internet, false, {}, onBack) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val board: @Composable () -> Unit = {
                NoticeBoard(internet, false, rooms, false, false, false, null, null, ownRoom = room)
            }
            if (maxWidth >= 675.dp) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(Modifier.weight(1.5f).fillMaxHeight()) { board() }
                Box(Modifier.weight(1f).fillMaxHeight()) { content() }
            } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.heightIn(max = this@BoxWithConstraints.maxHeight * .32f).fillMaxWidth()) { board() }
                Box(Modifier.weight(1f)) { content() }
            }
        }
    }
}

@Composable
private fun AnimatedOwnNotice(room: PinnedLobbyRoom) {
    val pin = remember(room.code) { Animatable(0f) }
    LaunchedEffect(room.code) {
        pin.animateTo(.90f, tween(390))
        pin.animateTo(1f, tween(170))
    }
    RoomNotice("Твоя комната", "Код: ${room.code} · Игроки: ${room.players} из $MAX_PLAYERS",
        mark = if (room.listed) "Открытая" else "По приглашению",
        modifier = Modifier.graphicsLayer {
            val progress = pin.value
            alpha = (progress * 2.6f).coerceIn(0f, 1f)
            translationX = 138.dp.toPx() * (1f - progress)
            translationY = -14.dp.toPx() * (1f - progress)
            rotationZ = 7f * (1f - progress)
            transformOrigin = TransformOrigin(.11f, .1f)
        })
}

@Composable
private fun RoomNotice(
    title: String, detail: String, enabled: Boolean = false, mark: String? = null,
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null,
) {
    Box(modifier.fillMaxWidth().padding(top = 3.dp)) {
        Row(Modifier.fillMaxWidth().questPaper()
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 21.dp, end = 24.dp, top = 13.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = deskInk,
                    fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
                Text(detail, color = deskInkSoft, fontSize = 12.sp, lineHeight = 17.sp)
            }
            if (mark != null) Text(mark, color = seal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            if (onClick != null) Text("Войти ›", color = deskInk.copy(alpha = if (enabled) 1f else .55f),
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        // Pin overlaps the top edge; the drop shadow separates it from the parchment.
        Box(Modifier.align(Alignment.TopStart).offset(x = 13.dp, y = (-2).dp).size(10.dp)
            .shadow(2.dp, CircleShape).background(Brush.radialGradient(
                listOf(Color(0xFFFFD28D), Color(0xFFA5603A), Color(0xFF572F29))), CircleShape))
    }
}
