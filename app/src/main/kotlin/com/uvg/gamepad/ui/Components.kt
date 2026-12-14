package com.uvg.gamepad.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.core.layout.ControlKind
import com.uvg.core.layout.ControlType
import com.uvg.core.layout.InputMode
import com.uvg.core.layout.PcControlKind
import com.uvg.core.layout.Profile

object UvgColors {
    val bg = Color(0xFF07080A)
    val bgSecondary = Color(0xFF0E1015)
    val surface = Color(0xFF161920)
    val card = Color(0xFF0E1015)
    val cardElevated = Color(0xFF161920)
    val outline = Color(0xFF262A34)
    val text = Color(0xFFFFFFFF)
    val textDim = Color(0xFFA1A8B3)
    val accent = Color(0xFFE62E3D)
    val accentDeep = Color(0xFFB81D2A)
    val warn = Color(0xFFF59E0B)
    val danger = Color(0xFFFF4757)
    val ok = Color(0xFF4ADE80)
}

fun Modifier.pressScale(interactionSource: MutableInteractionSource, targetScale: Float = 0.97f): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) targetScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun UvgTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = UvgColors.accent,
            onPrimary = UvgColors.text,
            secondary = UvgColors.accentDeep,
            background = UvgColors.bg,
            onBackground = UvgColors.text,
            surface = UvgColors.bgSecondary,
            onSurface = UvgColors.text,
            surfaceVariant = UvgColors.surface,
            onSurfaceVariant = UvgColors.textDim,
            outline = UvgColors.outline,
            error = UvgColors.danger,
        ),
        content = content,
    )
}

/** Khối nội dung phân tầng nền Đen - Đỏ - Trắng sắc nét. */
@Composable
fun Panel(modifier: Modifier = Modifier, highlight: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) UvgColors.surface else UvgColors.bgSecondary,
        border = if (highlight) BorderStroke(1.dp, UvgColors.accent.copy(alpha = 0.65f)) else BorderStroke(0.8.dp, UvgColors.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun HairlineDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(UvgColors.outline),
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        color = UvgColors.textDim,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
fun BodyText(text: String, dim: Boolean = false) {
    Text(
        text = text,
        color = if (dim) UvgColors.textDim else UvgColors.text,
        fontSize = if (dim) 13.sp else 14.sp,
        lineHeight = 20.sp,
    )
}

@Composable
fun StatusBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(BorderStroke(0.8.dp, color.copy(alpha = 0.35f)), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text = text, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Dòng kiểm tra trạng thái dạng danh sách gọn gàng, không bọc Card. */
@Composable
fun StatusRow(label: String, state: Int, detail: String = "") {
    val targetColor = when (state) {
        2 -> UvgColors.ok
        1 -> UvgColors.warn
        else -> UvgColors.textDim
    }
    val color by animateColorAsState(targetValue = targetColor, animationSpec = tween(220), label = "statusDot")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, color = UvgColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (detail.isNotEmpty()) {
            Text(text = detail, color = color, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .height(44.dp)
            .pressScale(interaction, 0.98f),
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = UvgColors.accent,
            contentColor = UvgColors.text,
            disabledContainerColor = UvgColors.surface,
            disabledContentColor = UvgColors.textDim,
        ),
    ) { Text(text = text, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp) }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .height(42.dp)
            .pressScale(interaction, 0.98f),
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (danger) UvgColors.danger.copy(alpha = 0.55f) else UvgColors.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = UvgColors.surface,
            contentColor = if (danger) UvgColors.danger else UvgColors.text,
            disabledContentColor = UvgColors.textDim,
        ),
    ) { Text(text = text, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
}

@Composable
fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueText: String, onChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, color = UvgColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(text = valueText, color = UvgColors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = UvgColors.text,
                activeTrackColor = UvgColors.accent,
                inactiveTrackColor = UvgColors.outline,
            ),
        )
    }
}

@Composable
fun SwitchRow(label: String, description: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = label, color = UvgColors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (description != null) Text(text = description, color = UvgColors.textDim, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = UvgColors.text,
                checkedTrackColor = UvgColors.accent,
                uncheckedThumbColor = UvgColors.textDim,
                uncheckedTrackColor = UvgColors.surface,
                uncheckedBorderColor = UvgColors.outline,
            ),
        )
    }
}

