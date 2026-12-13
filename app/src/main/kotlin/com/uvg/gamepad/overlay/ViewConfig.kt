package com.uvg.gamepad.overlay

import com.uvg.core.layout.AppSettings

/** Cài đặt hiển thị dùng chung cho mọi View điều khiển (cập nhật nóng, không cần dựng lại). */
class ViewConfig {
    @Volatile var deadzone: Float = 0.12f
    @Volatile var haptics: Boolean = true
    @Volatile var showLabels: Boolean = true
    @Volatile var animations: Boolean = true

    fun apply(s: AppSettings) {
        deadzone = s.deadzone
        haptics = s.haptics
        showLabels = s.showLabels
        animations = s.animations
    }

    companion object {
        fun from(s: AppSettings) = ViewConfig().also { it.apply(s) }
    }
}
