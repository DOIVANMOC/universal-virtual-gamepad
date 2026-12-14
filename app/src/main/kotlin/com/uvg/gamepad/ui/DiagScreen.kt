package com.uvg.gamepad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.core.hid.GamepadButton
import com.uvg.core.hid.GamepadHid
import com.uvg.core.hid.GamepadState
import com.uvg.gamepad.bridge.ShizukuBridge

/** Công cụ chẩn đoán: kiểm tra /dev/uhid, xem Android phân loại thiết bị ra sao, thử nút/demo. */
@Composable
fun DiagScreen() {
    val bridge by ShizukuBridge.state.collectAsState()
    var out by remember { mutableStateOf("") }

    fun show(title: String, text: String) {
        out = "== $title ==\n$text\n\n$out"
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenTitle("Chẩn đoán nâng cao", "Kiểm tra /dev/uhid và tín hiệu thiết bị trên Android")

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Trạng thái")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(UvgColors.bgSecondary)
                    .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Column {
                    StatusRow("Shizuku", if (bridge.shizukuRunning) 2 else 0, bridge.shizukuInfo.ifEmpty { "Chưa chạy" })
                    HairlineDivider()
                    StatusRow("Quyền Shizuku", if (bridge.permissionGranted) 2 else 0, if (bridge.permissionGranted) "Đã cấp" else "Chưa cấp")
                    HairlineDivider()
                    StatusRow("Dịch vụ shell", if (bridge.serviceConnected) 2 else 0, if (bridge.serviceConnected) "Đã kết nối" else "Chưa kết nối")
                    HairlineDivider()
                    StatusRow("Thiết bị đã tạo", if (bridge.deviceCreated) 2 else 0, if (bridge.deviceCreated) "Đã tạo" else "Chưa tạo")
                    HairlineDivider()
                    StatusRow("Android đã mở thiết bị", if (bridge.deviceOpened) 2 else 0, if (bridge.deviceOpened) "Đã mở" else "Chưa mở")
                }
            }
        }

        Panel {
            SectionLabel("Thông tin hệ thống")
            GhostButton(text = "Chẩn đoán /dev/uhid", modifier = Modifier.fillMaxWidth()) {
                ShizukuBridge.diagnoseAsync { show("Chẩn đoán", it) }
            }
            GhostButton(text = "Xem Android nhận gamepad thế nào", modifier = Modifier.fillMaxWidth()) {
                ShizukuBridge.dumpInputAsync { show("dumpsys input / getevent", it) }
            }
        }

        Panel {
            SectionLabel("Thử thiết bị")
            BodyText("Tạo tay cầm thử rồi mở một app kiểm tra tay cầm để xem từng nút/trục.", dim = true)
            PrimaryButton(text = "Tạo thiết bị thử", modifier = Modifier.fillMaxWidth()) {
                ShizukuBridge.createDeviceAsync { ok, msg -> show(if (ok) "Tạo thiết bị" else "Tạo thiết bị: LỖI", msg) }
            }
            GhostButton(text = "Nhấn nút A trong 1 giây", modifier = Modifier.fillMaxWidth(), enabled = bridge.deviceCreated) {
                show("Nút A", "Đã gửi nhấn A 1 giây")
                Thread {
                    ShizukuBridge.send(GamepadHid.encode(GamepadState().withButton(GamepadButton.A, true)))
                    Thread.sleep(1000)
                    ShizukuBridge.send(GamepadHid.encode(GamepadState.NEUTRAL))
                }.start()
            }
            GhostButton(text = "Chạy demo 20 giây (bắt đầu sau 5 giây)", modifier = Modifier.fillMaxWidth(), enabled = bridge.deviceCreated) {
                ShizukuBridge.runDemoAsync { show("Demo", it) }
            }
            GhostButton(text = "Huỷ thiết bị thử", modifier = Modifier.fillMaxWidth(), danger = true) {
                ShizukuBridge.destroyDeviceAsync()
                show("Huỷ", "Đã yêu cầu huỷ thiết bị")
            }
        }

        if (out.isNotEmpty()) {
            Panel {
                SectionLabel("Kết quả (chạm giữ để chọn/sao chép)")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF06080C))
                        .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                ) {
                    SelectionContainer {
                        Text(text = out, color = UvgColors.text, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, lineHeight = 15.sp)
                    }
                }
            }
        }
    }
}
