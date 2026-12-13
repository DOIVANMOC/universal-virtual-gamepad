package com.uvg.core.hid

import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

// Bộ kiểm thử không cần framework. Chạy: ./gradlew :core-hid:selfTest
// Tuỳ chọn: --abi <file>  --dump-descriptor <file>  --dump-vectors <file>

private var passed = 0
private var failed = 0

private fun check(name: String, ok: Boolean, detail: () -> String = { "" }) {
    if (ok) passed++ else { failed++; println("  FAIL: $name ${detail()}") }
}

private fun <T> eq(name: String, expected: T, actual: T) =
    check(name, expected == actual) { "(mong đợi=$expected, thực tế=$actual)" }

private fun hex(b: ByteArray, n: Int = b.size) = b.take(n).joinToString("") { "%02x".format(it) }

private fun report(s: GamepadState) = GamepadHid.encode(s)
private fun u8(b: ByteArray, i: Int) = b[i].toInt() and 0xFF

private class FakeChannel : UhidChannel {
    val written = CopyOnWriteArrayList<ByteArray>()
    private val inbox = LinkedBlockingQueue<ByteArray>()
    @Volatile var closed = false
    override fun write(event: ByteArray) { written.add(event.copyOf()) }
    override fun read(buffer: ByteArray): Int {
        while (!closed) {
            val e = inbox.poll(20, TimeUnit.MILLISECONDS) ?: continue
            System.arraycopy(e, 0, buffer, 0, e.size)
            return e.size
        }
        return -1
    }
    fun feed(e: ByteArray) { inbox.add(e) }
    override fun close() { closed = true }
}

private fun waitFor(ms: Long = 2000, cond: () -> Boolean): Boolean {
    val end = System.currentTimeMillis() + ms
    while (System.currentTimeMillis() < end) { if (cond()) return true; Thread.sleep(5) }
    return cond()
}

private fun testDescriptor() {
    println("[descriptor]")
    val d = GamepadHid.REPORT_DESCRIPTOR
    eq("bắt đầu Generic Desktop/Game Pad/Application", "0501 0905 a101".replace(" ", ""), hex(d, 6))
    eq("kết thúc End Collection", 0xC0, u8(d, d.size - 1))
    check("kích thước hợp lệ", d.size in 1..Uhid.MAX_DESCRIPTOR_SIZE) { "size=${d.size}" }
    eq("kích thước report", 15, GamepadHid.REPORT_SIZE)
}

