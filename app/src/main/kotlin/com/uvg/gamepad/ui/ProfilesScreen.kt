package com.uvg.gamepad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.core.layout.LayoutOps
import com.uvg.gamepad.data.AppStore

@Composable
fun ProfilesScreen() {
    val state by AppStore.profiles.collectAsState()
    var renameId by remember { mutableStateOf<String?>(null) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var resetId by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle("Cấu hình", "Lưu nhiều bố cục khác nhau cho từng tựa game")

        for (p in state.profiles) {
            val active = p.id == state.activeId
            Panel(highlight = active) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = p.name, color = UvgColors.text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = "${p.controls.count { it.value.visible }} nút hiển thị · Tỉ lệ ${(p.globalScale * 100).toInt()}%",
                            color = UvgColors.textDim,
                            fontSize = 12.sp,
                        )
                    }
                    if (active) {
                        StatusBadge("ĐANG DÙNG", UvgColors.accent)
                    } else {
                        PrimaryButton(text = "Dùng") { AppStore.updateProfiles { LayoutOps.setActive(it, p.id) } }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GhostButton(text = "Nhân bản", modifier = Modifier.weight(1f)) { AppStore.updateProfiles { LayoutOps.duplicate(it, p.id) } }
                    GhostButton(text = "Đổi tên", modifier = Modifier.weight(1f)) { renameId = p.id }
                    GhostButton(text = "Xóa", modifier = Modifier.weight(1f), enabled = state.profiles.size > 1, danger = true) { deleteId = p.id }
                }
                if (active) GhostButton(text = "Khôi phục bố cục mặc định", modifier = Modifier.fillMaxWidth()) { resetId = p.id }
            }
        }
        PrimaryButton(text = "Tạo cấu hình mới", modifier = Modifier.fillMaxWidth()) { creating = true }
    }

    if (creating) {
        NameDialog("Cấu hình mới", "Cấu hình mới", "Tạo", onConfirm = { name ->
            AppStore.updateProfiles { LayoutOps.create(it, name) }
            creating = false
        }, onDismiss = { creating = false })
    }
    renameId?.let { id ->
        val p = state.profiles.firstOrNull { it.id == id }
        if (p != null) {
            NameDialog("Đổi tên", p.name, "Lưu", onConfirm = { name ->
                AppStore.updateProfiles { LayoutOps.rename(it, id, name) }
                renameId = null
            }, onDismiss = { renameId = null })
        }
    }
    deleteId?.let { id ->
        val p = state.profiles.firstOrNull { it.id == id }
        if (p != null) {
            ConfirmDialog("Xóa cấu hình", "Xóa \"${p.name}\"? Thao tác này không hoàn tác được.", "Xóa", onConfirm = {
                AppStore.updateProfiles { LayoutOps.remove(it, id) }
                deleteId = null
            }, onDismiss = { deleteId = null })
        }
    }
    resetId?.let { id ->
        val p = state.profiles.firstOrNull { it.id == id }
        if (p != null) {
            ConfirmDialog("Khôi phục mặc định", "Đưa mọi nút của \"${p.name}\" về vị trí, kích thước và độ trong suốt mặc định?", "Khôi phục", onConfirm = {
                AppStore.updateProfiles { s ->
                    val target = s.profiles.firstOrNull { it.id == id }
                    if (target == null) s else LayoutOps.updateProfile(s, LayoutOps.resetLayout(target))
                }
                resetId = null
            }, onDismiss = { resetId = null })
        }
    }
}
