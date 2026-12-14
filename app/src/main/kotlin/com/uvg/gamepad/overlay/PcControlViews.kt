package com.uvg.gamepad.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import com.uvg.core.hid.Hat
import com.uvg.core.hid.MouseButton
import com.uvg.core.hid.PcKey
import com.uvg.core.layout.DpadMath
import com.uvg.core.layout.PcControlConfig
import com.uvg.core.layout.PcControlKind
import com.uvg.core.layout.PcInputModel
import com.uvg.core.layout.StickMath
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Khung chung cho các điều khiển PC / Gaming tuỳ chỉnh: phím đơn, joystick WASD,
 * chuột trái/phải và bàn rê chuột với hiệu ứng nhấn đàn hồi và viền sáng tiếp xúc.
 */
abstract class PcControlView(
    context: Context,
    config: PcControlConfig,
    protected val pcModel: PcInputModel,
    protected val cfg: ViewConfig,
) : View(context) {
    protected val density: Float = resources.displayMetrics.density

    var config: PcControlConfig = config
        set(v) {
            field = v
            invalidate()
        }

    var strength: Float = 0.8f
        set(v) { field = v; invalidate() }

    var ghost: Boolean = false
        set(v) { field = v; invalidate() }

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

class PcKeyButtonView(
    context: Context,
    config: PcControlConfig,
    pcModel: PcInputModel,
    cfg: ViewConfig,
) : PcControlView(context, config, pcModel, cfg) {
    private val rect = RectF()
    private var down = false

    override fun onDraw(c: Canvas) {
        applyBasePaints()
        val i = inset()
        rect.set(i, i, width - i, height - i)
        val rad = rect.height() * 0.28f
        if (pressedVisual) c.drawRoundRect(rect, rad, rad, glowPaint)
        c.drawRoundRect(rect, rad, rad, fillPaint)
        c.drawRoundRect(rect, rad, rad, strokePaint)
        if (cfg.showLabels) {
            val a = alpha01()
            val label = config.label.ifEmpty { config.key.label }
            val textScale = if (label.length >= 4) 0.30f else if (label.length >= 2) 0.36f else 0.44f
            drawCenteredText(
                c,
                label,
                width / 2f,
                height / 2f,
                min(rect.width(), rect.height()) * textScale,
                Palette.withAlpha(Palette.accent, a * 0.95f),
            )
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
        pcModel.setKeys(config.id, setOf(config.key))
        tick()
    }

    override fun release() {
        if (!down) return
        down = false
        showPressed(false)
        pcModel.setKeys(config.id, emptySet())
    }
}

class WasdStickView(
    context: Context,
    config: PcControlConfig,
    pcModel: PcInputModel,
    cfg: ViewConfig,
) : PcControlView(context, config, pcModel, cfg) {
    private var pointerId = -1
    private var thumbX = 0f
    private var thumbY = 0f
    private var lastHat = Hat.NONE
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
            drawCenteredText(c, "WASD", cx + thumbX, cy + thumbY, tr * 0.56f, Palette.withAlpha(Palette.accent, a * 0.85f))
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
        val hat = DpadMath.hat(dx, dy, travel(), cfg.deadzone.coerceAtLeast(0.18f))
        if (hat != lastHat) {
            lastHat = hat
            pcModel.setKeys(config.id, hatToWasd(hat))
        }
        invalidate()
    }

    private fun hatToWasd(h: Hat): Set<PcKey> = when (h) {
        Hat.N -> setOf(PcKey.W)
        Hat.NE -> setOf(PcKey.W, PcKey.D)
        Hat.E -> setOf(PcKey.D)
        Hat.SE -> setOf(PcKey.S, PcKey.D)
        Hat.S -> setOf(PcKey.S)
        Hat.SW -> setOf(PcKey.S, PcKey.A)
        Hat.W -> setOf(PcKey.A)
        Hat.NW -> setOf(PcKey.W, PcKey.A)
        Hat.NONE -> emptySet()
    }

    override fun release() {
        if (pointerId == -1 && thumbX == 0f && thumbY == 0f && lastHat == Hat.NONE) return
        pointerId = -1
        thumbX = 0f
        thumbY = 0f
        lastHat = Hat.NONE
        showPressed(false)
        pcModel.setKeys(config.id, emptySet())
        invalidate()
    }
}

class MouseButtonView(
    context: Context,
    config: PcControlConfig,
    pcModel: PcInputModel,
    cfg: ViewConfig,
    private val button: MouseButton,
) : PcControlView(context, config, pcModel, cfg) {
    private val rect = RectF()
    private var down = false

    override fun onDraw(c: Canvas) {
        applyBasePaints()
        val i = inset()
        rect.set(i, i, width - i, height - i)
        val rad = rect.height() * 0.34f
        if (pressedVisual) c.drawRoundRect(rect, rad, rad, glowPaint)
        c.drawRoundRect(rect, rad, rad, fillPaint)
        c.drawRoundRect(rect, rad, rad, strokePaint)
        if (cfg.showLabels) {
            val a = alpha01()
            val label = config.label.ifEmpty { button.label }
            drawCenteredText(c, label, width / 2f, height / 2f, rect.height() * 0.40f, Palette.withAlpha(Palette.label, a * 0.95f))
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
        pcModel.setMouseButton(config.id, button, true)
        tick()
    }

    override fun release() {
        if (!down) return
        down = false
        showPressed(false)
        pcModel.setMouseButton(config.id, button, false)
    }
}

class MousePadView(
    context: Context,
    config: PcControlConfig,
    pcModel: PcInputModel,
    cfg: ViewConfig,
) : PcControlView(context, config, pcModel, cfg) {
    private val rect = RectF()
    private var pointerId = -1
    private var lastX = 0f
    private var lastY = 0f
    private var touchX = -1f
    private var touchY = -1f
    private var carryX = 0f
    private var carryY = 0f
    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val touchRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    override fun onDraw(c: Canvas) {
        applyBasePaints()
        val i = inset()
        rect.set(i, i, width - i, height - i)
        val rad = 16f * density
        if (pressedVisual) c.drawRoundRect(rect, rad, rad, glowPaint)
        c.drawRoundRect(rect, rad, rad, fillPaint)
        c.drawRoundRect(rect, rad, rad, strokePaint)

        val a = alpha01()
        val cx = width / 2f
        val cy = height / 2f
        guidePaint.color = Palette.withAlpha(if (pressedVisual) Palette.accent else Palette.stroke, a * 0.25f)
        val arm = min(rect.width(), rect.height()) * 0.12f
        c.drawLine(cx - arm, cy, cx + arm, cy, guidePaint)
        c.drawLine(cx, cy - arm, cx, cy + arm, guidePaint)

        if (pressedVisual && touchX >= 0f && touchY >= 0f) {
            touchRingPaint.color = Palette.withAlpha(Palette.accent, a * 0.22f)
            c.drawCircle(touchX, touchY, 18f * density, touchRingPaint)
            c.drawCircle(touchX, touchY, 18f * density, glowPaint)
        }

        if (cfg.showLabels) {
            drawCenteredText(
                c,
                config.label.ifEmpty { "Chuột" },
                cx,
                cy + arm + 12f * density,
                min(rect.width(), rect.height()) * 0.13f,
                Palette.withAlpha(Palette.label, a * 0.65f),
            )
        }
    }

    override fun handleTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pointerId = e.getPointerId(0)
                lastX = e.getX(0)
                lastY = e.getY(0)
                touchX = lastX
                touchY = lastY
                carryX = 0f
                carryY = 0f
                showPressed(true)
            }
            MotionEvent.ACTION_MOVE -> {
                val i = e.findPointerIndex(pointerId)
                if (i >= 0) {
                    val x = e.getX(i)
                    val y = e.getY(i)
                    touchX = x
                    touchY = y
                    val sensitivity = 1.25f / density.coerceAtLeast(1f) * 2.2f
                    carryX += (x - lastX) * sensitivity
                    carryY += (y - lastY) * sensitivity
                    lastX = x
                    lastY = y
                    val dx = carryX.roundToInt()
                    val dy = carryY.roundToInt()
                    if (dx != 0 || dy != 0) {
                        carryX -= dx
                        carryY -= dy
                        pcModel.moveMouse(dx, dy)
                    }
                    invalidate()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(e.actionIndex) == pointerId) release()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> release()
        }
        return true
    }

    override fun release() {
        if (pointerId == -1) return
        pointerId = -1
        touchX = -1f
        touchY = -1f
        carryX = 0f
        carryY = 0f
        showPressed(false)
        invalidate()
    }
}

object PcControlFactory {
    fun create(context: Context, config: PcControlConfig, pcModel: PcInputModel, cfg: ViewConfig): PcControlView =
        when (config.kind) {
            PcControlKind.KEY -> PcKeyButtonView(context, config, pcModel, cfg)
            PcControlKind.WASD_STICK -> WasdStickView(context, config, pcModel, cfg)
            PcControlKind.MOUSE_LEFT -> MouseButtonView(context, config, pcModel, cfg, MouseButton.LEFT)
            PcControlKind.MOUSE_RIGHT -> MouseButtonView(context, config, pcModel, cfg, MouseButton.RIGHT)
            PcControlKind.MOUSE_PAD -> MousePadView(context, config, pcModel, cfg)
        }
}
