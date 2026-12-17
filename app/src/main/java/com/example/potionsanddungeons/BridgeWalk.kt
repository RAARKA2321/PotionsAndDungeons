package com.example.potionsanddungeons

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*
import kotlin.random.Random

internal object BridgeFloor : WalkFloor() {
    val start = Offset(480f,366f)
    val guard = Offset(480f,219f)
    val cart = Offset(642f,334f)
    val canopy = Offset(308f,282f)
    private val blocked = listOf(Rect(446f,185f,514f,244f),Rect(558f,268f,716f,381f),
        Rect(235f,153f,375f,265f),Rect(235f,359f,303f,445f),Rect(669f,480f,726f,550f))
    override fun allowed(p: Offset) = p.x in 236f..724f && p.y in 182f..588f && blocked.none { it.contains(p) }
    private val targets = mapOf(Crossing.COIN to guard, Crossing.CART to cart, Crossing.QUIET to canopy)
    fun nearest(p: Offset) = targets.minByOrNull { (it.value-p).getDistanceSquared() }
        ?.takeIf { (it.value-p).getDistance() <= 112f }?.key
}

@Composable
internal fun BridgeWalk(coins: Boolean, choose: (Crossing)->Unit, menu: ()->Unit) {
    var committed by remember { mutableStateOf<Crossing?>(null) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(committed) {
        val route = committed ?: return@LaunchedEffect
        progress.animateTo(1f,tween(880,easing=LinearEasing))
        choose(route)
    }
    WalkScene(
        title="Мост у красильни", shortcut="Пути", onShortcut=menu,
        start=BridgeFloor.start, floor=BridgeFloor, 
        nearest={ p -> BridgeFloor.nearest(p)?.let { route ->
            val label = when(route) {
                Crossing.COIN -> "Заговорить с дозорным"
                Crossing.CART -> "Осмотреть телегу"
                Crossing.QUIET -> "Заглянуть под навес"
            }
            val locked = route == Crossing.COIN && !coins
            val hint = if (locked) "Дозорный принимает только королевские монеты. В таверне вы не проверили кошель. Можно пройти под навесом слева или опрокинуть телегу справа." else route.hint
            WalkInteraction(label,hint,if (locked) null else route.title) { committed=route }
        } },
        locked=committed!=null, cameraAnchor=.76f,
        background={ BridgeArt(committed,progress.asState()) },
        actors={ zoom -> WalkingPawn(BridgeFloor.guard,Color(0xffb35d43),zoom) }
    )
}

@Composable
private fun BridgeArt(route: Crossing?, progress: State<Float>) {
    val clock = rememberInfiniteTransition(label="Течение").animateFloat(0f,1f,
        infiniteRepeatable(tween(8000,easing=LinearEasing)),label="Вода и ветер")
    Canvas(Modifier.fillMaxSize()) {
        val time = clock.value
        val phase = time*2*PI.toFloat()
        val t = progress.value
        val rng = Random(131)
        val ink = Color(0xff1c1829)
        val trim = Color(0xffb58062)
        val gold = Color(0xfff8ca78)
        val stone = Color(0xff514354)
        val plank = Color(0xff704047)
        val rose = Color(0xffa85162)
        val dusk = listOf(Color(0xff231d36),Color(0xff875062),Color(0xffe69c78))
        fun rect(x:Float,y:Float,w:Float,h:Float,c:Color) = drawRect(c,Offset(x,y),Size(w,h))
        fun edge(x:Float,y:Float,w:Float,h:Float,c:Color) = drawRect(c,Offset(x,y),Size(w,h),style=Stroke(1.4f))
        fun glow(p:Offset,r:Float,c:Color) = drawCircle(Brush.radialGradient(listOf(c,c.copy(alpha=0f)),p,r),r,p)
        fun lantern(x:Float,y:Float) {
            val p=Offset(x,y)
            drawLine(ink,p-Offset(0f,26f),p,3f)
            rect(x-8,y-11,16f,22f,Color(0xffcb7446))
            edge(x-8,y-11,16f,22f,gold)
            glow(p,61f+sin(phase*9+x)*6,Color(0x91ff9843))
            drawOval(Color(0xffffedb4),p-Offset(4f,7f),Size(8f,14f))
        }
        fun crate(x:Float,y:Float) {
            rect(x,y,53f,53f,ink)
            rect(x+3,y+3,47f,41f,plank)
            edge(x+4,y+4,45f,39f,trim)
            drawLine(trim,Offset(x+5,y+5),Offset(x+48,y+42),4f)
            drawLine(trim,Offset(x+5,y+42),Offset(x+48,y+5),3f)
        }
        scale(size.width/960f,size.height/640f,Offset.Zero) {
            drawRect(Brush.verticalGradient(dusk,0f,157f),size=Size(960f,168f))
            drawCircle(Color(0xffe3b297),35f,Offset(656f,64f))
            glow(Offset(656f,64f),96f,Color(0x68efab78))
            for (i in 0..30) {
                val x=i*32f
                val y=rng.nextInt(80,136).toFloat()
                val c=if(i%2==0) Color(0xff37273d) else Color(0xff463149)
                rect(x,y,33f,164f-y,c)
                drawPath(Path().apply {
                    moveTo(x,y);lineTo(x+15,y-rng.nextInt(16,49));lineTo(x+33,y);close()
                },c)
                rect(x+8,y+7,4f,10f,ink)
                rect(x+21,y+7,4f,10f,ink)
            }
            drawRect(Brush.verticalGradient(listOf(Color(0xff51374e),Color(0xff294056),Color(0xff19192c)),150f,640f),Offset(0f,150f),Size(960f,490f))
            repeat(105) { i ->
                val y=162f+rng.nextInt(478)
                val x=(rng.nextInt(242)+time*242)%242 + (if(i%2==0) -30f else 715f)
                rect(x,y,rng.nextInt(9,63).toFloat(),1f+i%2,if(i%4==0) Color(0x5296b4b0) else Color(0x40cc909b))
            }
            // The dry stone approach and the wooden span share a continuous walkable surface.
            rect(188f,140f,584f,500f,ink)
            for(row in 0..4) for(col in 0..7) {
                val x=208f+col*68
                val y=145f+row*32
                rect(x,y,66f,30f,if((row+col)%2==0)stone else Color(0xff4a3b4b))
                rect(x+2,y,61f,1f,Color(0xff79616b))
            }
            for(i in 0..13) {
                val y=305f+i*25
                rect(208f,y,544f,23f,if(i%3==0) Color(0xff59343f) else Color(0xff623b43))
                rect(208f,y,544f,1f,Color(0xff945b56))
                repeat(6) { rect(226f+rng.nextInt(415),y+4+rng.nextInt(15),rng.nextInt(20,90).toFloat(),1f,Color(0x66402634)) }
                for(x in listOf(242f,718f)) drawCircle(ink,2f,Offset(x,y+12))
            }
            for(x in listOf(200f,760f)) {
                rect(x-12,142f,24f,498f,ink)
                rect(x-10,142f,20f,498f,stone)
                for(i in 0..4) {
                    val y=148f+i*116
                    rect(x-22,y,44f,43f,ink)
                    rect(x-19,y+3,38f,29f,stone)
                    edge(x-19,y+3,38f,29f,trim)
                    if(i%2==0) lantern(x,y+13)
                }
            }
            // Arch behind the toll keeper.
            val arch=Path().apply {
                moveTo(421f,162f);lineTo(421f,102f);quadraticTo(421f,71f,480f,28f)
                quadraticTo(539f,71f,539f,102f);lineTo(539f,162f);close()
            }
            drawPath(arch,ink)
            drawPath(arch,stone,style=Stroke(14f))
            drawPath(arch,trim,style=Stroke(2f))
            repeat(4) { i -> rect(431f+i*6,150f-i*8,98f-i*12,4f,stone) }
            // Striped dyer's awning.
            rect(236f,164f,138f,96f,ink)
            rect(248f,173f,113f,80f,plank)
            repeat(6) { i ->
                val x=222f+i*27
                val end=221f+4*sin(phase*2+i*.65f)
                drawPath(Path().apply {
                    moveTo(x+10,136f);lineTo(x+36,136f);lineTo(x+27,end)
                    quadraticTo(x+13,end+22,x,end);close()
                },if(i%2==0) rose else Color(0xffd1a079))
            }
            rect(229f,133f,165f,6f,trim)
            lantern(361f,244f)
            crate(240f,370f);crate(674f,486f)
            val tip=if(route==Crossing.CART) (t*1.45f).coerceAtMost(1f) else 0f
            rotate(-8f+tip*72f, BridgeFloor.cart) {
                for(y in listOf(296f,346f)) rect(524f,y,175f,7f,trim)
                rect(570f,273f,136f,99f,ink)
                for(i in 0..5) rect(574f+i*21,278f,20f,82f,plank)
                edge(574f,278f,126f,82f,trim)
                for(i in 0..3) {
                    val x=585f+i*28
                    rect(x,286f,26f,54f,if(i%2==0) rose else Color(0xff825571))
                    drawCircle(Color(0xffdda383),12f,Offset(x+13,286f))
                    drawCircle(plank,7f,Offset(x+13,286f))
                }
                val wheel=Offset(632f,361f)
                drawCircle(ink,27f,wheel)
                repeat(4) { i -> rotate(45f*i+tip*150,wheel) { drawLine(trim,wheel-Offset(23f,0f),wheel+Offset(23f,0f),3f) } }
                drawCircle(trim,23f,wheel,style=Stroke(4f)); drawCircle(gold,5f,wheel)
            }
            if(route==Crossing.COIN) {
                val p=Offset(416f+64*t,295f-50*t-80*sin(t*PI.toFloat()))
                glow(p,26f,Color(0x99ffbe53))
                drawCircle(gold,9f,p);drawCircle(trim,6f,p,style=Stroke(2f))
            }
            if(route==Crossing.QUIET) glow(Offset(311f,280f-80*t),96f,Color(0xff100d19).copy(alpha=t*.8f))
        }
    }
}
