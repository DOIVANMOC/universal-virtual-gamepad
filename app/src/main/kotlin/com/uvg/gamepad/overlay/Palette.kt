package com.uvg.gamepad.overlay

import android.graphics.Color

/** Bảng màu tối giản đồng bộ với giao diện chính: nền tối sâu, chữ sáng, điểm nhấn xanh ngọc. */
object Palette {
    val fill = Color.parseColor("#18202B")
    val fillPressed = Color.parseColor("#354558")
    val stroke = Color.parseColor("#9FB2C6")
    val strokePressed = Color.parseColor("#DCE8F5")
    val thumb = Color.parseColor("#2A3544")
    val thumbActive = Color.parseColor("#4C637C")
    val label = Color.parseColor("#EDF2F7")
    val accent = Color.parseColor("#64E6D8")
    val warn = Color.parseColor("#F0C165")
    val off = Color.parseColor("#7A8794")
    val faceA = Color.parseColor("#8FD0A8")
    val faceB = Color.parseColor("#E39A9A")
    val faceX = Color.parseColor("#8FB9E8")
    val faceY = Color.parseColor("#E8D28F")

    fun withAlpha(color: Int, a: Float): Int =
        (color and 0x00FFFFFF) or ((a.coerceIn(0f, 1f) * 255f).toInt() shl 24)
}
