package com.example.potionsanddungeons

import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView

private val clips = intArrayOf(
    R.raw.prologue_clip_1, R.raw.prologue_clip_2, R.raw.prologue_clip_3, R.raw.prologue_clip_4,
    R.raw.prologue_clip_5, R.raw.prologue_clip_6, R.raw.prologue_clip_7, R.raw.prologue_clip_8,
)
private val holds = intArrayOf(
    R.raw.prologue_hold_1, R.raw.prologue_hold_2, R.raw.prologue_hold_3, R.raw.prologue_hold_4,
    R.raw.prologue_hold_5, R.raw.prologue_hold_6, R.raw.prologue_hold_7, R.raw.prologue_hold_8,
)

@Composable
internal fun AndroidPrologue(onExit: (seen: Boolean) -> Unit) {
    val context = LocalContext.current
    var scene by rememberSaveable { mutableIntStateOf(0) }
    var ended by rememberSaveable { mutableStateOf(false) }
    var ready by remember(scene) { mutableStateOf(false) }
    var failed by remember(scene) { mutableStateOf(false) }
    fun navigate(step: Int) {
        prologueDestination(scene, step)?.let {
            ended = false
            scene = it
        }
    }
    PrologueScreen(scene, ready || ended, failed, ended, { navigate(-1) },
        { if (scene == clips.lastIndex) onExit(true) else navigate(1) }, onExit) {
        key(scene) {
            if (ended) {
                Image(painterResource(holds[scene]), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else {
                val current = scene
                AndroidView(
                    factory = {
                        VideoView(it).apply {
                            setOnPreparedListener { if (scene == current) { ready = true; start() } }
                            setOnCompletionListener { if (scene == current) ended = true }
                            setOnErrorListener { _, _, _ -> if (scene == current) failed = true; true }
                            setVideoURI(Uri.parse("android.resource://${context.packageName}/${clips[current]}"))
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { it.stopPlayback() },
                    update = {},
                )
            }
        }
    }
}

private val portraitCache = android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(4)

@Composable
internal fun storyPortraitBitmap(path: String): androidx.compose.ui.graphics.ImageBitmap {
    val assets = LocalContext.current.assets
    return remember(assets, path) {
        portraitCache.get(path) ?: assets.open(path).use {
            val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
            checkNotNull(android.graphics.BitmapFactory.decodeStream(it, null, options)).asImageBitmap()
                .also { image -> portraitCache.put(path, image) }
        }
    }
}
