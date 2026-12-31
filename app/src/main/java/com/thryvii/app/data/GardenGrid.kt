package com.thryvii.app.data

import com.thryvii.app.data.model.PlacedItem

/** One square of the garden, counted from the grid's top left corner. */
data class GardenCell(val col: Int, val row: Int)

/**
 * The squares items can stand on. They match the grid drawn in main_background_edit.
 *
 * Sizes are in art units, where the background picture is 1000 wide and 750 high.
 */
object GardenGrid {
    const val ART_WIDTH = 1000f
    const val ART_HEIGHT = 750f
    const val CELL_SIZE = 63.2f
    private const val LEFT = 57.7f
    private const val TOP = 58.7f

    fun left(cell: GardenCell): Float = LEFT + cell.col * CELL_SIZE
    fun top(cell: GardenCell): Float = TOP + cell.row * CELL_SIZE

    // Leaves out squares covered by the painted sprout, sign, shovel and watering can, and ones
    // hidden behind the buttons on a phone screen.
    private val columnsByRow: Map<Int, List<Int>> = mapOf(
        4 to listOf(2, 3, 6, 7, 8, 9, 10),
        5 to listOf(2, 8, 9, 10),
        6 to listOf(2, 3, 5, 6, 8, 9, 10),
        7 to listOf(2, 3, 4, 9, 10)
    )

    val cells: List<GardenCell> =
        columnsByRow.flatMap { (row, columns) -> columns.map { GardenCell(it, row) } }

    private val soil: Set<GardenCell> = setOf(
        GardenCell(2, 5),
        GardenCell(2, 6), GardenCell(3, 6), GardenCell(5, 6),
        GardenCell(2, 7), GardenCell(3, 7), GardenCell(4, 7)
    )

    fun freeCells(placed: List<PlacedItem>): List<GardenCell> {
        val taken = placed.mapNotNull { it.cell }.toSet()
        return cells.filter { it !in taken }
    }

    /** Where a new item goes: soil first for plants, grass first for decorations. Null if full. */
    fun cellFor(itemKey: String, placed: List<PlacedItem>): GardenCell? {
        val free = freeCells(placed)
        val wantsSoil = itemKey.startsWith("plant_")
        return free.firstOrNull { (it in soil) == wantsSoil } ?: free.firstOrNull()
    }

    /** Gives a square to items saved before the garden had positions. */
    fun withCells(placed: List<PlacedItem>): List<PlacedItem> {
        if (placed.all { it.cell != null }) return placed
        val result = placed.toMutableList()
        result.forEachIndexed { index, item ->
            if (item.cell == null) {
                cellFor(item.key, result)?.let { result[index] = item.copy(col = it.col, row = it.row) }
            }
        }
        return result
    }
}
