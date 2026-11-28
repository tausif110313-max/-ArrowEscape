package com.arrowescape.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.animation.ValueAnimator
import android.view.animation.DecelerateInterpolator
import kotlin.math.min

class PuzzleBoardView(context: Context) : View(context) {
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF101B2B.toInt() }
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF17263A.toInt() }
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF61D8F5.toInt(); style = Paint.Style.STROKE; strokeWidth = 8f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x4461D8F5; style = Paint.Style.STROKE; strokeWidth = 18f; strokeCap = Paint.Cap.ROUND }
    private val arrows = mutableListOf<Arrow>()
    private var size = 5
    private var onWin: (() -> Unit)? = null
    private var animating = false
    private val radius = 13f

    fun setPuzzle(data: List<Arrow>, boardSize: Int, win: () -> Unit) {
        arrows.clear()
        arrows.addAll(data)
        size = boardSize
        onWin = win
        invalidate()
    }

    fun remaining() = arrows.size

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = min(width.toFloat(), height.toFloat())
        val left = (width - side) / 2f
        val top = (height - side) / 2f
        val cell = side / size
        canvas.drawRoundRect(RectF(left, top, left + side, top + side), 24f, 24f, bg)
        for (y in 0 until size) for (x in 0 until size) {
            val r = RectF(left + x * cell + 4, top + y * cell + 4,
                left + (x + 1) * cell - 4, top + (y + 1) * cell - 4)
            canvas.drawRoundRect(r, radius, radius, cellPaint)
        }
        arrows.forEach { a ->
            val cx = left + (a.x + .5f) * cell
            val cy = top + (a.y + .5f) * cell
            val len = cell * .27f
            val (dx, dy) = when (a.direction) {
                Direction.UP -> 0f to -1f
                Direction.DOWN -> 0f to 1f
                Direction.LEFT -> -1f to 0f
                Direction.RIGHT -> 1f to 0f
            }
            val sx = cx - dx * len * .65f
            val sy = cy - dy * len * .65f
            val ex = cx + dx * len * .65f
            val ey = cy + dy * len * .65f
            canvas.drawLine(sx, sy, ex, ey, glowPaint)
            canvas.drawLine(sx, sy, ex, ey, arrowPaint)
            val head = Path().apply {
                moveTo(ex, ey)
                val backX = ex - dx * len * .45f
                val backY = ey - dy * len * .45f
                val perpX = -dy * len * .30f
                val perpY = dx * len * .30f
                lineTo(backX + perpX, backY + perpY)
                moveTo(ex, ey)
                lineTo(backX - perpX, backY - perpY)
            }
            canvas.drawPath(head, arrowPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP || animating) return true
        val side = min(width.toFloat(), height.toFloat())
        val left = (width - side) / 2f
        val top = (height - side) / 2f
        val cell = side / size
        val x = ((event.x - left) / cell).toInt()
        val y = ((event.y - top) / cell).toInt()
        val arrow = arrows.firstOrNull { it.x == x && it.y == y } ?: return true
        if (pathClear(arrow)) {
            animating = true
            val animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 180
                interpolator = DecelerateInterpolator()
                addUpdateListener { invalidate() }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        arrows.remove(arrow)
                        animating = false
                        invalidate()
                        if (arrows.isEmpty()) onWin?.invoke()
                    }
                })
            }
            animator.start()
        } else {
            (context as? ArrowEscapeActivity)?.let { it.runOnUiThread { it.javaClass.getDeclaredMethod("onWrongMove").apply { isAccessible = true }.invoke(it) } }
        }
        return true
    }

    private fun pathClear(a: Arrow): Boolean {
        val (dx, dy) = when (a.direction) {
            Direction.UP -> 0 to -1
            Direction.DOWN -> 0 to 1
            Direction.LEFT -> -1 to 0
            Direction.RIGHT -> 1 to 0
        }
        var x = a.x + dx
        var y = a.y + dy
        while (x in 0 until size && y in 0 until size) {
            if (arrows.any { it.x == x && it.y == y }) return false
            x += dx; y += dy
        }
        return true
    }

    fun removeOneValid(): Boolean {
        val arrow = arrows.firstOrNull { pathClear(it) } ?: return false
        arrows.remove(arrow)
        invalidate()
        if (arrows.isEmpty()) onWin?.invoke()
        return true
    }
}
