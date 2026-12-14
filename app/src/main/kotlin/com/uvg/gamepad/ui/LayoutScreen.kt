package com.uvg.gamepad.ui

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.core.hid.PcKey
import com.uvg.core.layout.ControlType
import com.uvg.core.layout.InputMode
import com.uvg.core.layout.LayoutOps
import com.uvg.core.layout.PcControlConfig
import com.uvg.core.layout.PcControlKind
import com.uvg.core.layout.Profile
import com.uvg.gamepad.data.AppStore
import com.uvg.gamepad.editor.EditorActivity
import com.uvg.gamepad.overlay.OverlayService

private val LEFT_GROUP = listOf(ControlType.STICK_LEFT, ControlType.DPAD, ControlType.L1, ControlType.L2)
private val RIGHT_GROUP = listOf(ControlType.STICK_RIGHT, ControlType.A, ControlType.B, ControlType.X, ControlType.Y, ControlType.R1, ControlType.R2)

@Composable
fun LayoutScreen(overlayAllowed: Boolean, navigate: (Route) -> Unit) {
    val ctx = LocalContext.current
    val profiles by AppStore.profiles.collectAsState()
    val profile = profiles.active
    var showAddKeyDialog by remember { mutableStateOf(false) }
    var rebindTargetId by remember { mutableStateOf<String?>(null) }

    val visibleCount = if (profile.mode == InputMode.GAMEPAD) {
        profile.controls.count { it.value.visible }
    } else {
        profile.pcControls.count { it.visible }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenTitle("Bố cục", "Cấu hình đang dùng: ${profile.name}")

        ModeSwitcher(profile.mode) { next ->
            AppStore.updateProfiles { s ->
                LayoutOps.updateProfile(s, LayoutOps.setMode(s.active, next))
            }
        }

        // Khu vực Preview + nút chạy thử Overlay / Trình chỉnh sửa đặt ngay bên dưới
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Xem trước (${profile.mode.label})")
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "$visibleCount nút hiển thị", color = UvgColors.textDim, fontSize = 12.sp)
            }

            LayoutPreview(profile)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PrimaryButton(text = "Mở trình chỉnh sửa", modifier = Modifier.weight(1f)) {
                    ctx.startActivity(Intent(ctx, EditorActivity::class.java))
                }
                GhostButton(text = "Thử trên màn hình", modifier = Modifier.weight(1f)) {
                    if (!overlayAllowed) {
                        navigate(Route.GUIDE)
                    } else {
                        OverlayService.send(ctx, OverlayService.ACTION_EDIT)
                        (ctx as? Activity)?.moveTaskToBack(true)
                    }
                }
            }
        }

        if (profile.mode == InputMode.PC) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Phím Gaming & PC")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(text = "${profile.pcControls.size} phím", color = UvgColors.textDim, fontSize = 12.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PcAddButton("+ Phím PC", Modifier.weight(1f)) { showAddKeyDialog = true }
                    PcAddButton("+ Joystick WASD", Modifier.weight(1f)) {
                        addPcControl(profile, PcControlKind.WASD_STICK, PcKey.W)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PcAddButton("+ Chuột trái (LMB)", Modifier.weight(1f)) {
                        addPcControl(profile, PcControlKind.MOUSE_LEFT, PcKey.SPACE)
                    }
                    PcAddButton("+ Chuột phải (RMB)", Modifier.weight(1f)) {
                        addPcControl(profile, PcControlKind.MOUSE_RIGHT, PcKey.SPACE)
                    }
                }
                PcAddButton("+ Bàn rê chuột (Mouse Pad)", Modifier.fillMaxWidth()) {
                    addPcControl(profile, PcControlKind.MOUSE_PAD, PcKey.SPACE)
                }

                if (profile.pcControls.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(UvgColors.bgSecondary)
                            .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(12.dp)),
                    ) {
                        Column {
                            profile.pcControls.forEachIndexed { index, pc ->
                                if (index > 0) HairlineDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (pc.visible) UvgColors.accent else UvgColors.outline),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = pc.label, color = UvgColors.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(text = pc.kind.defaultLabel, color = UvgColors.textDim, fontSize = 11.5.sp)
                                    }
                                    if (pc.kind == PcControlKind.KEY) {
                                        InlineAction("Đổi phím") { rebindTargetId = pc.id }
                                    }
                                    InlineAction(
                                        text = if (pc.visible) "Hiện" else "Ẩn",
                                        active = pc.visible,
                                    ) {
                                        AppStore.updateProfiles { s ->
                                            LayoutOps.updateProfile(s, LayoutOps.withPcControl(s.active, pc.id) { it.copy(visible = !pc.visible) })
                                        }
                                    }
                                    InlineAction("Xoá", danger = true) {
                                        AppStore.updateProfiles { s ->
                                            LayoutOps.updateProfile(s, LayoutOps.removePcControl(s.active, pc.id))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    BodyText("Chưa có phím PC nào. Thêm phím bàn phím, Joystick WASD hoặc chuột ở trên để bắt đầu.", dim = true)
                }
            }
        } else {
            // Bật / tắt nhanh nhóm nút Trái & Phải
            val leftOn = LEFT_GROUP.any { profile.control(it).visible }
            val rightOn = RIGHT_GROUP.any { profile.control(it).visible }
            val leftActiveCount = LEFT_GROUP.count { profile.control(it).visible }
            val rightActiveCount = RIGHT_GROUP.count { profile.control(it).visible }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Nhóm nút nhanh")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(UvgColors.bgSecondary)
                        .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                ) {
                    Column {
                        GroupSwitchRow(
                            title = "Cụm nút trái",
                            subtitle = "Cần trái, D-Pad, L1, L2 ($leftActiveCount/${LEFT_GROUP.size})",
                            checked = leftOn,
                        ) { next ->
                            AppStore.updateProfiles { s ->
                                var p = s.active
                                for (t in LEFT_GROUP) {
                                    p = LayoutOps.withControl(p, t) { it.copy(visible = next) }
                                }
                                LayoutOps.updateProfile(s, p)
                            }
                        }
                        HairlineDivider()
                        GroupSwitchRow(
                            title = "Cụm nút phải",
                            subtitle = "Cần phải, A/B/X/Y, R1, R2 ($rightActiveCount/${RIGHT_GROUP.size})",
                            checked = rightOn,
                        ) { next ->
                            AppStore.updateProfiles { s ->
                                var p = s.active
                                for (t in RIGHT_GROUP) {
                                    p = LayoutOps.withControl(p, t) { it.copy(visible = next) }
                                }
                                LayoutOps.updateProfile(s, p)
                            }
                        }
                    }
                }
            }

            // Ẩn / hiện từng nút
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Ẩn / hiện từng nút")
                for (row in ControlType.values().toList().chunked(4)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        for (t in row) {
                            val visible = profile.control(t).visible
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (visible) UvgColors.surface else UvgColors.bgSecondary)
                                    .border(
                                        BorderStroke(0.8.dp, if (visible) UvgColors.accent.copy(alpha = 0.5f) else UvgColors.outline),
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable {
                                        AppStore.updateProfiles { s ->
                                            LayoutOps.updateProfile(s, LayoutOps.withControl(s.active, t) { it.copy(visible = !visible) })
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (visible) UvgColors.accent else UvgColors.outline),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = t.label,
                                    color = if (visible) UvgColors.text else UvgColors.textDim,
                                    fontSize = 11.sp,
                                    fontWeight = if (visible) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(4 - row.size) { Box(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

    if (showAddKeyDialog) {
        PcKeyPickerDialog(
            title = "Chọn phím PC để thêm",
            onDismiss = { showAddKeyDialog = false },
            onSelect = { key ->
                showAddKeyDialog = false
                addPcControl(profile, PcControlKind.KEY, key)
            },
        )
    }

    val targetId = rebindTargetId
    if (targetId != null) {
        PcKeyPickerDialog(
            title = "Đổi phím PC",
            onDismiss = { rebindTargetId = null },
            onSelect = { key ->
                rebindTargetId = null
                AppStore.updateProfiles { s ->
                    LayoutOps.updateProfile(
                        s,
                        LayoutOps.withPcControl(s.active, targetId) { it.copy(key = key, label = key.label) },
                    )
                }
            },
        )
    }
}

@Composable
private fun GroupSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = UvgColors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = UvgColors.textDim, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = UvgColors.bg,
                checkedTrackColor = UvgColors.accent,
                uncheckedThumbColor = UvgColors.textDim,
                uncheckedTrackColor = UvgColors.surface,
                uncheckedBorderColor = UvgColors.outline,
            ),
        )
    }
}

