package com.uvg.gamepad.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.hypot
import kotlin.math.min

/** Biểu tượng nút nổi: vòng tròn tối với hình tay cầm; viền đổi màu theo trạng thái. */
class BubbleView(context: Context) : View(context) {
    /** 0 = tắt, 1 = đã bật, chờ Android nhận thiết bị, 2 = sẵn sàng. */
    var status: Int = 0
        set(v) { field = v; invalidate() }

    var onTap: (() -> Unit)? = null
    var onDrag: ((dx: Float, dy: Float) -> Unit)? = null
    var onDragEnd: (() -> Unit)? = null

    private val d = resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop * 1.5f
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f * d }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f * d
        strokeCap = Paint.Cap.ROUND
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val body = RectF()
    private var pressedNow = false
    private var dragging = false
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f

    override fun onDraw(c: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - 2f * d
        val color = when (status) { 2 -> Palette.accent; 1 -> Palette.warn; else -> Palette.off }
        bg.color = Palette.withAlpha(Palette.fill, if (pressedNow) 0.96f else 0.80f)
        c.drawCircle(cx, cy, r, bg)
        ring.color = Palette.withAlpha(color, 0.95f)
        c.drawCircle(cx, cy, r, ring)
        glyph.color = Palette.withAlpha(Palette.label, 0.92f)
        val bw = r * 1.15f
        val bh = r * 0.72f
        body.set(cx - bw / 2, cy - bh / 2, cx + bw / 2, cy + bh / 2)
        c.drawRoundRect(body, bh * 0.45f, bh * 0.45f, glyph)
        val px = cx - bw * 0.24f
        val s = bh * 0.17f
        c.drawLine(px - s, cy, px + s, cy, glyph)
        c.drawLine(px, cy - s, px, cy + s, glyph)
        dot.color = glyph.color
        c.drawCircle(cx + bw * 0.14f, cy - bh * 0.06f, 1.7f * d, dot)
        c.drawCircle(cx + bw * 0.27f, cy + bh * 0.08f, 1.7f * d, dot)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX; downY = e.rawY; lastX = e.rawX; lastY = e.rawY
                dragging = false
                pressedNow = true
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && hypot(e.rawX - downX, e.rawY - downY) > slop) dragging = true
                if (dragging) onDrag?.invoke(e.rawX - lastX, e.rawY - lastY)
                lastX = e.rawX; lastY = e.rawY
            }
            MotionEvent.ACTION_UP -> {
                pressedNow = false
                invalidate()
                if (dragging) onDragEnd?.invoke() else onTap?.invoke()
                dragging = false
            }
            MotionEvent.ACTION_CANCEL -> {
                pressedNow = false
                invalidate()
                if (dragging) onDragEnd?.invoke()
                dragging = false
            }
        }
        return true
    }
}
