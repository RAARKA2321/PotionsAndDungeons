package com.example.potionsanddungeons

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Desktop
import java.awt.Frame
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.net.URI
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties
import javax.imageio.ImageIO

internal const val defaultRelayEndpoint = PUBLIC_RELAY_ENDPOINT
internal const val supportsMovementKeys = true
internal const val usesDesktopMenu = true
private val gameDirectory = File(
    System.getenv("LOCALAPPDATA") ?: System.getProperty("user.home"),
    "PotionsAndDungeons"
)
private val LocalBackActions = staticCompositionLocalOf<MutableList<() -> Unit>> { error("Missing window") }
private val LocalMovementAction = staticCompositionLocalOf<MutableState<((Direction) -> Boolean)?>?> { null }
private val LocalUpdateExit = staticCompositionLocalOf<(() -> Unit)?> { null }

fun main() = application {
    val session = remember { GameSession(FilePreferences("saved_match")) }
    val introPreferences = remember { DesktopProloguePreferences(FilePreferences("prologue")) }
    var showPrologue by remember { mutableStateOf(introPreferences.shouldPlay()) }
    fun leavePrologue(seen: Boolean) {
        if (seen) introPreferences.markSeen()
        showPrologue = false
    }
    val backActions = remember { mutableListOf<() -> Unit>() }
    val movement = remember { mutableStateOf<((Direction) -> Boolean)?>(null) }
    val exit = remember { { exitApplication() } }
    val preferences = remember { FilePreferences("window") }
    var options by remember { mutableStateOf(WindowOptions.read(preferences.values())) }
    val state = rememberWindowState(width = 900.dp, height = 820.dp,
        placement = if (options.fullscreen) WindowPlacement.Fullscreen else WindowPlacement.Floating)
    val icon = remember {
        WindowOptions::class.java.getResourceAsStream("/potion-eye.png")?.use {
            BitmapPainter(ImageIO.read(it).toComposeImageBitmap())
        }
    }
    fun change(next: WindowOptions) {
        if (next.fullscreen != options.fullscreen)
            state.placement = if (next.fullscreen) WindowPlacement.Fullscreen else WindowPlacement.Floating
        options = next
        preferences.put(next.save())
    }
    DisposableEffect(session) { onDispose(session::closeLanRoom) }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Potions and Dungeons",
        state = state,
        icon = icon,
        alwaysOnTop = options.pinned,
        onPreviewKeyEvent = { event ->
            if (event.type != KeyEventType.KeyUp) return@Window false
            if (event.key == Key.F11 || (event.isAltPressed && event.key == Key.Enter)) {
                change(options.copy(fullscreen = !options.fullscreen))
                return@Window true
            }
            if (event.key == Key.Escape) {
                val action = backActions.lastOrNull() ?: return@Window false
                action()
                return@Window true
            }
            if (event.isAltPressed || event.isCtrlPressed || event.isMetaPressed) return@Window false
            if (!options.movementKeys) return@Window false
            val direction = when (event.key) {
                Key.W, Key.DirectionUp -> Direction.UP
                Key.A, Key.DirectionLeft -> Direction.LEFT
                Key.S, Key.DirectionDown -> Direction.DOWN
                Key.D, Key.DirectionRight -> Direction.RIGHT
                else -> return@Window false
            }
            movement.value?.invoke(direction) == true
        }
    ) {
        LaunchedEffect(window) {
            withFrameNanos { }
            window.toFront()
            window.requestFocus()
        }
        val density = LocalDensity.current
        CompositionLocalProvider(LocalBackActions provides backActions, LocalMovementAction provides movement,
            LocalDensity provides Density(density.density, options.textSize / 100f),
            LocalWindowControls provides WindowControls(options, ::change, exit),
            LocalUpdateExit provides exit) {
            val prologue: (@Composable () -> Unit)? = if (showPrologue) ({
                val showing = showPrologue
                if (showing) DesktopPrologue(onExit = ::leavePrologue)
            }) else null
            GameApp(session, prologue = prologue, replayPrologue = { showPrologue = true })
        }
    }
}

private class FilePreferences(name: String) : GamePreferences {
    private val path = gameDirectory.toPath().resolve("$name.properties")
    private val properties = Properties().apply {
        if (Files.isRegularFile(path)) Files.newBufferedReader(path).use { load(it) }
    }

    override fun values() = properties.stringPropertyNames().associateWith(properties::getProperty)

