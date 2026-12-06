package com.example.potionsanddungeons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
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
    content: @Composable ColumnScope.() -> Unit
) {
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 820.dp).fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PotionOutlinedButton(
                    onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("‹  Назад") }
                Text(title, Modifier.weight(1f).semantics { heading() }, fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif,
                    fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = AppColors.rim)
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
        modifier.fillMaxWidth(), color = AppColors.panelBg, shape = panelShape,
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
    val browser = LocalUriHandler.current
    val updates = LocalUpdates.current
    var reportError by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 720.dp
        Column(
            Modifier.widthIn(max = 1040.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(vertical = if (wide) 24.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                PotionOutlinedButton(onClick = onAppearance, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (updates?.hasUpdate == true) "Настройки · есть обновление" else "Настройки")
                }
            }
            val play: @Composable (Modifier) -> Unit = { modifier ->
                MenuPanel("Играть", modifier) {
                    if (onResume != null) {
                        PotionButton(onClick = onResume, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text("Продолжить партию", fontWeight = FontWeight.Bold)
                        }
                        MenuLink("Новая игра", onNewGame, detail = "Локальная партия")
                    } else {
                        PotionButton(onClick = onNewGame, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text("Новая игра", fontWeight = FontWeight.Bold)
                        }
                    }
                    MenuLink("Сетевая игра", onNetwork, detail = "Создать комнату или присоединиться")
                }
            }
            val workshop: @Composable (Modifier) -> Unit = { modifier ->
                MenuPanel("Мастерская", modifier) {
                    MenuLink("Мои поля", onLayouts)
                    MenuLink("Мои зелья", onCards)
                }
            }
            val guide: @Composable (Modifier) -> Unit = { modifier ->
                MenuPanel("Справочник", modifier) {
                    MenuLink("Обучение", onTutorial)
                    MenuLink("Как играть", onRules)
                    MenuLink("Зелья", onCatalog)
                }
            }
            if (wide) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    HomeHero(Modifier.weight(1.35f).fillMaxHeight(), wide = true)
                    Box(Modifier.weight(1f).fillMaxHeight()) { play(Modifier.fillMaxHeight()) }
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight()) { workshop(Modifier.fillMaxHeight()) }
                    Box(Modifier.weight(1f).fillMaxHeight()) { guide(Modifier.fillMaxHeight()) }
                }
            } else {
                HomeHero(Modifier.fillMaxWidth(), wide = false)
                play(Modifier)
                workshop(Modifier)
                guide(Modifier)
            }
            HorizontalDivider(color = AppColors.rim)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PotionTextButton(modifier = Modifier.weight(1f), onClick = {
                    reportError = runCatching {
                        browser.openUri(bugReportUrl(version, updates?.platform?.target))
                    }.isFailure
                }) { Text("Сообщить об ошибке") }
                PotionTextButton(onClick = onVersion) {
                    Text("Версия $version", color = AppColors.textMuted, fontSize = AppFonts.legend)
                }
            }
            if (reportError) {
                Text("Не удалось открыть браузер. Ошибку можно описать в разделе Issues проекта на GitHub.",
                    color = AppColors.textMuted, fontSize = AppFonts.hint)
            }
        }
    }
}

@Composable
private fun HomeHero(modifier: Modifier, wide: Boolean) {
    Surface(modifier, shape = panelShape, color = AppColors.boardBg, border = BorderStroke(1.dp, AppColors.rim)) {
        Row(
            Modifier.background(Brush.horizontalGradient(listOf(AppColors.panelBg, AppColors.raised)))
                .padding(horizontal = if (wide) 24.dp else 14.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("НАСТОЛЬНОЕ ПРИКЛЮЧЕНИЕ", fontSize = 11.sp, letterSpacing = 1.sp,
                    fontWeight = FontWeight.SemiBold, color = AppColors.textMuted)
                Text("Potions and Dungeons", Modifier.semantics { heading() }, color = AppColors.accent,
                    fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif, fontWeight = FontWeight.Bold,
                    fontSize = if (wide) 44.sp else 31.sp, lineHeight = if (wide) 46.sp else 34.sp)
                Text("1–$MAX_PLAYERS игроков", color = AppColors.textPrimary, fontSize = AppFonts.hint)
            }
            AlchemySeal(Modifier.size(if (wide) 122.dp else 76.dp))
        }
    }
}

@Composable
private fun AlchemySeal(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.47f
            val ink = AppColors.accent.copy(alpha = 0.44f)
            drawCircle(AppColors.screenBg.copy(alpha = 0.65f), radius)
            drawCircle(ink, radius, style = Stroke(width = 1.dp.toPx()))
            drawCircle(AppColors.rim, radius * 0.84f, style = Stroke(width = 1.dp.toPx()))
            repeat(8) { i ->
                rotate(i * 45f) {
                    drawLine(ink, center.copy(y = center.y - radius * 0.95f),
                        center.copy(y = center.y - radius * 0.87f), strokeWidth = 1.dp.toPx())
                }
            }
            drawCircle(ink, 2.dp.toPx(), center + Offset(radius * 0.51f, -radius * 0.40f))
            drawCircle(ink, 2.dp.toPx(), center + Offset(-radius * 0.48f, radius * 0.41f))
        }
        Box(Modifier.fillMaxSize(0.53f).clip(CircleShape)) {
            PotionIcon(DeckSource.BASE, 0, Modifier.fillMaxSize())
        }
    }
}
