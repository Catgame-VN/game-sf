package com.hidespace.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

/** Lưới 3x3 để vẽ hình mở khoá. Kết quả là chuỗi số ô, ví dụ "0148". */
class PatternView @JvmOverloads constructor(
    ctx: Context,
    attrs: AttributeSet? = null
) : View(ctx, attrs) {

    var onPatternComplete: ((String) -> Unit)? = null

    private val selected = mutableListOf<Int>()
    private var fingerX = -1f
    private var fingerY = -1f

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF4285F4.toInt()
        strokeWidth = 10f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private fun cellX(i: Int) = (i % 3 + 0.5f) * width / 3f
    private fun cellY(i: Int) = (i / 3 + 0.5f) * height / 3f

    fun reset() {
        selected.clear()
        fingerX = -1f
        fingerY = -1f
        invalidate()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                selected.clear()
                track(e.x, e.y)
            }
            MotionEvent.ACTION_MOVE -> track(e.x, e.y)
            MotionEvent.ACTION_UP -> {
                fingerX = -1f
                invalidate()
                if (selected.isNotEmpty()) {
                    onPatternComplete?.invoke(selected.joinToString(""))
                }
            }
            MotionEvent.ACTION_CANCEL -> reset()
        }
        return true
    }

    private fun track(x: Float, y: Float) {
        fingerX = x
        fingerY = y
        val hit = width / 3f * 0.3f
        for (i in 0..8) {
            if (!selected.contains(i) && hypot(x - cellX(i), y - cellY(i)) < hit) {
                selected.add(i)
            }
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        for (k in 1 until selected.size) {
            val a = selected[k - 1]
            val b = selected[k]
            canvas.drawLine(cellX(a), cellY(a), cellX(b), cellY(b), linePaint)
        }
        if (selected.isNotEmpty() && fingerX >= 0f) {
            val last = selected.last()
            canvas.drawLine(cellX(last), cellY(last), fingerX, fingerY, linePaint)
        }
        val unit = width / 3f
        for (i in 0..8) {
            val on = selected.contains(i)
            dotPaint.color = if (on) 0xFF4285F4.toInt() else 0xFF888888.toInt()
            canvas.drawCircle(cellX(i), cellY(i), if (on) unit * 0.12f else unit * 0.08f, dotPaint)
        }
    }
}
