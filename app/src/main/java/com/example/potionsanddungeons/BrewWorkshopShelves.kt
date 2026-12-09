package com.example.potionsanddungeons

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class BrewTray(val shelfX: Float, val shelfY: Float, val shelfWidth: Float) {
    MIXTURE(.093f, .276f, .303f),
    LABEL(.625f, .277f, .282f),
    SHELF(.092f, .646f, .292f),
    BOOK(.668f, .650f, .239f);

    val left: Boolean get() = shelfX < .5f
    val centerX: Float get() = shelfX + shelfWidth / 2f
}

/** Shelves are the navigation; brewing controls stay at the centre. */
@Composable
internal fun BrewWorkshopShelves(
    viewWidth: Dp, viewHeight: Dp, tray: BrewTray?,
    effectCount: Int, canSave: Boolean, saveLabel: String, saved: Boolean,
    onTray: (BrewTray?) -> Unit, onBack: () -> Unit,
    onSave: () -> Unit, onTest: () -> Unit, brewProgress: MutableFloatState,
    cauldron: @Composable (Modifier, Dp) -> Unit,
    hint: @Composable () -> Unit,
    panel: @Composable (BrewTray) -> Unit,
) {
    val compactTouch = !supportsMovementKeys && touchWideScene(viewWidth.value, viewHeight.value) && viewHeight < 555.dp
    val center = viewWidth / 2
    val vesselWidth = minOf(viewWidth * .78f, 860.dp)
    val vesselTop = viewHeight * .72f
    val vesselHeight = viewHeight - vesselTop
    val tagWidth = (viewWidth * .21f).coerceIn(if (compactTouch) 131.dp else 154.dp, 188.dp)
    val drawerWidth = (viewWidth * .27f).coerceIn(207.dp, 287.dp)
    val drawerTop = (viewHeight * .155f).coerceIn(88.dp, 150.dp)
    BackHandler(enabled = tray != null, onBack = { onTray(null) })

    Box(Modifier.fillMaxSize()) {
        cauldron(Modifier.absoluteOffset(center - vesselWidth / 2, vesselTop).width(vesselWidth), vesselHeight)
        Box(Modifier.absoluteOffset(center - 160.dp, vesselTop - 21.dp).width(320.dp),
            contentAlignment = Alignment.Center) {
            if (!saved) hint()
            else Text("Рецепт сохранён", color = Color(0xFF93D1B1), fontSize = 12.sp)
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = (viewHeight * .069f).coerceIn(20.dp, 68.dp)),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("НИЖНИЙ ЯРУС  /  02", color = Color(0xFFD3AA83), letterSpacing = 2.9.sp, fontSize = 10.sp)
            Text("Алхимическая", Modifier.semantics { heading() }, color = AppColors.accent,
                fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                fontWeight = FontWeight.Bold, fontSize = if (compactTouch) 28.sp else 42.sp,
                lineHeight = if (compactTouch) 30.sp else 44.sp)
        }


        PotionTextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart)
            .padding(start = if (compactTouch) 8.dp else 24.dp, top = if (compactTouch) 6.dp else 23.dp)) { WorkshopTagLabel("‹  В меню") }

        for (shelf in BrewTray.entries) {
            if (shelf.left == tray?.left) continue
            val label = when (shelf) {
                BrewTray.MIXTURE -> "Состав · $effectCount/${CustomCard.MAX_EFFECTS}"
                BrewTray.LABEL -> "Бирка зелья"
                BrewTray.SHELF -> "Ингредиенты"
                BrewTray.BOOK -> "Книга рецептов"
            }
            PotionOutlinedButton(onClick = { onTray(shelf) },
                modifier = Modifier.absoluteOffset(viewWidth * shelf.centerX - tagWidth / 2, viewHeight * shelf.shelfY + 12.dp)
                    .width(tagWidth).height(if (compactTouch) 48.dp else 42.dp)) { WorkshopTagLabel(label) }
        }

        val actionY = viewHeight / 2
        HoldToBrew(saveLabel, canSave, brewProgress, onSave,
            Modifier.absoluteOffset(center - 107.dp, actionY - recipeBottleActionHeight / 2).width(214.dp), bottle = true)
        PotionTextButton(onClick = onTest, enabled = effectCount > 0,
            modifier = if (compactTouch) Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 8.dp)
                .width(114.dp).heightIn(min = 48.dp)
            else Modifier.absoluteOffset(center - 66.dp, maxOf(vesselTop - 70.dp, actionY + 64.dp))
                .width(132.dp).height(36.dp)) {
            WorkshopTagLabel("На полигон")
        }

        if (tray != null) {
            val panelX = if (tray.left) 21.dp else viewWidth - drawerWidth - 21.dp
            Column(Modifier.absoluteOffset(panelX, drawerTop).width(drawerWidth)
                .heightIn(max = viewHeight - drawerTop - 20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                PotionTextButton(onClick = { onTray(null) }, modifier = Modifier.align(Alignment.End)) {
                    Text("Свернуть")
                }
                panel(tray)
            }
        }
    }
}

@Composable
private fun WorkshopTagLabel(text: String) {
    Text(text, textAlign = TextAlign.Center, fontSize = 15.sp, lineHeight = 17.sp, maxLines = 2)
}
