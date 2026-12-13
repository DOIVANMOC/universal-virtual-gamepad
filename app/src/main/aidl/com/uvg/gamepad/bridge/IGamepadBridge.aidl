package com.uvg.gamepad.bridge;

// Cầu nối app <-> dịch vụ chạy bằng quyền shell (qua Shizuku UserService).
interface IGamepadBridge {
    // Mã giao dịch 16777114 do Shizuku quy định cho destroy(); không đổi.
    void destroy() = 16777114;

    String diagnose() = 1;
    String createDevice() = 2;
    // Một chiều để độ trễ thấp; report là HID input report 15 byte (GamepadHid.encode).
    oneway void sendReport(in byte[] report) = 3;
    String runDemo(int delayMs) = 4;
    String status() = 5;
    String destroyDevice() = 6;
    // Chạy dumpsys/getevent bằng quyền shell, trả về phần liên quan tới gamepad ảo.
    String dumpInput() = 7;
    // Bàn phím PC (8 byte) và chuột (4 byte) qua UHID.
    oneway void sendKeyboardReport(in byte[] report) = 8;
    oneway void sendMouseReport(in byte[] report) = 9;
}
