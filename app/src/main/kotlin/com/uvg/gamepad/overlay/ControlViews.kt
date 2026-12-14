package com.uvg.gamepad.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import com.uvg.core.hid.Hat
import com.uvg.core.layout.ControlGroup
import com.uvg.core.layout.ControlKind
import com.uvg.core.layout.ControlType
import com.uvg.core.layout.DpadMath
import com.uvg.core.layout.GamepadModel
import com.uvg.core.layout.StickMath
import kotlin.math.min

/**
 * Khung chung cho mọi điều khiển: vẽ tối giản, hiệu ứng nhấn đàn hồi + viền sáng tiếp xúc,
 * và đảm bảo luôn nhả nút khi cửa sổ bị gỡ/ẩn hoặc cử chỉ bị huỷ.
 */
abstract class ControlView(
    context: Context,
    val type: ControlType,
    protected val model: GamepadModel,
    protected val cfg: ViewConfig,
) : View(context) {
    protected val density: Float = resources.displayMetrics.density

    /** Độ đục thực tế (0..1) do hồ sơ quyết định. */
    var strength: Float = 0.8f
        set(v) { field = v; invalidate() }

    /** Trong trình chỉnh sửa: nút đang ẩn được vẽ mờ để vẫn chọn lại được. */
    var ghost: Boolean = false
        set(v) { field = v; invalidate() }

    /** Trình chỉnh sửa tắt tương tác để tự xử lý cử chỉ. */
    var interactive: Boolean = true

    protected var pressedVisual: Boolean = false
        private set

    protected val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    protected val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
    }
    protected val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.8f * density
    }
    protected val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    protected fun alpha01(): Float = strength * (if (ghost) 0.35f else 1f)
    protected fun inset(): Float = 3.5f * density

    protected fun showPressed(p: Boolean) {
        if (pressedVisual == p) return
        pressedVisual = p
        if (cfg.animations) {
            val s = if (p) 0.90f else 1f
            animate().scaleX(s).scaleY(s).setDuration(if (p) 45L else 150L)
                .setInterpolator(if (p) DecelerateInterpolator() else OvershootInterpolator(1.35f)).start()
        } else {
            scaleX = 1f
            scaleY = 1f
        }
        invalidate()
    }

    protected fun tick() {
        if (cfg.haptics) Haptics.tick()
    }

    protected fun applyBasePaints() {
        val a = alpha01()
        fillPaint.color = Palette.withAlpha(if (pressedVisual) Palette.fillPressed else Palette.fill, a * (if (pressedVisual) 0.95f else 0.70f))
        strokePaint.color = Palette.withAlpha(if (pressedVisual) Palette.strokePressed else Palette.stroke, a * (if (pressedVisual) 1f else 0.85f))
        glowPaint.color = Palette.withAlpha(Palette.accent, a * 0.32f)
    }

    protected fun drawCenteredText(c: Canvas, text: String, cx: Float, cy: Float, size: Float, color: Int) {
        textPaint.textSize = size
        textPaint.color = color
        val fm = textPaint.fontMetrics
        c.drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    final override fun onTouchEvent(event: MotionEvent): Boolean =
        if (interactive) handleTouch(event) else false

    protected abstract fun handleTouch(e: MotionEvent): Boolean

    /** Nhả mọi thứ điều khiển này đang giữ. An toàn khi gọi nhiều lần. */
    abstract fun release()

    override fun onDetachedFromWindow() {
        release()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility != VISIBLE) release()
    }
}

