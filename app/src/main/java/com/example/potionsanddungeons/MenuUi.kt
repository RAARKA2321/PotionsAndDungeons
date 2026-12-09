package com.example.potionsanddungeons

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val panelShape = RoundedCornerShape(16.dp)

@Composable
internal fun MenuPage(
    title: String,
    onBack: () -> Unit,
    scroll: Boolean = true,
    footer: (@Composable () -> Unit)? = null,
    embedded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 820.dp).fillMaxSize().padding(horizontal = if (embedded) 0.dp else 16.dp, vertical = if (embedded) 0.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!embedded) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PotionOutlinedButton(
                        onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("‹  Назад") }
                    Text(title, Modifier.weight(1f).semantics { heading() }, fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                        fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                }
                if (LocalStarSettings.current) {
                    Text("✦  НАД ПОДЗЕМЕЛЬЕМ", color = Color(0xFFBCC5F5), letterSpacing = 2.2.sp, fontSize = 11.sp)
                }
                HorizontalDivider(color = AppColors.rim)
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
            footer?.let {
                HorizontalDivider(color = AppColors.rim)
                it()
            }
        }
    }
}

@Composable
internal fun MenuPanel(
    title: String? = null, modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier.fillMaxWidth(), color = AppColors.panelBg.copy(alpha = if (LocalStarSettings.current) .86f else 1f), shape = panelShape,
        border = BorderStroke(1.dp, AppColors.rim)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (title != null) {
                Text(title, Modifier.semantics { heading() }, color = AppColors.accent, fontFamily = LocalPersonalFont.current?.family,
                    fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
internal fun MenuLink(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, detail: String? = null) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp).clip(PotionTagShape)
        .background(AppColors.raised).potionEyelet(AppColors.accent, AppColors.screenBg)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(start = 26.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.Medium, color = AppColors.textPrimary, fontFamily = LocalPersonalFont.current?.family)
            if (detail != null) Text(detail, fontSize = AppFonts.legend, color = AppColors.textMuted)
        }
        Text("›", color = AppColors.accent, fontSize = 22.sp)
    }
}

@Composable
internal fun HomeMenu(
    version: String, onVersion: () -> Unit, onResume: (() -> Unit)?, onNewGame: () -> Unit,
    onNetwork: () -> Unit, onTutorial: () -> Unit, onRules: () -> Unit, onCatalog: () -> Unit,
    onLayouts: () -> Unit, onCards: () -> Unit, onAppearance: () -> Unit
) {
    var campaign by remember { mutableStateOf(false) }
    val open: (() -> Unit)? = if (supportsMovementKeys) ({ campaign = true }) else null
    Crossfade(campaign, animationSpec = tween(520), label = "Campaign at the door") { showCampaign ->
        if (showCampaign) CampaignMatchScreen(onExit = { campaign = false })
        else HomeMenuAtDoor(version, onVersion, onResume, onNewGame, onNetwork, onTutorial, onRules,
            onCatalog, onLayouts, onCards, onAppearance, open)
    }
}

