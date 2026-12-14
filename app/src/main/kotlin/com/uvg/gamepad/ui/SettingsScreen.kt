package com.uvg.gamepad.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.core.layout.LayoutOps
import com.uvg.core.layout.Limits
import com.uvg.gamepad.data.AppStore
import kotlin.math.roundToInt

private const val GITHUB_URL = "https://github.com/DOIVANMOC/universal-virtual-gamepad"

@Composable
fun SettingsScreen(navigate: (Route) -> Unit) {
    val ctx = LocalContext.current
    val profiles by AppStore.profiles.collectAsState()
    val settings by AppStore.settings.collectAsState()
    val p = profiles.active

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ScreenTitle("Cài đặt", "Tự động lưu và áp dụng ngay cho lớp phủ")

        // Nhóm 1: Phản hồi và tương tác
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Phản hồi và tương tác")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(UvgColors.bgSecondary)
                    .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Column {
                    SwitchRow(
                        label = "Haptic Feedback",
                        description = "Phản hồi rung nhẹ khi nhấn nút",
                        checked = settings.haptics,
                    ) { v -> AppStore.updateSettings { it.copy(haptics = v) } }
                    HairlineDivider()
                    SwitchRow(
                        label = "Hiệu ứng nhấn",
                        description = "Hiệu ứng thu phóng và hiện/ẩn mượt",
                        checked = settings.animations,
                    ) { v -> AppStore.updateSettings { it.copy(animations = v) } }
                    HairlineDivider()
                    SwitchRow(
                        label = "Hiển thị nhãn nút",
                        description = "Hiện chữ A, B, X, Y, L1, R1 trên tay cầm",
                        checked = settings.showLabels,
                    ) { v -> AppStore.updateSettings { it.copy(showLabels = v) } }
                    HairlineDivider()
                    LabeledSlider(
                        label = "Vùng chết cần analog",
                        value = settings.deadzone,
                        range = 0f..Limits.DEADZONE_MAX,
                        valueText = "${(settings.deadzone * 100).roundToInt()}%",
                    ) { v -> AppStore.updateSettings { it.copy(deadzone = v) } }
                }
            }
        }

        // Nhóm 2: Giao diện Overlay
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Giao diện")
                Text(
                    text = " · ${p.name}",
                    color = UvgColors.accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                )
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
                    LabeledSlider(
                        label = "Kích thước tất cả nút",
                        value = p.globalScale,
                        range = Limits.GLOBAL_SCALE_MIN..Limits.GLOBAL_SCALE_MAX,
                        valueText = "${(p.globalScale * 100).roundToInt()}%",
                    ) { v -> AppStore.updateProfiles { s -> LayoutOps.updateProfile(s, s.active.copy(globalScale = v)) } }
                    HairlineDivider()
                    LabeledSlider(
                        label = "Độ trong suốt chung",
                        value = p.globalOpacity,
                        range = Limits.GLOBAL_OPACITY_MIN..1f,
                        valueText = "${(p.globalOpacity * 100).roundToInt()}%",
                    ) { v -> AppStore.updateProfiles { s -> LayoutOps.updateProfile(s, s.active.copy(globalOpacity = v)) } }
                }
            }
        }

        // Nhóm 3: Hỗ trợ & Thông tin ứng dụng
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Thông tin ứng dụng")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(UvgColors.bgSecondary)
                    .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(12.dp)),
            ) {
                Column {
                    SettingsNavRow("Hướng dẫn cấp quyền", "Thiết lập Overlay và Shizuku") {
                        navigate(Route.GUIDE)
                    }
                    HairlineDivider()
                    SettingsNavRow("Chẩn đoán nâng cao", "Kiểm tra /dev/uhid và tín hiệu đầu vào") {
                        navigate(Route.DIAG)
                    }
                    HairlineDivider()
                    SettingsInfoRow("Phiên bản", "0.3.0 (UHID · Không cần root)")
                    HairlineDivider()
                    SettingsNavRow("Mã nguồn GitHub", "DOIVANMOC/universal-virtual-gamepad") {
                        try {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(ctx, "Không mở được trình duyệt", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, color = UvgColors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = UvgColors.textDim, fontSize = 12.sp)
        }
        Text(text = "›", color = UvgColors.textDim, fontSize = 18.sp)
    }
}

@Composable
private fun SettingsInfoRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, color = UvgColors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(text = value, color = UvgColors.textDim, fontSize = 12.5.sp)
    }
}
