package com.arrowescape.game

import kotlin.random.Random

enum class Direction { UP, DOWN, LEFT, RIGHT }
data class Arrow(val x: Int, val y: Int, val direction: Direction, val id: Int)

object PuzzleGenerator {
    // Each row points toward one edge, so every generated puzzle has a valid removal order.
    fun generate(size: Int, seed: Int): List<Arrow> {
        val random = Random(seed)
        var id = 0
        return (0 until size).flatMap { y ->
            val direction = if (random.nextBoolean()) Direction.LEFT else Direction.RIGHT
            (0 until size).map { x -> Arrow(x, y, direction, id++) }
        }
    }
}
