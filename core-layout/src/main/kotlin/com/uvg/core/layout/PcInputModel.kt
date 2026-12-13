package com.uvg.core.layout

import com.uvg.core.hid.KeyboardHid
import com.uvg.core.hid.MouseButton
import com.uvg.core.hid.MouseHid
import com.uvg.core.hid.PcKey

/**
 * Tổng hợp đầu vào phím PC (bao gồm Joystick WASD) và Chuột (LMB/RMB/di chuyển)
 * thành HID report gửi xuống ShizukuBridge.
 */
class PcInputModel(
    private val sendKeyboard: (ByteArray) -> Unit,
    private val sendMouse: (ByteArray) -> Unit,
) {
    private val heldKeysByControl = HashMap<String, Set<PcKey>>()
    private val heldMouseByControl = HashMap<String, MouseButton>()
    private var lastKeyboard: ByteArray? = null
    private var lastMouseButtons: Int = 0

    @Synchronized
    fun setKeys(controlId: String, keys: Set<PcKey>) {
        if (keys.isEmpty()) {
            heldKeysByControl.remove(controlId)
        } else {
            heldKeysByControl[controlId] = keys
        }
        emitKeyboard()
    }

    @Synchronized
    fun setMouseButton(controlId: String, button: MouseButton, pressed: Boolean) {
        if (pressed) {
            heldMouseByControl[controlId] = button
        } else {
            heldMouseByControl.remove(controlId)
        }
        val mask = currentMouseMask()
        if (mask != lastMouseButtons) {
            lastMouseButtons = mask
            sendMouse(MouseHid.encode(mask, 0, 0, 0))
        }
    }

    @Synchronized
    fun moveMouse(dx: Int, dy: Int) {
        if (dx == 0 && dy == 0) return
        val mask = currentMouseMask()
        lastMouseButtons = mask
        sendMouse(MouseHid.encode(mask, dx, dy, 0))
    }

    @Synchronized
    fun releaseAll() {
        heldKeysByControl.clear()
        heldMouseByControl.clear()
        emitKeyboard()
        if (lastMouseButtons != 0) {
            lastMouseButtons = 0
            sendMouse(MouseHid.encode(0, 0, 0, 0))
        }
    }

    private fun currentMouseMask(): Int {
        var mask = 0
        for (b in heldMouseByControl.values) mask = mask or b.mask
        return mask
    }

    private fun emitKeyboard() {
        val merged = LinkedHashSet<PcKey>()
        for (s in heldKeysByControl.values) merged.addAll(s)
        val report = KeyboardHid.encode(merged)
        val prev = lastKeyboard
        if (prev == null || !prev.contentEquals(report)) {
            lastKeyboard = report
            sendKeyboard(report)
        }
    }
}
