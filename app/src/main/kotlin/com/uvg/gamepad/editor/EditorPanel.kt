package com.uvg.gamepad.editor

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.uvg.core.layout.ControlType
import com.uvg.core.layout.InputMode
import com.uvg.core.layout.Limits
import com.uvg.core.layout.PcControlConfig
import com.uvg.core.layout.Profile
import com.uvg.gamepad.overlay.Palette
import kotlin.math.hypot

/** Bảng điều khiển chỉnh sửa: thu gọn/kéo được, tự ẩn tuỳ chọn không thuộc chế độ hiện tại. */
class EditorPanel(context: Context, maxContentHeightPx: Int) : LinearLayout(context) {
    interface Listener {
        fun onSelectedSize(v: Float)
        fun onSelectedOpacity(v: Float)
        fun onSelectedVisible(v: Boolean)
        fun onDeleteSelected()
        fun onGlobalScale(v: Float)
        fun onGlobalOpacity(v: Float)
        fun onSpacingStart()
        fun onSpacing(factor: Float)
        fun onSpacingEnd()
        fun onReset()
        fun onSave()
        fun onCancel()
    }

    var listener: Listener? = null
    private val d = resources.displayMetrics.density
    private var silent = false
    private var collapsed = false

    private val toggleText = TextView(context)
    private val titleText = TextView(context)
    private val selectedLabel = TextView(context)
    private val sizeSeek = LabeledSeek(context, "Kích thước nút", Limits.SIZE_MIN, Limits.SIZE_MAX)
    private val opacitySeek = LabeledSeek(context, "Độ trong suốt nút", Limits.OPACITY_MIN, 1f)
    private val visibleSwitch = Switch(context)
    private val deleteButton = Ui.pill(context, "Xoá phím này", false) { listener?.onDeleteSelected() }
    private val gScaleSeek = LabeledSeek(context, "Kích thước chung", Limits.GLOBAL_SCALE_MIN, Limits.GLOBAL_SCALE_MAX)
    private val gOpacitySeek = LabeledSeek(context, "Độ trong suốt chung", Limits.GLOBAL_OPACITY_MIN, 1f)
    private val spacingSeek = LabeledSeek(context, "Khoảng cách A/B/X/Y", Limits.SPACING_MIN, Limits.SPACING_MAX)
    private val scroll = MaxHeightScrollView(context, maxContentHeightPx)
    private val buttons = LinearLayout(context)

    init {
        orientation = VERTICAL
        background = GradientDrawable().apply {
            cornerRadius = 18f * d
            setColor(Color.parseColor("#F0141A20"))
            setStroke((1f * d).toInt().coerceAtLeast(1), Color.parseColor("#33FFFFFF"))
        }
        setPadding((16f * d).toInt(), (10f * d).toInt(), (16f * d).toInt(), (12f * d).toInt())

        val header = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        titleText.apply {
            text = "Chỉnh sửa bố cục"
            textSize = 15f
            setTextColor(Palette.label)
        }
        header.addView(titleText, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        toggleText.text = "Thu gọn"
        toggleText.textSize = 12.5f
        toggleText.setTextColor(Palette.accent)
        header.addView(toggleText)
        installHeaderGestures(header)
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, (38f * d).toInt()))

