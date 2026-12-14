package com.uvg.core.layout

import com.uvg.core.hid.GamepadButton
import com.uvg.core.hid.PcKey

/** Hai môi trường điều khiển tách biệt: Tay cầm (Gamepad) hoặc Phím PC & Chuột. */
enum class InputMode(val label: String) {
    GAMEPAD("Tay cầm"),
    PC("Phím PC"),
}

enum class ControlKind { STICK, DPAD, BUTTON }

/** Nhóm điều khiển, dùng cho chỉnh khoảng cách (ví dụ nhóm FACE = A/B/X/Y). */
enum class ControlGroup { STICKS, DPAD, FACE, SHOULDER, SYSTEM }

/** Các loại phím gaming / PC mở rộng (bàn phím, joystick WASD, chuột). */
enum class PcControlKind(val defaultLabel: String, val baseWidthDp: Int, val baseHeightDp: Int) {
    KEY("Phím PC", 60, 60),
    WASD_STICK("WASD", 140, 140),
    MOUSE_LEFT("LMB", 70, 50),
    MOUSE_RIGHT("RMB", 70, 50),
    MOUSE_PAD("Chuột", 150, 150),
}

/**
 * Các điều khiển trên gamepad ảo. [baseWidthDp] x [baseHeightDp] là kích thước khi sizeScale = 1
 * và globalScale = 1. L2/R2 là nút số, nhưng được gửi như cò analog (xem GamepadModel).
 */
enum class ControlType(
    val label: String,
    val kind: ControlKind,
    val group: ControlGroup,
    val button: GamepadButton?,
    val baseWidthDp: Int,
    val baseHeightDp: Int,
) {
    STICK_LEFT("Cần trái", ControlKind.STICK, ControlGroup.STICKS, null, 140, 140),
    STICK_RIGHT("Cần phải", ControlKind.STICK, ControlGroup.STICKS, null, 140, 140),
    DPAD("D-Pad", ControlKind.DPAD, ControlGroup.DPAD, null, 128, 128),
    A("A", ControlKind.BUTTON, ControlGroup.FACE, GamepadButton.A, 62, 62),
    B("B", ControlKind.BUTTON, ControlGroup.FACE, GamepadButton.B, 62, 62),
    X("X", ControlKind.BUTTON, ControlGroup.FACE, GamepadButton.X, 62, 62),
    Y("Y", ControlKind.BUTTON, ControlGroup.FACE, GamepadButton.Y, 62, 62),
    L1("L1", ControlKind.BUTTON, ControlGroup.SHOULDER, GamepadButton.L1, 76, 44),
    R1("R1", ControlKind.BUTTON, ControlGroup.SHOULDER, GamepadButton.R1, 76, 44),
    L2("L2", ControlKind.BUTTON, ControlGroup.SHOULDER, GamepadButton.L2, 76, 44),
    R2("R2", ControlKind.BUTTON, ControlGroup.SHOULDER, GamepadButton.R2, 76, 44),
    SELECT("Select", ControlKind.BUTTON, ControlGroup.SYSTEM, GamepadButton.SELECT, 62, 32),
    START("Start", ControlKind.BUTTON, ControlGroup.SYSTEM, GamepadButton.START, 62, 32),
    HOME("Home", ControlKind.BUTTON, ControlGroup.SYSTEM, GamepadButton.HOME, 40, 40);

    companion object {
        val FACE_BUTTONS: List<ControlType> = listOf(A, B, X, Y)
    }
}

object Limits {
    const val SIZE_MIN = 0.5f
    const val SIZE_MAX = 2.0f
    const val OPACITY_MIN = 0.15f
    const val GLOBAL_SCALE_MIN = 0.6f
    const val GLOBAL_SCALE_MAX = 1.6f
    const val GLOBAL_OPACITY_MIN = 0.2f
    const val DEADZONE_MAX = 0.4f
    const val SPACING_MIN = 0.6f
    const val SPACING_MAX = 1.6f
    const val DEFAULT_GLOBAL_OPACITY = 0.8f
}

