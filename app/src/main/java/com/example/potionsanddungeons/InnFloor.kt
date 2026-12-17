package com.example.potionsanddungeons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.ceil

internal enum class InnSpot(val point: Offset, val title: String, val text: String) {
    MAP(Offset(384f,236f), "Развернуть карту", "Вместо номера дома нарисована глухая стена. Бумага протёрта насквозь на сгибе вдоль переулка."),
    PURSE(Offset(530f,242f), "Проверить золото", "Королевская чеканка. Такой монетой можно откупиться от дозорного на мосту."),
    TAG(Offset(808f,392f), "Перевернуть бирку", "До моста заказаны три лошади. Обратно — только две. Вальтер прячет бирку. «Я медленно езжу. Не хочу вас задерживать»."),
    VIVIEN(Offset(278f,315f), "Поговорить с Вивьен", "«Феликс, ты слышал? Вейн подписывал каждый флакон. Найдёшь хоть один с его почерком — сразу неси мне»."),
    WALTER(Offset(648f,232f), "Поговорить с Вальтером", "«У причала нас уже ждут. Ну что, договорились?»"),
    WINDOW(Offset(468f,126f), "Посмотреть в окно", "За рекой темнеют крыши столицы. Среди пустых окон на миг загорается огонёк.")
}

internal object InnFloor : WalkFloor() {
    val table = Rect(324f,188f,594f,269f)
    val counter = Rect(774f,170f,891f,440f)
    val benches = listOf(Rect(104f,434f,264f,503f), Rect(571f,505f,742f,568f))
    val obstacles = listOf(table, counter, Rect(28f,130f,170f,257f),
        Rect(253f,289f,303f,336f), Rect(624f,208f,672f,254f)) + benches
    private val blocked = obstacles.map { it.inflate(15f) }
    override fun allowed(p: Offset) = p.x in 42f..916f && p.y in 145f..607f && blocked.none { it.contains(p) }
    fun nearest(p: Offset) = InnSpot.entries.minByOrNull { (it.point-p).getDistanceSquared() }
        ?.takeIf { (it.point-p).getDistance() <= 104f }

}

internal abstract class WalkFloor {
    abstract fun allowed(p: Offset): Boolean

    fun move(start: Offset, direction: Offset, distance: Float): Offset {
        if (direction == Offset.Zero || distance <= 0f) return start
        val steps = ceil(distance/6f).toInt()
        val delta = direction / direction.getDistance() * (distance / steps)
        var p = start
        repeat(steps) {
            val x = p.copy(x = p.x + delta.x)
            if (allowed(x)) p = x
            val y = p.copy(y = p.y + delta.y)
            if (allowed(y)) p = y
        }
        return p
    }
}
