package com.example.potionsanddungeons

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.dp

@Composable
internal fun StoryPortrait(speaker: StorySpeaker, modifier: Modifier) {
    val path = "portraits/${speaker.name.lowercase()}.png"
    Image(storyPortraitBitmap(path), speaker.title,
        modifier.shadow(9.dp, RoundedCornerShape(8.dp)), filterQuality = FilterQuality.Medium)
}