@Composable
fun ModeSwitcher(mode: InputMode, onSelect: (InputMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(UvgColors.bgSecondary)
            .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(10.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ModeOption(
            title = "Gamepad",
            selected = mode == InputMode.GAMEPAD,
            modifier = Modifier.weight(1f),
        ) { onSelect(InputMode.GAMEPAD) }
        ModeOption(
            title = "PC & Mouse",
            selected = mode == InputMode.PC,
            modifier = Modifier.weight(1f),
        ) { onSelect(InputMode.PC) }
    }
}

@Composable
private fun ModeOption(title: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) UvgColors.surface else Color.Transparent)
            .then(
                if (selected) Modifier.border(BorderStroke(0.8.dp, UvgColors.accent.copy(alpha = 0.45f)), RoundedCornerShape(8.dp))
                else Modifier,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            color = if (selected) UvgColors.accent else UvgColors.textDim,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

private fun addPcControl(profile: Profile, kind: PcControlKind, key: PcKey) {
    val n = profile.pcControls.size
    val (cx, cy) = when (kind) {
        PcControlKind.WASD_STICK -> 0.18f to 0.60f
        PcControlKind.MOUSE_PAD -> 0.78f to 0.54f
        PcControlKind.MOUSE_LEFT -> 0.64f to 0.80f
        PcControlKind.MOUSE_RIGHT -> 0.88f to 0.80f
        PcControlKind.KEY -> {
            val col = n % 4
            val row = (n / 4) % 3
            (0.36f + col * 0.09f).coerceIn(0.15f, 0.85f) to (0.28f + row * 0.14f).coerceIn(0.15f, 0.85f)
        }
    }
    val item = PcControlConfig(
        id = LayoutOps.newId(),
        kind = kind,
        key = key,
        label = if (kind == PcControlKind.KEY) key.label else kind.defaultLabel,
        cx = cx,
        cy = cy,
    )
    AppStore.updateProfiles { s ->
        LayoutOps.updateProfile(s, LayoutOps.addPcControl(s.active, item))
    }
}

@Composable
private fun PcAddButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(UvgColors.surface)
            .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = UvgColors.accent, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun InlineAction(text: String, active: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    val color = when {
        danger -> UvgColors.danger
        active -> UvgColors.accent
        else -> UvgColors.textDim
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(UvgColors.surface)
            .border(BorderStroke(0.8.dp, color.copy(alpha = 0.4f)), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PcKeyPickerDialog(title: String, onDismiss: () -> Unit, onSelect: (PcKey) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UvgColors.surface,
        title = { Text(text = title, color = UvgColors.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (row in PcKey.values().toList().chunked(4)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        for (k in row) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(UvgColors.bgSecondary)
                                    .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(8.dp))
                                    .clickable { onSelect(k) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = k.label, color = UvgColors.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        repeat(4 - row.size) { Box(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = UvgColors.accent)
            }
        },
    )
}
