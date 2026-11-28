package com.arrowescape.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class PuzzleBoardView(context: Context) : View(context) {
    interface Listener { fun onWrongMove(); fun onPuzzleSolved() }
    var listener: Listener? = null
    private val arrows = mutableListOf<Arrow>()
    private var boardSize = 5
    private var busy = false
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF101B2B.toInt() }
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B2C42.toInt() }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x5561D8F5; style = Paint.Style.STROKE; strokeWidth = 18f; strokeCap = Paint.Cap.ROUND }
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF61D8F5.toInt(); style = Paint.Style.STROKE; strokeWidth = 8f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }

    fun setPuzzle(data: List<Arrow>, size: Int) { arrows.clear(); arrows.addAll(data); boardSize = size; busy = false; invalidate() }
    fun remaining() = arrows.size

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = min(width.toFloat(), height.toFloat())
        if (side <= 0f) return
        val left = (width - side) / 2f; val top = (height - side) / 2f; val cell = side / boardSize
        canvas.drawRoundRect(RectF(left, top, left + side, top + side), 24f, 24f, bg)
        for (y in 0 until boardSize) for (x in 0 until boardSize) {
            canvas.drawRoundRect(RectF(left + x * cell + 4, top + y * cell + 4, left + (x + 1) * cell - 4, top + (y + 1) * cell - 4), 13f, 13f, cellPaint)
        }
        arrows.forEach { a ->
            val cx = left + (a.x + .5f) * cell; val cy = top + (a.y + .5f) * cell
            val (dx, dy) = when (a.direction) { Direction.UP -> 0f to -1f; Direction.DOWN -> 0f to 1f; Direction.LEFT -> -1f to 0f; Direction.RIGHT -> 1f to 0f }
            val len = cell * .29f; val sx = cx - dx * len * .65f; val sy = cy - dy * len * .65f; val ex = cx + dx * len * .65f; val ey = cy + dy * len * .65f
            canvas.drawLine(sx, sy, ex, ey, glow); canvas.drawLine(sx, sy, ex, ey, arrowPaint)
            val backX = ex - dx * len * .45f; val backY = ey - dy * len * .45f; val px = -dy * len * .30f; val py = dx * len * .30f
            val head = Path().apply { moveTo(ex, ey); lineTo(backX + px, backY + py); moveTo(ex, ey); lineTo(backX - px, backY - py) }
            canvas.drawPath(head, arrowPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP || busy) return true
        val side = min(width.toFloat(), height.toFloat()); if (side <= 0f) return true
        val left = (width - side) / 2f; val top = (height - side) / 2f; val cell = side / boardSize
        val x = ((event.x - left) / cell).toInt(); val y = ((event.y - top) / cell).toInt()
        val arrow = arrows.firstOrNull { it.x == x && it.y == y } ?: return true
        if (pathClear(arrow)) {
            busy = true
            postDelayed({ arrows.remove(arrow); busy = false; invalidate(); if (arrows.isEmpty()) listener?.onPuzzleSolved() }, 120)
        } else listener?.onWrongMove()
        return true
    }

    private fun pathClear(a: Arrow): Boolean {
        val (dx, dy) = when (a.direction) { Direction.UP -> 0 to -1; Direction.DOWN -> 0 to 1; Direction.LEFT -> -1 to 0; Direction.RIGHT -> 1 to 0 }
        var x = a.x + dx; var y = a.y + dy
        while (x in 0 until boardSize && y in 0 until boardSize) { if (arrows.any { it.x == x && it.y == y }) return false; x += dx; y += dy }
        return true
    }

    fun removeOneValid(): Boolean {
        val arrow = arrows.firstOrNull { pathClear(it) } ?: return false
        arrows.remove(arrow); invalidate(); if (arrows.isEmpty()) listener?.onPuzzleSolved(); return true
    }
}
