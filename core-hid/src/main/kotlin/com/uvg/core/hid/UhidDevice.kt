package com.uvg.core.hid

import java.io.Closeable
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.RandomAccessFile

/** Kênh đọc/ghi sự kiện UHID. Tách ra interface để kiểm thử mà không cần /dev/uhid. */
interface UhidChannel : Closeable {
    /** Ghi trọn một sự kiện (EVENT_SIZE byte). */
    @Throws(IOException::class)
    fun write(event: ByteArray)

    /** Chặn đến khi có sự kiện; trả về số byte đọc, hoặc -1 nếu kênh đã đóng. */
    @Throws(IOException::class)
    fun read(buffer: ByteArray): Int
}

/**
 * Kênh thật tới /dev/uhid. Dùng cùng MỘT file descriptor cho đọc và ghi
 * (mỗi lần open() /dev/uhid sẽ tạo một thiết bị riêng).
 */
class FileUhidChannel(path: String = "/dev/uhid") : UhidChannel {
    // Kiểm tra tồn tại trước: RandomAccessFile "rw" sẽ cố TẠO file nếu chưa có, báo lỗi sai lệch.
    private val file = if (File(path).exists()) RandomAccessFile(path, "rw")
    else throw FileNotFoundException("$path không tồn tại (kernel có thể không bật CONFIG_UHID)")
    override fun write(event: ByteArray) = file.write(event, 0, event.size)
    override fun read(buffer: ByteArray): Int = file.read(buffer)
    override fun close() = file.close()
}

/**
 * Một gamepad ảo trên UHID. Thread-safe cho phần gửi trạng thái.
 *
 * [opened] chuyển true khi UHID_OPEN đến, tức là có tiến trình hệ thống
 * (thường là InputReader của Android) đã mở node input của thiết bị: đây là tín hiệu
 * thật cho thấy Android đã nhận thiết bị, không phải suy đoán.
 */
class UhidDevice(
    private val channel: UhidChannel,
    private val spec: DeviceSpec = DeviceSpec(),
    private val log: (String) -> Unit = {},
) : Closeable {
    private val lock = Any()
    private val createBuf = ByteArray(Uhid.EVENT_SIZE)
    private val inputBuf = ByteArray(Uhid.EVENT_SIZE)
    private val reportBuf = ByteArray(GamepadHid.REPORT_SIZE)

    @Volatile var created = false; private set
    @Volatile var started = false; private set
    @Volatile var opened = false; private set
    @Volatile var openEvents = 0; private set

    fun create() {
        synchronized(lock) {
            check(!created) { "Thiết bị đã được tạo" }
            channel.write(Uhid.createEvent(spec, createBuf))
            created = true
        }
        val t = Thread({ readLoop() }, "uhid-reader")
        t.isDaemon = true
        t.start()
    }

    fun send(state: GamepadState) {
        synchronized(lock) {
            check(created) { "Thiết bị chưa được tạo" }
            GamepadHid.encode(state, reportBuf)
            writeInput(reportBuf)
        }
    }

    /** Gửi report đã mã hoá sẵn (ví dụ từ app qua Binder). */
    fun sendRaw(report: ByteArray) {
        require(report.size == GamepadHid.REPORT_SIZE) { "Report phải dài ${GamepadHid.REPORT_SIZE} byte" }
        synchronized(lock) {
            check(created) { "Thiết bị chưa được tạo" }
            writeInput(report)
        }
    }

    fun releaseAll() = send(GamepadState.NEUTRAL)

    /** Nhả mọi nút rồi huỷ thiết bị. An toàn khi gọi nhiều lần. */
    fun destroy() {
        synchronized(lock) {
            if (!created) return
            try { send(GamepadState.NEUTRAL) } catch (e: IOException) { log("releaseAll lỗi: ${e.message}") }
            try { channel.write(Uhid.destroyEvent()) } catch (e: IOException) { log("destroy lỗi: ${e.message}") }
            created = false
        }
    }

    override fun close() {
        destroy()
        try { channel.close() } catch (_: IOException) {}
    }

    private fun writeInput(report: ByteArray) {
        Uhid.input2Event(report, inputBuf)
        channel.write(inputBuf)
    }

    private fun readLoop() {
        val buf = ByteArray(Uhid.EVENT_SIZE)
        try {
            while (true) {
                val n = channel.read(buf)
                if (n < 4) break
                when (val type = Uhid.typeOf(buf)) {
                    Uhid.TYPE_START -> { started = true; log("UHID_START") }
                    Uhid.TYPE_STOP -> { started = false; log("UHID_STOP") }
                    Uhid.TYPE_OPEN -> { opened = true; openEvents++; log("UHID_OPEN (hệ thống đã mở thiết bị)") }
                    Uhid.TYPE_CLOSE -> { opened = false; log("UHID_CLOSE") }
                    Uhid.TYPE_GET_REPORT -> reply(Uhid.getReportErrorReply(buf))
                    Uhid.TYPE_SET_REPORT -> reply(Uhid.setReportErrorReply(buf))
                    Uhid.TYPE_OUTPUT -> {} // rumble/LED: chưa hỗ trợ
                    else -> log("UHID event type=$type (bỏ qua)")
                }
            }
        } catch (e: IOException) {
            log("Luồng đọc UHID kết thúc: ${e.message}")
        }
    }

    private fun reply(event: ByteArray) {
        synchronized(lock) {
            try { channel.write(event) } catch (e: IOException) { log("Không trả lời được: ${e.message}") }
        }
    }
}
