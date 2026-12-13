package com.uvg.core.hid

import kotlin.math.roundToInt

/**
 * HID report descriptor + bộ mã hoá report cho gamepad ảo. Không dùng Report ID.
 *
 * Bố cục input report (15 byte, little-endian):
 *   byte  0.. 1  X   (cần trái X)   int16  -32767..32767
 *   byte  2.. 3  Y   (cần trái Y)   int16
 *   byte  4.. 5  Z   (cần phải X)   int16
 *   byte  6.. 7  Rz  (cần phải Y)   int16
 *   byte  8.. 9  Brake       (L2 analog)  uint16 0..32767
 *   byte 10..11  Accelerator (R2 analog)  uint16 0..32767
 *   byte 12      Hat switch (4 bit thấp, 0 = trung tính, 1..8) + 4 bit đệm
 *   byte 13..14  15 nút (bit 0..14) + 1 bit đệm
 */
object GamepadHid {
    const val REPORT_SIZE = 15

    /** Cò kéo quá ngưỡng này thì bit nút L2/R2 tương ứng cũng được bật. */
    const val TRIGGER_BUTTON_THRESHOLD = 0.5f

    private const val AXIS_MAX = 32767
    private const val TRIGGER_MAX = 32767

    /** Mặt nạ các bit nút hợp lệ (loại bit 2 và 5 để trống). */
    val BUTTON_MASK: Int = GamepadButton.values().fold(0) { acc, b -> acc or b.mask }

    val REPORT_DESCRIPTOR: ByteArray = bytes(
        0x05, 0x01,       // Usage Page (Generic Desktop)
        0x09, 0x05,       // Usage (Game Pad)
        0xA1, 0x01,       // Collection (Application)
        0x09, 0x01,       //   Usage (Pointer)
        0xA1, 0x00,       //   Collection (Physical)
        0x09, 0x30,       //     Usage (X)
        0x09, 0x31,       //     Usage (Y)
        0x09, 0x32,       //     Usage (Z)
        0x09, 0x35,       //     Usage (Rz)
        0x16, 0x01, 0x80, //     Logical Minimum (-32767)
        0x26, 0xFF, 0x7F, //     Logical Maximum (32767)
        0x75, 0x10,       //     Report Size (16)
        0x95, 0x04,       //     Report Count (4)
        0x81, 0x02,       //     Input (Data,Var,Abs)
        0xC0,             //   End Collection
        0x05, 0x02,       //   Usage Page (Simulation Controls)
        0x09, 0xC5,       //   Usage (Brake)
        0x09, 0xC4,       //   Usage (Accelerator)
        0x15, 0x00,       //   Logical Minimum (0)
        0x26, 0xFF, 0x7F, //   Logical Maximum (32767)
        0x75, 0x10,       //   Report Size (16)
        0x95, 0x02,       //   Report Count (2)
        0x81, 0x02,       //   Input (Data,Var,Abs)
        0x05, 0x01,       //   Usage Page (Generic Desktop)
        0x09, 0x39,       //   Usage (Hat switch)
        0x15, 0x01,       //   Logical Minimum (1)
        0x25, 0x08,       //   Logical Maximum (8)
        0x35, 0x00,       //   Physical Minimum (0)
        0x46, 0x3B, 0x01, //   Physical Maximum (315)
        0x65, 0x14,       //   Unit (Degrees)
        0x75, 0x04,       //   Report Size (4)
        0x95, 0x01,       //   Report Count (1)
        0x81, 0x42,       //   Input (Data,Var,Abs,Null state)
        0x75, 0x04,       //   Report Size (4)
        0x95, 0x01,       //   Report Count (1)
        0x81, 0x03,       //   Input (Const,Var,Abs)  -- đệm 4 bit
        0x65, 0x00,       //   Unit (None)
        0x35, 0x00,       //   Physical Minimum (0)
        0x45, 0x00,       //   Physical Maximum (0)
        0x05, 0x09,       //   Usage Page (Button)
        0x19, 0x01,       //   Usage Minimum (Button 1)
        0x29, 0x0F,       //   Usage Maximum (Button 15)
        0x15, 0x00,       //   Logical Minimum (0)
        0x25, 0x01,       //   Logical Maximum (1)
        0x75, 0x01,       //   Report Size (1)
        0x95, 0x0F,       //   Report Count (15)
        0x81, 0x02,       //   Input (Data,Var,Abs)
        0x75, 0x01,       //   Report Size (1)
        0x95, 0x01,       //   Report Count (1)
        0x81, 0x03,       //   Input (Const,Var,Abs)  -- đệm 1 bit
        0xC0,             // End Collection
    )

    /** Mã hoá [state] thành input report 15 byte. Ghi vào [out] nếu truyền vào (tránh cấp phát). */
    fun encode(state: GamepadState, out: ByteArray = ByteArray(REPORT_SIZE)): ByteArray {
        require(out.size >= REPORT_SIZE) { "Bộ đệm phải >= $REPORT_SIZE byte" }
        putInt16(out, 0, axis(state.leftX))
        putInt16(out, 2, axis(state.leftY))
        putInt16(out, 4, axis(state.rightX))
        putInt16(out, 6, axis(state.rightY))
        putInt16(out, 8, trigger(state.leftTrigger))
        putInt16(out, 10, trigger(state.rightTrigger))
        out[12] = (state.hat.code and 0x0F).toByte()
        var buttons = state.buttons and BUTTON_MASK
        if (state.leftTrigger >= TRIGGER_BUTTON_THRESHOLD) buttons = buttons or GamepadButton.L2.mask
        if (state.rightTrigger >= TRIGGER_BUTTON_THRESHOLD) buttons = buttons or GamepadButton.R2.mask
        out[13] = (buttons and 0xFF).toByte()
        out[14] = ((buttons shr 8) and 0xFF).toByte()
        return out
    }

    private fun axis(v: Float): Int =
        if (v.isNaN()) 0 else (v.coerceIn(-1f, 1f) * AXIS_MAX).roundToInt()

    private fun trigger(v: Float): Int =
        if (v.isNaN()) 0 else (v.coerceIn(0f, 1f) * TRIGGER_MAX).roundToInt()

    private fun putInt16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
    }

    private fun bytes(vararg v: Int): ByteArray = ByteArray(v.size) { v[it].toByte() }
}