class ButtonView(context: Context, type: ControlType, model: GamepadModel, cfg: ViewConfig) :
    ControlView(context, type, model, cfg) {
    private val rect = RectF()
    private var down = false

    override fun onDraw(c: Canvas) {
        applyBasePaints()
        val i = inset()
        rect.set(i, i, width - i, height - i)
        val cx = width / 2f
        val cy = height / 2f
        val a = alpha01()
        val labelColor = Palette.withAlpha(Palette.label, a * 0.95f)
        when (type.group) {
            ControlGroup.FACE -> {
                val r = min(rect.width(), rect.height()) / 2f
                if (pressedVisual) c.drawCircle(cx, cy, r, glowPaint)
                c.drawCircle(cx, cy, r, fillPaint)
                c.drawCircle(cx, cy, r, strokePaint)
                if (cfg.showLabels) {
                    val tint = when (type) {
                        ControlType.A -> Palette.faceA
                        ControlType.B -> Palette.faceB
                        ControlType.X -> Palette.faceX
                        else -> Palette.faceY
                    }
                    drawCenteredText(c, type.label, cx, cy, r * 0.95f, Palette.withAlpha(tint, a))
                }
            }
            ControlGroup.SYSTEM -> if (type == ControlType.HOME) {
                val r = min(rect.width(), rect.height()) / 2f
                if (pressedVisual) c.drawCircle(cx, cy, r, glowPaint)
                c.drawCircle(cx, cy, r, fillPaint)
                c.drawCircle(cx, cy, r, strokePaint)
                c.drawCircle(cx, cy, r * 0.42f, strokePaint)
            } else {
                val rad = rect.height() / 2f
                if (pressedVisual) c.drawRoundRect(rect, rad, rad, glowPaint)
                c.drawRoundRect(rect, rad, rad, fillPaint)
                c.drawRoundRect(rect, rad, rad, strokePaint)
                if (cfg.showLabels) drawCenteredText(c, type.label, cx, cy, rect.height() * 0.42f, labelColor)
            }
            else -> {
                val rad = rect.height() * 0.34f
                if (pressedVisual) c.drawRoundRect(rect, rad, rad, glowPaint)
                c.drawRoundRect(rect, rad, rad, fillPaint)
                c.drawRoundRect(rect, rad, rad, strokePaint)
                if (cfg.showLabels) drawCenteredText(c, type.label, cx, cy, rect.height() * 0.44f, labelColor)
            }
        }
    }

    override fun handleTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> press()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> release()
        }
        return true
    }

    private fun press() {
        if (down) return
        down = true
        showPressed(true)
        model.setControl(type, true)
        tick()
    }

    override fun release() {
        if (!down) return
        down = false
        showPressed(false)
        model.setControl(type, false)
    }
}

class StickView(context: Context, type: ControlType, model: GamepadModel, cfg: ViewConfig) :
    ControlView(context, type, model, cfg) {
    private var pointerId = -1
    private var thumbX = 0f
    private var thumbY = 0f
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }

    private fun baseRadius() = min(width, height) / 2f - inset()
    private fun travel() = baseRadius() * 0.62f

    override fun onDraw(c: Canvas) {
        applyBasePaints()
        val cx = width / 2f
        val cy = height / 2f
        val r = baseRadius()
        val a = alpha01()
        if (pressedVisual) c.drawCircle(cx, cy, r, glowPaint)
        c.drawCircle(cx, cy, r, fillPaint)
        c.drawCircle(cx, cy, r, strokePaint)
        ringPaint.color = Palette.withAlpha(if (pressedVisual) Palette.accent else Palette.stroke, a * (if (pressedVisual) 0.45f else 0.25f))
        c.drawCircle(cx, cy, travel(), ringPaint)
        val tr = r * 0.36f
        fillPaint.color = Palette.withAlpha(if (pressedVisual) Palette.thumbActive else Palette.thumb, a * 0.95f)
        if (pressedVisual) c.drawCircle(cx + thumbX, cy + thumbY, tr, glowPaint)
        c.drawCircle(cx + thumbX, cy + thumbY, tr, fillPaint)
        c.drawCircle(cx + thumbX, cy + thumbY, tr, strokePaint)
        if (cfg.showLabels) {
            val t = if (type == ControlType.STICK_RIGHT) "R" else "L"
            drawCenteredText(c, t, cx + thumbX, cy + thumbY, tr * 0.9f, Palette.withAlpha(if (pressedVisual) Palette.accent else Palette.label, a * 0.75f))
        }
    }

    override fun handleTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pointerId = e.getPointerId(0)
                showPressed(true)
                tick()
                update(e, 0)
            }
            MotionEvent.ACTION_MOVE -> {
                val i = e.findPointerIndex(pointerId)
                if (i >= 0) update(e, i)
            }
            MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(e.actionIndex) == pointerId) release()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> release()
        }
        return true
    }

    private fun update(e: MotionEvent, index: Int) {
        val dx = e.getX(index) - width / 2f
        val dy = e.getY(index) - height / 2f
        val out = StickMath.compute(dx, dy, travel(), cfg.deadzone)
        thumbX = out.thumbX
        thumbY = out.thumbY
        model.setStick(type == ControlType.STICK_RIGHT, out.x, out.y)
        invalidate()
    }

    override fun release() {
        if (pointerId == -1 && thumbX == 0f && thumbY == 0f) return
        pointerId = -1
        thumbX = 0f
        thumbY = 0f
        showPressed(false)
        model.setStick(type == ControlType.STICK_RIGHT, 0f, 0f)
        invalidate()
    }
}

