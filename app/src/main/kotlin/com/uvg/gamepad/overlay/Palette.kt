package com.uvg.gamepad.overlay

import android.graphics.Color

/** Bảng màu Đen - Đỏ - Trắng đồng bộ với giao diện chính (#07080A / #E62E3D / #FFFFFF). */
object Palette {
    val fill = Color.parseColor("#0E1015")
    val fillPressed = Color.parseColor("#2A1217")
    val stroke = Color.parseColor("#A1A8B3")
    val strokePressed = Color.parseColor("#E62E3D")
    val thumb = Color.parseColor("#161920")
    val thumbActive = Color.parseColor("#3D161D")
    val label = Color.parseColor("#FFFFFF")
    val accent = Color.parseColor("#E62E3D")
    val warn = Color.parseColor("#F59E0B")
    val off = Color.parseColor("#6B7280")
    val faceA = Color.parseColor("#4ADE80")
    val faceB = Color.parseColor("#E62E3D")
    val faceX = Color.parseColor("#60A5FA")
    val faceY = Color.parseColor("#FBBF24")

    fun withAlpha(color: Int, a: Float): Int =
        (color and 0x00FFFFFF) or ((a.coerceIn(0f, 1f) * 255f).toInt() shl 24)
}
