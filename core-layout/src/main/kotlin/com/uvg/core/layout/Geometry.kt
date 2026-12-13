package com.uvg.core.layout

import com.uvg.core.hid.Hat
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Toán cho cần analog: đầu ra -1..1, Y dương = kéo xuống (quy ước Android). */
object StickMath {
    class Out(val x: Float, val y: Float, val thumbX: Float, val thumbY: Float)

    /** [dx],[dy]: lệch so với tâm (px). [travel]: bán kính hành trình tối đa. Vùng chết xuyên tâm, co giãn lại cho mượt. */
    fun compute(dx: Float, dy: Float, travel: Float, deadzone: Float): Out {
        val d = hypot(dx, dy)
        if (travel <= 0f || d == 0f) return Out(0f, 0f, 0f, 0f)
        val m = (d / travel).coerceAtMost(1f)
        val ux = dx / d
        val uy = dy / d
        val dz = deadzone.coerceIn(0f, 0.9f)
        val mag = if (m <= dz) 0f else (m - dz) / (1f - dz)
        val thumb = m * travel
        return Out(ux * mag, uy * mag, ux * thumb, uy * thumb)
    }
}

object DpadMath {
    private const val AXIS_THRESHOLD = 0.5f // sin 30 độ: 4 hướng chính rộng 60 độ, đường chéo hẹp 30 độ

    fun hat(dx: Float, dy: Float, radius: Float, deadzoneFraction: Float = 0.2f): Hat {
        val d = hypot(dx, dy)
        if (radius <= 0f || d < radius * deadzoneFraction) return Hat.NONE
        val ax = dx / d
        val ay = dy / d
        return Hat.fromDirections(
            up = ay < -AXIS_THRESHOLD, down = ay > AXIS_THRESHOLD,
            left = ax < -AXIS_THRESHOLD, right = ax > AXIS_THRESHOLD,
        )
    }
}

object Metrics {
    /** Kích thước điều khiển (px) theo cấu hình và độ phân giải màn hình. */
    fun sizePx(t: ControlType, p: Profile, density: Float): Pair<Int, Int> {
        val s = p.control(t).sizeScale * p.globalScale * density
        return Pair((t.baseWidthDp * s).roundToInt().coerceAtLeast(1), (t.baseHeightDp * s).roundToInt().coerceAtLeast(1))
    }

    fun pcSizePx(c: PcControlConfig, p: Profile, density: Float): Pair<Int, Int> {
        val s = c.sizeScale * p.globalScale * density
        return Pair((c.kind.baseWidthDp * s).roundToInt().coerceAtLeast(1), (c.kind.baseHeightDp * s).roundToInt().coerceAtLeast(1))
    }

    /** Góc trên-trái (px) của điều khiển, giữ trong màn hình. */
    fun topLeft(cx: Float, cy: Float, w: Int, h: Int, screenW: Int, screenH: Int): Pair<Int, Int> {
        val x = (cx * screenW - w / 2f).roundToInt().coerceIn(0, maxOf(0, screenW - w))
        val y = (cy * screenH - h / 2f).roundToInt().coerceIn(0, maxOf(0, screenH - h))
        return Pair(x, y)
    }
}
