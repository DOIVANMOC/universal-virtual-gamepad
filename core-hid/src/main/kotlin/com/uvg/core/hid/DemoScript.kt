package com.uvg.core.hid

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Kịch bản kiểm tra chạy trong ~20 giây: lần lượt A, B, X, Y, D-Pad 4 hướng, L1, R1,
 * cần trái xoay tròn, cần phải xoay tròn, L2/R2 analog, Start, Select.
 * Dùng với một app "gamepad tester" ở foreground để xem từng nút/trục có đúng không.
 */
object DemoScript {
    const val DURATION_MS = 20_000L

    fun stateAt(t: Long): GamepadState? {
        if (t < 0 || t >= DURATION_MS) return null
        fun btn(b: GamepadButton, from: Long, to: Long) =
            if (t in from until to) GamepadState().withButton(b, true) else null

        btn(GamepadButton.A, 0, 800)?.let { return it }
        btn(GamepadButton.B, 1200, 2000)?.let { return it }
        btn(GamepadButton.X, 2400, 2800)?.let { return it }
        btn(GamepadButton.Y, 3000, 3400)?.let { return it }
        when (t) {
            in 3800 until 4400 -> return GamepadState(hat = Hat.N)
            in 4400 until 5000 -> return GamepadState(hat = Hat.E)
            in 5000 until 5600 -> return GamepadState(hat = Hat.S)
            in 5600 until 6200 -> return GamepadState(hat = Hat.W)
        }
        btn(GamepadButton.L1, 6600, 7000)?.let { return it }
        btn(GamepadButton.R1, 7200, 7600)?.let { return it }
        if (t in 8000 until 11000) {
            val a = 2 * PI * (t - 8000) / 3000.0
            return GamepadState(leftX = cos(a).toFloat(), leftY = sin(a).toFloat())
        }
        if (t in 11400 until 14400) {
            val a = 2 * PI * (t - 11400) / 3000.0
            return GamepadState(rightX = cos(a).toFloat(), rightY = sin(a).toFloat())
        }
        if (t in 14800 until 16800) return GamepadState(leftTrigger = triangle(t - 14800, 2000))
        if (t in 16800 until 18800) return GamepadState(rightTrigger = triangle(t - 16800, 2000))
        btn(GamepadButton.START, 19200, 19400)?.let { return it }
        btn(GamepadButton.SELECT, 19600, 19800)?.let { return it }
        return GamepadState.NEUTRAL
    }

    /** Tăng 0→1 rồi giảm 1→0 trong [period] ms. */
    private fun triangle(t: Long, period: Long): Float {
        val p = t.toFloat() / period
        return 1f - abs(2f * p - 1f)
    }
}
