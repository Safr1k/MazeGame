package com.example.mazegame.game

import kotlin.random.Random

/**
 * Генератор лабиринта алгоритмом DFS с возвратом (recursive backtracker).
 * Гарантирует, что лабиринт имеет решение.
 */
object MazeGenerator {

    /**
     * @param cols количество столбцов
     * @param rows количество строк
     * @return готовый лабиринт
     */
    fun generate(cols: Int, rows: Int): Maze {
        // 1. Создаём сетку, где у каждой ячейки все 4 стены на месте
        val grid = Array(rows) { Array(cols) { Cell() } }

        // 2. Стек для обхода в глубину
        val stack = ArrayDeque<Pair<Int, Int>>()

        // 3. Начинаем с левого верхнего угла
        val startR = 0
        val startC = 0
        grid[startR][startC].visited = true
        stack.addLast(startR to startC)

        // 4. Пока есть куда идти — ломаем стены
        while (stack.isNotEmpty()) {
            val (r, c) = stack.last()
            val neighbors = getUnvisitedNeighbors(grid, r, c, rows, cols)

            if (neighbors.isEmpty()) {
                // Тупик — возвращаемся назад
                stack.removeLast()
            } else {
                // Выбираем случайного непосещённого соседа
                val (nr, nc) = neighbors[Random.nextInt(neighbors.size)]
                removeWallBetween(grid, r, c, nr, nc)
                grid[nr][nc].visited = true
                stack.addLast(nr to nc)
            }
        }

        // 5. Возвращаем готовый лабиринт
        return Maze(
            grid = grid,
            rows = rows,
            cols = cols,
            finishRow = rows - 1,
            finishCol = cols - 1
        )
    }

    /**
     * Возвращает список непосещённых соседей ячейки (r, c).
     */
    private fun getUnvisitedNeighbors(
        grid: Array<Array<Cell>>,
        r: Int, c: Int,
        rows: Int, cols: Int
    ): List<Pair<Int, Int>> {
        val list = mutableListOf<Pair<Int, Int>>()
        if (r > 0 && !grid[r - 1][c].visited) list.add((r - 1) to c)         // вверх
        if (r < rows - 1 && !grid[r + 1][c].visited) list.add((r + 1) to c)   // вниз
        if (c > 0 && !grid[r][c - 1].visited) list.add(r to (c - 1))          // влево
        if (c < cols - 1 && !grid[r][c + 1].visited) list.add(r to (c + 1))   // вправо
        return list
    }

    /**
     * Убирает стену между двумя соседними ячейками.
     */
    private fun removeWallBetween(
        grid: Array<Array<Cell>>,
        r1: Int, c1: Int,
        r2: Int, c2: Int
    ) {
        when {
            r2 == r1 - 1 -> { grid[r1][c1].topWall = false;    grid[r2][c2].bottomWall = false }
            r2 == r1 + 1 -> { grid[r1][c1].bottomWall = false; grid[r2][c2].topWall = false }
            c2 == c1 - 1 -> { grid[r1][c1].leftWall = false;   grid[r2][c2].rightWall = false }
            c2 == c1 + 1 -> { grid[r1][c1].rightWall = false;  grid[r2][c2].leftWall = false }
        }
    }
}