        val content = LinearLayout(context).apply { orientation = VERTICAL }
        val hint = TextView(context).apply {
            text = "Kéo để di chuyển · chụm hai ngón để đổi cỡ nút đang chọn"
            textSize = 11.5f
            setTextColor(Palette.withAlpha(Palette.label, 0.6f))
        }
        content.addView(hint)
        selectedLabel.textSize = 14f
        selectedLabel.setTextColor(Palette.accent)
        selectedLabel.setPadding(0, (8f * d).toInt(), 0, (2f * d).toInt())
        content.addView(selectedLabel)
        content.addView(sizeSeek)
        content.addView(opacitySeek)
        visibleSwitch.text = "Hiển thị nút này"
        visibleSwitch.textSize = 13f
        visibleSwitch.setTextColor(Palette.withAlpha(Palette.label, 0.9f))
        content.addView(visibleSwitch, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        deleteButton.visibility = View.GONE
        content.addView(deleteButton, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).also { it.topMargin = (6f * d).toInt() })
        content.addView(Ui.divider(context))
        content.addView(gScaleSeek)
        content.addView(gOpacitySeek)
        content.addView(spacingSeek)
        scroll.addView(content)
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        buttons.orientation = HORIZONTAL
        buttons.gravity = Gravity.END
        val gap = (8f * d).toInt()
        buttons.addView(Ui.pill(context, "Mặc định", false) { listener?.onReset() })
        buttons.addView(Ui.pill(context, "Hủy", false) { listener?.onCancel() }, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).also { it.leftMargin = gap })
        buttons.addView(Ui.pill(context, "Lưu", true) { listener?.onSave() }, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).also { it.leftMargin = gap })
        addView(buttons, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).also { it.topMargin = (8f * d).toInt() })

        sizeSeek.onChange = { listener?.onSelectedSize(it) }
        opacitySeek.onChange = { listener?.onSelectedOpacity(it) }
        gScaleSeek.onChange = { listener?.onGlobalScale(it) }
        gOpacitySeek.onChange = { listener?.onGlobalOpacity(it) }
        spacingSeek.value = 1f
        spacingSeek.onStart = { listener?.onSpacingStart() }
        spacingSeek.onChange = { listener?.onSpacing(it) }
        spacingSeek.onStop = {
            listener?.onSpacingEnd()
            spacingSeek.value = 1f
        }
        visibleSwitch.setOnCheckedChangeListener { _, checked -> if (!silent) listener?.onSelectedVisible(checked) }
    }

    /** Đồng bộ giao diện với hồ sơ và nút đang chọn mà không kích hoạt listener. */
    fun bind(profile: Profile, selected: ControlType?, selectedPc: PcControlConfig?) {
        silent = true
        titleText.text = "Chỉnh sửa · ${profile.mode.label}"
        gScaleSeek.value = profile.globalScale
        gOpacitySeek.value = profile.globalOpacity
        spacingSeek.visibility = if (profile.mode == InputMode.GAMEPAD) View.VISIBLE else View.GONE
        val has = selected != null || selectedPc != null
        selectedLabel.text = when {
            selected != null -> "Đang chọn: ${selected.label}"
            selectedPc != null -> "Đang chọn: ${selectedPc.label} (${selectedPc.kind.defaultLabel})"
            else -> "Chạm một nút để chọn"
        }
        for (v in listOf<View>(sizeSeek, opacitySeek, visibleSwitch)) {
            v.isEnabled = has
            v.alpha = if (has) 1f else 0.4f
        }
        deleteButton.visibility = if (selectedPc != null) View.VISIBLE else View.GONE
        if (selected != null) {
            val c = profile.control(selected)
            sizeSeek.value = c.sizeScale
            opacitySeek.value = c.opacity
            visibleSwitch.isChecked = c.visible
        } else if (selectedPc != null) {
            sizeSeek.value = selectedPc.sizeScale
            opacitySeek.value = selectedPc.opacity
            visibleSwitch.isChecked = selectedPc.visible
        }
        silent = false
    }

    private fun installHeaderGestures(header: View) {
        var startX = 0f
        var startY = 0f
        var baseTx = 0f
        var baseTy = 0f
        var moved = false
        header.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = e.rawX; startY = e.rawY
                    baseTx = translationX; baseTy = translationY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (hypot(e.rawX - startX, e.rawY - startY) > 8f * d) moved = true
                    if (moved) {
                        translationX = baseTx + (e.rawX - startX)
                        translationY = baseTy + (e.rawY - startY)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) setCollapsed(!collapsed)
                    true
                }
                else -> true
            }
        }
    }

    private fun setCollapsed(c: Boolean) {
        collapsed = c
        scroll.visibility = if (c) View.GONE else View.VISIBLE
        toggleText.text = if (c) "Mở rộng" else "Thu gọn"
    }
}
