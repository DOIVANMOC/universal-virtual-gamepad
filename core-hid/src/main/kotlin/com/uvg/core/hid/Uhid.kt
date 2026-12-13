package com.uvg.core.hid

/** Thông tin để đăng ký thiết bị HID ảo. */
data class DeviceSpec(
    val name: String = "Universal Virtual Gamepad",
    val phys: String = "uvg/virtual0",
    val uniq: String = "",
    val bus: Int = Uhid.BUS_USB,
    // 0x1209 là vendor ID dành cho dự án mã nguồn mở (pid.codes); chỉ là giá trị tạm,
    // không giả mạo hãng nào. Có thể đổi khi cần thử profile khác.
    val vendor: Int = 0x1209,
    val product: Int = 0x0001,
    val version: Int = 0x0100,
    val country: Int = 0,
    val descriptor: ByteArray = GamepadHid.REPORT_DESCRIPTOR,
)

/**
 * Mã hoá/giải mã `struct uhid_event` của Linux (linux/uhid.h).
 * Mọi hằng số kích thước/offset dưới đây đã được đối chiếu với header thật bằng
 * tools/uhid_abi.c (xem [abiConstants] và SelfTest).
 *
 * Lưu ý: sizeof(struct uhid_event) = 4380, không phải 4 + 4372, vì union chứa
 * uhid_start_req (u64, không packed) nên bị làm tròn lên bội số của 8. Luôn ghi đủ 4380 byte.
 */
object Uhid {
    const val EVENT_SIZE = 4380
    const val MAX_DESCRIPTOR_SIZE = 4096
    const val DATA_MAX = 4096
    const val BUS_USB = 0x03

    const val TYPE_DESTROY = 1
    const val TYPE_START = 2
    const val TYPE_STOP = 3
    const val TYPE_OPEN = 4
    const val TYPE_CLOSE = 5
    const val TYPE_OUTPUT = 6
    const val TYPE_GET_REPORT = 9
    const val TYPE_GET_REPORT_REPLY = 10
    const val TYPE_CREATE2 = 11
    const val TYPE_INPUT2 = 12
    const val TYPE_SET_REPORT = 13
    const val TYPE_SET_REPORT_REPLY = 14

    const val OFF_CREATE2_NAME = 4
    const val OFF_CREATE2_PHYS = 132
    const val OFF_CREATE2_UNIQ = 196
    const val OFF_CREATE2_RD_SIZE = 260
    const val OFF_CREATE2_BUS = 262
    const val OFF_CREATE2_VENDOR = 264
    const val OFF_CREATE2_PRODUCT = 268
    const val OFF_CREATE2_VERSION = 272
    const val OFF_CREATE2_COUNTRY = 276
    const val OFF_CREATE2_RD_DATA = 280
    const val OFF_INPUT2_SIZE = 4
    const val OFF_INPUT2_DATA = 6
    const val OFF_GET_REPORT_ID = 4
    const val OFF_GET_REPORT_REPLY_ID = 4
    const val OFF_GET_REPORT_REPLY_ERR = 8
    const val OFF_GET_REPORT_REPLY_SIZE = 10
    const val OFF_SET_REPORT_ID = 4
    const val OFF_SET_REPORT_REPLY_ID = 4
    const val OFF_SET_REPORT_REPLY_ERR = 8

    const val EIO = 5

    fun createEvent(spec: DeviceSpec, buf: ByteArray = ByteArray(EVENT_SIZE)): ByteArray {
        require(buf.size >= EVENT_SIZE) { "Bộ đệm phải >= $EVENT_SIZE byte" }
        val d = spec.descriptor
        require(d.isNotEmpty() && d.size <= MAX_DESCRIPTOR_SIZE) { "Descriptor ngoài giới hạn: ${d.size}" }
        java.util.Arrays.fill(buf, 0, EVENT_SIZE, 0)
        putInt32(buf, 0, TYPE_CREATE2)
        putString(buf, OFF_CREATE2_NAME, 128, spec.name)
        putString(buf, OFF_CREATE2_PHYS, 64, spec.phys)
        putString(buf, OFF_CREATE2_UNIQ, 64, spec.uniq)
        putInt16(buf, OFF_CREATE2_RD_SIZE, d.size)
        putInt16(buf, OFF_CREATE2_BUS, spec.bus)
        putInt32(buf, OFF_CREATE2_VENDOR, spec.vendor)
        putInt32(buf, OFF_CREATE2_PRODUCT, spec.product)
        putInt32(buf, OFF_CREATE2_VERSION, spec.version)
        putInt32(buf, OFF_CREATE2_COUNTRY, spec.country)
        System.arraycopy(d, 0, buf, OFF_CREATE2_RD_DATA, d.size)
        return buf
    }

    /** Điền sự kiện INPUT2 vào [buf]. Phần sau dữ liệu không cần xoá vì kernel chỉ đọc `size` byte. */
    fun input2Event(report: ByteArray, buf: ByteArray = ByteArray(EVENT_SIZE)): ByteArray {
        require(buf.size >= EVENT_SIZE) { "Bộ đệm phải >= $EVENT_SIZE byte" }
        require(report.size in 1..DATA_MAX) { "Report ngoài giới hạn: ${report.size}" }
        putInt32(buf, 0, TYPE_INPUT2)
        putInt16(buf, OFF_INPUT2_SIZE, report.size)
        System.arraycopy(report, 0, buf, OFF_INPUT2_DATA, report.size)
        return buf
    }

