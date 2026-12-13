package com.uvg.gamepad.ui

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.core.hid.PcKey
import com.uvg.core.layout.ControlKind
import com.uvg.core.layout.ControlType
import com.uvg.core.layout.LayoutOps
import com.uvg.core.layout.PcControlConfig
import com.uvg.core.layout.PcControlKind
import com.uvg.core.layout.Profile
import com.uvg.gamepad.data.AppStore
import com.uvg.gamepad.editor.EditorActivity
import com.uvg.gamepad.overlay.OverlayService

@Composable
fun LayoutScreen(overlayAllowed: Boolean, navigate: (Route) -> Unit) {
    val ctx = LocalContext.current
    val profiles by AppStore.profiles.collectAsState()
    val profile = profiles.active
    var showAddKeyDialog by remember { mutableStateOf(false) }
    var rebindTargetId by remember { mutableStateOf<String?>(null) }

    val totalVisible = profile.controls.count { it.value.visible } + profile.pcControls.count { it.visible }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenTitle("Bố cục", "Cấu hình: ${profile.name}")

        Panel {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Xem trước (màn hình ngang)")
                Spacer(modifier = Modifier.weight(1f))
                StatusBadge("$totalVisible nút hiện", UvgColors.accent)
            }
            LayoutPreview(profile)
        }

        Panel {
            SectionLabel("Trình chỉnh sửa")
            BodyText("Kéo từng nút đến vị trí mong muốn, chụm hai ngón để đổi cỡ, chỉnh độ trong suốt, ẩn nút không cần và giãn khoảng cách A/B/X/Y.", dim = true)
            PrimaryButton(text = "Mở trình chỉnh sửa", modifier = Modifier.fillMaxWidth()) {
                ctx.startActivity(Intent(ctx, EditorActivity::class.java))
            }
            GhostButton(text = "Chỉnh ngay trên màn hình game", modifier = Modifier.fillMaxWidth()) {
                if (!overlayAllowed) {
                    navigate(Route.GUIDE)
                } else {
                    OverlayService.send(ctx, OverlayService.ACTION_EDIT)
                    (ctx as? Activity)?.moveTaskToBack(true)
                }
            }
        }

        Panel {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Phím Gaming & PC")
                Spacer(modifier = Modifier.weight(1f))
                StatusBadge("${profile.pcControls.size} phím PC", UvgColors.accent)
            }
            BodyText("Thêm phím bàn phím PC, Joystick WASD, chuột trái/phải hoặc bàn rê chuột. Sau khi thêm, mở Trình chỉnh sửa để kéo tới vị trí mong muốn.", dim = true)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PcAddChip("+ Phím PC", Modifier.weight(1f)) { showAddKeyDialog = true }
                PcAddChip("+ Joystick WASD", Modifier.weight(1f)) {
                    addPcControl(profile, PcControlKind.WASD_STICK, PcKey.W)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PcAddChip("+ Chuột trái", Modifier.weight(1f)) {
                    addPcControl(profile, PcControlKind.MOUSE_LEFT, PcKey.SPACE)
                }
                PcAddChip("+ Chuột phải", Modifier.weight(1f)) {
                    addPcControl(profile, PcControlKind.MOUSE_RIGHT, PcKey.SPACE)
                }
                PcAddChip("+ Bàn rê chuột", Modifier.weight(1f)) {
                    addPcControl(profile, PcControlKind.MOUSE_PAD, PcKey.SPACE)
                }
            }

            if (profile.pcControls.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    for (pc in profile.pcControls) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(UvgColors.surface)
                                .border(BorderStroke(1.dp, if (pc.visible) UvgColors.accent.copy(alpha = 0.4f) else UvgColors.outline), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = pc.label, color = UvgColors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = pc.kind.defaultLabel, color = UvgColors.textDim, fontSize = 11.sp)
                            }
                            if (pc.kind == PcControlKind.KEY) {
                                SmallActionChip("Đổi phím") { rebindTargetId = pc.id }
                            }
                            SmallActionChip(
                                text = if (pc.visible) "Hiện" else "Ẩn",
                                active = pc.visible,
                            ) {
                                AppStore.updateProfiles { s ->
                                    LayoutOps.updateProfile(s, LayoutOps.withPcControl(s.active, pc.id) { it.copy(visible = !pc.visible) })
                                }
                            }
                            SmallActionChip("Xoá", danger = true) {
                                AppStore.updateProfiles { s ->
                                    LayoutOps.updateProfile(s, LayoutOps.removePcControl(s.active, pc.id))
                                }
                            }
                        }
                    }
                }
            }
        }

        Panel {
            SectionLabel("Ẩn / hiện nhanh từng nút")
            BodyText("Chạm để bật hoặc tắt hiển thị từng nút trên màn hình.", dim = true)
            for (row in ControlType.values().toList().chunked(4)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for (t in row) {
                        val visible = profile.control(t).visible
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (visible) UvgColors.accent.copy(alpha = 0.14f) else UvgColors.surface)
                                .border(BorderStroke(1.dp, if (visible) UvgColors.accent.copy(alpha = 0.55f) else UvgColors.outline), RoundedCornerShape(12.dp))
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
                            Text(text = t.label, color = if (visible) UvgColors.accent else UvgColors.textDim, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    repeat(4 - row.size) { Box(modifier = Modifier.weight(1f)) }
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

private fun addPcControl(profile: Profile, kind: PcControlKind, key: PcKey) {
    val n = profile.pcControls.size
    val (cx, cy) = when (kind) {
        PcControlKind.WASD_STICK -> 0.22f to 0.55f
        PcControlKind.MOUSE_PAD -> 0.75f to 0.50f
        PcControlKind.MOUSE_LEFT -> 0.68f to 0.78f
        PcControlKind.MOUSE_RIGHT -> 0.80f to 0.78f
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
private fun PcAddChip(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(UvgColors.accent.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, UvgColors.accent.copy(alpha = 0.45f)), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = UvgColors.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun SmallActionChip(text: String, active: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    val color = when {
        danger -> Color(0xFFE57373)
        active -> UvgColors.accent
        else -> UvgColors.textDim
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, color.copy(alpha = 0.45f)), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PcKeyPickerDialog(title: String, onDismiss: () -> Unit, onSelect: (PcKey) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UvgColors.cardElevated,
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(UvgColors.surface)
                                    .border(BorderStroke(1.dp, UvgColors.outline), RoundedCornerShape(10.dp))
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

@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, color = UvgColors.text, fontSize = 28.sp, fontWeight = FontWeight.Light)
        if (subtitle != null) Text(text = subtitle, color = UvgColors.textDim, fontSize = 13.sp)
    }
}

/** Mô phỏng màn hình ngang rộng 800dp có lưới blueprint và màu nút A/B/X/Y + phím PC. */
@Composable
fun LayoutPreview(profile: Profile) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2.1f)
            .clip(RoundedCornerShape(16.dp))
            .background(UvgColors.bg)
            .border(BorderStroke(1.dp, UvgColors.outline), RoundedCornerShape(16.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 12
            val rows = 6
            for (i in 1 until cols) {
                val x = size.width * i / cols
                drawLine(Color(0x14FFFFFF), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            }
            for (j in 1 until rows) {
                val y = size.height * j / rows
                drawLine(Color(0x14FFFFFF), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
        }
        val pw = maxWidth
        val ph = maxHeight
        val unit: Dp = pw / 800f
        for (t in ControlType.values()) {
            val c = profile.control(t)
            if (!c.visible) continue
            val w = unit * (t.baseWidthDp * c.sizeScale * profile.globalScale)
            val h = unit * (t.baseHeightDp * c.sizeScale * profile.globalScale)
            val alpha = profile.effectiveAlpha(t)
            val shape = if (t.kind == ControlKind.BUTTON && t.baseWidthDp != t.baseHeightDp) RoundedCornerShape(50) else if (t.kind == ControlKind.DPAD) RoundedCornerShape(10.dp) else CircleShape
            val tint = when (t) {
                ControlType.A -> Color(0xFF8FD0A8)
                ControlType.B -> Color(0xFFE39A9A)
                ControlType.X -> Color(0xFF8FB9E8)
                ControlType.Y -> Color(0xFFE8D28F)
                else -> UvgColors.text
            }
            Box(
                modifier = Modifier
                    .offset(x = pw * c.cx - w / 2f, y = ph * c.cy - h / 2f)
                    .size(width = w, height = h)
                    .clip(shape)
                    .background(UvgColors.cardElevated.copy(alpha = alpha * 0.9f))
                    .border(BorderStroke(1.dp, tint.copy(alpha = alpha * 0.65f)), shape),
                contentAlignment = Alignment.Center,
            ) {
                if (t.kind == ControlKind.STICK) {
                    Box(
                        modifier = Modifier
                            .size(w * 0.45f)
                            .clip(CircleShape)
                            .background(UvgColors.accent.copy(alpha = alpha * 0.25f))
                            .border(BorderStroke(1.dp, UvgColors.accent.copy(alpha = alpha * 0.7f)), CircleShape),
                    )
                } else if (w > 18.dp) {
                    Text(text = t.label, color = tint.copy(alpha = alpha), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        for (pc in profile.pcControls) {
            if (!pc.visible) continue
            val w = unit * (pc.kind.baseWidthDp * pc.sizeScale * profile.globalScale)
            val h = unit * (pc.kind.baseHeightDp * pc.sizeScale * profile.globalScale)
            val alpha = profile.effectivePcAlpha(pc)
            val shape = when (pc.kind) {
                PcControlKind.WASD_STICK -> CircleShape
                PcControlKind.MOUSE_PAD -> RoundedCornerShape(8.dp)
                else -> RoundedCornerShape(6.dp)
            }
            Box(
                modifier = Modifier
                    .offset(x = pw * pc.cx - w / 2f, y = ph * pc.cy - h / 2f)
                    .size(width = w, height = h)
                    .clip(shape)
                    .background(UvgColors.cardElevated.copy(alpha = alpha * 0.9f))
                    .border(BorderStroke(1.dp, UvgColors.accent.copy(alpha = alpha * 0.75f)), shape),
                contentAlignment = Alignment.Center,
            ) {
                if (pc.kind == PcControlKind.WASD_STICK) {
                    Box(
                        modifier = Modifier
                            .size(w * 0.45f)
                            .clip(CircleShape)
                            .background(UvgColors.accent.copy(alpha = alpha * 0.25f))
                            .border(BorderStroke(1.dp, UvgColors.accent.copy(alpha = alpha * 0.7f)), CircleShape),
                    )
                } else if (w > 18.dp) {
                    Text(text = pc.label, color = UvgColors.accent.copy(alpha = alpha), fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}
