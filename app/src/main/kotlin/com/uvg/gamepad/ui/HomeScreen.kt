package com.uvg.gamepad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.gamepad.bridge.ShizukuBridge
import com.uvg.gamepad.data.AppStore
import com.uvg.gamepad.overlay.OverlayService
import com.uvg.gamepad.overlay.OverlayStatus

@Composable
fun HomeScreen(overlayAllowed: Boolean, navigate: (Route) -> Unit) {
    val ctx = LocalContext.current
    val bridge by ShizukuBridge.state.collectAsState()
    val overlay by OverlayStatus.state.collectAsState()
    val profiles by AppStore.profiles.collectAsState()

    val ready = overlayAllowed && bridge.shizukuRunning && bridge.permissionGranted
    val on = overlay.serviceRunning && overlay.gamepadEnabled

    val stepsDone = listOf(
        overlayAllowed,
        bridge.shizukuRunning,
        bridge.permissionGranted,
        bridge.serviceConnected,
        bridge.deviceOpened,
    ).count { it }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Header thương hiệu
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(UvgColors.accent.copy(alpha = 0.12f))
                    .border(BorderStroke(1.dp, UvgColors.accent.copy(alpha = 0.35f)), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    val s = size.width
                    val st = Stroke(width = s * 0.085f, cap = StrokeCap.Round)
                    drawRoundRect(
                        color = UvgColors.accent,
                        topLeft = Offset(s * 0.06f, s * 0.2f),
                        size = Size(s * 0.88f, s * 0.6f),
                        cornerRadius = CornerRadius(s * 0.22f, s * 0.22f),
                        style = st,
                    )
                    drawLine(UvgColors.accent, Offset(s * 0.24f, s * 0.5f), Offset(s * 0.4f, s * 0.5f), strokeWidth = s * 0.085f, cap = StrokeCap.Round)
                    drawLine(UvgColors.accent, Offset(s * 0.32f, s * 0.42f), Offset(s * 0.32f, s * 0.58f), strokeWidth = s * 0.085f, cap = StrokeCap.Round)
                    drawCircle(UvgColors.accent, radius = s * 0.06f, center = Offset(s * 0.63f, s * 0.44f))
                    drawCircle(UvgColors.accent, radius = s * 0.06f, center = Offset(s * 0.74f, s * 0.56f))
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "UNIVERSAL", color = UvgColors.accent, fontSize = 11.sp, letterSpacing = 3.2.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "Virtual Gamepad", color = UvgColors.text, fontSize = 26.sp, fontWeight = FontWeight.Light)
            }
            StatusBadge(
                text = if (on) "HID ACTIVE" else if (ready) "READY" else "$stepsDone/5",
                color = if (on) UvgColors.ok else if (ready) UvgColors.accent else UvgColors.warn,
            )
        }

        // Card điều khiển chính
        Panel(highlight = on) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PowerButton(on = on, ready = ready) {
                    when {
                        !ready -> navigate(Route.GUIDE)
                        on -> OverlayService.send(ctx, OverlayService.ACTION_DISABLE)
                        else -> OverlayService.send(ctx, OverlayService.ACTION_ENABLE)
                    }
                }
                Text(
                    text = when {
                        on && bridge.deviceOpened -> "ĐANG HOẠT ĐỘNG"
                        on -> "ĐANG KHỞI TẠO THIẾT BỊ"
                        ready -> "SẴN SÀNG KÍCH HOẠT"
                        else -> "CẦN THIẾT LẬP QUYỀN"
                    },
                    color = if (on) UvgColors.accent else UvgColors.text,
                    fontSize = 14.sp,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = when {
                        on && bridge.deviceOpened -> "Android đã nhận tay cầm ảo (UHID). Mở game và dùng các nút trên màn hình."
                        on -> "Đang chờ Android nhận thiết bị tay cầm ảo…"
                        ready -> "Chạm nút nguồn để bật tay cầm và hiện nút nổi."
                        else -> "Hoàn tất cấp quyền Overlay và Shizuku trước khi bật tay cầm."
                    },
                    color = UvgColors.textDim,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp,
                )
            }
            if (!ready) PrimaryButton(text = "Mở hướng dẫn cấp quyền", modifier = Modifier.fillMaxWidth()) { navigate(Route.GUIDE) }
            if (overlay.serviceRunning) GhostButton(text = "Tắt nút nổi", modifier = Modifier.fillMaxWidth(), danger = true) { OverlayService.stop(ctx) }
        }

        // Trạng thái kết nối
        Panel {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Trạng thái hệ thống")
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "$stepsDone/5 hoàn tất", color = UvgColors.textDim, fontSize = 11.sp)
            }
            StatusRow("Hiển thị trên ứng dụng khác", if (overlayAllowed) 2 else 0, if (overlayAllowed) "Đã cấp" else "Chưa cấp")
            StatusRow("Shizuku", if (bridge.shizukuRunning) 2 else 0, if (bridge.shizukuRunning) bridge.shizukuInfo else "Chưa chạy")
            StatusRow("Quyền Shizuku", if (bridge.permissionGranted) 2 else 0, if (bridge.permissionGranted) "Đã cấp" else "Chưa cấp")
            StatusRow("Dịch vụ quyền shell", if (bridge.serviceConnected) 2 else 0, if (bridge.serviceConnected) "Đã kết nối" else "Chưa kết nối")
            StatusRow(
                "Gamepad ảo (UHID)",
                when {
                    bridge.deviceOpened -> 2
                    bridge.deviceCreated -> 1
                    else -> 0
                },
                when {
                    bridge.deviceOpened -> "Android đã nhận"
                    bridge.deviceCreated -> "Chờ Android nhận"
                    else -> "Chưa tạo"
                },
            )
        }

        // Cấu hình đang dùng
        Panel {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionLabel("Cấu hình đang dùng")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = profiles.active.name, color = UvgColors.text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                }
                StatusBadge(
                    text = "${profiles.active.controls.count { it.value.visible }} nút",
                    color = UvgColors.accent,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                PrimaryButton(text = "Chỉnh sửa bố cục", modifier = Modifier.weight(1f)) { navigate(Route.LAYOUT) }
                GhostButton(text = "Đổi cấu hình", modifier = Modifier.weight(1f)) { navigate(Route.PROFILES) }
            }
        }

        BodyText("Mẹo: chạm vào biểu tượng nổi để mở menu bật/tắt gamepad, ẩn/hiện nút, chỉnh bố cục hoặc đổi cấu hình ngay khi đang chơi.", dim = true)
        Spacer(modifier = Modifier.height(8.dp))
    }
}
