package com.uvg.gamepad.editor

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.FrameLayout
import com.uvg.core.layout.ControlConfig
import com.uvg.core.layout.ControlType
import com.uvg.core.layout.GamepadModel
import com.uvg.core.layout.InputMode
import com.uvg.core.layout.LayoutOps
import com.uvg.core.layout.Metrics
import com.uvg.core.layout.PcControlConfig
import com.uvg.core.layout.PcInputModel
import com.uvg.core.layout.Profile
import com.uvg.gamepad.overlay.ControlFactory
import com.uvg.gamepad.overlay.ControlView
import com.uvg.gamepad.overlay.Palette
import com.uvg.gamepad.overlay.PcControlFactory
import com.uvg.gamepad.overlay.PcControlView
import com.uvg.gamepad.overlay.ViewConfig

/**
 * Vùng chỉnh sửa: dùng chính các View điều khiển thật nhưng tách riêng theo chế độ của hồ sơ
 * (chỉ hiện nút Tay cầm khi ở chế độ GAMEPAD, chỉ hiện phím PC & Chuột khi ở chế độ PC).
 */
class EditorCanvas(context: Context, private val viewCfg: ViewConfig, initial: Profile) : FrameLayout(context) {
    var profile: Profile = initial
        private set
    var selected: ControlType? = null
        private set
    var selectedPcId: String? = null
        private set
    var onChanged: (() -> Unit)? = null
    var drawGrid: Boolean = false

