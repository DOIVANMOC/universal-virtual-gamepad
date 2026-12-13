package com.uvg.core.layout

import com.uvg.core.hid.GamepadState
import com.uvg.core.hid.Hat

/**
 * Tổng hợp đầu vào từ mọi điều khiển trên màn hình thành MỘT [GamepadState] và báo về [sink]
 * mỗi khi trạng thái thay đổi (bỏ qua cập nhật trùng). L2/R2 được gửi như cò analog = 1.
 */
class GamepadModel(private val sink: (GamepadState) -> Unit) {
    private var state = GamepadState.NEUTRAL
    private var last: GamepadState? = null

    @get:Synchronized
    val current: GamepadState get() = state

    @Synchronized
    fun setControl(type: ControlType, pressed: Boolean) {
        val button = type.button
        state = when {
            type == ControlType.L2 -> state.copy(leftTrigger = if (pressed) 1f else 0f)
            type == ControlType.R2 -> state.copy(rightTrigger = if (pressed) 1f else 0f)
            button != null -> state.withButton(button, pressed)
            else -> state
        }
        emit()
    }

    @Synchronized
    fun setStick(right: Boolean, x: Float, y: Float) {
        state = if (right) state.copy(rightX = x, rightY = y) else state.copy(leftX = x, leftY = y)
        emit()
    }

    @Synchronized
    fun setHat(hat: Hat) {
        state = state.copy(hat = hat)
        emit()
    }

    /** Nhả mọi nút/cần/D-Pad (dùng khi tắt overlay, dừng service, mất kết nối). */
    @Synchronized
    fun releaseAll() {
        state = GamepadState.NEUTRAL
        emit()
    }

    private fun emit() {
        if (state != last) {
            last = state
            sink(state)
        }
    }
}
