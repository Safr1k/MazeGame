package com.example.mazegame.game

/**
 * Одна ячейка лабиринта.
 * Каждая стена = true (есть стена), false (проход).
 * visited — нужна только для генерации, чтобы не ходить по уже пройденным.
 */
data class Cell(
    var topWall: Boolean = true,
    var rightWall: Boolean = true,
    var bottomWall: Boolean = true,
    var leftWall: Boolean = true,
    var visited: Boolean = false
)