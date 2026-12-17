package com.example.potionsanddungeons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.IOException

private enum class NetworkMode(val title: String) {
    INTERNET("Интернет"), WIFI("Wi‑Fi")
}

@Composable
internal fun LanLobby(
    room: LanRoom, customCards: List<CustomCard>, layouts: List<BoardLayout>,
    presetLibrary: PartyPresetLibrary, onBack: () -> Unit, desktopBoard: Boolean = false
) {
    var mode by rememberSaveable { mutableStateOf(NetworkMode.INTERNET) }
    val online = mode == NetworkMode.INTERNET
    var endpoint by rememberSaveable { mutableStateOf(defaultRelayEndpoint) }
    val namePreferences = rememberGamePreferences("online_name")
    var name by rememberSaveable { mutableStateOf(namePreferences.values()["name"].orEmpty().take(20)) }
    var address by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    val network = rememberNetworkAccess()
    val preferences = rememberGamePreferences("online_avatar")
    var savedAvatar by remember { mutableStateOf(preferences.values()["crop"]) }
    val avatar = if (!room.connected) savedAvatar?.let { loadLanAvatar(it) } else null
    val canEnterRoom = !room.busy && (savedAvatar == null || avatar != null)
    var rulesExpanded by rememberSaveable { mutableStateOf(false) }
    var joining by rememberSaveable { mutableStateOf(true) }
    var listed by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    var rooms by remember { mutableStateOf(emptyList<ListedRoom>()) }
    var loadingRooms by remember { mutableStateOf(false) }
    var roomListFailed by remember { mutableStateOf(false) }
    var showDeckEditor by rememberSaveable { mutableStateOf(false) }
    val deckProblem = room.boardOptions.deckProblem(room.dlcEnabled)
    val browse = online && (joining || desktopBoard) && !room.connected && endpoint.isNotBlank()
    LaunchedEffect(browse, endpoint, refresh) {
        if (browse) {
            rooms = emptyList()
            roomListFailed = false
            loadingRooms = true
            try {
                rooms = InternetRelay(endpoint.trim()).listRooms()
            } catch (_: IOException) {
                roomListFailed = true
            } finally {
                loadingRooms = false
            }
        }
    }

    if (showDeckEditor && room.connected && room.hosting) {
        DeckEditorScreen(room.boardOptions, customCards, room.dlcEnabled,
            onApply = { room.configureBoard(it); showDeckEditor = false }, onBack = { showDeckEditor = false })
        return
    }

    val submit = {
        if (joining) {
            if (online) room.joinOnline(endpoint, code, name, avatar)
            else network.request { room.join(address, code, name, avatar) }
        } else {
            if (online) room.hostOnline(endpoint, name, avatar, listed)
            else network.request { room.host(name, avatar) }
        }
    }
    val canSubmit = canEnterRoom && if (joining) {
        code.length == 6 && (if (online) endpoint else address).isNotBlank()
    } else !online || endpoint.isNotBlank()
    val editName: (String) -> Unit = {
        name = it.take(20)
        namePreferences.put(mapOf("name" to name))
    }
    val enterListedRoom: (ListedRoom) -> Unit = { entry ->
        code = entry.code
        room.joinOnline(endpoint, entry.code, name, avatar)
    }
    if (desktopBoard && !room.connected) {
        DesktopLobbyBoard(online, joining, room.busy, name, code, address, listed, rooms,
            loadingRooms, roomListFailed, canEnterRoom, canSubmit,
            if (!online && network.denied) "Для сетевой игры нужен доступ к локальной сети." else room.status,
            onMode = { mode = if (it) NetworkMode.INTERNET else NetworkMode.WIFI },
            onName = editName, onCode = { code = it.filter(Char::isDigit).take(6) },
            onAddress = { address = it.take(15) }, onListed = { if (!room.busy) listed = it },
            onRefresh = { refresh++ }, onRoom = enterListedRoom, onGetReady = { joining = it },
            onSubmit = submit, onBack = onBack,
            relayField = if (online && defaultRelayEndpoint.isBlank()) ({
                OutlinedTextField(endpoint, { endpoint = it.take(270) }, label = { Text("Адрес сервера") },
                    enabled = !room.busy, singleLine = true, modifier = Modifier.fillMaxWidth())
            }) else null,
        ) {
            LanAvatarPicker(savedAvatar, avatar, enabled = !room.busy) { value ->
                preferences.put(mapOf("crop" to value))
                savedAvatar = value
            }
        }
        return
    }

    val classicRoom: @Composable () -> Unit = {
    MenuPage(if (room.connected) "Сетевая комната" else "Сетевая игра", onBack,
        scroll = !room.connected, embedded = desktopBoard && room.connected, footer = {
            if (room.connected && room.hosting) {
                if (room.paused) Text(room.status, color = AppColors.accent)
                else if (room.names.size < 2) Text("Позови игрока или добавь бота.", color = AppColors.textMuted)
                if (deckProblem != null) Text(deckProblem, color = AppColors.accent, fontSize = AppFonts.hint)
                PotionButton(onClick = room::start, enabled = room.names.size >= 2 && !room.paused && deckProblem == null,
                    modifier = Modifier.fillMaxWidth()) { Text("Начать игру") }
                if (room.names.size == 2 && room.botCount == 0) {
                    PotionOutlinedButton(onClick = room::startDescent, enabled = !room.paused && room.supportsDescent,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(if (room.supportsDescent) "Кампания вдвоём · ведущий начинает за Вивьен" else "Для кампании гостю нужно обновить игру")
                    }
                }
            } else if (room.connected) {
                Text("Ждём, когда ведущий начнёт игру.")
            } else {
                if (room.status.isNotEmpty()) Text(room.status, color = AppColors.textMuted)
                PotionButton(onClick = submit, enabled = canSubmit, modifier = Modifier.fillMaxWidth()) {
                    Text(if (joining) "Подключиться" else "Создать комнату")
                }
            }
        }
    ) {
        if (room.connected) {
            MenuPanel("Код комнаты") {
                SelectionContainer {
                    Text(if (room.hosting) room.roomCode else code, color = AppColors.accent,
                        fontSize = AppFonts.title, fontWeight = FontWeight.Bold)
                }
                if (room.hosting && (!online || defaultRelayEndpoint.isBlank())) {
                    SelectionContainer { Text(if (online) endpoint.trim() else room.hostAddress, color = AppColors.textMuted) }
                }
            }
            Text("Игроки · ${room.names.size}/$MAX_PLAYERS", fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                room.names.forEachIndexed { index, player ->
                    val isBot = index >= room.names.size - room.botCount
                    Column(Modifier.width(72.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(34.dp).background(playerPalette[index], CircleShape), contentAlignment = Alignment.Center) {
                            Text(if (isBot) "🤖" else player.take(1), color = AppColors.darkTextOnAccent)
                            room.avatars[index]?.let { LanAvatarImage(it, Modifier.fillMaxSize()) }
                        }
                        Text(if (index == room.seat) "$player (ты)" else player, fontSize = AppFonts.legend,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (room.canEditBots) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PotionOutlinedButton(onClick = { room.configureBots(room.botCount + 1) },
                            enabled = room.names.size < MAX_PLAYERS, modifier = Modifier.weight(1f)) {
                            Text("Добавить бота")
                        }
                        if (room.botCount > 0) PotionOutlinedButton(onClick = { room.configureBots(room.botCount - 1) },
                            modifier = Modifier.weight(1f)) { Text("Убрать бота") }
                    }
                }
                val field = room.boardOptions
                BoardRulesSummary(field, room.dlcEnabled)
                if (room.hosting) {
                    PotionOutlinedButton(onClick = { rulesExpanded = !rulesExpanded }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (rulesExpanded) "Правила партии ▴" else "Правила партии ▾")
                    }
                    if (rulesExpanded) {
                        CustomRuleSwitch("Дополнительные зелья (DLC)", room.dlcEnabled, room::configureDlc)
                        BoardOptionsEditor(field, customCards, layouts, room::configureBoard)
                        PotionOutlinedButton(onClick = { showDeckEditor = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (field.deckRecipe == null) "Настроить колоду" else "Изменить колоду")
                        }
                        PartyPresetControls(presetLibrary, room.dlcEnabled, CustomRules(board = field),
                            onApply = { room.configureOptions(it.dlc, it.rules.board) }, network = true)
                    }
                }
            }
        } else {
            MenuPanel("Сетевая комната") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = joining, onClick = { joining = true }, enabled = !room.busy,
                        modifier = Modifier.weight(1f), label = { Text("Войти в комнату") })
                    FilterChip(selected = !joining, onClick = { joining = false }, enabled = !room.busy,
                        modifier = Modifier.weight(1f), label = { Text("Создать комнату") })
                }
                Text(if (joining) "Введи код или выбери открытую комнату ниже."
                    else "Ты будешь ведущим и сможешь настроить правила.",
                    color = AppColors.textMuted, fontSize = AppFonts.hint)
            }
            MenuPanel("Подключение") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NetworkMode.entries.forEach { option ->
                        FilterChip(selected = mode == option,
                            onClick = { mode = option }, enabled = !room.busy,
                            label = { Text(option.title) })
                    }
                }
                Text(when (mode) {
                    NetworkMode.WIFI -> "Подключитесь к одной сети Wi‑Fi."
                    NetworkMode.INTERNET -> "Можно играть из разных сетей."
                }, color = AppColors.textMuted)
                if (online && defaultRelayEndpoint.isBlank()) {
                    OutlinedTextField(endpoint, { endpoint = it.take(270) }, label = { Text("Адрес сервера") },
                        enabled = !room.busy, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
            MenuPanel("Игрок") {
                OutlinedTextField(name, editName, label = { Text("Твоё имя") }, enabled = !room.busy,
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                LanAvatarPicker(savedAvatar, avatar, enabled = !room.busy) { value ->
                    preferences.put(mapOf("crop" to value))
                    savedAvatar = value
                }
            }
            if (joining) {
                MenuPanel("Данные комнаты") {
                    if (!online) {
                        OutlinedTextField(address, { address = it.take(15) }, label = { Text("IP-адрес ведущего") },
                            singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(code, { code = it.filter(Char::isDigit).take(6) }, label = { Text("Код комнаты") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (browse) MenuPanel("Открытые комнаты") {
                    Text(when {
                        loadingRooms -> "Загружаю список. После простоя серверу может понадобиться около минуты."
                        roomListFailed -> "Список недоступен. Можно подключиться по коду комнаты."
                        rooms.isEmpty() -> "Сейчас открытых комнат нет."
                        else -> "Выбери комнату, чтобы подключиться."
                    }, color = AppColors.textMuted)
                    rooms.forEach { entry ->
                        PotionOutlinedButton(onClick = { enterListedRoom(entry) }, enabled = canEnterRoom, modifier = Modifier.fillMaxWidth()) {
                            Text("${entry.title} · ${entry.players}/${entry.capacity}",
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    PotionTextButton(onClick = { refresh++ }, enabled = !loadingRooms && !room.busy) {
                        Text("Обновить список")
                    }
                }
            } else if (online) MenuPanel("Видимость комнаты") {
                CustomRuleSwitch("Показать в списке открытых комнат", listed) { if (!room.busy) listed = it }
                Text(if (listed) "В списке будет видно имя ведущего."
                    else "Игроки смогут зайти по коду комнаты.", color = AppColors.textMuted)
            }
        }
        if (!online && network.denied) Text("Для сетевой игры разреши доступ к локальной сети в настройках Android.")
    }
    }
    if (desktopBoard && room.connected) {
        val ownRoom = if (room.hosting) PinnedLobbyRoom(room.roomCode, room.names.size, online && listed) else null
        DesktopJoinedBoard(ownRoom, rooms, online, onBack, classicRoom)
    } else classicRoom()

}
