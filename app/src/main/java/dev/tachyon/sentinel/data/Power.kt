package dev.tachyon.sentinel.data

/** How many of the PWR bar's ten cells are lit; any charge above a step lights the next cell. */
fun litCells(level: Int) = ((level + 9) / 10).coerceIn(0, 10)
