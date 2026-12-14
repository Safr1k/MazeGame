package com.example.mazegame.game

/**
 * Модель готового лабиринта.
 * grid[row][col] — ячейка.
 * Старт всегда (0, 0), финиш — правый нижний угол.
 */
data class Maze(
    val grid: Array<Array<Cell>>,
    val rows: Int,
    val cols: Int,
    val startRow: Int = 0,
    val startCol: Int = 0,
    val finishRow: Int,
    val finishCol: Int
) {
    /**
     * Проверяет, есть ли стена между двумя соседними ячейками.
     * Возвращает true, если стена есть (пройти нельзя).
     */
    fun hasWallBetween(r1: Int, c1: Int, r2: Int, c2: Int): Boolean {
        // Если координаты выходят за границы — считаем стеной
        if (r1 !in 0 until rows || c1 !in 0 until cols) return true
        if (r2 !in 0 until rows || c2 !in 0 until cols) return true

        return when {
            r2 == r1 - 1 -> grid[r1][c1].topWall
            r2 == r1 + 1 -> grid[r1][c1].bottomWall
            c2 == c1 - 1 -> grid[r1][c1].leftWall
            c2 == c1 + 1 -> grid[r1][c1].rightWall
            else -> false
        }
    }
}