#!/usr/bin/env python3
"""Kiểm chứng ĐỘC LẬP HID descriptor và bộ mã hoá report của core-hid bằng hid-tools.

hid-tools (pip install hid-tools) là bộ phân tích HID của nhóm kernel HID. Script này:
  1. Phân tích descriptor do Kotlin sinh ra và kiểm tra bố cục (usage, offset bit, kích thước, miền giá trị).
  2. Giải mã lại từng report mà Kotlin mã hoá bằng chính offset do hid-tools tính, rồi so với giá trị mong đợi
     được tính lại bằng Python từ số thực gốc.

Dùng:  ./gradlew :core-hid:selfTest   (hoặc chạy SelfTest với --dump-descriptor/--dump-vectors)
       python3 tools/verify_hid.py descriptor.hex vectors.txt
"""
import sys
from hidtools.hid import ReportDescriptor

BTN_BITS = {"A": 0, "B": 1, "X": 3, "Y": 4, "L1": 6, "R1": 7, "L2": 8, "R2": 9,
            "SELECT": 10, "START": 11, "HOME": 12, "L3": 13, "R3": 14}
VALID_BUTTON_MASK = sum(1 << b for b in BTN_BITS.values())

failures = 0


def check(name, cond, detail=""):
    global failures
    if not cond:
        failures += 1
        print(f"  FAIL: {name} {detail}")


def extract(data: bytes, start: int, size: int, signed: bool) -> int:
    v = (int.from_bytes(data, "little") >> start) & ((1 << size) - 1)
    if signed and v >= 1 << (size - 1):
        v -= 1 << size
    return v


def main(desc_path, vec_path):
    rd = ReportDescriptor.from_bytes(bytes.fromhex(open(desc_path).read().strip()))
    print(f"descriptor: {len(rd.input_reports)} input report, output={len(rd.output_reports)}, feature={len(rd.feature_reports)}")
    check("chỉ có 1 input report", len(rd.input_reports) == 1)
    check("không có output/feature report", not rd.output_reports and not rd.feature_reports)
    rep = next(iter(rd.input_reports.values()))
    check("không dùng Report ID", rep.report_ID == -1 or not rep.numbered, f"id={rep.report_ID}")
    check("application = Game Pad", rep.application_name == "Game Pad", rep.application_name)
    check("report 15 byte (120 bit)", rep.size == 15 and rep.bitsize == 120, f"size={rep.size} bits={rep.bitsize}")

    print("fields:")
    layout = []
    for f in rep.fields:
        if f.is_const:
            print(f"  const padding  bit {f.start:>3}  size {f.size}")
            continue
        layout.append((f.usage_name, f.start, f.size, f.logical_min, f.logical_max))
        print(f"  {f.usage_name:<14} bit {f.start:>3}  size {f.size:>2}  logical [{f.logical_min}, {f.logical_max}]  usage=0x{f.usage:x}")

    lay = {n: (s, z, lo, hi) for n, s, z, lo, hi in layout}
    for n, s in (("X", 0), ("Y", 16), ("Z", 32), ("Rz", 48)):
        check(f"{n} ở bit {s}, 16 bit, [-32767,32767]", lay.get(n) == (s, 16, -32767, 32767), str(lay.get(n)))
    for n, s in (("Brake", 64), ("Accelerator", 80)):
        check(f"{n} ở bit {s}, 16 bit, [0,32767]", lay.get(n) == (s, 16, 0, 32767), str(lay.get(n)))
    check("Hat switch ở bit 96, 4 bit, [1,8]", lay.get("Hat switch") == (96, 4, 1, 8), str(lay.get("Hat switch")))
    hat_field = next(f for f in rep.fields if f.usage_name == "Hat switch")
    check("Hat có null state", hat_field.is_null)
    usage = {f.usage_name: f.usage for f in rep.fields if not f.is_const}
    check("Brake thuộc Simulation Controls (0x2.00C5)", usage.get("Brake") == 0x200C5, hex(usage.get("Brake", 0)))
    check("Accelerator thuộc Simulation Controls (0x2.00C4)", usage.get("Accelerator") == 0x200C4, hex(usage.get("Accelerator", 0)))
    check("nút thuộc Button page (0x9)", all(usage.get(f"B{i}") == 0x90000 + i for i in range(1, 16)))
    for i in range(15):
        check(f"B{i + 1} (nút HID {i + 1}) ở bit {104 + i}", lay.get(f"B{i + 1}") == (104 + i, 1, 0, 1), str(lay.get(f"B{i + 1}")))

    print("vectors:")
    for line in open(vec_path):
        name, btn, hat, lx, ly, rx, ry, lt, rt, hexrep = line.split()
        data = bytes.fromhex(hexrep)
        check(f"{name}: dài 15 byte", len(data) == 15)
        btn, hat = int(btn), int(hat)
        lx, ly, rx, ry, lt, rt = map(float, (lx, ly, rx, ry, lt, rt))
        got = {
            "X": extract(data, 0, 16, True), "Y": extract(data, 16, 16, True),
            "Z": extract(data, 32, 16, True), "Rz": extract(data, 48, 16, True),
            "Brake": extract(data, 64, 16, False), "Accelerator": extract(data, 80, 16, False),
            "hat": extract(data, 96, 4, False), "pad": extract(data, 100, 4, False),
            "buttons": extract(data, 104, 15, False), "pad2": extract(data, 119, 1, False),
        }
        q = lambda v: round(max(-1.0, min(1.0, v)) * 32767)
        qt = lambda v: round(max(0.0, min(1.0, v)) * 32767)
        exp_btn = btn & VALID_BUTTON_MASK
        if lt >= 0.5:
            exp_btn |= 1 << BTN_BITS["L2"]
        if rt >= 0.5:
            exp_btn |= 1 << BTN_BITS["R2"]
        exp = {"X": q(lx), "Y": q(ly), "Z": q(rx), "Rz": q(ry), "Brake": qt(lt), "Accelerator": qt(rt),
               "hat": hat, "pad": 0, "buttons": exp_btn, "pad2": 0}
        for k, v in exp.items():
            check(f"{name}: {k}", got[k] == v, f"(mong đợi {v}, giải mã {got[k]})")
        print(f"  {name:<12} X={got['X']:>6} Y={got['Y']:>6} Z={got['Z']:>6} Rz={got['Rz']:>6} "
              f"Brake={got['Brake']:>5} Gas={got['Accelerator']:>5} hat={got['hat']} buttons=0x{got['buttons']:04x}")

    print("\nKết quả:", "ĐẠT" if failures == 0 else f"{failures} LỖI")
    sys.exit(1 if failures else 0)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
