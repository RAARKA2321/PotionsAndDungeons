package com.example.potionsanddungeons

data class BoardLayout(
    val name: String,
    val size: Int,
    val tiles: Set<Cell>,
    val starts: List<Cell>,
    val bossStarts: List<Cell>,
    val potions: Set<Cell> = emptySet(),
    val doors: Set<Cell> = emptySet()
) {
    constructor(
        name: String, size: Int, tiles: Set<Cell>, starts: List<Cell>, bossStart: Cell,
        potions: Set<Cell> = emptySet(), doors: Set<Cell> = emptySet()
    ) : this(name, size, tiles, starts, listOf(bossStart), potions, doors)

    val bossStart: Cell get() = bossStarts.first()

    init {
        require(name.isNotBlank() && name.length <= MAX_NAME)
        require(size in SIZES)
        require(tiles.size >= MIN_TILES && tiles.all { it.inBounds(size) })
        require(bossStarts.isNotEmpty() && bossStarts.distinct().size == bossStarts.size && bossStarts.all { it in tiles })
        require(boardDistances(bossStart, tiles, size).size == tiles.size)
        require(starts.size in 4..MAX_PLAYERS && starts.all { it in tiles && it !in bossStarts })
        require(doors.all { it in tiles && it !in starts && it !in bossStarts })
        require(tiles.size - doors.size >= MIN_TILES)
        require(potions.all { it in tiles && it !in doors })
    }

    companion object {
        internal val SIZES = listOf(BOARD_SIZE, 7, 10)
        const val MIN_TILES = 5
        const val MAX_NAME = 40
        const val MAX_LAYOUTS = 12
    }
}

internal fun completePlayerStarts(size: Int, available: List<Cell>, assigned: List<Cell?>): List<Cell> {
    val used = assigned.filterNotNull().toMutableSet()
    return boardPlayerStarts(size).mapIndexed { index, preferred ->
        assigned.getOrNull(index) ?: available.filterNot { it in used }.ifEmpty { available }
            .minBy { kotlin.math.abs(it.row - preferred.row) + kotlin.math.abs(it.col - preferred.col) }
            .also { used.add(it) }
    }
}

internal fun boardDistances(
    start: Cell, tiles: Set<Cell>, size: Int, diagonal: Boolean = false
): Map<Cell, Int> {
    if (start !in tiles) return emptyMap()
    val distances = mutableMapOf(start to 0)
    val frontier = ArrayDeque(listOf(start))
    while (frontier.isNotEmpty()) {
        val cell = frontier.removeFirst()
        val steps = distances.getValue(cell) + 1
        val adjacent = if (diagonal) cell.neighbors8(size).filter { next ->
            Cell(cell.row, next.col) in tiles || Cell(next.row, cell.col) in tiles
        } else cell.neighbors4(size)
        adjacent.forEach { next ->
            if (next in tiles && distances.putIfAbsent(next, steps) == null) frontier.addLast(next)
        }
    }
    return distances
}
