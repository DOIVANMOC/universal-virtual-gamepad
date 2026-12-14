package com.uvg.gamepad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.core.layout.InputMode
import com.uvg.core.layout.LayoutOps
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
    val active = profiles.active

    val ready = overlayAllowed && bridge.shizukuRunning && bridge.permissionGranted
    val on = overlay.serviceRunning && overlay.gamepadEnabled

    val stepsDone = listOf(
        overlayAllowed,
        bridge.shizukuRunning,
        bridge.permissionGranted,
        bridge.serviceConnected,
        bridge.deviceOpened,
    ).count { it }

    val activeCount = if (active.mode == InputMode.GAMEPAD) {
        active.controls.count { it.value.visible }
    } else {
        active.pcControls.count { it.visible }
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Header: Logo Đen-Đỏ-Trắng + Tên ứng dụng + Trạng thái HID
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(UvgColors.surface)
                    .border(BorderStroke(1.dp, UvgColors.accent.copy(alpha = 0.65f)), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(22.dp)) {
                    val s = size.width
                    val st = Stroke(width = s * 0.09f, cap = StrokeCap.Round)
                    drawRoundRect(
                        color = UvgColors.text,
                        topLeft = Offset(s * 0.06f, s * 0.2f),
                        size = Size(s * 0.88f, s * 0.6f),
                        cornerRadius = CornerRadius(s * 0.20f, s * 0.20f),
                        style = st,
                    )
                    drawLine(UvgColors.text, Offset(s * 0.24f, s * 0.5f), Offset(s * 0.4f, s * 0.5f), strokeWidth = s * 0.09f, cap = StrokeCap.Round)
                    drawLine(UvgColors.text, Offset(s * 0.32f, s * 0.42f), Offset(s * 0.32f, s * 0.58f), strokeWidth = s * 0.09f, cap = StrokeCap.Round)
                    drawCircle(UvgColors.accent, radius = s * 0.065f, center = Offset(s * 0.63f, s * 0.44f))
                    drawCircle(UvgColors.accent, radius = s * 0.065f, center = Offset(s * 0.74f, s * 0.56f))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Universal Virtual Gamepad", color = UvgColors.text, fontSize = 17.5.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (on && bridge.deviceOpened) UvgColors.ok else if (ready) UvgColors.accent else UvgColors.warn),
                    )
                    Text(
                        text = when {
                            on && bridge.deviceOpened -> "HID đang hoạt động · ${active.mode.label}"
                            on -> "Đang kết nối thiết bị HID…"
                            ready -> "Sẵn sàng · $stepsDone/5 điều kiện"
                            else -> "Cần cấp quyền ($stepsDone/5)"
                        },
                        color = UvgColors.textDim,
                        fontSize = 12.5.sp,
                    )
                }
            }
            StatusBadge(
                text = when {
                    on && bridge.deviceOpened -> "ACTIVE"
                    ready -> "READY"
                    else -> "SETUP"
                },
                color = when {
                    on && bridge.deviceOpened -> UvgColors.accent
                    ready -> UvgColors.text
                    else -> UvgColors.warn
                },
            )
        }

        // Bộ chọn môi trường
        ModeSwitcher(active.mode) { next ->
            AppStore.updateProfiles { s ->
                LayoutOps.updateProfile(s, LayoutOps.setMode(s.active, next))
            }
        }

        // Khối điều khiển chính với dải nhấn đỏ trên đỉnh
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (on) UvgColors.surface else UvgColors.bgSecondary)
                .border(
                    BorderStroke(1.dp, if (on) UvgColors.accent.copy(alpha = 0.75f) else UvgColors.outline),
                    RoundedCornerShape(12.dp),
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(if (on || ready) UvgColors.accent else UvgColors.outline),
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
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
                            on && bridge.deviceOpened -> "${active.mode.label} đang hoạt động"
                            on -> "Đang khởi tạo thiết bị ảo…"
                            ready -> "Nhấn để kích hoạt ${active.mode.label}"
                            else -> "Chưa đủ quyền hệ thống"
                        },
                        color = UvgColors.text,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = when {
                            on && bridge.deviceOpened && active.mode == InputMode.PC ->
                                "Android đã nhận bàn phím & chuột UHID. Mở game để sử dụng."
                            on && bridge.deviceOpened ->
                                "Android đã nhận tay cầm UHID. Mở game hỗ trợ tay cầm để chơi."
                            on -> "Đang chờ hệ thống mở thiết bị đầu vào…"
                            ready -> "Bật thiết bị ảo và hiển thị thanh điều khiển nổi."
                            else -> "Cần cấp quyền Overlay và khởi chạy Shizuku trước khi bật."
                        },
                        color = UvgColors.textDim,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp,
                    )
                }

                // Thanh thông số nhanh 3 cột
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(UvgColors.bg)
                        .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(8.dp))
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelemetryCell("Chế độ", active.mode.label, Modifier.weight(1f))
                    Box(modifier = Modifier.width(0.8.dp).height(26.dp).background(UvgColors.outline))
                    TelemetryCell("Nút hiện", "$activeCount", Modifier.weight(1f))
                    Box(modifier = Modifier.width(0.8.dp).height(26.dp).background(UvgColors.outline))
                    TelemetryCell("Cấu hình", active.name, Modifier.weight(1f))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!ready) {
                        PrimaryButton(text = "Hướng dẫn cấp quyền", modifier = Modifier.weight(1f)) { navigate(Route.GUIDE) }
                    } else {
                        PrimaryButton(
                            text = if (on) "Thử Overlay ngay" else "Mở Overlay chỉnh sửa",
                            modifier = Modifier.weight(1f),
                        ) {
                            OverlayService.send(ctx, OverlayService.ACTION_EDIT)
                        }
                    }
                    if (overlay.serviceRunning) {
                        GhostButton(text = "Tắt nút nổi", modifier = Modifier.weight(1f), danger = true) {
                            OverlayService.stop(ctx)
                        }
                    }
                }
            }
        }

        // Danh sách kiểm tra trạng thái hệ thống
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel("Trạng thái hệ thống")
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "$stepsDone/5 đạt", color = UvgColors.textDim, fontSize = 12.sp)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(UvgColors.bgSecondary)
                    .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Column {
                    StatusRow(
                        "Android HID (UHID)",
                        when {
                            bridge.deviceOpened -> 2
                            bridge.deviceCreated -> 1
                            else -> 0
                        },
                        when {
                            bridge.deviceOpened -> "Đã nhận"
                            bridge.deviceCreated -> "Đang chờ"
                            else -> "Chưa tạo"
                        },
                    )
                    HairlineDivider()
                    StatusRow("Hiển thị trên ứng dụng khác", if (overlayAllowed) 2 else 0, if (overlayAllowed) "Đã cấp" else "Chưa cấp")
                    HairlineDivider()
                    StatusRow("Shizuku", if (bridge.shizukuRunning) 2 else 0, if (bridge.shizukuRunning) bridge.shizukuInfo else "Chưa chạy")
                    HairlineDivider()
                    StatusRow("Quyền Shizuku", if (bridge.permissionGranted) 2 else 0, if (bridge.permissionGranted) "Đã cấp" else "Chưa cấp")
                    HairlineDivider()
                    StatusRow("Dịch vụ shell", if (bridge.serviceConnected) 2 else 0, if (bridge.serviceConnected) "Đã kết nối" else "Chưa kết nối")
                }
            }
        }

        // Cấu hình đang dùng
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(UvgColors.bgSecondary)
                .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(12.dp))
                .clickable { navigate(Route.LAYOUT) }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = "Cấu hình: ${active.name}", color = UvgColors.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                Text(text = "${active.mode.label} · $activeCount nút đang hiển thị", color = UvgColors.textDim, fontSize = 12.5.sp)
            }
            Text(
                text = "Đổi",
                color = UvgColors.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { navigate(Route.PROFILES) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun TelemetryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = UvgColors.textDim, fontSize = 11.sp)
        Text(
            text = value,
            color = UvgColors.text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
