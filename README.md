# Universal Virtual Gamepad (v0.3.0)

Ứng dụng tạo **Gamepad ảo** và **Bàn phím PC & Chuột ảo** nổi trên màn hình Android thông qua thiết bị **UHID thật ở kernel** (qua Shizuku, không cần root). Game và ứng dụng trên Android nhận diện như tay cầm hoặc bàn phím/chuột phần cứng thật.

## Tính năng nổi bật (v0.3.0)
- **Hai môi trường tách biệt**:
  - **Gamepad**: Cần trái, cần phải, D-Pad, A/B/X/Y, L1/R1, L2/R2, Select, Start, Home; bật/tắt nhanh cụm nút trái/phải và từng nút riêng lẻ.
  - **PC & Mouse**: Joystick WASD, phím bàn phím PC tùy chọn (Space, Esc, E, F, Shift, Ctrl…), Chuột trái (LMB), Chuột phải (RMB) và Bàn rê chuột (Mouse Pad) qua UHID Keyboard + Mouse.
- **Giao diện Đen – Đỏ – Trắng**: Thiết kế tối giản phong cách gaming utility với bảng màu `#07080A` / `#E62E3D` / `#FFFFFF`, thanh điều hướng 4 tab (**Trang chủ**, **Bố cục**, **Cấu hình**, **Cài đặt**) và danh sách kiểm tra trạng thái hệ thống rõ ràng.
- **Trình chỉnh sửa bố cục**: Chỉnh ngay trên màn hình game hoặc trong ứng dụng — kéo thả, chụm hai ngón đổi kích thước, chỉnh độ trong suốt, giãn khoảng cách cụm A/B/X/Y, lưu nhiều cấu hình theo từng tựa game (DataStore).
- **Cài đặt & Chẩn đoán**: Tùy chỉnh vùng chết cần analog, rung phản hồi (Haptic Feedback), hiệu ứng nhấn, hiển thị nhãn nút, kèm công cụ chẩn đoán `/dev/uhid` và `dumpsys input`.

## Hướng dẫn sử dụng nhanh
1. Cài đặt APK và mở ứng dụng.
2. Vào **Cài đặt → Hướng dẫn cấp quyền** và hoàn tất 5 bước (quyền hiển thị trên ứng dụng khác, thông báo, khởi chạy Shizuku, cấp quyền Shizuku, kết nối dịch vụ shell).
3. Ở **Trang chủ**, chọn môi trường **Gamepad** hoặc **PC & Mouse**, sau đó chạm nút nguồn để kích hoạt thiết bị UHID và thanh điều khiển nổi.
4. Mở game hoặc ứng dụng kiểm tra tay cầm/bàn phím để sử dụng.

## Build từ mã nguồn
1. Mở thư mục dự án trong **Android Studio** (JDK 17, Android SDK 35).
2. Chọn **File → Sync Project with Gradle Files**, sau đó **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
3. File APK đầu ra nằm tại: `app/build/outputs/apk/debug/app-debug.apk`.

## Cấu trúc dự án
- `core-hid`: Tạo descriptor & mã hóa HID/UHID cho Gamepad (`GamepadHid`) và Bàn phím/Chuột PC (`PcHid`).
- `core-layout`: Mô hình dữ liệu, JSON codec, hình học nút & cấu hình đa môi trường (`GAMEPAD` / `PC`).
- `app`: Giao diện Jetpack Compose, Shizuku Bridge, Overlay Service và trình chỉnh sửa trực quan.
