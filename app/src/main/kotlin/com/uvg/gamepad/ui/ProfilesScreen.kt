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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.core.layout.InputMode
import com.uvg.core.layout.LayoutOps
import com.uvg.gamepad.data.AppStore

@Composable
fun ProfilesScreen() {
    val state by AppStore.profiles.collectAsState()
    var renameId by remember { mutableStateOf<String?>(null) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var resetId by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenTitle("Cấu hình", "Lưu và chuyển nhanh bố cục theo từng tựa game")

        PrimaryButton(text = "Tạo cấu hình mới", modifier = Modifier.fillMaxWidth()) { creating = true }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Danh sách cấu hình")
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "${state.profiles.size} cấu hình", color = UvgColors.textDim, fontSize = 12.sp)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(UvgColors.bgSecondary)
                    .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(12.dp)),
            ) {
                Column {
                    state.profiles.forEachIndexed { index, p ->
                        if (index > 0) HairlineDivider()
                        val active = p.id == state.activeId
                        val visibleCount = if (p.mode == InputMode.GAMEPAD) {
                            p.controls.count { it.value.visible }
                        } else {
                            p.pcControls.count { it.visible }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (active) UvgColors.surface.copy(alpha = 0.65f) else UvgColors.bgSecondary)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                ProfileModeIcon(mode = p.mode, active = active)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(text = p.name, color = UvgColors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${p.mode.label} · $visibleCount nút · Tỉ lệ ${(p.globalScale * 100).toInt()}%",
                                        color = UvgColors.textDim,
                                        fontSize = 12.sp,
                                    )
                                }
                                if (active) {
                                    StatusBadge("Đang dùng", UvgColors.accent)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(UvgColors.surface)
                                            .border(BorderStroke(0.8.dp, UvgColors.accent.copy(alpha = 0.5f)), RoundedCornerShape(8.dp))
                                            .clickable { AppStore.updateProfiles { LayoutOps.setActive(it, p.id) } }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(text = "Chọn", color = UvgColors.accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                ProfileAction("Nhân bản", Modifier.weight(1f)) {
                                    AppStore.updateProfiles { LayoutOps.duplicate(it, p.id) }
                                }
                                ProfileAction("Đổi tên", Modifier.weight(1f)) {
                                    renameId = p.id
                                }
                                if (active) {
                                    ProfileAction("Mặc định", Modifier.weight(1f)) {
                                        resetId = p.id
                                    }
                                }
                                if (state.profiles.size > 1) {
                                    ProfileAction("Xóa", Modifier.weight(1f), danger = true) {
                                        deleteId = p.id
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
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

@Composable
private fun ProfileModeIcon(mode: InputMode, active: Boolean) {
    val tint = if (active) UvgColors.accent else UvgColors.textDim
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(UvgColors.surface)
            .border(BorderStroke(0.8.dp, if (active) UvgColors.accent.copy(alpha = 0.45f) else UvgColors.outline), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val s = size.width
            val st = Stroke(width = s * 0.09f, cap = StrokeCap.Round)
            if (mode == InputMode.GAMEPAD) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(s * 0.06f, s * 0.22f),
                    size = Size(s * 0.88f, s * 0.56f),
                    cornerRadius = CornerRadius(s * 0.2f, s * 0.2f),
                    style = st,
                )
                drawLine(tint, Offset(s * 0.24f, s * 0.5f), Offset(s * 0.4f, s * 0.5f), strokeWidth = s * 0.09f, cap = StrokeCap.Round)
                drawLine(tint, Offset(s * 0.32f, s * 0.42f), Offset(s * 0.32f, s * 0.58f), strokeWidth = s * 0.09f, cap = StrokeCap.Round)
                drawCircle(tint, radius = s * 0.06f, center = Offset(s * 0.64f, s * 0.44f))
                drawCircle(tint, radius = s * 0.06f, center = Offset(s * 0.74f, s * 0.56f))
            } else {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(s * 0.08f, s * 0.2f),
                    size = Size(s * 0.84f, s * 0.52f),
                    cornerRadius = CornerRadius(s * 0.1f, s * 0.1f),
                    style = st,
                )
                drawLine(tint, Offset(s * 0.26f, s * 0.82f), Offset(s * 0.74f, s * 0.82f), strokeWidth = s * 0.09f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun ProfileAction(text: String, modifier: Modifier = Modifier, danger: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(UvgColors.bgSecondary)
            .border(BorderStroke(0.8.dp, if (danger) UvgColors.danger.copy(alpha = 0.4f) else UvgColors.outline), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (danger) UvgColors.danger else UvgColors.textDim,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