    override fun put(changes: Map<String, Any?>) {
        changes.forEach { (key, value) ->
            if (value == null) properties.remove(key) else properties.setProperty(key, value.toString())
        }
        Files.createDirectories(path.parent)
        val pending = Files.createTempFile(path.parent, path.fileName.toString(), ".tmp")
        try {
            Files.newBufferedWriter(pending).use { properties.store(it, null) }
            try {
                Files.move(pending, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(pending, path, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(pending)
        }
    }
}

@Composable
internal fun rememberGamePreferences(name: String): GamePreferences = remember(name) { FilePreferences(name) }

@Composable
internal fun appVersion() = remember { System.getProperty("potions.version", "dev") }

@Composable
internal fun rememberUpdatePlatform(): UpdatePlatform {
    val exit = LocalUpdateExit.current
    return remember(exit) {
        val root = System.getProperty("potions.launcher.dir")?.let(::File)
        UpdatePlatform(
            target = UpdateTarget.WINDOWS, cache = File(gameDirectory, "updates"),
            canInstall = root != null && exit != null,
            prepare = { update, archive ->
                stageWindowsUpdate(checkNotNull(root), update, archive).also { archive.delete() }
            },
            install = { versionFolder ->
                val updates = checkNotNull(root).toPath().resolve(".updates")
                check(versionFolder.toPath().parent == updates)
                Files.writeString(updates.resolve("restart"), versionFolder.name)
                checkNotNull(exit).invoke()
            },
            openReleases = { Desktop.getDesktop().browse(URI(GAME_RELEASES_URL)) }
        )
    }
}

@Composable
internal fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val actions = LocalBackActions.current
    val current by rememberUpdatedState(onBack)
    DisposableEffect(actions, enabled) {
        val action = { current() }
        if (enabled) actions.add(action)
        onDispose { actions.remove(action) }
    }
}

@Composable
internal fun MovementKeyHandler(onMove: (Direction) -> Boolean) {
    val action = LocalMovementAction.current ?: return
    val current by rememberUpdatedState(onMove)
    DisposableEffect(action) {
        val handler: (Direction) -> Boolean = { current(it) }
        action.value = handler
        onDispose { if (action.value === handler) action.value = null }
    }
}

@Composable
internal fun rememberNetworkAccess() = remember { NetworkAccess(false) { it() } }

@Composable
internal fun rememberPersonalFont(): PersonalFontControls {
    val state = rememberPersonalFontState(File(gameDirectory, PERSONAL_FONT_NAME), validate = { font ->
        val typeface = checkNotNull(org.jetbrains.skia.FontMgr.default.makeFromFile(font.absolutePath))
        androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.platform.Typeface(typeface, alias = font.absolutePath))
    }, replace = { source, target ->
        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    })
    return state.controls {
        chooseFile("Выбрать файл шрифта", FileDialog.LOAD)?.let { file -> state.import(file::inputStream) }
    }
}

@Composable
internal fun rememberAvatarPicker(onPicked: (String) -> Unit): () -> Unit = {
    chooseFile("Выбрать фото", FileDialog.LOAD)?.let { onPicked(it.absolutePath) }
}

private fun chooseFile(title: String, mode: Int, suggestedName: String? = null): File? {
    val owner = Frame.getFrames().firstOrNull { it.isActive }
    val dialog = FileDialog(owner, title, mode)
    return try {
        dialog.file = suggestedName
        dialog.isVisible = true
        dialog.file?.let { File(dialog.directory, it) }
    } finally {
        dialog.dispose()
    }
}

@Composable
internal fun rememberBoardFiles(
    onImport: (Result<BoardLayout>?) -> Unit, onExport: (Result<Unit>?) -> Unit
): BoardFileActions {
    val scope = rememberCoroutineScope()
    val importResult by rememberUpdatedState(onImport)
    val exportResult by rememberUpdatedState(onExport)
    return BoardFileActions(
        pick = {
            val file = chooseFile("Импортировать поле", FileDialog.LOAD)
            if (file == null) importResult(null)
            else scope.launch {
                importResult(withContext(Dispatchers.IO) {
                    runCatching { file.inputStream().buffered().use { it.readBoardFile() } }
                })
            }
        },
        save = { layout ->
            val file = chooseFile("Экспортировать поле", FileDialog.SAVE, layout.fileName())
            if (file == null) exportResult(null)
            else scope.launch {
                exportResult(withContext(Dispatchers.IO) { runCatching { file.writeText(layout.encodeFile()) } })
            }
        }
    )
}

@Composable
internal fun rememberAvatarPermission(): (String) -> Unit = { }

internal fun lanAvatarBitmap(pixels: IntArray): ImageBitmap {
    val side = LAN_AVATAR_SIZE
    return BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB).apply {
        setRGB(0, 0, side, side, pixels, 0, side)
    }.toComposeImageBitmap()
}

@Composable
internal fun loadAvatar(uri: String, maxDimension: Int): State<ImageBitmap?> =
    produceState<ImageBitmap?>(null, uri, maxDimension) {
        value = null
        value = withContext(Dispatchers.IO) {
            runCatching {
                val image = ImageIO.read(File(uri)) ?: return@runCatching null
                val scale = maxDimension.toDouble() / maxOf(image.width, image.height)
                if (scale >= 1.0) return@runCatching image.toComposeImageBitmap()
                val resized = BufferedImage(
                    (image.width * scale).toInt().coerceAtLeast(1),
                    (image.height * scale).toInt().coerceAtLeast(1),
                    BufferedImage.TYPE_INT_ARGB
                )
                val graphics = resized.createGraphics()
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
                    graphics.drawImage(image, 0, 0, resized.width, resized.height, null)
                } finally {
                    graphics.dispose()
                }
                resized.toComposeImageBitmap()
            }.getOrNull()
        }
    }

internal fun rgbToHsv(red: Int, green: Int, blue: Int): FloatArray =
    java.awt.Color.RGBtoHSB(red, green, blue, null).also { it[0] *= 360f }