private fun testEncoding() {
    println("[encode]")
    eq("trung tính = toàn 0", "00".repeat(15), hex(report(GamepadState.NEUTRAL)))
    val full = report(GamepadState(leftX = 1f, leftY = -1f, rightX = -1f, rightY = 1f))
    eq("leftX=+1 -> 0x7FFF", "ff7f", hex(full.copyOfRange(0, 2)))
    eq("leftY=-1 -> 0x8001", "0180", hex(full.copyOfRange(2, 4)))
    eq("rightX=-1", "0180", hex(full.copyOfRange(4, 6)))
    eq("rightY=+1", "ff7f", hex(full.copyOfRange(6, 8)))
    eq("leftX=0.25 -> 8192", 8192, (u8(report(GamepadState(leftX = 0.25f)), 1) shl 8) or u8(report(GamepadState(leftX = 0.25f)), 0))
    val lt = report(GamepadState(leftTrigger = 1f))
    eq("leftTrigger=1 -> byte 8..9", "ff7f", hex(lt.copyOfRange(8, 10)))
    check("leftTrigger>=0.5 bật bit L2", (u8(lt, 14) and 0x01) != 0)
    val rt = report(GamepadState(rightTrigger = 1f))
    eq("rightTrigger=1 -> byte 10..11", "ff7f", hex(rt.copyOfRange(10, 12)))
    check("rightTrigger>=0.5 bật bit R2", (u8(rt, 14) and 0x02) != 0)
    check("trigger 0.4 không bật bit nút", (u8(report(GamepadState(leftTrigger = 0.4f)), 14) and 0x01) == 0)
    eq("NaN -> 0", 0, u8(report(GamepadState(leftX = Float.NaN)), 0))
    eq("vượt biên được kẹp", "ff7f", hex(report(GamepadState(leftX = 9f)).copyOfRange(0, 2)))

    val expectedBytes = mapOf(
        GamepadButton.A to (13 to 0x01), GamepadButton.B to (13 to 0x02),
        GamepadButton.X to (13 to 0x08), GamepadButton.Y to (13 to 0x10),
        GamepadButton.L1 to (13 to 0x40), GamepadButton.R1 to (13 to 0x80),
        GamepadButton.L2 to (14 to 0x01), GamepadButton.R2 to (14 to 0x02),
        GamepadButton.SELECT to (14 to 0x04), GamepadButton.START to (14 to 0x08),
        GamepadButton.HOME to (14 to 0x10), GamepadButton.L3 to (14 to 0x20),
        GamepadButton.R3 to (14 to 0x40),
    )
    for (b in GamepadButton.values()) {
        val r = report(GamepadState().withButton(b, true))
        val (idx, mask) = expectedBytes.getValue(b)
        eq("nút ${b.name} đúng bit", mask, u8(r, idx))
        eq("nút ${b.name} không lẫn byte kia", 0, u8(r, if (idx == 13) 14 else 13))
        eq("nút ${b.name} linuxCode = 0x130 + bit", 0x130 + b.bit, b.linuxCode)
    }
    val allOn = report(GamepadState(buttons = -1))
    eq("bit 2 (BTN_C) và 5 (BTN_Z) luôn 0", 0x7FDB, u8(allOn, 13) or (u8(allOn, 14) shl 8))
    check("nhả nút xoá bit", !GamepadState().withButton(GamepadButton.A, true).withButton(GamepadButton.A, false).isPressed(GamepadButton.A))

    for (h in Hat.values()) eq("hat ${h.name}", h.code, u8(report(GamepadState(hat = h)), 12))
    eq("hat fromDirections N", Hat.N, Hat.fromDirections(true, false, false, false))
    eq("hat fromDirections NE", Hat.NE, Hat.fromDirections(true, false, false, true))
    eq("hat fromDirections SW", Hat.SW, Hat.fromDirections(false, true, true, false))
    eq("hat lên+xuống triệt tiêu", Hat.NONE, Hat.fromDirections(true, true, false, false))
    eq("hat trái+phải+lên", Hat.N, Hat.fromDirections(true, false, true, true))
    check("encode tái sử dụng bộ đệm", run {
        val buf = ByteArray(15); GamepadHid.encode(GamepadState(leftX = 1f), buf)
        GamepadHid.encode(GamepadState.NEUTRAL, buf); buf.all { it == 0.toByte() }
    })
}

