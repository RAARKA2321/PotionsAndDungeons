package com.example.potionsanddungeons

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val model = ViewModelProvider(this)[AndroidGameSession::class.java]
        setContent {
            val prefs = remember { androidPreferences(applicationContext, "prologue") }
            var showing by rememberSaveable { mutableStateOf(prefs.values()["seen"] != ANDROID_PROLOGUE_VERSION) }
            val intro: (@Composable () -> Unit)? = if (showing) ({
                AndroidPrologue { seen ->
                    if (seen) prefs.put(mapOf("seen" to ANDROID_PROLOGUE_VERSION))
                    showing = false
                }
            }) else null
            GameApp(model.session, Modifier.safeDrawingPadding(), intro, replayPrologue = { showing = true })
        }
    }
}

internal class AndroidGameSession(application: Application) : AndroidViewModel(application) {
    val session = GameSession(androidPreferences(application, "saved_match"))

    override fun onCleared() {
        session.closeLanRoom()
        super.onCleared()
    }
}
