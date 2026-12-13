package com.uvg.gamepad.bridge

import android.os.Build
import android.os.Process
import com.uvg.core.hid.DemoScript
import com.uvg.core.hid.DeviceSpec
import com.uvg.core.hid.DumpFilter
import com.uvg.core.hid.FileUhidChannel
import com.uvg.core.hid.GamepadHid
import com.uvg.core.hid.KeyboardHid
import com.uvg.core.hid.MouseHid
import com.uvg.core.hid.UhidDevice
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.exitProcess

/**
 * Chạy trong một tiến trình riêng do Shizuku khởi tạo, với UID của shell (2000) khi Shizuku
 * chạy qua ADB. Tiến trình này mở /dev/uhid để tạo thiết bị HID thật ở kernel (Gamepad, Keyboard, Mouse).
 */
class GamepadUserService : IGamepadBridge.Stub() {

    private val lock = Any()
    private var device: UhidDevice? = null
    private var keyboardDevice: UhidDevice? = null
    private var mouseDevice: UhidDevice? = null
    private val demoRunning = AtomicBoolean(false)
    private val logs = ConcurrentLinkedQueue<String>()

    private fun log(msg: String) {
        logs.add("${System.currentTimeMillis() % 100_000} $msg")
        while (logs.size > 30) logs.poll()
    }

    override fun destroy() {
        runCatching { destroyDeviceInternal() }
        exitProcess(0)
    }

    override fun diagnose(): String = buildString {
        appendLine("uid=${Process.myUid()} (shell=2000, root=0)")
        appendLine("máy: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("SELinux: " + runCatching { File("/proc/self/attr/current").readText().trim('\u0000', '\n', ' ') }.getOrElse { "không đọc được (${it.message})" })
        appendLine("/dev/uhid:   " + probe("/dev/uhid"))
        appendLine("/dev/uinput: " + probe("/dev/uinput"))
    }

    /** Chỉ mở rồi đóng ngay: mở uhid/uinput không tạo thiết bị nếu chưa ghi CREATE. */
    private fun probe(path: String): String {
        val f = File(path)
        if (!f.exists()) return "không tồn tại"
        return try {
            RandomAccessFile(path, "rw").close()
            "mở đọc/ghi được"
        } catch (t: Throwable) {
            "KHÔNG mở được: ${t.message}"
        }
    }

    override fun createDevice(): String {
        synchronized(lock) {
            if (device != null) return "Thiết bị đã tồn tại"
            return try {
                val d = UhidDevice(FileUhidChannel("/dev/uhid"), DeviceSpec(), ::log)
                d.create()
                device = d
                runCatching {
                    val kb = UhidDevice(FileUhidChannel("/dev/uhid"), KeyboardHid.SPEC, ::log)
                    kb.create()
                    keyboardDevice = kb
                }.onFailure { log("Keyboard UHID lỗi: ${it.message}") }
                runCatching {
                    val ms = UhidDevice(FileUhidChannel("/dev/uhid"), MouseHid.SPEC, ::log)
                    ms.create()
                    mouseDevice = ms
                }.onFailure { log("Mouse UHID lỗi: ${it.message}") }
                log("Đã gửi UHID_CREATE2 (Gamepad + Keyboard + Mouse)")
                "OK: đã gửi UHID_CREATE2 (descriptor ${GamepadHid.REPORT_DESCRIPTOR.size} byte). " +
                    "Chờ Android mở thiết bị: trạng thái opened=true nghĩa là hệ thống đã nhận."
            } catch (t: Throwable) {
                "LỖI: ${t.javaClass.simpleName}: ${t.message}"
            }
        }
    }

    override fun sendReport(report: ByteArray) {
        try {
            device?.sendRaw(report)
        } catch (t: Throwable) {
            log("sendReport lỗi: ${t.message}")
        }
    }

    override fun sendKeyboardReport(report: ByteArray) {
        try {
            keyboardDevice?.sendRaw(report)
        } catch (t: Throwable) {
            log("sendKeyboardReport lỗi: ${t.message}")
        }
    }

    override fun sendMouseReport(report: ByteArray) {
        try {
            mouseDevice?.sendRaw(report)
        } catch (t: Throwable) {
            log("sendMouseReport lỗi: ${t.message}")
        }
    }

    override fun runDemo(delayMs: Int): String {
        val d = synchronized(lock) { device } ?: return "Chưa tạo thiết bị"
        if (!demoRunning.compareAndSet(false, true)) return "Demo đang chạy"
        Thread({
            try {
                Thread.sleep(delayMs.toLong().coerceIn(0L, 60_000L))
                val start = System.nanoTime()
                while (true) {
                    val t = (System.nanoTime() - start) / 1_000_000
                    val s = DemoScript.stateAt(t) ?: break
                    d.send(s)
                    Thread.sleep(8)
                }
                d.releaseAll()
                log("Demo xong")
            } catch (t: Throwable) {
                log("Demo lỗi: ${t.message}")
                runCatching { d.releaseAll() }
            } finally {
                demoRunning.set(false)
            }
        }, "uvg-demo").start()
        return "Demo bắt đầu sau $delayMs ms, kéo dài ${DemoScript.DURATION_MS / 1000} giây. Chuyển sang app test tay cầm ngay."
    }

    override fun status(): String = buildString {
        val d = synchronized(lock) { device }
        if (d == null) appendLine("thiết bị: chưa tạo")
        else appendLine("thiết bị: created=${d.created} started=${d.started} opened=${d.opened} (openEvents=${d.openEvents}) demo=${demoRunning.get()}")
        logs.forEach { appendLine(it) }
    }.trimEnd()

    override fun destroyDevice(): String {
        synchronized(lock) {
            if (device == null && keyboardDevice == null && mouseDevice == null) return "Chưa có thiết bị"
            destroyDeviceInternal()
            return "Đã nhả nút và huỷ thiết bị"
        }
    }

    override fun dumpInput(): String = buildString {
        val name = DeviceSpec().name
        appendLine("== dumpsys input: các đoạn có '$name' ==")
        appendLine(DumpFilter.extractBlocks(exec("dumpsys", "input"), name, 40, 80)
            .ifEmpty { "(không thấy: thiết bị chưa được tạo hoặc đã bị huỷ)" })
        appendLine("== getevent -lp ==")
        appendLine(DumpFilter.extractBlocks(exec("getevent", "-lp"), name, 25, 40)
            .ifEmpty { "(không thấy)" })
    }.trimEnd()

    private fun exec(vararg cmd: String): String = try {
        val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        out
    } catch (t: Throwable) {
        "LỖI chạy ${cmd.joinToString(" ")}: ${t.message}"
    }

    private fun destroyDeviceInternal() {
        synchronized(lock) {
            runCatching { device?.close() }
            runCatching { keyboardDevice?.close() }
            runCatching { mouseDevice?.close() }
            device = null
            keyboardDevice = null
            mouseDevice = null
        }
    }
}