private fun testUhidEvents() {
    println("[uhid events]")
    val spec = DeviceSpec()
    val e = Uhid.createEvent(spec)
    eq("CREATE2 dài EVENT_SIZE", 4380, e.size)
    eq("type", Uhid.TYPE_CREATE2, Uhid.getInt32(e, 0))
    eq("name", spec.name, String(e, Uhid.OFF_CREATE2_NAME, spec.name.length, Charsets.UTF_8))
    eq("name kết thúc NUL", 0, u8(e, Uhid.OFF_CREATE2_NAME + spec.name.length))
    eq("rd_size", spec.descriptor.size, Uhid.getInt16(e, Uhid.OFF_CREATE2_RD_SIZE))
    eq("bus", Uhid.BUS_USB, Uhid.getInt16(e, Uhid.OFF_CREATE2_BUS))
    eq("vendor", spec.vendor, Uhid.getInt32(e, Uhid.OFF_CREATE2_VENDOR))
    eq("product", spec.product, Uhid.getInt32(e, Uhid.OFF_CREATE2_PRODUCT))
    eq("version", spec.version, Uhid.getInt32(e, Uhid.OFF_CREATE2_VERSION))
    eq("descriptor nằm ở rd_data", hex(spec.descriptor), hex(e.copyOfRange(Uhid.OFF_CREATE2_RD_DATA, Uhid.OFF_CREATE2_RD_DATA + spec.descriptor.size)))
    check("phần còn lại của rd_data là 0", (Uhid.OFF_CREATE2_RD_DATA + spec.descriptor.size until e.size).all { e[it] == 0.toByte() })
    val long = Uhid.createEvent(DeviceSpec(name = "x".repeat(300), phys = "", uniq = ""))
    eq("name quá dài bị cắt, còn NUL", 0, u8(long, Uhid.OFF_CREATE2_NAME + 127))
    eq("name quá dài không tràn sang phys", 0, u8(long, Uhid.OFF_CREATE2_PHYS))
    check("descriptor rỗng bị từ chối", runCatching { Uhid.createEvent(DeviceSpec(descriptor = ByteArray(0))) }.isFailure)

    val rep = report(GamepadState(buttons = GamepadButton.A.mask, leftX = 1f))
    val i = Uhid.input2Event(rep)
    eq("INPUT2 type", Uhid.TYPE_INPUT2, Uhid.getInt32(i, 0))
    eq("INPUT2 size", 15, Uhid.getInt16(i, Uhid.OFF_INPUT2_SIZE))
    eq("INPUT2 data", hex(rep), hex(i.copyOfRange(Uhid.OFF_INPUT2_DATA, Uhid.OFF_INPUT2_DATA + 15)))
    eq("DESTROY type", Uhid.TYPE_DESTROY, Uhid.typeOf(Uhid.destroyEvent()))

    val req = ByteArray(Uhid.EVENT_SIZE).also { Uhid.putInt32(it, 0, Uhid.TYPE_GET_REPORT); Uhid.putInt32(it, 4, 0x01020304) }
    val gr = Uhid.getReportErrorReply(req)
    eq("GET_REPORT_REPLY type", Uhid.TYPE_GET_REPORT_REPLY, Uhid.typeOf(gr))
    eq("GET_REPORT_REPLY id", 0x01020304, Uhid.getInt32(gr, Uhid.OFF_GET_REPORT_REPLY_ID))
    eq("GET_REPORT_REPLY err=EIO", 5, Uhid.getInt16(gr, Uhid.OFF_GET_REPORT_REPLY_ERR))
    val sr = Uhid.setReportErrorReply(req.also { Uhid.putInt32(it, 0, Uhid.TYPE_SET_REPORT) })
    eq("SET_REPORT_REPLY type", Uhid.TYPE_SET_REPORT_REPLY, Uhid.typeOf(sr))
    eq("SET_REPORT_REPLY id", 0x01020304, Uhid.getInt32(sr, Uhid.OFF_SET_REPORT_REPLY_ID))
}

private fun testAbi(path: String?) {
    println("[abi so với linux/uhid.h thật]")
    if (path == null) { println("  (bỏ qua: không có --abi; chạy tools/gen_uhid_abi.sh)"); return }
    val ref = File(path).readLines().filter { '=' in it }.associate {
        it.substringBefore('=').trim() to it.substringAfter('=').trim().toLong()
    }
    val mine = Uhid.abiConstants()
    for ((k, v) in mine) {
        val r = ref[k]
        check("abi $k", r != null && r == v) { "(Kotlin=$v, header=$r)" }
    }
    for (k in ref.keys) check("abi $k có trong Kotlin", k in mine) { "thiếu khoá" }
    println("  đã so ${mine.size} hằng số")
}

