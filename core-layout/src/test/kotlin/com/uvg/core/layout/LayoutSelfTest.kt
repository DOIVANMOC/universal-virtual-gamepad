package com.uvg.core.layout

import com.uvg.core.hid.GamepadButton
import com.uvg.core.hid.GamepadHid
import com.uvg.core.hid.GamepadState
import com.uvg.core.hid.Hat
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.system.exitProcess

private var passed = 0
private var failed = 0

private fun check(name: String, ok: Boolean, detail: () -> String = { "" }) {
    if (ok) passed++ else { failed++; println("  FAIL: $name ${detail()}") }
}

private fun <T> eq(name: String, expected: T, actual: T) =
    check(name, expected == actual) { "(mong đợi=$expected, thực tế=$actual)" }

private fun near(name: String, expected: Float, actual: Float, eps: Float = 1e-4f) =
    check(name, abs(expected - actual) <= eps) { "(mong đợi=$expected, thực tế=$actual)" }

private fun fails(block: () -> Unit): Boolean = try { block(); false } catch (e: IllegalArgumentException) { true }

private fun testJson() {
    println("[MiniJson]")
    val v = MiniJson.parse("""{"a":1,"b":[true,false,null,"x\n\u0041\"q"],"c":{"d":-2.5e1},"e":[]}""") as Map<*, *>
    eq("số nguyên", 1.0, v["a"])
    val b = v["b"] as List<*>
    eq("mảng phần tử", listOf(true, false, null, "x\nA\"q"), b)
    eq("số mũ âm", -25.0, (v["c"] as Map<*, *>)["d"])
    eq("mảng rỗng", emptyList<Any?>(), v["e"])
    val tricky = linkedMapOf("k\"ey" to "dòng1\ndòng2\t\\ \u0001 tiếng Việt ắ", "n" to 3, "f" to 0.1f, "l" to listOf(1, "x", null, true))
    val back = MiniJson.parse(MiniJson.stringify(tricky)) as Map<*, *>
    eq("round trip chuỗi đặc biệt", tricky["k\"ey"], back["k\"ey"])
    eq("round trip float", 0.1f, (back["f"] as Double).toFloat())
    eq("NaN -> null", "null", MiniJson.stringify(Float.NaN))
    eq("Infinity -> null", "null", MiniJson.stringify(Double.POSITIVE_INFINITY))
    for (bad in listOf("""{"a":1} x""", """{"a":}""", "[1,2", "\"abc", "", "{", """{"a" 1}""", "tru", "[1,,2]", "-", """"\q"""")) {
        check("JSON sai bị từ chối: $bad", fails { MiniJson.parse(bad) })
    }
    check("lồng quá sâu bị từ chối", fails { MiniJson.parse("[".repeat(200) + "]".repeat(200)) })
}

private fun testCodec() {
    println("[Codec]")
    val s = ProfilesState.default()
    eq("round trip trạng thái mặc định", s, Codec.decodeState(Codec.encodeState(s)))
    var s2 = LayoutOps.create(s, "Game đua xe")
    s2 = LayoutOps.updateProfile(s2, LayoutOps.withControl(s2.active, ControlType.A) { it.copy(cx = 0.123f, sizeScale = 1.37f, opacity = 0.55f, visible = false) }.copy(globalScale = 1.2f, globalOpacity = 0.6f))
    eq("round trip hồ sơ tuỳ biến", s2, Codec.decodeState(Codec.encodeState(s2)))
    for (bad in listOf(null, "", "garbage", "{}", """{"profiles":[]}""", """{"profiles":[{"name":"x"}]}""", "[1]")) {
        eq("giải mã hỏng -> null: $bad", null, Codec.decodeState(bad))
    }
    val partial = Codec.decodeState("""{"active":"zzz","profiles":[
        {"id":"p1","name":"Một","scale":9,"opacity":-3,"controls":{
          "A":{"x":5,"y":-2,"size":99,"opacity":-1,"visible":false},"KHONG_CO":{"x":0.1},"B":{"x":0.3}}},
        {"id":"p1","name":"Trùng id"},
        {"id":"p2","name":""}]}""")!!
    eq("bỏ hồ sơ trùng id", 2, partial.profiles.size)
    eq("active sai -> hồ sơ đầu", "p1", partial.activeId)
    val p1 = partial.profiles[0]
    near("scale bị kẹp", Limits.GLOBAL_SCALE_MAX, p1.globalScale)
    near("opacity chung bị kẹp", Limits.GLOBAL_OPACITY_MIN, p1.globalOpacity)
    val a = p1.control(ControlType.A)
    check("A bị kẹp", a.cx == 1f && a.cy == 0f && a.sizeScale == Limits.SIZE_MAX && a.opacity == Limits.OPACITY_MIN && !a.visible) { "$a" }
    near("B có x riêng", 0.3f, p1.control(ControlType.B).cx)
    eq("B thiếu y -> mặc định", DefaultLayouts.controls().getValue(ControlType.B).cy, p1.control(ControlType.B).cy)
    eq("điều khiển thiếu -> mặc định", DefaultLayouts.controls().getValue(ControlType.START), p1.control(ControlType.START))
    eq("tên rỗng -> tên mặc định", "Cấu hình", partial.profiles[1].name)

    val st = AppSettings(haptics = false, deadzone = 0.2f, showLabels = false, animations = false, bubbleRight = false, bubbleY = 0.8f)
    eq("round trip cài đặt", st, Codec.decodeSettings(Codec.encodeSettings(st)))
    eq("cài đặt hỏng -> mặc định", AppSettings(), Codec.decodeSettings("rác"))
    near("deadzone bị kẹp", Limits.DEADZONE_MAX, Codec.decodeSettings("""{"deadzone":9}""").deadzone)
}

private fun testOps() {
    println("[LayoutOps]")
    val base = DefaultLayouts.profile("p", "P")
    val same = LayoutOps.spread(base, ControlType.FACE_BUTTONS, 1f)
    eq("spread x1 giữ nguyên", base.controls, same.controls)
    val wide = LayoutOps.spread(base, ControlType.FACE_BUTTONS, 1.5f)
    near("A-Y giãn 1.5x", 0.34f * 1.5f, wide.control(ControlType.A).cy - wide.control(ControlType.Y).cy)
    near("B-X giãn 1.5x", 0.13f * 1.5f, wide.control(ControlType.B).cx - wide.control(ControlType.X).cx)
    val cx0 = ControlType.FACE_BUTTONS.map { base.control(it).cx }.average().toFloat()
    val cx1 = ControlType.FACE_BUTTONS.map { wide.control(it).cx }.average().toFloat()
    near("trọng tâm không đổi", cx0, cx1)
    eq("spread không động tới nút khác", base.control(ControlType.L1), wide.control(ControlType.L1))
    near("spread bị kẹp 1.6", LayoutOps.spread(base, ControlType.FACE_BUTTONS, 1.6f).control(ControlType.A).cy,
        LayoutOps.spread(base, ControlType.FACE_BUTTONS, 9f).control(ControlType.A).cy)
    near("withControl kẹp size", Limits.SIZE_MAX, LayoutOps.withControl(base, ControlType.A) { it.copy(sizeScale = 10f) }.control(ControlType.A).sizeScale)

    eq("uniqueName trùng", "A (2)", LayoutOps.uniqueName(listOf("A"), "A"))
    eq("uniqueName trùng nhiều", "A (3)", LayoutOps.uniqueName(listOf("A", "A (2)"), " A "))
    eq("uniqueName rỗng", "Cấu hình", LayoutOps.uniqueName(emptyList(), "   "))

    var s = ProfilesState.default()
    s = LayoutOps.create(s, "Mặc định")
    eq("tạo mới -> tên duy nhất", "Mặc định (2)", s.active.name)
    eq("tạo mới -> 2 hồ sơ", 2, s.profiles.size)
    val firstId = s.profiles[0].id
    s = LayoutOps.duplicate(s, firstId)
    eq("nhân bản có hậu tố", "Mặc định (bản sao)", s.active.name)
    s = LayoutOps.rename(s, s.activeId, "Mặc định")
    eq("đổi tên trùng -> thêm số tiếp theo còn trống", "Mặc định (3)", s.active.name)
    val before = s
    eq("đổi tên rỗng bị bỏ qua", before, LayoutOps.rename(s, s.activeId, "  "))
    eq("setActive id lạ bị bỏ qua", s, LayoutOps.setActive(s, "khong-co"))
    val activeBefore = s.activeId
    s = LayoutOps.remove(s, activeBefore)
    check("xoá hồ sơ đang dùng -> chuyển hồ sơ khác", s.activeId != activeBefore && s.profiles.any { it.id == s.activeId })
    while (s.profiles.size > 1) s = LayoutOps.remove(s, s.profiles.last().id)
    eq("không xoá hồ sơ cuối", s, LayoutOps.remove(s, s.profiles[0].id))

    val tweaked = LayoutOps.withControl(base, ControlType.A) { it.copy(cx = 0.2f) }.copy(globalScale = 1.4f, globalOpacity = 0.3f)
    eq("resetLayout", base, LayoutOps.resetLayout(tweaked))
}

private fun testGeometry() {
    println("[Geometry]")
    var o = StickMath.compute(100f, 0f, 100f, 0.1f)
    near("cần đẩy hết phải x", 1f, o.x); near("y", 0f, o.y)
    o = StickMath.compute(50f, 0f, 100f, 0.1f)
    near("nửa hành trình co giãn vùng chết", (0.5f - 0.1f) / 0.9f, o.x); near("thumb ở 50", 50f, o.thumbX)
    o = StickMath.compute(8f, 0f, 100f, 0.1f)
    near("trong vùng chết = 0", 0f, o.x); near("thumb vẫn dịch", 8f, o.thumbX)
    o = StickMath.compute(300f, 0f, 100f, 0.1f)
    near("vượt hành trình bị kẹp", 1f, o.x); near("thumb kẹp 100", 100f, o.thumbX)
    o = StickMath.compute(0f, -100f, 100f, 0f)
    near("kéo lên y = -1", -1f, o.y)
    o = StickMath.compute(70.71f, 70.71f, 100f, 0f)
    near("chéo x", 0.7071f, o.x, 1e-3f); near("chéo y", 0.7071f, o.y, 1e-3f)
    o = StickMath.compute(0f, 0f, 100f, 0.1f)
    check("tại tâm = 0", o.x == 0f && o.y == 0f)
    check("travel 0 = 0", StickMath.compute(5f, 5f, 0f, 0f).x == 0f)

    val order = listOf(Hat.E, Hat.SE, Hat.S, Hat.SW, Hat.W, Hat.NW, Hat.N, Hat.NE)
    for ((i, expected) in order.withIndex()) {
        val ang = Math.toRadians(i * 45.0)
        val dx = (100 * cos(ang)).toFloat(); val dy = (100 * sin(ang)).toFloat()
        eq("dpad ${i * 45} độ", expected, DpadMath.hat(dx, dy, 100f))
    }
    eq("dpad 20 độ vẫn là E", Hat.E, DpadMath.hat((100 * cos(Math.toRadians(20.0))).toFloat(), (100 * sin(Math.toRadians(20.0))).toFloat(), 100f))
    eq("dpad 40 độ là SE", Hat.SE, DpadMath.hat((100 * cos(Math.toRadians(40.0))).toFloat(), (100 * sin(Math.toRadians(40.0))).toFloat(), 100f))
    eq("dpad vùng chết", Hat.NONE, DpadMath.hat(5f, 5f, 100f))

    val p = DefaultLayouts.profile("p", "P")
    eq("sizePx nút A @2.5x", Pair(155, 155), Metrics.sizePx(ControlType.A, p, 2.5f))
    val p2 = LayoutOps.withControl(p, ControlType.A) { it.copy(sizeScale = 2f) }.copy(globalScale = 0.5f)
    eq("scale riêng x chung", Pair(155, 155), Metrics.sizePx(ControlType.A, p2, 2.5f))
    eq("topLeft kẹp trái-trên", Pair(0, 0), Metrics.topLeft(0f, 0f, 100, 50, 1000, 500))
    eq("topLeft kẹp phải-dưới", Pair(900, 450), Metrics.topLeft(1f, 1f, 100, 50, 1000, 500))
    eq("topLeft giữa", Pair(450, 225), Metrics.topLeft(0.5f, 0.5f, 100, 50, 1000, 500))
}

private fun testDefaultNoOverlap(w: Int, h: Int, density: Float) {
    val p = DefaultLayouts.profile("p", "P")
    val rects = ControlType.values().filter { p.control(it).visible }.map { t ->
        val (sw, sh) = Metrics.sizePx(t, p, density)
        val (x, y) = Metrics.topLeft(p.control(t).cx, p.control(t).cy, sw, sh, w, h)
        Triple(t, intArrayOf(x, y, x + sw, y + sh), 0)
    }
    for (i in rects.indices) for (j in i + 1 until rects.size) {
        val a = rects[i].second; val b = rects[j].second
        val overlap = a[0] < b[2] && b[0] < a[2] && a[1] < b[3] && b[1] < a[3]
        check("không đè nhau ${rects[i].first} / ${rects[j].first} @${w}x$h", !overlap)
    }
    check("mọi nút nằm trong màn hình @${w}x$h", rects.all { it.second[0] >= 0 && it.second[1] >= 0 && it.second[2] <= w && it.second[3] <= h })
}

private fun testModel() {
    println("[GamepadModel]")
    val seen = ArrayList<GamepadState>()
    val m = GamepadModel { seen.add(it) }
    m.setControl(ControlType.A, true)
    eq("nhấn A phát 1 sự kiện", 1, seen.size)
    check("A đang nhấn", seen.last().isPressed(GamepadButton.A))
    m.setControl(ControlType.A, true)
    eq("lặp lại không phát thêm", 1, seen.size)
    m.setControl(ControlType.L2, true)
    near("L2 = cò trái 1.0", 1f, seen.last().leftTrigger)
    check("L2 giữ nút A", seen.last().isPressed(GamepadButton.A))
    check("encode L2 bật bit nút L2", (GamepadHid.encode(m.current)[14].toInt() and 0x01) != 0)
    m.setControl(ControlType.R2, true)
    near("R2 = cò phải 1.0", 1f, seen.last().rightTrigger)
    m.setStick(false, 0.5f, -0.25f); m.setStick(true, -1f, 1f); m.setHat(Hat.NE)
    val s = seen.last()
    check("tổng hợp đa điều khiển", s.leftX == 0.5f && s.leftY == -0.25f && s.rightX == -1f && s.rightY == 1f && s.hat == Hat.NE && s.isPressed(GamepadButton.A))
    m.setControl(ControlType.A, false)
    check("nhả A chỉ nhả A", !seen.last().isPressed(GamepadButton.A) && seen.last().hat == Hat.NE)
    val n = seen.size
    m.releaseAll()
    eq("releaseAll phát đúng 1 sự kiện", n + 1, seen.size)
    eq("releaseAll về trung tính", GamepadState.NEUTRAL, seen.last())
    m.releaseAll()
    eq("releaseAll lần hai không phát", n + 1, seen.size)
    m.setControl(ControlType.START, true); m.setControl(ControlType.START, false)
    check("Start nhấn/nhả", seen[seen.size - 2].isPressed(GamepadButton.START) && !seen.last().isPressed(GamepadButton.START))
    m.setControl(ControlType.STICK_LEFT, true)
    m.setControl(ControlType.DPAD, true)
    eq("stick/dpad không có nút -> bỏ qua", GamepadState.NEUTRAL, m.current)
}

fun main() {
    testJson()
    testCodec()
    testOps()
    testGeometry()
    println("[Bố cục mặc định]")
    testDefaultNoOverlap(2340, 1080, 2.625f)
    testDefaultNoOverlap(1920, 1080, 2.625f)
    testDefaultNoOverlap(2400, 1080, 2.75f)
    testModel()
    println("\nKết quả: $passed đạt, $failed lỗi")
    if (failed > 0) exitProcess(1)
}
