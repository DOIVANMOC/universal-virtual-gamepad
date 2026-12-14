package com.uvg.gamepad.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.uvg.core.layout.ProfilesState

/** Menu nổi nhỏ gọn, dựng bằng View thuần (không cần theme/Compose trong cửa sổ overlay). */
class MenuView(context: Context) : LinearLayout(context) {
    interface Actions {
        fun enable()
        fun disable()
        fun toggleControls()
        fun toggleMode()
        fun edit()
        fun toggleProfiles()
        fun selectProfile(id: String)
        fun openSettings()
        fun exit()
    }

    private val d = resources.displayMetrics.density

    init {
        orientation = VERTICAL
        background = GradientDrawable().apply {
            cornerRadius = 16f * d
            setColor(Color.parseColor("#F2161B21"))
            setStroke((1f * d).toInt().coerceAtLeast(1), Color.parseColor("#33FFFFFF"))
        }
        setPadding(0, (6f * d).toInt(), 0, (6f * d).toInt())
        minimumWidth = (232f * d).toInt()
    }

    fun bind(enabled: Boolean, controlsVisible: Boolean, profiles: ProfilesState, expanded: Boolean, a: Actions) {
        removeAllViews()
        item("Bật Gamepad", enabled = !enabled, accent = !enabled) { a.enable() }
        item("Tắt Gamepad", enabled = enabled) { a.disable() }
        divider()
        item(if (controlsVisible) "Ẩn toàn bộ nút" else "Hiện toàn bộ nút", enabled = enabled) { a.toggleControls() }
        item("Chế độ: ${profiles.active.mode.label}  ⇄", accent = true) { a.toggleMode() }
        item("Chỉnh sửa bố cục") { a.edit() }
        item("Cấu hình: ${profiles.active.name}  ›") { a.toggleProfiles() }
        if (expanded) {
            for (p in profiles.profiles) {
                val mark = if (p.id == profiles.activeId) "•  " else "    "
                item("$mark${p.name} (${p.mode.label})", accent = p.id == profiles.activeId, indent = true) { a.selectProfile(p.id) }
            }
        }
        divider()
        item("Cài đặt") { a.openSettings() }
        item("Thoát nút nổi") { a.exit() }
    }

    private fun divider() {
        val v = View(context)
        v.setBackgroundColor(Color.parseColor("#22FFFFFF"))
        val lp = LayoutParams(LayoutParams.MATCH_PARENT, (1f * d).toInt().coerceAtLeast(1))
        lp.setMargins((14f * d).toInt(), (4f * d).toInt(), (14f * d).toInt(), (4f * d).toInt())
        addView(v, lp)
    }

    private fun item(text: String, enabled: Boolean = true, accent: Boolean = false, indent: Boolean = false, onClick: () -> Unit) {
        val tv = TextView(context)
        tv.text = text
        tv.textSize = if (indent) 13f else 14.5f
        tv.setTextColor(
            when {
                !enabled -> Palette.withAlpha(Palette.label, 0.32f)
                accent -> Palette.accent
                else -> Palette.label
            }
        )
        tv.gravity = Gravity.CENTER_VERTICAL
        tv.minHeight = (if (indent) 40f * d else 46f * d).toInt()
        tv.setPadding((18f * d).toInt(), 0, (18f * d).toInt(), 0)
        tv.background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), ColorDrawable(Color.parseColor("#26FFFFFF")))
            addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        }
        if (enabled) tv.setOnClickListener { onClick() } else tv.isClickable = false
        addView(tv, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }
}