private fun testDevice() {
    println("[UhidDevice với kênh giả lập]")
    val ch = FakeChannel()
    val logs = CopyOnWriteArrayList<String>()
    val dev = UhidDevice(ch, DeviceSpec(), logs::add)
    check("gửi trước khi create bị từ chối", runCatching { dev.send(GamepadState.NEUTRAL) }.isFailure)
    dev.create()
    eq("ghi CREATE2 đầu tiên", Uhid.TYPE_CREATE2, Uhid.typeOf(ch.written[0]))
    eq("kích thước ghi = EVENT_SIZE", Uhid.EVENT_SIZE, ch.written[0].size)
    check("tạo lần hai bị từ chối", runCatching { dev.create() }.isFailure)

    dev.send(GamepadState(buttons = GamepadButton.A.mask))
    val ev = ch.written[1]
    eq("INPUT2 được ghi", Uhid.TYPE_INPUT2, Uhid.typeOf(ev))
    eq("kích thước ghi INPUT2 = EVENT_SIZE", Uhid.EVENT_SIZE, ev.size)
    eq("nút A trong report", 0x01, u8(ev, Uhid.OFF_INPUT2_DATA + 13))
    dev.sendRaw(ByteArray(15) { 0x11 })
    eq("sendRaw giữ nguyên byte", "11".repeat(15), hex(ch.written[2].copyOfRange(Uhid.OFF_INPUT2_DATA, Uhid.OFF_INPUT2_DATA + 15)))
    check("sendRaw sai kích thước bị từ chối", runCatching { dev.sendRaw(ByteArray(3)) }.isFailure)

    check("chưa opened", !dev.opened)
    ch.feed(ByteArray(Uhid.EVENT_SIZE).also { Uhid.putInt32(it, 0, Uhid.TYPE_START) })
    ch.feed(ByteArray(Uhid.EVENT_SIZE).also { Uhid.putInt32(it, 0, Uhid.TYPE_OPEN) })
    check("nhận UHID_START", waitFor { dev.started })
    check("nhận UHID_OPEN", waitFor { dev.opened })
    ch.feed(ByteArray(Uhid.EVENT_SIZE).also { Uhid.putInt32(it, 0, Uhid.TYPE_CLOSE) })
    check("nhận UHID_CLOSE", waitFor { !dev.opened })

    val before = ch.written.size
    ch.feed(ByteArray(Uhid.EVENT_SIZE).also { Uhid.putInt32(it, 0, Uhid.TYPE_GET_REPORT); Uhid.putInt32(it, 4, 77) })
    check("trả lời GET_REPORT", waitFor { ch.written.size > before })
    val reply = ch.written[before]
    eq("trả lời đúng type/id", Uhid.TYPE_GET_REPORT_REPLY to 77, Uhid.typeOf(reply) to Uhid.getInt32(reply, 4))

    dev.send(GamepadState(buttons = GamepadButton.B.mask, leftX = 1f))
    val n = ch.written.size
    dev.destroy()
    eq("destroy ghi 2 sự kiện (nhả nút + DESTROY)", n + 2, ch.written.size)
    eq("sự kiện nhả nút là INPUT2", Uhid.TYPE_INPUT2, Uhid.typeOf(ch.written[n]))
    eq("report nhả nút toàn 0", "00".repeat(15), hex(ch.written[n].copyOfRange(Uhid.OFF_INPUT2_DATA, Uhid.OFF_INPUT2_DATA + 15)))
    eq("sự kiện cuối là DESTROY", Uhid.TYPE_DESTROY, Uhid.typeOf(ch.written.last()))
    dev.destroy()
    eq("destroy lần hai không ghi thêm", n + 2, ch.written.size)
    dev.close()
    check("kênh được đóng", ch.closed)
}

private fun testFileChannel() {
    println("[FileUhidChannel]")
    val tmp = File.createTempFile("uhid-test", ".bin")
    try {
        FileUhidChannel(tmp.absolutePath).use { it.write(Uhid.createEvent(DeviceSpec())) ; it.write(Uhid.input2Event(ByteArray(15))) }
        eq("ghi đủ 2 sự kiện x 4380 byte", 2L * Uhid.EVENT_SIZE, tmp.length())
        val missing = runCatching { FileUhidChannel("/dev/uvg-khong-ton-tai") }.exceptionOrNull()
        check("đường dẫn không tồn tại báo lỗi rõ", missing is java.io.FileNotFoundException && "không tồn tại" in (missing.message ?: "")) { "$missing" }
        check("không tự tạo file ở đường dẫn sai", !File("/dev/uvg-khong-ton-tai").exists())
    } finally { tmp.delete() }
}

private fun testDumpFilter() {
    println("[DumpFilter]")
    val sample = """Input Reader State (Dump):
  Device 3: gpio-keys
    Sources: 0x101
  Device 7: Universal Virtual Gamepad
    Sources: 0x01000511 (gamepad | keyboard | joystick)
    KeyLayoutFile: /system/usr/keylayout/Generic.kl
    Motion Ranges: X: min=-1.0 max=1.0
  Device 8: other-device
    Sources: 0x2"""
    val r = DumpFilter.extractBlocks(sample, "Universal Virtual", 2, 50)
    check("giữ dòng tên thiết bị", "Device 7: Universal Virtual Gamepad" in r) { r }
    check("giữ Sources và KeyLayoutFile", "gamepad | keyboard | joystick" in r && "Generic.kl" in r) { r }
    check("bỏ thiết bị khác", "gpio-keys" !in r && "other-device" !in r) { r }
    check("cắt đúng số dòng sau", "Motion Ranges" !in r) { r }
    eq("không thấy -> chuỗi rỗng", "", DumpFilter.extractBlocks(sample, "khong-co", 2, 50))
    val twice = DumpFilter.extractBlocks("a\nX\nb\nc\nd\nX\ne", "X", 1, 50)
    check("hai đoạn tách nhau bằng ...", twice.lines().count { it.trim() == "..." } == 1) { twice }
    val capped = DumpFilter.extractBlocks((1..100).joinToString("\n") { "X$it" }, "X", 0, 10)
    check("giới hạn maxLines", capped.lines().count { it.startsWith("X") } == 10 && "đã cắt bớt" in capped) { capped }
}

