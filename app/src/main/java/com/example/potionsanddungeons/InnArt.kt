package com.example.potionsanddungeons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.*
import kotlin.math.sin
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.random.Random

@Composable
internal fun InnArt() {
    val clock = rememberInfiniteTransition(label="Таверна").animateFloat(0f,1f,
        infiniteRepeatable(tween(6000, easing=LinearEasing)),label="Дождь и огонь")
    Canvas(Modifier.fillMaxSize()) {
        val t = clock.value
        val phase = t*6.283185f
        scale(size.width/960f,size.height/640f,Offset.Zero) {
            val rng = Random(37)
            val ink = Color(0xff1b1220)
            val brass = Color(0xffd59969)
            val amber = Color(0xffffce79)
            fun box(x:Float,y:Float,w:Float,h:Float,color:Color) = drawRect(color,Offset(x,y),Size(w,h))
            fun rim(x:Float,y:Float,w:Float,h:Float,color:Color,stroke:Float=1.5f) =
                drawRect(color,Offset(x,y),Size(w,h),style=Stroke(stroke))
            fun glow(x:Float,y:Float,r:Float,c:Color) {
                val p=Offset(x,y)
                drawCircle(Brush.radialGradient(listOf(c,c.copy(alpha=0f)),p,r),r,p)
            }
            fun candle(x:Float,y:Float) {
                drawOval(ink,Offset(x-10,y-4),Size(20f,8f))
                box(x-3,y-15,6f,15f,Color(0xffe4ac76))
                val flicker = sin(phase*8+x)*.7f+sin(phase*13+y)*.3f
                glow(x,y-19,78f+9*flicker,Color(0x99ff9447))
                drawOval(Color(0xffffecab),Offset(x-3+flicker,y-26-2*flicker),Size(6f,11f+2*flicker))
            }
            fun bottle(x:Float,y:Float,c:Color) {
                drawCircle(ink,9f,Offset(x,y))
                drawCircle(c,7f,Offset(x,y))
                box(x-3,y-14,6f,9f,c)
                box(x-4,y-15,8f,3f,brass)
                drawCircle(Color(0xfffce3c0),1.7f,Offset(x-3,y-2))
            }
            box(0f,0f,960f,640f,ink)
            val wood = listOf(0xff422933,0xff482e37,0xff3d2833,0xff503039).map { Color(it) }
            clipRect(20f,120f,940f,620f) {
                for (row in 0..21) {
                    val y=120f+row*24
                    for (i in -1..6) {
                        val x=i*163f+(row*57)%160
                        box(x,y,161f,22f,wood.random(rng))
                        box(x,y,160f,1f,Color(0x446c5153))
                        for (j in 0..2) box(x+rng.nextInt(90),y+rng.nextInt(20),rng.nextInt(10,67).toFloat(),1f,Color(0x3020111a))
                        drawCircle(ink,1.2f,Offset(x+5,y+11))
                    }
                }
            }
            box(0f,0f,960f,119f,Color(0xff30202f))
            for(x in 0..960 step 48) rim(x.toFloat(),4f,46f,105f,ink,3f)
            for(x in listOf(185f,354f,584f,752f)) {
                box(x,0f,19f,128f,ink)
                box(x+3,0f,12f,125f,Color(0xff62404a))
                for(y in listOf(20f,95f)) box(x,y,19f,5f,brass)
            }
            // Rain above the river and the silhouette of the capital.
            box(386f,7f,164f,101f,Color(0xff38304a))
            drawCircle(Color(0xffc6a698),19f,Offset(505f,38f))
            for(i in 0..10) {
                val x=386f+i*15
                val y=rng.nextInt(52,87).toFloat()
                box(x,y,15f,108f-y,ink)
                drawPath(Path().apply { moveTo(x,y);lineTo(x+8,y-16);lineTo(x+15,y);close() },ink)
            }
            box(429f,71f,3f,6f,amber)
            repeat(37) {
                val h=(rng.nextInt(86)+t*86*(7+it%4))%86
                val p=Offset(389f+(rng.nextInt(154)+154f-h*.27f)%154,10f+h)
                drawLine(Color(0x556293bb),p,p+Offset(-3f,10f))
            }
            rim(385f,6f,166f,103f,brass,3f)
            for(x in listOf(424f,466f,508f)) box(x,7f,5f,101f,ink)
            box(375f,110f,187f,9f,Color(0xff926152))
            glow(466f,137f,170f,Color(0x445f9ee5))
            for(x in listOf(217f,609f,790f)) for(y in listOf(47f,91f)) {
                box(x,y,127f,7f,Color(0xff985c50))
                for(i in 0..4) bottle(x+14+i*24,y-9,listOf(0xffac5966,0xff578788,0xff97739a,0xffb38355).map { Color(it) }.random(rng))
            }
            // Woven runner in the open aisle.
            box(339f,278f,192f,335f,Color(0xff652b41))
            for(inset in listOf(5f,13f)) rim(339+inset,278+inset,192-2*inset,335-2*inset,Color(0xffb07159))
            for(i in 0..11) for(x in listOf(365f,513f)) {
                val p=Offset(x,302f+i*26)
                rotate(45f,p) { drawRect(brass,p-Offset(4f,4f),Size(8f,8f)) }
            }
            for(y in listOf(343f,445f,547f)) rotate(45f,Offset(439f,y)) {
                rim(407f,y-32,64f,64f,Color(0x778e5556),3f)
                rim(419f,y-20,40f,40f,Color(0x888e5556),2f)
            }
            fun furniture(r:Rect) {
                drawRoundRect(Color(0x880e0912),r.topLeft+Offset(-6f,7f),Size(r.width+12f,r.height+3f),CornerRadius(8f))
                drawRect(Color(0xff452331),r.topLeft,r.size)
                val h=(r.height-10)/4
                repeat(4) { i -> box(r.left,r.top+i*h,r.width,h-1,if(i%2==0) Color(0xff815048) else Color(0xff754442)) }
                rim(r.left,r.top,r.width,r.height-10,Color(0xffad7055))
                for(x in listOf(r.left+6,r.right-6)) for(y in listOf(r.top+5,r.bottom-15)) drawCircle(brass,2f,Offset(x,y))
            }
            InnFloor.benches.forEach { r ->
                furniture(r)
                candle(r.center.x,r.center.y)
                bottle(r.left+26,r.center.y,Color(0xff965371))
                bottle(r.right-26,r.center.y+10,Color(0xff6b9583))
            }
            furniture(InnFloor.table)
            furniture(InnFloor.counter)
            candle(462f,218f)
            candle(845f,210f)
            bottle(820f,273f,Color(0xff86b8ba))
            bottle(859f,260f,Color(0xffc87689))
            // Map, purse and stable tag.
            rotate(-9f,InnSpot.MAP.point) {
                box(350f,211f,69f,41f,Color(0xffe4b989))
                for(x in listOf(347f,415f)) box(x,208f,7f,47f,Color(0xffb68965))
                drawPath(Path().apply { moveTo(364f,211f);lineTo(388f,229f);lineTo(380f,251f) },Color(0xff527481),style=Stroke(4f))
                drawLine(Color(0xff922c42),Offset(394f,226f),Offset(402f,235f),2f)
                drawLine(Color(0xff922c42),Offset(402f,226f),Offset(394f,235f),2f)
            }
            drawCircle(Color(0xff402031),17f,Offset(531f,228f))
            box(523f,207f,16f,7f,ink)
            box(522f,214f,18f,3f,brass)
            for(i in 0..4) drawCircle(amber,4f,Offset(509f+i*9,245f-i%2*6))
            rotate(17f,InnSpot.TAG.point) {
                box(797f,372f,22f,37f,Color(0xffeaba79))
                drawCircle(ink,3f,Offset(808f,378f))
                for(i in 0..2) box(802f+i*5,387f,2f,12f,ink)
            }
            // Hearth.
            box(28f,122f,142f,135f,Color(0xff56404b))
            box(47f,142f,104f,98f,ink)
            for(i in 0..4) rim(28f+i*28,120f,28f,21f,ink,2f)
            glow(101f,222f,158f+12*sin(phase*9),Color(0xaaff762c))
            for(i in 0..6) {
                val x=59f+i*12
                drawPath(Path().apply {
                    moveTo(x-10,231f); quadraticTo(x-12,213f,x+6+4*sin(phase*5+i),175f+rng.nextInt(31)+11*sin(phase*(7+i%3)+i*3))
                    lineTo(x+13,231f);close()
                },if(i%2==0) Color(0xffe76538) else amber)
            }
            repeat(12) { i ->
                val rise = (t*4+i*.08333f)%1f
                drawCircle(amber.copy(alpha=1-rise),1.8f,Offset(62f+i*7+6*sin(phase*3+i),221f-82*rise))
            }
            rim(10f,10f,940f,620f,ink,20f)
            rim(19f,19f,922f,602f,Color(0xff935e52))
        }
    }
}
