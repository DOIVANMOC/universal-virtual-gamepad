package com.uvg.core.layout

/**
 * Bố cục mặc định cho màn hình ngang. Cần phải có sẵn nhưng ẩn (yêu cầu gốc chỉ liệt kê cần trái);
 * người dùng bật trong trình chỉnh sửa. Test LayoutSelfTest kiểm tra các nút hiển thị không đè nhau.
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

    fun profile(id: String, name: String): Profile = Profile(id = id, name = name, controls = controls())
}
