package com.example.potionsanddungeons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val mapGold = Color(0xFFE6C48B)
private val mapParchment = Color(0xFFC4AD87)
private val mapLeather = Color(0xFF86674D)

@Composable
internal fun DesktopMapArchive(
    layouts: List<BoardLayout>, busy: Boolean, message: String?, onBack: () -> Unit,
    onCreate: () -> Unit, onOpen: (Int) -> Unit, onImport: () -> Unit, onExport: (BoardLayout) -> Unit,
) {
    val canAdd = !busy && layouts.size < BoardLayout.MAX_LAYOUTS
    CartographyBench("Мои поля", "АРХИВ КАРТ", onBack, footer = {
        message?.let { Text(it, color = mapGold, fontSize = 13.sp) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("${layouts.size} / ${BoardLayout.MAX_LAYOUTS} полей", color = mapParchment, fontSize = 12.sp,
                modifier = Modifier.weight(1f))
            PotionOutlinedButton(onClick = onImport, enabled = canAdd) { Text("Импорт") }
            PotionButton(onClick = onCreate, enabled = canAdd) { Text("Создать поле") }
        }
    }) {
        if (layouts.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(Modifier.widthIn(max = 340.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Canvas(Modifier.size(182.dp)) { drawMapSheet(null) }
                    Text("Чистый лист", color = mapGold, fontSize = 24.sp,
                        fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif)
                    Text("Создай поле, чтобы выбрать его перед локальной или сетевой партией.",
                        color = mapParchment, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        } else LazyVerticalGrid(columns = GridCells.Adaptive(198.dp), modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            itemsIndexed(layouts) { i, map ->
                val frame = RoundedCornerShape(11.dp)
                Column(Modifier.fillMaxWidth().border(1.dp, mapLeather, frame)
                    .background(Color(0xFF302426).copy(alpha = .93f), frame).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Canvas(Modifier.size(126.dp)) { drawMapSheet(map) }
                    Text(map.name, color = mapGold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${map.size}×${map.size} · ${map.tiles.size} клеток", color = mapParchment, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        PotionOutlinedButton(onClick = { onOpen(i) }, enabled = !busy) { Text("Открыть", fontSize = 12.sp) }
                        PotionTextButton(onClick = { onExport(map) }, enabled = !busy) { Text("Экспорт", fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DesktopCartographyEditor(
    name: String, side: Int, onBack: () -> Unit,
    map: @Composable () -> Unit, tools: @Composable () -> Unit, settings: @Composable () -> Unit,
    footer: @Composable () -> Unit,
) {
    CartographyBench("Мастерская полей", name.ifBlank { "ЧЕРТЁЖ · ${side}×$side" }, onBack, footer) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= 670.dp) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    Column(Modifier.weight(1.62f).fillMaxHeight().verticalScroll(rememberScrollState())) { map() }
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        tools()
                        settings()
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tools()
                    map()
                    settings()
                }
            }
        }
    }
}

@Composable
private fun CartographyBench(
    title: String, kicker: String, onBack: () -> Unit, footer: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.matchParentSize()) {
            drawStudyDesk()
            val lamp = Offset(size.width * .46f, size.height * .31f)
            drawRect(Brush.radialGradient(listOf(Color(0xFFAE825E).copy(alpha = .29f), Color.Transparent),
                lamp, size.maxDimension * .51f))
        }
        Column(Modifier.align(Alignment.Center).widthIn(max = 1130.dp).fillMaxSize().imePadding()
            .padding(horizontal = 22.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PotionTextButton(onClick = onBack) { Text("‹  Назад") }
                Column(Modifier.weight(1f)) {
                    Text(kicker, color = mapParchment, fontSize = 10.sp, letterSpacing = 1.9.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(title, Modifier.semantics { heading() }, color = mapGold, fontSize = 32.sp, lineHeight = 35.sp,
                        fontFamily = LocalPersonalFont.current?.family ?: FontFamily.Serif, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            val frame = RoundedCornerShape(11.dp)
            Column(Modifier.fillMaxWidth().border(1.dp, mapLeather.copy(alpha = .69f), frame)
                .background(Color(0xFF271E22), frame).padding(horizontal = 9.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)) { footer() }
        }
    }
}

private fun DrawScope.drawMapSheet(map: BoardLayout?) {
    val side = size.minDimension
    drawCartographyParchment(detail = false)
    val inset = side * .10f
    val n = map?.size ?: 7
    val step = (side - inset * 2f) / n
    val gridSize = Size(step * n, step * n)
    drawRect(Color(0xFF795841).copy(alpha = .54f), Offset(inset, inset), gridSize, style = Stroke(1.dp.toPx()))
    for (row in 0 until n) for (col in 0 until n) {
        val cell = Cell(row, col)
        val point = Offset(inset + col * step, inset + row * step)
        val filled = map == null || cell in map.tiles
        if (filled) drawRect(
            if (cell in map?.doors.orEmpty()) Color(0xFFA16B3F)
            else Color(0xFF765640).copy(alpha = if (map == null) .16f else .43f),
            point + Offset(.75f, .75f), Size(step - 1.5f, step - 1.5f))
        if (map != null) {
            val center = point + Offset(step / 2f, step / 2f)
            when {
                cell in map.bossStarts -> drawCircle(Color(0xFF7E3440), step * .25f, center)
                cell in map.potions -> drawCircle(Color(0xFF356051), step * .18f, center)
                cell in map.starts -> drawCircle(Color(0xFF43334C), step * .16f, center)
            }
        }
    }
    if (map == null) {
        val c = Offset(side / 2f, side / 2f)
        val r = side * .095f
        val emblem = Path().apply {
            moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close()
        }
        drawPath(emblem, Color(0xFF634537).copy(alpha = .65f), style = Stroke(1.4.dp.toPx()))
    }
}