/** Vị trí [cx],[cy] là tâm điều khiển, tính theo tỉ lệ 0..1 của chiều rộng/cao màn hình. */
data class ControlConfig(
    val cx: Float,
    val cy: Float,
    val sizeScale: Float = 1f,
    val opacity: Float = 1f,
    val visible: Boolean = true,
) {
    fun sanitized(): ControlConfig = copy(
        cx = clean(cx, 0.5f).coerceIn(0f, 1f),
        cy = clean(cy, 0.5f).coerceIn(0f, 1f),
        sizeScale = clean(sizeScale, 1f).coerceIn(Limits.SIZE_MIN, Limits.SIZE_MAX),
        opacity = clean(opacity, 1f).coerceIn(Limits.OPACITY_MIN, 1f),
    )

    private fun clean(v: Float, def: Float) = if (v.isNaN() || v.isInfinite()) def else v
}

/** Điều khiển PC / Gaming tuỳ chỉnh (phím PC, joystick WASD, chuột trái/phải, bàn rê chuột). */
data class PcControlConfig(
    val id: String,
    val kind: PcControlKind,
    val key: PcKey = PcKey.SPACE,
    val label: String = if (kind == PcControlKind.KEY) key.label else kind.defaultLabel,
    val cx: Float = 0.5f,
    val cy: Float = 0.5f,
    val sizeScale: Float = 1f,
    val opacity: Float = 1f,
    val visible: Boolean = true,
) {
    fun sanitized(): PcControlConfig = copy(
        cx = clean(cx, 0.5f).coerceIn(0f, 1f),
        cy = clean(cy, 0.5f).coerceIn(0f, 1f),
        sizeScale = clean(sizeScale, 1f).coerceIn(Limits.SIZE_MIN, Limits.SIZE_MAX),
        opacity = clean(opacity, 1f).coerceIn(Limits.OPACITY_MIN, 1f),
        label = label.trim().ifEmpty { if (kind == PcControlKind.KEY) key.label else kind.defaultLabel }.take(10),
    )

    private fun clean(v: Float, def: Float) = if (v.isNaN() || v.isInfinite()) def else v
}

data class Profile(
    val id: String,
    val name: String,
    val mode: InputMode = InputMode.GAMEPAD,
    val globalScale: Float = 1f,
    val globalOpacity: Float = Limits.DEFAULT_GLOBAL_OPACITY,
    val controls: Map<ControlType, ControlConfig> = DefaultLayouts.controls(),
    val pcControls: List<PcControlConfig> = emptyList(),
) {
    fun control(t: ControlType): ControlConfig = controls[t] ?: DefaultLayouts.controls().getValue(t)

    fun pcControl(id: String): PcControlConfig? = pcControls.firstOrNull { it.id == id }

    /** Độ đục thực tế khi vẽ = độ đục riêng x độ đục chung. */
    fun effectiveAlpha(t: ControlType): Float =
        (control(t).opacity * globalOpacity).coerceIn(Limits.OPACITY_MIN, 1f)

    fun effectivePcAlpha(c: PcControlConfig): Float =
        (c.opacity * globalOpacity).coerceIn(Limits.OPACITY_MIN, 1f)
}

data class AppSettings(
    val haptics: Boolean = true,
    val deadzone: Float = 0.12f,
    val showLabels: Boolean = true,
    val animations: Boolean = true,
    val bubbleRight: Boolean = true,
    val bubbleY: Float = 0.35f,
)

data class ProfilesState(val profiles: List<Profile>, val activeId: String) {
    val active: Profile get() = profiles.firstOrNull { it.id == activeId } ?: profiles.first()

    companion object {
        fun default(): ProfilesState {
            val p = DefaultLayouts.profile("default", "Mặc định")
            return ProfilesState(listOf(p), p.id)
        }
    }
}