    private val d = resources.displayMetrics.density
    private val views = LinkedHashMap<ControlType, ControlView>()
    private val pcViews = LinkedHashMap<String, PcControlView>()
    private val dummy = GamepadModel { }
    private val dummyPc = PcInputModel({ }, { })
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * d
        pathEffect = DashPathEffect(floatArrayOf(10f * d, 6f * d), 0f)
        color = Palette.accent
    }
    private val gridPaint = Paint().apply {
        color = 0x14FFFFFF
        strokeWidth = 1f
    }
    private val box = RectF()
    private var dragging: ControlType? = null
    private var draggingPcId: String? = null
    private var downX = 0f
    private var downY = 0f
    private var startCx = 0f
    private var startCy = 0f

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val t = selected
            if (t != null && profile.mode == InputMode.GAMEPAD) {
                val cur = profile.control(t).sizeScale
                updateControl(t, true) { it.copy(sizeScale = cur * detector.scaleFactor) }
                return true
            }
            val pcId = selectedPcId ?: return false
            if (profile.mode != InputMode.PC) return false
            val pc = profile.pcControl(pcId) ?: return false
            updatePcControl(pcId, true) { it.copy(sizeScale = pc.sizeScale * detector.scaleFactor) }
            return true
        }
    })

    init {
        setWillNotDraw(false)
        for (t in ControlType.values()) {
            val v = ControlFactory.create(context, t, dummy, viewCfg)
            v.interactive = false
            views[t] = v
            addView(v)
        }
        syncPcViews()
        refreshVisuals()
    }

    fun setProfile(p: Profile) {
        profile = p
        if (profile.mode == InputMode.GAMEPAD) {
            selectedPcId = null
        } else {
            selected = null
        }
        if (selectedPcId != null && profile.pcControl(selectedPcId!!) == null) {
            selectedPcId = null
        }
        syncPcViews()
        refreshVisuals()
        requestLayout()
    }

    fun updateControl(t: ControlType, notify: Boolean, f: (ControlConfig) -> ControlConfig) {
        profile = LayoutOps.withControl(profile, t, f)
        refreshVisuals()
        requestLayout()
        if (notify) onChanged?.invoke()
    }

    fun updatePcControl(id: String, notify: Boolean, f: (PcControlConfig) -> PcControlConfig) {
        profile = LayoutOps.withPcControl(profile, id, f)
        syncPcViews()
        refreshVisuals()
        requestLayout()
        if (notify) onChanged?.invoke()
    }

    fun removePcControl(id: String) {
        profile = LayoutOps.removePcControl(profile, id)
        if (selectedPcId == id) selectedPcId = null
        syncPcViews()
        refreshVisuals()
        requestLayout()
        onChanged?.invoke()
    }

    fun select(t: ControlType?) {
        selected = t
        selectedPcId = null
        invalidate()
        onChanged?.invoke()
    }

    fun selectPc(id: String?) {
        selectedPcId = id
        selected = null
        invalidate()
        onChanged?.invoke()
    }

    private fun syncPcViews() {
        val currentIds = profile.pcControls.map { it.id }.toHashSet()
        val toRemove = pcViews.keys.filter { it !in currentIds }
        for (id in toRemove) {
            pcViews.remove(id)?.let { removeView(it) }
        }
        for (pc in profile.pcControls) {
            val existing = pcViews[pc.id]
            if (existing == null) {
                val v = PcControlFactory.create(context, pc, dummyPc, viewCfg)
                v.interactive = false
                pcViews[pc.id] = v
                addView(v)
            } else {
                existing.config = pc
            }
        }
    }

    private fun refreshVisuals() {
        val isGamepad = profile.mode == InputMode.GAMEPAD
        for ((t, v) in views) {
            v.visibility = if (isGamepad) View.VISIBLE else View.GONE
            v.strength = profile.effectiveAlpha(t)
            v.ghost = !profile.control(t).visible
        }
        for (pc in profile.pcControls) {
            val v = pcViews[pc.id] ?: continue
            v.visibility = if (!isGamepad) View.VISIBLE else View.GONE
            v.strength = profile.effectivePcAlpha(pc)
            v.ghost = !pc.visible
        }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
        if (profile.mode == InputMode.GAMEPAD) {
            for ((t, v) in views) {
                val (w, h) = Metrics.sizePx(t, profile, d)
                v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            }
        } else {
            for (pc in profile.pcControls) {
                val v = pcViews[pc.id] ?: continue
                val (w, h) = Metrics.pcSizePx(pc, profile, d)
                v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            }
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val sw = right - left
        val sh = bottom - top
        if (profile.mode == InputMode.GAMEPAD) {
            for ((t, v) in views) {
                val c = profile.control(t)
                val (w, h) = Metrics.sizePx(t, profile, d)
                val (x, y) = Metrics.topLeft(c.cx, c.cy, w, h, sw, sh)
                v.layout(x, y, x + w, y + h)
            }
        } else {
            for (pc in profile.pcControls) {
                val v = pcViews[pc.id] ?: continue
                val (w, h) = Metrics.pcSizePx(pc, profile, d)
                val (x, y) = Metrics.topLeft(pc.cx, pc.cy, w, h, sw, sh)
                v.layout(x, y, x + w, y + h)
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (drawGrid) {
            val step = 48f * d
            var x = 0f
            while (x < width) { canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint); x += step }
            var y = 0f
            while (y < height) { canvas.drawLine(0f, y, width.toFloat(), y, gridPaint); y += step }
        }
        super.onDraw(canvas)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val v: View? = if (profile.mode == InputMode.GAMEPAD) {
            selected?.let { views[it] }
        } else {
            selectedPcId?.let { pcViews[it] }
        }
        if (v == null || v.visibility != View.VISIBLE) return
        val pad = 5f * d
        box.set(v.left - pad, v.top - pad, v.right + pad, v.bottom + pad)
        canvas.drawRoundRect(box, 14f * d, 14f * d, outline)
    }

    private fun hitTestPc(x: Float, y: Float): String? {
        for (pc in profile.pcControls.asReversed()) {
            val v = pcViews[pc.id] ?: continue
            if (v.visibility == View.VISIBLE && x >= v.left && x <= v.right && y >= v.top && y <= v.bottom) return pc.id
        }
        return null
    }

    private fun hitTestPad(x: Float, y: Float): ControlType? {
        for (t in views.keys.toList().asReversed()) {
            val v = views.getValue(t)
            if (v.visibility == View.VISIBLE && x >= v.left && x <= v.right && y >= v.top && y <= v.bottom) return t
        }
        return null
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(e)
        if (scaleDetector.isInProgress) {
            dragging = null
            draggingPcId = null
            return true
        }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (profile.mode == InputMode.PC) {
                    val hitPc = hitTestPc(e.x, e.y)
                    selectPc(hitPc)
                    dragging = null
                    draggingPcId = hitPc
                    if (hitPc != null) {
                        downX = e.x
                        downY = e.y
                        val pc = profile.pcControl(hitPc)
                        if (pc != null) {
                            startCx = pc.cx
                            startCy = pc.cy
                        }
                    }
                } else {
                    val hit = hitTestPad(e.x, e.y)
                    select(hit)
                    dragging = hit
                    draggingPcId = null
                    if (hit != null) {
                        downX = e.x
                        downY = e.y
                        val c = profile.control(hit)
                        startCx = c.cx
                        startCy = c.cy
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (e.pointerCount == 1 && width > 0 && height > 0) {
                    val pcId = draggingPcId
                    val t = dragging
                    if (pcId != null) {
                        val nx = startCx + (e.x - downX) / width
                        val ny = startCy + (e.y - downY) / height
                        updatePcControl(pcId, true) { it.copy(cx = nx, cy = ny) }
                    } else if (t != null) {
                        val nx = startCx + (e.x - downX) / width
                        val ny = startCy + (e.y - downY) / height
                        updateControl(t, true) { it.copy(cx = nx, cy = ny) }
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = null
                draggingPcId = null
            }
        }
        return true
    }
}
