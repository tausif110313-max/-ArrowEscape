package com.arrowescape.game

import kotlin.random.Random

enum class Direction { UP, DOWN, LEFT, RIGHT }

data class Arrow(val x: Int, val y: Int, val direction: Direction, val id: Int)

object PuzzleGenerator {
    private fun step(d: Direction): Pair<Int, Int> = when (d) {
        Direction.UP -> 0 to -1
        Direction.DOWN -> 0 to 1
        Direction.LEFT -> -1 to 0
        Direction.RIGHT -> 1 to 0
    }

    fun generate(size: Int, seed: Int): List<Arrow> {
        val rng = Random(seed)
        val result = mutableListOf<Arrow>()
        val occupied = mutableSetOf<Pair<Int, Int>>()
        var id = 0
        repeat(size * size) {
            val candidates = mutableListOf<Arrow>()
            for (y in 0 until size) for (x in 0 until size) {
                if (x to y in occupied) continue
                for (d in Direction.values()) {
                    val (dx, dy) = step(d)
                    var px = x + dx
                    var py = y + dy
                    var clear = true
                    while (px in 0 until size && py in 0 until size) {
                        if (px to py in occupied) { clear = false; break }
                        px += dx; py += dy
                    }
                    if (clear) candidates.add(Arrow(x, y, d, id))
                }
            }
            if (candidates.isEmpty()) return@repeat
            val chosen = candidates[rng.nextInt(candidates.size)]
            result.add(chosen)
            occupied.add(chosen.x to chosen.y)
            id++
        }
        if (result.size < size * size / 2) {
            result.clear()
            id = 0
            for (y in 0 until size) for (x in 0 until size) {
                val d = when {
                    x == 0 -> Direction.LEFT
                    x == size - 1 -> Direction.RIGHT
                    y == 0 -> Direction.UP
                    else -> Direction.DOWN
                }
                result.add(Arrow(x, y, d, id++))
            }
        }
        return result
    }
}