class DpadView(context: Context, type: ControlType, model: GamepadModel, cfg: ViewConfig) :
    ControlView(context, type, model, cfg) {
    private var pointerId = -1
    private var hat = Hat.NONE
    private val cross = Path()
    private val bar = Path()
    private val arrow = Path()
    private val arm = RectF()
    private val hlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val s = min(w, h) - 2 * inset()
        val cx = w / 2f
        val cy = h / 2f
        val aw = s / 3f
        val half = s / 2f
        val rad = aw * 0.28f
        cross.reset()
        bar.reset()
        cross.addRoundRect(RectF(cx - aw / 2, cy - half, cx + aw / 2, cy + half), rad, rad, Path.Direction.CW)
        bar.addRoundRect(RectF(cx - half, cy - aw / 2, cx + half, cy + aw / 2), rad, rad, Path.Direction.CW)
        cross.op(bar, Path.Op.UNION)
    }

    private fun active(dir: Char): Boolean = when (dir) {
        'U' -> hat == Hat.N || hat == Hat.NE || hat == Hat.NW
        'D' -> hat == Hat.S || hat == Hat.SE || hat == Hat.SW
        'L' -> hat == Hat.W || hat == Hat.NW || hat == Hat.SW
        else -> hat == Hat.E || hat == Hat.NE || hat == Hat.SE
    }

    override fun onDraw(c: Canvas) {
        applyBasePaints()
        val a = alpha01()
        val cx = width / 2f
        val cy = height / 2f
        val s = min(width, height) - 2 * inset()
        val aw = s / 3f
        val half = s / 2f
        if (pressedVisual) c.drawPath(cross, glowPaint)
        c.drawPath(cross, fillPaint)
        c.drawPath(cross, strokePaint)
        hlPaint.color = Palette.withAlpha(Palette.fillPressed, a * 0.95f)
        for (d in charArrayOf('U', 'D', 'L', 'R')) {
            if (!active(d)) continue
            when (d) {
                'U' -> arm.set(cx - aw / 2, cy - half, cx + aw / 2, cy - aw / 2)
                'D' -> arm.set(cx - aw / 2, cy + aw / 2, cx + aw / 2, cy + half)
                'L' -> arm.set(cx - half, cy - aw / 2, cx - aw / 2, cy + aw / 2)
                else -> arm.set(cx + aw / 2, cy - aw / 2, cx + half, cy + aw / 2)
            }
            c.save()
            c.clipRect(arm)
            c.drawPath(cross, hlPaint)
            c.restore()
            c.drawPath(cross, strokePaint)
        }
        val t = aw * 0.22f
        val off = half - aw * 0.5f
        for (d in charArrayOf('U', 'D', 'L', 'R')) {
            val px = cx + when (d) { 'L' -> -off; 'R' -> off; else -> 0f }
            val py = cy + when (d) { 'U' -> -off; 'D' -> off; else -> 0f }
            fillPaint.color = Palette.withAlpha(if (active(d)) Palette.accent else Palette.label, a * (if (active(d)) 0.95f else 0.7f))
            arrow.reset()
            when (d) {
                'U' -> { arrow.moveTo(px, py - t); arrow.lineTo(px - t, py + t * 0.7f); arrow.lineTo(px + t, py + t * 0.7f) }
                'D' -> { arrow.moveTo(px, py + t); arrow.lineTo(px - t, py - t * 0.7f); arrow.lineTo(px + t, py - t * 0.7f) }
                'L' -> { arrow.moveTo(px - t, py); arrow.lineTo(px + t * 0.7f, py - t); arrow.lineTo(px + t * 0.7f, py + t) }
                else -> { arrow.moveTo(px + t, py); arrow.lineTo(px - t * 0.7f, py - t); arrow.lineTo(px - t * 0.7f, py + t) }
            }
            arrow.close()
            c.drawPath(arrow, fillPaint)
        }
    }

    override fun handleTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pointerId = e.getPointerId(0)
                update(e, 0)
            }
            MotionEvent.ACTION_MOVE -> {
                val i = e.findPointerIndex(pointerId)
                if (i >= 0) update(e, i)
            }
            MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(e.actionIndex) == pointerId) release()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> release()
        }
        return true
    }

    private fun update(e: MotionEvent, index: Int) {
        val radius = min(width, height) / 2f - inset()
        val h = DpadMath.hat(e.getX(index) - width / 2f, e.getY(index) - height / 2f, radius)
        if (h == hat) return
        hat = h
        showPressed(h != Hat.NONE)
        if (h != Hat.NONE) tick()
        model.setHat(h)
        invalidate()
    }

    override fun release() {
        if (pointerId == -1 && hat == Hat.NONE) return
        pointerId = -1
        hat = Hat.NONE
        showPressed(false)
        model.setHat(Hat.NONE)
        invalidate()
    }
}

object ControlFactory {
    fun create(context: Context, type: ControlType, model: GamepadModel, cfg: ViewConfig): ControlView =
        when (type.kind) {
            ControlKind.STICK -> StickView(context, type, model, cfg)
            ControlKind.DPAD -> DpadView(context, type, model, cfg)
            ControlKind.BUTTON -> ButtonView(context, type, model, cfg)
        }
}
