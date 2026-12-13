package com.uvg.gamepad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uvg.core.layout.LayoutOps
import com.uvg.core.layout.Limits
import com.uvg.gamepad.data.AppStore
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(navigate: (Route) -> Unit) {
    val profiles by AppStore.profiles.collectAsState()
    val settings by AppStore.settings.collectAsState()
    val p = profiles.active

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenTitle("Cài đặt", "Áp dụng ngay và tự động lưu")

        Panel {
            SectionLabel("Hiển thị: ${p.name}")
            LabeledSlider(
                label = "Kích thước tất cả nút",
                value = p.globalScale,
                range = Limits.GLOBAL_SCALE_MIN..Limits.GLOBAL_SCALE_MAX,
                valueText = "${(p.globalScale * 100).roundToInt()}%",
            ) { v -> AppStore.updateProfiles { s -> LayoutOps.updateProfile(s, s.active.copy(globalScale = v)) } }
            LabeledSlider(
                label = "Độ trong suốt chung",
                value = p.globalOpacity,
                range = Limits.GLOBAL_OPACITY_MIN..1f,
                valueText = "${(p.globalOpacity * 100).roundToInt()}%",
            ) { v -> AppStore.updateProfiles { s -> LayoutOps.updateProfile(s, s.active.copy(globalOpacity = v)) } }
        }

        Panel {
            SectionLabel("Cảm ứng & Phản hồi")
            LabeledSlider(
                label = "Vùng chết của cần analog",
                value = settings.deadzone,
                range = 0f..Limits.DEADZONE_MAX,
                valueText = "${(settings.deadzone * 100).roundToInt()}%",
            ) { v -> AppStore.updateSettings { it.copy(deadzone = v) } }
            SwitchRow("Rung khi chạm", "Phản hồi xúc giác nhẹ khi nhấn nút", settings.haptics) { v -> AppStore.updateSettings { it.copy(haptics = v) } }
        }

        Panel {
            SectionLabel("Giao diện")
            SwitchRow("Hiện nhãn trên nút", "Hiển thị chữ A, B, X, Y, L1, R1...", settings.showLabels) { v -> AppStore.updateSettings { it.copy(showLabels = v) } }
            SwitchRow("Hiệu ứng chuyển động", "Hiệu ứng nhấn và hiện/ẩn mượt", settings.animations) { v -> AppStore.updateSettings { it.copy(animations = v) } }
        }

        Panel {
            SectionLabel("Hỗ trợ & Chẩn đoán")
            GhostButton(text = "Hướng dẫn cấp quyền", modifier = Modifier.fillMaxWidth()) { navigate(Route.GUIDE) }
            GhostButton(text = "Chẩn đoán nâng cao", modifier = Modifier.fillMaxWidth()) { navigate(Route.DIAG) }
            BodyText("Universal Virtual Gamepad 0.2. Tạo tay cầm ảo (UHID) qua Shizuku, không cần root. Chỉ game có hỗ trợ tay cầm mới nhận được; hãy tự kiểm tra từng game.", dim = true)
        }
    }
}
