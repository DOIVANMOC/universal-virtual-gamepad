# Universal Virtual Gamepad 0.2

Gamepad ảo nổi trên màn hình Android. Các nút tạo ra **thiết bị tay cầm thật** ở kernel (UHID) qua Shizuku,
nên game có hỗ trợ tay cầm nhận như đang cắm tay cầm. Không cần root.

## Cài đặt bản này lên dự án đang mở
1. Giải nén zip ra thư mục tạm, copy **toàn bộ nội dung thư mục `UniversalVirtualGamepad` bên trong** đè lên thư mục dự án
   (nơi có `settings.gradle.kts`), chọn Replace. Không ảnh hưởng `local.properties` và `.idea`.
2. Android Studio: **File → Sync Project with Gradle Files**, rồi **Build → Make Project**.
3. Có lỗi đỏ ở tab Build thì copy nguyên văn gửi lại để sửa.

## Dùng thử
1. Chạy app, vào **Cài đặt → Hướng dẫn cấp quyền**, làm 5 bước (overlay, thông báo, Shizuku, quyền Shizuku, dịch vụ shell).
2. Ở **Trang chủ** chạm nút nguồn: nút nổi xuất hiện, Android nhận gamepad (trạng thái "Android đã nhận").
3. Mở game có hỗ trợ tay cầm. Chạm nút nổi để mở menu: Bật/Tắt Gamepad, Ẩn/hiện nút, Chỉnh sửa bố cục, Chọn cấu hình, Cài đặt.
4. Cần kiểm tra bằng app thử tay cầm: **Cài đặt → Chẩn đoán nâng cao** có sẵn demo 20 giây và nút xem Android phân loại thiết bị.

## Tính năng
- Overlay: cần trái, D-Pad, A/B/X/Y, L1/R1, L2/R2, Start/Select, Home; cần phải có sẵn nhưng ẩn (bật trong trình chỉnh sửa).
  Cần analog có giá trị liên tục; nhấn giữ/nhả chính xác; đa chạm; nhả mọi nút khi tắt overlay/dừng service/mất Shizuku.
- Trình chỉnh sửa (ngay trên game hoặc trong app): kéo thả, chụm hai ngón đổi cỡ, độ trong suốt từng nút và chung,
  ẩn nút, giãn khoảng cách A/B/X/Y, khôi phục mặc định. Nhiều cấu hình, tự động lưu (DataStore).
- Foreground service, nút nổi kéo được (tự dính cạnh), menu nhỏ gọn.

## Trạng thái kiểm chứng (nói thẳng)
| Phần | Đã kiểm chứng bằng |
|---|---|
| Lõi HID/UHID (`core-hid`) | 233 kiểm thử; ABI khớp `linux/uhid.h` thật; descriptor và report giải mã lại bằng hid-tools; chạy thật trên máy S25 FE ở bản spike |
| Mô hình bố cục, JSON, hình học cần/D-Pad, đa chạm (`core-layout`) | 340 kiểm thử, gồm kiểm tra bố cục mặc định không đè nhau trên 3 cỡ màn hình |
| Mã overlay/editor/Shizuku/DataStore (View, không Compose) | Biên dịch sạch với `android.jar` API 35; thư viện ngoài thay bằng stub |
| Giao diện Compose (`ui/`, `MainActivity`) | **Chưa biên dịch lần nào** |
| Hành vi trên máy thật: overlay đa chạm, độ mượt, game cụ thể | **Chưa thử** |

Không có gì ở đây chứng minh "tương thích mọi game"; chỉ game bạn thử mới được tính.

## Việc cần kiểm tra trên máy thật
- Các nút nhấn giữ cùng lúc (cần + nút) có hoạt động; xoay màn hình; đổi app rồi quay lại.
- L2/R2: descriptor báo là trục BRAKE/GAS kèm nút L2/R2; một số game chỉ đọc LTRIGGER/RTRIGGER.
- Cần phải chỉ có khi bật trong trình chỉnh sửa. Ngoài ra Android 12+ có thể chặn cảm ứng xuyên qua overlay quá đục (cửa sổ không dùng alpha, chỉ vẽ trong suốt).

## Cấu trúc
`core-hid` (HID/UHID) · `core-layout` (mô hình, JSON, hình học) · `app` (overlay, editor, Shizuku, giao diện)
`tools/` kiểm chứng: `./gradlew :core-hid:selfTest :core-layout:selfTest`
