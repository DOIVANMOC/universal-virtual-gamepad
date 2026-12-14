package com.uvg.core.layout

import com.uvg.core.hid.PcKey

/**
 * Bố cục mặc định cho màn hình ngang (chế độ Tay cầm và chế độ Phím PC & Chuột).
 */
object DefaultLayouts {
    private const val FACE_CX = 0.86f
    private const val FACE_CY = 0.62f
    private const val FACE_DX = 0.065f
    private const val FACE_DY = 0.17f

    fun controls(): Map<ControlType, ControlConfig> = linkedMapOf(
        ControlType.STICK_LEFT to ControlConfig(0.14f, 0.70f),
        ControlType.STICK_RIGHT to ControlConfig(0.66f, 0.74f, visible = false),
        ControlType.DPAD to ControlConfig(0.14f, 0.30f),
        ControlType.A to ControlConfig(FACE_CX, FACE_CY + FACE_DY),
        ControlType.B to ControlConfig(FACE_CX + FACE_DX, FACE_CY),
        ControlType.X to ControlConfig(FACE_CX - FACE_DX, FACE_CY),
        ControlType.Y to ControlConfig(FACE_CX, FACE_CY - FACE_DY),
        ControlType.L1 to ControlConfig(0.18f, 0.07f),
        ControlType.R1 to ControlConfig(0.82f, 0.07f),
        ControlType.L2 to ControlConfig(0.07f, 0.07f),
        ControlType.R2 to ControlConfig(0.93f, 0.07f),
        ControlType.SELECT to ControlConfig(0.43f, 0.90f),
        ControlType.START to ControlConfig(0.57f, 0.90f),
        ControlType.HOME to ControlConfig(0.50f, 0.08f),
    )

    fun pcControls(): List<PcControlConfig> = listOf(
        PcControlConfig(id = "pc_wasd", kind = PcControlKind.WASD_STICK, key = PcKey.W, label = "WASD", cx = 0.16f, cy = 0.66f),
        PcControlConfig(id = "pc_pad", kind = PcControlKind.MOUSE_PAD, label = "Chuột", cx = 0.78f, cy = 0.56f),
        PcControlConfig(id = "pc_lmb", kind = PcControlKind.MOUSE_LEFT, label = "LMB", cx = 0.63f, cy = 0.82f),
        PcControlConfig(id = "pc_rmb", kind = PcControlKind.MOUSE_RIGHT, label = "RMB", cx = 0.90f, cy = 0.82f),
        PcControlConfig(id = "pc_space", kind = PcControlKind.KEY, key = PcKey.SPACE, label = PcKey.SPACE.label, cx = 0.76f, cy = 0.85f),
        PcControlConfig(id = "pc_shift", kind = PcControlKind.KEY, key = PcKey.SHIFT, label = PcKey.SHIFT.label, cx = 0.09f, cy = 0.32f),
        PcControlConfig(id = "pc_e", kind = PcControlKind.KEY, key = PcKey.E, label = PcKey.E.label, cx = 0.88f, cy = 0.24f),
        PcControlConfig(id = "pc_r", kind = PcControlKind.KEY, key = PcKey.R, label = PcKey.R.label, cx = 0.78f, cy = 0.24f),
        PcControlConfig(id = "pc_f", kind = PcControlKind.KEY, key = PcKey.F, label = PcKey.F.label, cx = 0.68f, cy = 0.24f),
        PcControlConfig(id = "pc_esc", kind = PcControlKind.KEY, key = PcKey.ESC, label = PcKey.ESC.label, cx = 0.50f, cy = 0.08f),
    )

    fun profile(id: String, name: String): Profile = Profile(id = id, name = name, controls = controls())
}
