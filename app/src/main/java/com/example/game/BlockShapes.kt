package com.example.game

import com.example.ui.theme.BlockPalette
import kotlin.random.Random

data class CellOffset(val row: Int, val col: Int)

data class BlockPiece(
    val id: Long,
    val cells: List<CellOffset>,
    val colorIndex: Int, // 1..6
) {
    val rows: Int = (cells.maxOfOrNull { it.row } ?: 0) + 1
    val cols: Int = (cells.maxOfOrNull { it.col } ?: 0) + 1
}

object BlockShapes {
    private val patterns: List<String> = listOf(
        "X",
        "XX",
        "X/X",
        "XXX",
        "X/X/X",
        "XX/XX",
        "XXX/XXX/XXX",
        "X./XX",
        "XX/X.",
        "XX/.X",
        ".X/XX",
        "XXXX",
        "X/X/X/X",
        "X../X../XXX",
        "XXX/X../X..",
        "XXX/.X.",
    )

    private var nextId = 1L

    private fun parse(pattern: String): List<CellOffset> {
        val offsets = mutableListOf<CellOffset>()
        pattern.split("/").forEachIndexed { r, rowStr ->
            rowStr.forEachIndexed { c, ch ->
                if (ch == 'X') offsets.add(CellOffset(r, c))
            }
        }
        return offsets
    }

    private val parsedShapes: List<List<CellOffset>> = patterns.map(::parse)

    fun randomPiece(random: Random = Random.Default): BlockPiece {
        val shape = parsedShapes[random.nextInt(parsedShapes.size)]
        val colorIndex = random.nextInt(BlockPalette.size) + 1
        return BlockPiece(
            id = nextId++,
            cells = shape,
            colorIndex = colorIndex,
        )
    }
}