@Composable
private fun HomeMenuAtDoor(
    version: String, onVersion: () -> Unit, onResume: (() -> Unit)?, onNewGame: () -> Unit,
    onNetwork: () -> Unit, onTutorial: () -> Unit, onRules: () -> Unit, onCatalog: () -> Unit,
    onLayouts: () -> Unit, onCards: () -> Unit, onAppearance: () -> Unit, onCampaign: (() -> Unit)?,
) {
    val browser = LocalUriHandler.current
    val updates = LocalUpdates.current
    val motion = LocalMenuMotion.current
    val preparationTravel = if (LocalSceneRoute.current == MenuScene.PREPARATION) LocalSceneCamera.current else null
    val opening = motion?.opening
    val ascent = motion?.ascent
    var reportError by remember { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val touchDoor = !supportsMovementKeys && usesDesktopMenu && touchWideScene(maxWidth.value, maxHeight.value)
        val wide = maxWidth > 715.dp || touchDoor
        val viewHeight = maxHeight
        val viewWidth = maxWidth
        val orbit = usesDesktopMenu && !touchDoor && wide && viewHeight >= 450.dp
        val floor = maxHeight * (if (touchDoor) .88f else if (wide) .81f else .61f)
        val doorHeight = minOf(maxHeight * (if (touchDoor) .62f else if (wide) .66f else .40f),
            maxWidth * if (wide) .33f else .70f, 548.dp)
        val doorWidth = doorHeight * .62f
        val doorX = maxWidth * if (wide) .497f else .50f
        MenuBackdrop()
        val controlsVisible by remember(opening, ascent) {
            derivedStateOf { (opening?.value ?: 1f) >= .58f && (ascent?.value ?: 0f) < .66f }
        }
        if (controlsVisible) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                val welcome = (((opening?.value ?: 1f) - .58f) / .42f).coerceIn(0f, 1f)
                val displacement = (ascent?.value ?: 0f)
                val descent = (1f - displacement * 1.7f).coerceIn(0f, 1f)
                alpha = welcome * descent * PreparationPass.controlsOpacity(preparationTravel?.value ?: 0f)
                translationY = (1f - descent) * -22.dp.toPx()
            }) {
                val title: @Composable (Modifier) -> Unit = { modifier ->
                    if (usesDesktopMenu) {
                        DesktopGameLogo(modifier, maxMarkHeight = 100.dp)
                    } else Column(modifier, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("POTIONS & DUNGEONS  /  01", color = Color(0xFFC0A5A0),
                            letterSpacing = 2.3.sp, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        Text("Тёмный порог", Modifier.semantics { heading() },
                            fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                            fontWeight = FontWeight.Bold, color = Color(0xFFFFDC9E),
                            fontSize = if (wide) 47.sp else 35.sp, lineHeight = if (wide) 50.sp else 38.sp)
                        if (wide) Text("За дверью начинается партия.", fontSize = 14.sp, color = AppColors.textMuted)
                    }
                }
                val actions: @Composable (Modifier) -> Unit = { modifier ->
                    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ВХОД В ПОДЗЕМЕЛЬЕ", color = Color(0xFFD4AD89), fontSize = 10.sp,
                            letterSpacing = 1.8.sp)
                        PotionButton(onClick = onResume ?: onNewGame, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(if (onResume == null) "Новая игра" else "Продолжить партию", fontWeight = FontWeight.Bold)
                        }
                        if (onResume != null) MenuLink("Новая игра", onNewGame)
                        onCampaign?.let { MenuLink("Кампания", it) }
                        MenuLink("Сетевая игра", onNetwork)
                        val guideLinks = if (usesDesktopMenu) listOf("Как играть" to onRules)
                            else listOf("Обучение" to onTutorial, "Как играть" to onRules)
                        val pairs = listOf(guideLinks, listOf("Мои поля" to onLayouts, "Мои зелья" to onCards))
                        for (pair in pairs) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { (label, action) ->
                                    PotionTextButton(onClick = action, modifier = Modifier.weight(1f)) { Text(label) }
                                }
                            }
                        }
                        MenuLink("Справочник зелий", onCatalog)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PotionTextButton(modifier = Modifier.weight(1f), onClick = {
                                reportError = runCatching { browser.openUri(bugReportUrl(version, updates?.platform?.target)) }.isFailure
                            }) { Text("Об ошибке", fontSize = 12.sp) }
                            PotionTextButton(onClick = onVersion) { Text("v$version", fontSize = 11.sp) }
                        }
                        if (reportError) Text("Не удалось открыть GitHub.", color = AppColors.textMuted, fontSize = AppFonts.hint)
                    }
                }
                if (touchDoor) {
                    TouchDoorRails(
                        hasResume = onResume != null,
                        onEnter = onResume ?: onNewGame, onNewGame = onNewGame,
                        onNetwork = onNetwork, onRules = onRules, onCatalog = onCatalog,
                        onLayouts = onLayouts, onCards = onCards, onSettings = onAppearance,
                    )
                    DoorTarget(Modifier.offset(x = doorX - doorWidth / 2, y = floor - doorHeight)
                        .size(doorWidth, doorHeight), onResume ?: onNewGame)
                    PotionTextButton(onClick = onVersion, modifier = Modifier.align(Alignment.BottomEnd)
                        .padding(end = 5.dp)) { Text("v$version", fontSize = 11.sp) }
                } else if (orbit) {
                    DoorOrbitMenu(viewWidth, viewHeight, doorX, doorWidth, doorHeight, floor,
                        version = version,
                        settingsLabel = if (updates?.hasUpdate == true) "Настройки · есть новое" else "Настройки",
                        hasSavedGame = onResume != null, reportError = reportError,
                        onEnter = onResume ?: onNewGame, onNewGame = onNewGame, onNetwork = onNetwork,
                        onAppearance = onAppearance, onRules = onRules,
                        onCatalog = onCatalog, onLayouts = onLayouts, onCards = onCards,
                        onReport = {
                            reportError = runCatching { browser.openUri(bugReportUrl(version, updates?.platform?.target)) }.isFailure
                        }, onVersion = onVersion)
                    DoorTarget(Modifier.offset(x = doorX - doorWidth / 2, y = floor - doorHeight)
                        .size(doorWidth, doorHeight), onResume ?: onNewGame)
                    onCampaign?.let { start ->
                        PotionOutlinedButton(onClick = start, modifier = Modifier.align(Alignment.TopStart)
                            .padding(start = 24.dp, top = 24.dp).heightIn(min = 46.dp)) { Text("Кампания") }
                    }
                } else if (wide) {
                    // In very short windows the scrolling rails avoid vertical overlap.
                    Row(Modifier.fillMaxSize().padding(horizontal = 28.dp).verticalScroll(rememberScrollState())
                        .heightIn(min = viewHeight - 22.dp).padding(top = 76.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        title(Modifier.weight(1f).padding(end = 6.dp))
                        Spacer(Modifier.width(doorWidth + 54.dp))
                        actions(Modifier.weight(1f).padding(start = 8.dp))
                    }
                    DoorTarget(Modifier.offset(x = doorX - doorWidth / 2, y = floor - doorHeight)
                        .size(doorWidth, doorHeight), onResume ?: onNewGame)
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
                        .padding(top = 65.dp, bottom = 20.dp)) {
                        title(Modifier.fillMaxWidth())
                        // This touch area travels with the scroll instead of covering the action list.
                        Box(Modifier.fillMaxWidth().height((floor - 128.dp).coerceAtLeast(120.dp)),
                            contentAlignment = Alignment.BottomCenter) {
                            DoorTarget(Modifier.width(doorWidth).fillMaxHeight().padding(top = 6.dp), onResume ?: onNewGame)
                        }
                        actions(Modifier.fillMaxWidth())
                    }
                }
                if (!orbit && !touchDoor) Row(Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = if (wide) 28.dp else 16.dp)) {
                    PotionOutlinedButton(onClick = onAppearance, modifier = Modifier.heightIn(min = 46.dp)) {
                        Text(if (updates?.hasUpdate == true) "Настройки · есть новое" else "Настройки")
                    }
                }
            }
        }
        AwakeningLids()
    }
}

@Composable
private fun DoorTarget(modifier: Modifier, onEnter: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(modifier.then(if (focused) Modifier.border(2.dp, AppColors.accent, RoundedCornerShape(14.dp)) else Modifier)
        .semantics { contentDescription = "Дверь в подземелье" }
        .clickable(interactionSource = interaction, indication = null, role = Role.Button,
            onClickLabel = "Войти в подземелье", onClick = onEnter))
}
