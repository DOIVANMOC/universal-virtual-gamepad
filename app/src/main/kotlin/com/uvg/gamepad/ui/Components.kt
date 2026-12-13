package com.uvg.gamepad.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object UvgColors {
    val bg = Color(0xFF080B10)
    val surface = Color(0xFF10151D)
    val card = Color(0xFF141B24)
    val cardElevated = Color(0xFF19222E)
    val outline = Color(0xFF25303F)
    val text = Color(0xFFEDF2F7)
    val textDim = Color(0xFF8B99AB)
    val accent = Color(0xFF64E6D8)
    val accentDeep = Color(0xFF2BB5A8)
    val warn = Color(0xFFF0C165)
    val danger = Color(0xFFF08A8A)
    val ok = Color(0xFF7CE0A3)
}

@Composable
fun UvgTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = UvgColors.accent,
            onPrimary = UvgColors.bg,
            secondary = UvgColors.accentDeep,
            background = UvgColors.bg,
            onBackground = UvgColors.text,
            surface = UvgColors.surface,
            onSurface = UvgColors.text,
            surfaceVariant = UvgColors.card,
            onSurfaceVariant = UvgColors.textDim,
            outline = UvgColors.outline,
            error = UvgColors.danger,
        ),
        content = content,
    )
}

@Composable
fun Panel(modifier: Modifier = Modifier, highlight: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val borderColor by animateColorAsState(
        targetValue = if (highlight) UvgColors.accent.copy(alpha = 0.55f) else UvgColors.outline,
        animationSpec = tween(250),
        label = "panelBorder",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (highlight) UvgColors.cardElevated else UvgColors.card,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = UvgColors.accent.copy(alpha = 0.85f),
        fontSize = 11.sp,
        letterSpacing = 1.8.sp,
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
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, color.copy(alpha = 0.35f)), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = text, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
    }
}

/** [state]: 0 = chưa đạt, 1 = đang chờ, 2 = đạt. */
@Composable
fun StatusRow(label: String, state: Int, detail: String = "") {
    val color = when (state) {
        2 -> UvgColors.ok
        1 -> UvgColors.warn
        else -> UvgColors.textDim
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(UvgColors.surface.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, color = UvgColors.text, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        if (detail.isNotEmpty()) {
            StatusBadge(text = detail, color = color)
        }
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = UvgColors.accent,
            contentColor = UvgColors.bg,
            disabledContainerColor = UvgColors.outline,
            disabledContentColor = UvgColors.textDim,
        ),
    ) { Text(text = text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (danger) UvgColors.danger.copy(alpha = 0.55f) else UvgColors.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = UvgColors.surface.copy(alpha = 0.5f),
            contentColor = if (danger) UvgColors.danger else UvgColors.text,
            disabledContentColor = UvgColors.textDim,
        ),
    ) { Text(text = text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium) }
}

@Composable
fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueText: String, onChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, color = UvgColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            StatusBadge(text = valueText, color = UvgColors.accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = UvgColors.accent,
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
            .clip(RoundedCornerShape(12.dp))
            .background(UvgColors.surface.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                checkedThumbColor = UvgColors.bg,
                checkedTrackColor = UvgColors.accent,
                uncheckedThumbColor = UvgColors.textDim,
                uncheckedTrackColor = UvgColors.outline,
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

/** Nút nguồn tròn có hiệu ứng phát sáng nhịp nhẹ khi đang bật. */
@Composable
fun PowerButton(on: Boolean, ready: Boolean, onClick: () -> Unit) {
    val targetRing = when {
        on -> UvgColors.accent
        ready -> UvgColors.text.copy(alpha = 0.85f)
        else -> UvgColors.textDim
    }
    val ring by animateColorAsState(targetValue = targetRing, animationSpec = tween(300), label = "powerRing")
    val pulseTransition = rememberInfiniteTransition(label = "powerPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    Box(
        modifier = Modifier.size(156.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (on) {
            Box(
                modifier = Modifier
                    .size(156.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(UvgColors.accent.copy(alpha = pulse), Color.Transparent),
                        ),
                    ),
            )
        }
        Box(
            modifier = Modifier
                .size(132.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        if (on) listOf(Color(0xFF193038), Color(0xFF0E171E))
                        else listOf(Color(0xFF1D2530), Color(0xFF10151C)),
                    ),
                )
                .border(2.dp, ring.copy(alpha = if (on) 0.95f else 0.45f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(46.dp)) {
                val w = size.width
                val stroke = w * 0.095f
                drawArc(
                    color = ring,
                    startAngle = -60f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(w - stroke, w - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawLine(
                    color = ring,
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
        containerColor = UvgColors.cardElevated,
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
        containerColor = UvgColors.cardElevated,
        title = { Text(text = title, color = UvgColors.text, fontWeight = FontWeight.Medium) },
        text = { Text(text = message, color = UvgColors.textDim) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(text = confirmLabel, color = UvgColors.danger, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = "Hủy", color = UvgColors.textDim) } },
    )
}
