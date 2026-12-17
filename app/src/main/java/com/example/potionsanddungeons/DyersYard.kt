package com.example.potionsanddungeons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val stones = listOf(0xFF565462,0xFF4D4E60,0xFF605B68,0xFF545666,0xFF505363).map { Color(it) }
internal fun streetStone(cell: Cell) = stones[(cell.col * 3 + cell.row * 7 + cell.row * cell.col) % stones.size]

private val trim = Color(0xffc48b72)
private val gold = Color(0xffffd18d)

private fun DrawScope.silhouette(fill: Color, vararg points: Int, edge: Color? = null) {
    val path = Path().apply {
        moveTo(points[0].toFloat(),points[1].toFloat())
        for (i in 2 until points.size step 2) lineTo(points[i].toFloat(),points[i+1].toFloat())
        close()
    }
    drawPath(path,fill)
    if (edge != null) drawPath(path,edge,style=Stroke(1.3f))
}

private fun DrawScope.ivy() {
    val stem = Color(0xff817452)
    for (i in 0..8) {
        val x = 5f*kotlin.math.sin(i*.9f)
        val y = -i*7f
        drawLine(stem,Offset(x,y),Offset(5f*kotlin.math.sin((i+1)*.9f),y-7),1.3f)
        translate(x,y) {
            scale(if (i%2==0) 1f else -1f,1f,Offset.Zero) {
                silhouette(if(i%3==1) Color(0xff80734e) else Color(0xff596249),0,0,8,-1,12,-8,3,-6)
            }
        }
    }
}

@Composable
internal fun DyersYard(step: Dp, tile: Dp, tipped: Boolean) {
    val flicker = rememberBoardGlow()
    Canvas(Modifier.size(step*6+tile)) {
        val pitch = step.toPx()
        val half = tile.toPx()/2
        for ((row,col) in listOf(0 to 0,0 to 6,2 to 0,6 to 0,6 to 6)) {
            translate(col*pitch+half,row*pitch+half) {
                val unit = half/34f
                scale(if(col==6) -unit else unit,unit,Offset.Zero) {
                    if (row!=2) {
                        silhouette(Color(0xff382739),-26,21,-19,-15,3,-6,12,-22,27,20,edge=Color(0xff71465a))
                        silhouette(Color(0xff291e30),-25,20,2,-5,9,20)
                        drawLine(Color(0xff9c6173),Offset(11f,-20f),Offset(19f,2f),1f)
                    }
                    translate(0f,30f) { ivy() }
                }
            }
        }
    }
    Canvas(Modifier.offset(step*3,step).size(tile,step*3+tile)
        .semantics { contentDescription = "Знамёна на развалинах · проход закрыт" }) {
        scale(size.width/66f,size.height/268f,Offset.Zero) {
            drawRect(Color(0xff2b1d2c),Offset(2f,10f),Size(62f,244f))
            repeat(3) { i ->
                translate(0f,26f+i*77f) {
                    rotate(if(tipped) 0f else -7f, Offset(33f,5f)) {
                        silhouette(if(i==1) Color(0xff665166) else Color(0xff824c63),
                            13,2,50,8,47,56,38,51,32,63,22,51,11,58)
                        silhouette(Color(0x33701438),13,2,23,4,22,51,11,58)
                        drawLine(trim, Offset(5f,0f),Offset(61f,10f),2f)
                    }
                }
            }
            translate(12f,130f) { ivy() }
            val c = Offset(53f,68f)
            val light = Color(0xffffaa56).copy(alpha=.46f+.22f*dungeonGlowWave(flicker.value,2,3))
            drawCircle(Brush.radialGradient(listOf(light,light.copy(alpha=0f)),c,43f),43f,c)
            silhouette(Color(0xffba7543),47,60,53,54,59,60,59,76,47,76,edge=gold)
            drawOval(Color(0xffffecb2),Offset(50f,63f),Size(6f,10f))
        }
    }
}

@Composable
internal fun StreetMarker(exit: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        scale(size.width/64f,size.height/64f,Offset.Zero) {
            if (exit) {
                val arch = Path().apply {
                    moveTo(13f,58f); lineTo(13f,28f); quadraticTo(13f,18f,32f,5f)
                    quadraticTo(51f,18f,51f,28f); lineTo(51f,58f); close()
                }
                drawPath(arch,Brush.verticalGradient(listOf(Color(0xff221728),Color(0xff492434),Color(0xffdc6468)),5f,58f))
                drawPath(arch,Color(0xff846174),style=Stroke(5f))
                drawPath(arch,trim,style=Stroke(1.4f))
                repeat(4) { i -> drawLine(gold,Offset(19f+i*2,53f-i*4),Offset(45f-i*2,53f-i*4),1.3f) }
            } else {
                val center = Offset(32f,32f)
                drawCircle(Brush.radialGradient(listOf(Color(0x997f9ae9),Color.Transparent),center,32f),32f,center)
                drawOval(Color(0xff3a5080),Offset(12f,18f),Size(40f,28f))
                drawOval(gold,Offset(12f,18f),Size(40f,28f),style=Stroke(2.5f))
                silhouette(Color(0xff83acdf),15,31,27,21,41,21,24,34)
            }
        }
    }
}