    fun destroyEvent(): ByteArray = ByteArray(EVENT_SIZE).also { putInt32(it, 0, TYPE_DESTROY) }

    /** Trả lời GET_REPORT bằng lỗi để kernel không phải chờ hết thời gian (descriptor không có feature report). */
    fun getReportErrorReply(request: ByteArray): ByteArray = ByteArray(EVENT_SIZE).also {
        putInt32(it, 0, TYPE_GET_REPORT_REPLY)
        System.arraycopy(request, OFF_GET_REPORT_ID, it, OFF_GET_REPORT_REPLY_ID, 4)
        putInt16(it, OFF_GET_REPORT_REPLY_ERR, EIO)
        putInt16(it, OFF_GET_REPORT_REPLY_SIZE, 0)
    }

    fun setReportErrorReply(request: ByteArray): ByteArray = ByteArray(EVENT_SIZE).also {
        putInt32(it, 0, TYPE_SET_REPORT_REPLY)
        System.arraycopy(request, OFF_SET_REPORT_ID, it, OFF_SET_REPORT_REPLY_ID, 4)
        putInt16(it, OFF_SET_REPORT_REPLY_ERR, EIO)
    }

    fun typeOf(event: ByteArray): Int = getInt32(event, 0)

    fun putInt16(buf: ByteArray, off: Int, v: Int) {
        buf[off] = (v and 0xFF).toByte()
        buf[off + 1] = ((v shr 8) and 0xFF).toByte()
    }

    fun putInt32(buf: ByteArray, off: Int, v: Int) {
        buf[off] = (v and 0xFF).toByte()
        buf[off + 1] = ((v shr 8) and 0xFF).toByte()
        buf[off + 2] = ((v shr 16) and 0xFF).toByte()
        buf[off + 3] = ((v shr 24) and 0xFF).toByte()
    }

    fun getInt16(buf: ByteArray, off: Int): Int =
        (buf[off].toInt() and 0xFF) or ((buf[off + 1].toInt() and 0xFF) shl 8)

    fun getInt32(buf: ByteArray, off: Int): Int =
        (buf[off].toInt() and 0xFF) or
            ((buf[off + 1].toInt() and 0xFF) shl 8) or
            ((buf[off + 2].toInt() and 0xFF) shl 16) or
            ((buf[off + 3].toInt() and 0xFF) shl 24)

    private fun putString(buf: ByteArray, off: Int, capacity: Int, s: String) {
        val b = s.toByteArray(Charsets.UTF_8)
        val n = minOf(b.size, capacity - 1) // luôn chừa 1 byte NUL cuối
        System.arraycopy(b, 0, buf, off, n)
    }

    /** Các hằng số Kotlin, cùng khoá với đầu ra của tools/uhid_abi.c để đối chiếu tự động. */
    fun abiConstants(): Map<String, Long> = linkedMapOf(
        "EVENT_SIZE" to EVENT_SIZE,
        "OFF_create2_name" to OFF_CREATE2_NAME,
        "OFF_create2_phys" to OFF_CREATE2_PHYS,
        "OFF_create2_uniq" to OFF_CREATE2_UNIQ,
        "OFF_create2_rd_size" to OFF_CREATE2_RD_SIZE,
        "OFF_create2_bus" to OFF_CREATE2_BUS,
        "OFF_create2_vendor" to OFF_CREATE2_VENDOR,
        "OFF_create2_product" to OFF_CREATE2_PRODUCT,
        "OFF_create2_version" to OFF_CREATE2_VERSION,
        "OFF_create2_country" to OFF_CREATE2_COUNTRY,
        "OFF_create2_rd_data" to OFF_CREATE2_RD_DATA,
        "OFF_input2_size" to OFF_INPUT2_SIZE,
        "OFF_input2_data" to OFF_INPUT2_DATA,
        "OFF_get_report_id" to OFF_GET_REPORT_ID,
        "OFF_get_report_reply_id" to OFF_GET_REPORT_REPLY_ID,
        "OFF_get_report_reply_err" to OFF_GET_REPORT_REPLY_ERR,
        "OFF_get_report_reply_size" to OFF_GET_REPORT_REPLY_SIZE,
        "OFF_set_report_id" to OFF_SET_REPORT_ID,
        "OFF_set_report_reply_id" to OFF_SET_REPORT_REPLY_ID,
        "OFF_set_report_reply_err" to OFF_SET_REPORT_REPLY_ERR,
        "UHID_DESTROY" to TYPE_DESTROY,
        "UHID_START" to TYPE_START,
        "UHID_STOP" to TYPE_STOP,
        "UHID_OPEN" to TYPE_OPEN,
        "UHID_CLOSE" to TYPE_CLOSE,
        "UHID_OUTPUT" to TYPE_OUTPUT,
        "UHID_GET_REPORT" to TYPE_GET_REPORT,
        "UHID_GET_REPORT_REPLY" to TYPE_GET_REPORT_REPLY,
        "UHID_CREATE2" to TYPE_CREATE2,
        "UHID_INPUT2" to TYPE_INPUT2,
        "UHID_SET_REPORT" to TYPE_SET_REPORT,
        "UHID_SET_REPORT_REPLY" to TYPE_SET_REPORT_REPLY,
        "UHID_DATA_MAX" to DATA_MAX,
        "BUS_USB" to BUS_USB,
    ).mapValues { it.value.toLong() } + GamepadButton.values().associate {
        it.linuxName to it.linuxCode.toLong()
    }
}
