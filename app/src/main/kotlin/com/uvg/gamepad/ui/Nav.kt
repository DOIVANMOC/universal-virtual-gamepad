package com.uvg.gamepad.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

enum class Route(val title: String) {
    HOME("Trang chủ"),
    LAYOUT("Bố cục"),
    PROFILES("Cấu hình"),
    SETTINGS("Cài đặt"),
    GUIDE("Hướng dẫn cấp quyền"),
    DIAG("Chẩn đoán nâng cao");

    val inBottomBar: Boolean get() = ordinal <= SETTINGS.ordinal
}

/** Biểu tượng tối giản tự vẽ, sắc nét, không cần thư viện icon. */
@Composable
fun NavIcon(route: Route, color: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val s = size.width
        val w = s * 0.085f
        val st = Stroke(width = w, cap = StrokeCap.Round)
        when (route) {
            Route.HOME -> {
                drawCircle(color = color, radius = s * 0.36f, style = st)
                drawCircle(color = color, radius = s * 0.11f)
            }
            Route.LAYOUT -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(s * 0.08f, s * 0.22f),
                    size = Size(s * 0.84f, s * 0.56f),
                    cornerRadius = CornerRadius(s * 0.18f, s * 0.18f),
                    style = st,
                )
                drawLine(color = color, start = Offset(s * 0.25f, s * 0.5f), end = Offset(s * 0.41f, s * 0.5f), strokeWidth = w, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(s * 0.33f, s * 0.42f), end = Offset(s * 0.33f, s * 0.58f), strokeWidth = w, cap = StrokeCap.Round)
                drawCircle(color = color, radius = s * 0.06f, center = Offset(s * 0.64f, s * 0.44f))
                drawCircle(color = color, radius = s * 0.06f, center = Offset(s * 0.74f, s * 0.56f))
            }
            Route.PROFILES -> {
                for (i in 0..2) {
                    val y = s * (0.28f + 0.22f * i)
                    drawLine(color = color, start = Offset(s * 0.16f, y), end = Offset(s * 0.84f, y), strokeWidth = w, cap = StrokeCap.Round)
                }
            }
            else -> {
                drawLine(color = color, start = Offset(s * 0.15f, s * 0.33f), end = Offset(s * 0.85f, s * 0.33f), strokeWidth = w, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(s * 0.15f, s * 0.67f), end = Offset(s * 0.85f, s * 0.67f), strokeWidth = w, cap = StrokeCap.Round)
                drawCircle(color = color, radius = s * 0.11f, center = Offset(s * 0.38f, s * 0.33f))
                drawCircle(color = color, radius = s * 0.11f, center = Offset(s * 0.62f, s * 0.67f))
            }
        }
    }
}
