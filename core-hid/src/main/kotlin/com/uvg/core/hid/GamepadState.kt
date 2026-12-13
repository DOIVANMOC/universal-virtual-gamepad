package com.uvg.core.hid

/**
 * Nút gamepad. [bit] là vị trí bit trong HID report; nút HID số (bit + 1).
 * Với Application Collection = Game Pad, kernel Linux ánh xạ nút HID số n thành
 * BTN_GAMEPAD + (n - 1) (BTN_SOUTH = 0x130), nên [linuxCode] = 0x130 + bit.
 * Bit 2 (BTN_C) và bit 5 (BTN_Z) cố ý để trống để A/B/X/Y/L1/R1... rơi đúng chỗ
 * theo Generic.kl của Android.
 */
enum class GamepadButton(val bit: Int, val linuxName: String, val linuxCode: Int) {
    A(0, "BTN_SOUTH", 0x130),
    B(1, "BTN_EAST", 0x131),
    X(3, "BTN_NORTH", 0x133),
    Y(4, "BTN_WEST", 0x134),
    L1(6, "BTN_TL", 0x136),
    R1(7, "BTN_TR", 0x137),
    L2(8, "BTN_TL2", 0x138),
    R2(9, "BTN_TR2", 0x139),
    SELECT(10, "BTN_SELECT", 0x13a),
    START(11, "BTN_START", 0x13b),
    HOME(12, "BTN_MODE", 0x13c),
    L3(13, "BTN_THUMBL", 0x13d),
    R3(14, "BTN_THUMBR", 0x13e);

    val mask: Int get() = 1 shl bit
}

/** Hat switch (D-Pad). [code] theo HID: 0 = trung tính, 1 = Bắc, rồi theo chiều kim đồng hồ. */
enum class Hat(val code: Int) {
    NONE(0), N(1), NE(2), E(3), SE(4), S(5), SW(6), W(7), NW(8);

    companion object {
        /** Gộp 4 hướng (có thể nhấn đồng thời); lên+xuống hoặc trái+phải triệt tiêu nhau. */
        fun fromDirections(up: Boolean, down: Boolean, left: Boolean, right: Boolean): Hat {
            val v = if (up == down) 0 else if (up) -1 else 1
            val h = if (left == right) 0 else if (left) -1 else 1
            return when {
                h == 0 && v == 0 -> NONE
                h == 0 && v == -1 -> N
                h == 1 && v == -1 -> NE
                h == 1 && v == 0 -> E
                h == 1 && v == 1 -> SE
                h == 0 && v == 1 -> S
                h == -1 && v == 1 -> SW
                h == -1 && v == 0 -> W
                else -> NW
            }
        }
    }
}

/**
 * Trạng thái toàn bộ tay cầm tại một thời điểm.
 * Cần: -1..1, quy ước Android: Y dương = đẩy xuống. Cò (trigger): 0..1.
 */
data class GamepadState(
    val buttons: Int = 0,
    val hat: Hat = Hat.NONE,
    val leftX: Float = 0f,
    val leftY: Float = 0f,
    val rightX: Float = 0f,
    val rightY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
) {
    fun isPressed(b: GamepadButton): Boolean = (buttons and b.mask) != 0

    fun withButton(b: GamepadButton, pressed: Boolean): GamepadState =
        copy(buttons = if (pressed) buttons or b.mask else buttons and b.mask.inv())

    companion object {
        val NEUTRAL = GamepadState()
    }
}