@Composable
fun CheckMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(14.dp)) {
        val p = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.75f)
            lineTo(size.width * 0.82f, size.height * 0.28f)
        }
        drawPath(
            path = p,
            color = color,
            style = Stroke(width = size.width * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Nút bật/tắt công nghiệp Đen - Đỏ - Trắng, phân biệt rõ trạng thái hoạt động và nghỉ. */
@Composable
fun PowerButton(on: Boolean, ready: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val targetRing = when {
        on -> UvgColors.accent
        ready -> UvgColors.text
        else -> UvgColors.textDim
    }
    val ring by animateColorAsState(targetValue = targetRing, animationSpec = tween(240), label = "powerRing")
    val bgColor by animateColorAsState(
        targetValue = if (on) Color(0xFF1F0C11) else UvgColors.bg,
        animationSpec = tween(240),
        label = "powerBg",
    )

    Box(
        modifier = Modifier
            .size(126.dp)
            .pressScale(interaction, 0.94f)
            .clip(CircleShape)
            .background(bgColor)
            .border(if (on) 2.5.dp else 1.5.dp, ring.copy(alpha = if (on) 1f else 0.35f), CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(98.dp)
                .clip(CircleShape)
                .background(UvgColors.surface)
                .border(0.8.dp, if (on) UvgColors.accent.copy(alpha = 0.5f) else UvgColors.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(38.dp)) {
                val w = size.width
                val stroke = w * 0.10f
                drawArc(
                    color = if (on) UvgColors.accent else ring,
                    startAngle = -60f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(w - stroke, w - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawLine(
                    color = if (on) UvgColors.text else ring,
                    start = Offset(w / 2f, stroke / 2f),
                    end = Offset(w / 2f, w * 0.48f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun NameDialog(title: String, initial: String, confirmLabel: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UvgColors.surface,
        title = { Text(text = title, color = UvgColors.text, fontWeight = FontWeight.Medium) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(32) },
                singleLine = true,
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text) }) { Text(text = confirmLabel, color = UvgColors.accent, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = "Hủy", color = UvgColors.textDim) } },
    )
}

@Composable
fun ConfirmDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UvgColors.surface,
        title = { Text(text = title, color = UvgColors.text, fontWeight = FontWeight.Medium) },
        text = { Text(text = message, color = UvgColors.textDim) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(text = confirmLabel, color = UvgColors.danger, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = "Hủy", color = UvgColors.textDim) } },
    )
}

@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, color = UvgColors.text, fontSize = 26.sp, fontWeight = FontWeight.Light)
        if (subtitle != null) Text(text = subtitle, color = UvgColors.textDim, fontSize = 13.sp)
    }
}

/** Mô phỏng màn hình ngang rộng 800dp theo đúng môi trường đang chọn (Gamepad hoặc PC & Mouse). */
@Composable
fun LayoutPreview(profile: Profile) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2.1f)
            .clip(RoundedCornerShape(12.dp))
            .background(UvgColors.bg)
            .border(BorderStroke(0.8.dp, UvgColors.outline), RoundedCornerShape(12.dp)),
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
        if (profile.mode == InputMode.GAMEPAD) {
            for (t in ControlType.values()) {
                val c = profile.control(t)
                if (!c.visible) continue
                val w = unit * (t.baseWidthDp * c.sizeScale * profile.globalScale)
                val h = unit * (t.baseHeightDp * c.sizeScale * profile.globalScale)
                val alpha = profile.effectiveAlpha(t)
                val shape = if (t.kind == ControlKind.BUTTON && t.baseWidthDp != t.baseHeightDp) RoundedCornerShape(50) else if (t.kind == ControlKind.DPAD) RoundedCornerShape(10.dp) else CircleShape
                val tint = when (t) {
                    ControlType.A -> UvgColors.ok
                    ControlType.B -> UvgColors.accent
                    ControlType.X -> Color(0xFF60A5FA)
                    ControlType.Y -> Color(0xFFFBBF24)
                    else -> UvgColors.text
                }
                Box(
                    modifier = Modifier
                        .offset(x = pw * c.cx - w / 2f, y = ph * c.cy - h / 2f)
                        .size(width = w, height = h)
                        .clip(shape)
                        .background(UvgColors.surface.copy(alpha = alpha * 0.92f))
                        .border(BorderStroke(1.dp, tint.copy(alpha = alpha * 0.7f)), shape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (t.kind == ControlKind.STICK) {
                        Box(
                            modifier = Modifier
                                .size(w * 0.45f)
                                .clip(CircleShape)
                                .background(UvgColors.accent.copy(alpha = alpha * 0.28f))
                                .border(BorderStroke(1.dp, UvgColors.accent.copy(alpha = alpha * 0.8f)), CircleShape),
                        )
                    } else if (w > 18.dp) {
                        Text(text = t.label, color = tint.copy(alpha = alpha), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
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
                        .background(UvgColors.surface.copy(alpha = alpha * 0.92f))
                        .border(BorderStroke(1.dp, UvgColors.accent.copy(alpha = alpha * 0.75f)), shape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (pc.kind == PcControlKind.WASD_STICK) {
                        Box(
                            modifier = Modifier
                                .size(w * 0.45f)
                                .clip(CircleShape)
                                .background(UvgColors.accent.copy(alpha = alpha * 0.28f))
                                .border(BorderStroke(1.dp, UvgColors.accent.copy(alpha = alpha * 0.8f)), CircleShape),
                        )
                    } else if (w > 18.dp) {
                        Text(text = pc.label, color = UvgColors.text.copy(alpha = alpha), fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}
