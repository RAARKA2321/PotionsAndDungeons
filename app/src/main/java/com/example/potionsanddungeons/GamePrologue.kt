package com.example.potionsanddungeons

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.nio.ByteBuffer

private const val PANELS_MAGIC = 0x50444331

/** One reusable, independently decodable picture per distinct illustration sample. */
internal class ProloguePanels private constructor(
    private val data: ByteArray,
    private val references: IntArray,
    private val offsets: IntArray,
) {
    val size: Int get() = references.size
    fun imageKey(frame: Int): Int = references[frame]
    fun image(key: Int): ByteArray = data.copyOfRange(offsets[key], offsets[key + 1])
    fun encoded(frame: Int): ByteArray = image(imageKey(frame))

    companion object {
        fun load(stream: InputStream, frames: Int): ProloguePanels {
            val data = stream.use { it.readBytes() }
            val buf = ByteBuffer.wrap(data)
            require(buf.remaining() >= 12 && buf.int == PANELS_MAGIC)
            val samples = buf.int
            val distinct = buf.int
            require(samples == frames && samples in 1..20_000 && distinct in 1..samples)
            require(buf.remaining() >= (samples + distinct) * 4)
            val references = IntArray(samples) { buf.int.also { require(it in 0 until distinct) } }
            val offsets = IntArray(distinct + 1)
            var offset = 12 + (samples + distinct) * 4
            offsets[0] = offset
            for (i in 1..distinct) {
                val size = buf.int
                require(size in 1..data.size - offset)
                offset += size
                offsets[i] = offset
            }
            require(offset == data.size)
            return ProloguePanels(data, references, offsets)
        }
    }
}

internal val prologueFilmFrameCounts = listOf(591, 623, 707, 567, 629, 595, 625, 722)

internal class PrologueAssets(
    private val open: (String) -> InputStream,
    val decode: (ByteArray) -> ImageBitmap,
) {
    fun clip(scene: Int): ProloguePanels =
        ProloguePanels.load(open("film-${scene + 1}.pdc"), prologueFilmFrameCounts[scene])
}

internal data class StoryBeat(val scene: Int, val caption: PrologueCaption, val from: Int, val to: Int)

internal fun PrologueTimeline.beats(): List<StoryBeat> = captions.mapIndexed { i, line ->
    val scene = chapters.indexOfLast { it.start <= line.start }
    val from = if (i == 0) 0 else line.start
    val to = (captions.getOrNull(i + 1)?.start ?: frames) - 1
    StoryBeat(scene, line, from, to)
}

internal fun prologueDestination(scene: Int, step: Int): Int? =
    (scene + step).takeIf { it in prologueFilmFrameCounts.indices }

@Composable
internal fun GamePrologue(assets: PrologueAssets, onExit: (seen: Boolean) -> Unit) {
    var scene by rememberSaveable { mutableIntStateOf(0) }
    var position by rememberSaveable { mutableDoubleStateOf(0.0) }
    val loading by produceState<Pair<Int, Result<ProloguePanels>>?>(null, assets, scene) {
        val requested = scene
        value = withContext(Dispatchers.IO) { requested to runCatching { assets.clip(requested) } }
    }
    val result = loading?.takeIf { it.first == scene }?.second
    val clip = result?.getOrNull()
    var failed by remember(scene) { mutableStateOf(false) }
    var image by remember(scene) { mutableStateOf<ImageBitmap?>(null) }
    val error = failed || result?.isFailure == true
    LaunchedEffect(clip) {
        if (clip == null) return@LaunchedEffect
        snapshotFlow { clip.imageKey(position.toInt().coerceIn(0, clip.size - 1)) }
            .conflate().collect { frame ->
                val picture = withContext(Dispatchers.IO) {
                    runCatching { assets.decode(clip.image(frame)) }
                }.getOrNull()
                if (picture == null) failed = true else image = picture
            }
    }
    val ready = image != null && !error
    LaunchedEffect(scene, ready, clip) {
        if (!ready || clip == null) return@LaunchedEffect
        val initial = position
        val first = withFrameNanos { it }
        while (position < clip.size - 1) {
            withFrameNanos { now ->
                position = (initial + (now - first) * 48.0 / 1e9)
                    .coerceAtMost((clip.size - 1).toDouble())
            }
        }
    }
    fun navigate(step: Int) {
        prologueDestination(scene, step)?.let {
            position = 0.0
            scene = it
        }
    }
    PrologueScreen(
        scene, ready = ready, failed = error,
        finished = clip != null && position >= clip.size - 1,
        onBack = { navigate(-1) },
        onNext = { if (scene == prologueFilmFrameCounts.lastIndex) onExit(true) else navigate(1) },
        onExit = onExit,
    ) {
        image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
    }
}

@Composable
internal fun PrologueScreen(
    scene: Int,
    ready: Boolean,
    failed: Boolean,
    finished: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onExit: (Boolean) -> Unit,
    picture: @Composable () -> Unit,
) {
    BackHandler { onExit(!failed) }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color(0xFF110C15)),
        contentAlignment = Alignment.Center,
    ) {
        val padding = if (maxWidth < 500.dp) 8.dp else 20.dp
        val width = minOf(maxWidth - padding * 2, (maxHeight - 68.dp).coerceAtLeast(10.dp) * (16f / 9f), 1280.dp)
            .coerceAtLeast(1.dp)
        Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
                if (!failed) picture()
                if (failed || !ready) Text(
                    if (failed) "Не удалось открыть пролог." else "Открываем пролог…",
                    color = AppColors.textMuted,
                )
            }
            val last = scene == prologueFilmFrameCounts.lastIndex
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically) {
                PotionTextButton(onClick = { onExit(!failed) }) { Text(if (failed) "В меню" else "Пропустить") }
                PotionOutlinedButton(onClick = onBack, enabled = scene > 0) { Text("Назад") }
                PotionOutlinedButton(onClick = onNext, enabled = !failed && ready && (!last || finished)) {
                    Text(if (last) "В меню" else "Дальше")
                }
            }
        }
    }
}