private fun testDemo() {
    println("[DemoScript]")
    check("t=400: A", DemoScript.stateAt(400)!!.isPressed(GamepadButton.A))
    check("t=1000: không nút nào", DemoScript.stateAt(1000)!!.let { it.buttons == 0 && it.hat == Hat.NONE })
    check("t=1500: B", DemoScript.stateAt(1500)!!.isPressed(GamepadButton.B))
    eq("t=4000: hat N", Hat.N, DemoScript.stateAt(4000)!!.hat)
    eq("t=5800: hat W", Hat.W, DemoScript.stateAt(5800)!!.hat)
    val s = DemoScript.stateAt(8000 + 750)!!   // 1/4 vòng: cos=0, sin=1
    check("cần trái 1/4 vòng ~ (0,1)", kotlin.math.abs(s.leftX) < 0.01f && kotlin.math.abs(s.leftY - 1f) < 0.01f) { "$s" }
    val mag = DemoScript.stateAt(9100)!!.let { kotlin.math.hypot(it.leftX.toDouble(), it.leftY.toDouble()) }
    check("cần trái biên độ 1", kotlin.math.abs(mag - 1.0) < 1e-3) { "mag=$mag" }
    check("L2 đỉnh ~1 tại t=15800", DemoScript.stateAt(15800)!!.leftTrigger > 0.99f)
    check("R2 đỉnh ~1 tại t=17800", DemoScript.stateAt(17800)!!.rightTrigger > 0.99f)
    check("t=19300: START", DemoScript.stateAt(19300)!!.isPressed(GamepadButton.START))
    eq("t=19900 trung tính", GamepadState.NEUTRAL, DemoScript.stateAt(19900))
    eq("hết kịch bản trả null", null, DemoScript.stateAt(DemoScript.DURATION_MS))
}

private fun dumpVectors(path: String) {
    val v = listOf(
        "neutral" to GamepadState.NEUTRAL,
        "A" to GamepadState().withButton(GamepadButton.A, true),
        "all_buttons" to GamepadState(buttons = -1),
        "left_stick" to GamepadState(leftX = 0.25f, leftY = -0.3f),
        "right_stick" to GamepadState(rightX = -0.75f, rightY = 1f),
        "triggers" to GamepadState(leftTrigger = 0.6f, rightTrigger = 0.4f),
        "hat_SE" to GamepadState(hat = Hat.SE),
        "mixed" to GamepadState(buttons = GamepadButton.X.mask or GamepadButton.R3.mask, hat = Hat.NW,
            leftX = -1f, leftY = 1f, rightX = 0.1f, rightY = -0.9f, leftTrigger = 1f, rightTrigger = 0f),
    )
    File(path).writeText(v.joinToString("\n") { (n, s) ->
        listOf(n, s.buttons, s.hat.code, s.leftX, s.leftY, s.rightX, s.rightY, s.leftTrigger, s.rightTrigger,
            hex(GamepadHid.encode(s))).joinToString(" ")
    } + "\n")
}

fun main(args: Array<String>) {
    fun opt(name: String) = args.indexOf(name).let { if (it >= 0 && it + 1 < args.size) args[it + 1] else null }
    opt("--dump-descriptor")?.let { File(it).writeText(hex(GamepadHid.REPORT_DESCRIPTOR) + "\n") }
    opt("--dump-vectors")?.let { dumpVectors(it) }

    testDescriptor()
    testEncoding()
    testUhidEvents()
    testAbi(opt("--abi"))
    testDevice()
    testFileChannel()
    testDumpFilter()
    testDemo()
    println("\nKết quả: $passed đạt, $failed lỗi")
    if (failed > 0) exitProcess(1)
}
