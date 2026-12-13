package com.uvg.core.hid

/** Các phím PC phổ biến cho game (mã USB HID Usage ID trang 0x07 hoặc bit modifier). */
enum class PcKey(val label: String, val usageId: Int, val modifierMask: Int = 0) {
    W("W", 0x1A),
    A("A", 0x04),
    S("S", 0x16),
    D("D", 0x07),
    Q("Q", 0x14),
    E("E", 0x08),
    R("R", 0x15),
    T("T", 0x17),
    F("F", 0x09),
    G("G", 0x0A),
    Z("Z", 0x1D),
    X("X", 0x1B),
    C("C", 0x06),
    V("V", 0x19),
    B("B", 0x05),
    SPACE("Space", 0x2C),
    SHIFT("Shift", 0, modifierMask = 0x02),
    CTRL("Ctrl", 0, modifierMask = 0x01),
    ALT("Alt", 0, modifierMask = 0x04),
    TAB("Tab", 0x2B),
    ESC("Esc", 0x29),
    ENTER("Enter", 0x28),
    KEY_1("1", 0x1E),
    KEY_2("2", 0x1F),
    KEY_3("3", 0x20),
    KEY_4("4", 0x21),
    KEY_5("5", 0x22),
    KEY_6("6", 0x23),
    UP("↑", 0x52),
    DOWN("↓", 0x51),
    LEFT("←", 0x50),
    RIGHT("→", 0x4F),
    F1("F1", 0x3A),
    F2("F2", 0x3B),
    F3("F3", 0x3C),
    F4("F4", 0x3D),
}

enum class MouseButton(val label: String, val mask: Int) {
    LEFT("LMB", 0x01),
    RIGHT("RMB", 0x02),
    MIDDLE("MMB", 0x04),
}

object KeyboardHid {
    const val REPORT_SIZE = 8

    val SPEC = DeviceSpec(
        name = "Universal Virtual Keyboard",
        phys = "uvg/keyboard0",
        vendor = 0x1209,
        product = 0x0002,
        descriptor = byteArrayOf(
            0x05, 0x01,       // Usage Page (Generic Desktop)
            0x09, 0x06,       // Usage (Keyboard)
            0xA1.toByte(), 0x01, // Collection (Application)
            0x05, 0x07,       //   Usage Page (Keyboard/Keypad)
            0x19, 0xE0.toByte(), // Usage Minimum (224)
            0x29, 0xE7.toByte(), // Usage Maximum (231)
            0x15, 0x00,       //   Logical Minimum (0)
            0x25, 0x01,       //   Logical Maximum (1)
            0x75, 0x01,       //   Report Size (1)
            0x95.toByte(), 0x08, // Report Count (8)
            0x81.toByte(), 0x02, // Input (Data,Var,Abs)
            0x95.toByte(), 0x01, // Report Count (1)
            0x75, 0x08,       //   Report Size (8)
            0x81.toByte(), 0x03, // Input (Const,Var,Abs) - reserved
            0x95.toByte(), 0x06, // Report Count (6)
            0x75, 0x08,       //   Report Size (8)
            0x15, 0x00,       //   Logical Minimum (0)
            0x25, 0x65,       //   Logical Maximum (101)
            0x05, 0x07,       //   Usage Page (Keyboard/Keypad)
            0x19, 0x00,       //   Usage Minimum (0)
            0x29, 0x65,       //   Usage Maximum (101)
            0x81.toByte(), 0x00, // Input (Data,Array,Abs)
            0xC0.toByte(),    // End Collection
        ),
    )

    fun encode(pressedKeys: Set<PcKey>): ByteArray {
        val out = ByteArray(REPORT_SIZE)
        var mod = 0
        var idx = 2
        for (k in pressedKeys) {
            if (k.modifierMask != 0) {
                mod = mod or k.modifierMask
            } else if (k.usageId != 0 && idx < REPORT_SIZE) {
                out[idx++] = k.usageId.toByte()
            }
        }
        out[0] = mod.toByte()
        return out
    }
}

object MouseHid {
    const val REPORT_SIZE = 4

    val SPEC = DeviceSpec(
        name = "Universal Virtual Mouse",
        phys = "uvg/mouse0",
        vendor = 0x1209,
        product = 0x0003,
        descriptor = byteArrayOf(
            0x05, 0x01,       // Usage Page (Generic Desktop)
            0x09, 0x02,       // Usage (Mouse)
            0xA1.toByte(), 0x01, // Collection (Application)
            0x09, 0x01,       //   Usage (Pointer)
            0xA1.toByte(), 0x00, // Collection (Physical)
            0x05, 0x09,       //     Usage Page (Button)
            0x19, 0x01,       //     Usage Minimum (1)
            0x29, 0x03,       //     Usage Maximum (3)
            0x15, 0x00,       //     Logical Minimum (0)
            0x25, 0x01,       //     Logical Maximum (1)
            0x95.toByte(), 0x03, //   Report Count (3)
            0x75, 0x01,       //     Report Size (1)
            0x81.toByte(), 0x02, //   Input (Data,Var,Abs)
            0x95.toByte(), 0x01, //   Report Count (1)
            0x75, 0x05,       //     Report Size (5)
            0x81.toByte(), 0x03, //   Input (Const,Var,Abs)
            0x05, 0x01,       //     Usage Page (Generic Desktop)
            0x09, 0x30,       //     Usage (X)
            0x09, 0x31,       //     Usage (Y)
            0x09, 0x38,       //     Usage (Wheel)
            0x15, 0x81.toByte(), //   Logical Minimum (-127)
            0x25, 0x7F,       //     Logical Maximum (127)
            0x75, 0x08,       //     Report Size (8)
            0x95.toByte(), 0x03, //   Report Count (3)
            0x81.toByte(), 0x06, //   Input (Data,Var,Rel)
            0xC0.toByte(),    //   End Collection
            0xC0.toByte(),    // End Collection
        ),
    )

    fun encode(buttonsMask: Int, dx: Int = 0, dy: Int = 0, wheel: Int = 0): ByteArray = byteArrayOf(
        (buttonsMask and 0x07).toByte(),
        dx.coerceIn(-127, 127).toByte(),
        dy.coerceIn(-127, 127).toByte(),
        wheel.coerceIn(-127, 127).toByte(),
    )
}
