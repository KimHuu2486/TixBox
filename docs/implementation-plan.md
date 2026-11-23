# Kế hoạch triển khai TixBox

Dự án được chia thành 5 giai đoạn độc lập, mỗi giai đoạn tạo ra một mốc chạy được, có kiểm thử xác minh và tương ứng với ít nhất một commit Git rõ ràng để đáp ứng yêu cầu lịch sử tối thiểu 5–7 commit của đề thi.

---

## Phase 1 — Kiến trúc, dữ liệu giả lập và Canvas nền tảng (Hiện tại)

### Phạm vi công việc
- **Phase 1A:** Hoàn thiện 4 tài liệu thiết kế (`architecture.md`, `design-system.md`, `requirements-checklist.md`, `implementation-plan.md`).
- **Phase 1B:**
  - Xây dựng mô hình dữ liệu miền (`Seat`, `SeatCategory`, `SeatAvailability`, `SeatSection`, `ShowtimeInfo`).
  - Xây dựng `MockHallRepository` sinh xác định đúng 192 ghế (`4 | 6 | 4`, 15 hàng `A–O`, hàng `A` vát 10 ghế).
  - Xây dựng `HallLayoutEngine` và `HallGeometry` tính sẵn toàn bộ tọa độ world.
  - Xây dựng chủ đề sáng cố định **TixBox — Clean Ticket** (4 màu chuẩn, tiếng Việt).
  - Xây dựng `SeatMapViewModel` + `StateFlow<SeatMapUiState>` ở mức cung cấp dữ liệu hiển thị.
  - Xây dựng `SeatMapCanvas`, `SeatMapRenderer`, `SeatMapResources` vẽ toàn bộ 192 ghế, màn chiếu, lối đi, nhãn hàng và nhãn phân khu trên một `Canvas` duy nhất.
  - Viết unit test kiểm tra số lượng 192 ghế, tính duy nhất ID, phân bố hàng/loại/trạng thái, tính xác định và tính hợp lệ hình học.

### Rủi ro kỹ thuật
- Dynamic Color của Android 12+ ghi đè bảng 4 màu Clean Ticket nếu không tắt rõ ràng.
- Nhãn phân khu hoặc nhãn hàng chồng lên hình chữ nhật ghế nếu khoảng cách hành lang tính không đủ.
- Cấp phát đối tượng đồ họa trong khối `DrawScope` làm giảm hiệu năng khi nâng cấp sang Phase 2.

### Tiêu chí nghiệm thu
- `./gradlew :app:assembleDebug` thành công không lỗi.
- `./gradlew :app:testDebugUnitTest` toàn bộ test pass.
- 100% lớp và hàm tự định nghĩa có KDoc tiếng Việt đúng chuẩn.
- Sơ đồ 192 ghế hiển thị gọn, rõ trên màn hình dọc mà chưa cài đặt Pan/Zoom/Filter/Bottom Sheet.

---

## Phase 2 — Pan, Pinch-to-Zoom, chuyển đổi tọa độ và Hit-Testing

### Phạm vi công việc
- Xây dựng `ViewportTransform` (World ↔ Screen, `zoomAndPan` quanh tâm hai ngón) và `ViewportLimits` (giới hạn biên trục X/Y, `minScale`/`maxScale`).
- Xây dựng `ViewportController` quản lý trạng thái camera và hoạt ảnh mượt.
- Xây dựng `SeatHitTester` kiểm tra điểm chạm trong tọa độ world với dung sai `SEAT_GAP / 2`, ưu tiên tâm gần nhất và hỗ trợ đúng bề rộng ghế đôi.
- Gắn `detectTransformGestures` và `detectTapGestures` vào `SeatMapCanvas` (đảm bảo kéo không kích hoạt tap, thêm `clipToBounds()`).
- Hiển thị số ghế bên trong ô ghế khi phóng to đủ lớn.
- Bổ sung unit test cho chuyển đổi tọa độ, giữ điểm neo khi pinch, giới hạn pan và hit-testing toàn bộ 192 ghế ở nhiều góc nhìn.

### Rủi ro kỹ thuật
- Xử lý sai ngữ nghĩa `centroid` của `detectTransformGestures` (centroid thuộc khung trước) gây lệch điểm neo khi vừa kéo vừa zoom.
- Tràn vẽ ra ngoài vùng Canvas đè lên thanh tiêu đề nếu thiếu `clipToBounds()`.
- Recomposition toàn màn hình khi pan/zoom nếu đọc `viewport` ngoài khối `DrawScope`.

### Tiêu chí nghiệm thu
- Unit test toán học và hit-testing đạt 100%, bao gồm kiểm chứng sau nhiều phép Pan + Zoom.
- Pan mượt, không thể kéo sơ đồ ra khỏi màn hình; zoom đúng tâm hai ngón và dừng tại min/max.

---

## Phase 3 — Trạng thái chọn ghế, Expandable Bottom Sheet và đồng bộ hai chiều

### Phạm vi công việc
- Mở rộng `SeatMapUiState` và `SeatMapViewModel` hỗ trợ `selectedSeatIds`, `bookedSeatIds`, `inspectedSeatId`, tính tổng tiền và xác nhận đặt vé giả lập.
- Gắn `SavedStateHandle` để giữ trạng thái chọn và đặt vé khi xoay màn hình hoặc tiến trình bị thu hồi.
- Xây dựng `SelectionBottomSheet` dùng Material 3 `BottomSheetScaffold`:
  - Trạng thái thu gọn: số ghế chọn, danh sách mã ghế, tổng tiền, thông tin ghế vừa chạm (kèm lý do nếu ghế đã đặt/không khả dụng).
  - Trạng thái mở rộng: danh sách cuộn được (`LazyColumn`), giới hạn chiều cao tối đa ~60% màn hình, nút định vị ghế trên Canvas, nút xóa từng ghế, nút bỏ chọn hết và nút `Đặt vé`.
- Đồng bộ hai chiều: chạm Canvas cập nhật Bottom Sheet tức thì; xóa trên Sheet cập nhật Canvas ngay lập tức; chọn định vị trên Sheet cuộn camera tới ghế kèm vòng sáng nhấn.

### Rủi ro kỹ thuật
- Khởi tạo `ViewModel` có tham số `SavedStateHandle` cần cấu hình factory tương thích (tránh lỗi `NoSuchMethodException`).
- Vùng nhìn mặc định của Canvas bị Bottom Sheet thu gọn che phần ghế đôi cuối phòng nếu không truyền `bottomInset` vào `ViewportLimits`.

### Tiêu chí nghiệm thu
- Chọn/bỏ chọn trả đúng trạng thái gốc, không ảnh hưởng ghế khác, không trùng lặp mục trong Bottom Sheet.
- Unit test đầy đủ luồng nghiệp vụ `SeatMapViewModel` và khôi phục `SavedStateHandle`.

---

## Phase 4 — Bộ lọc, bảng chú thích (Legend), Reset View và chế độ ngang

### Phạm vi công việc
- Xây dựng `FilterBar` lọc theo loại ghế (`Ghế thường`, `Ghế VIP`, `Ghế đôi`) và trạng thái; làm mờ ghế không khớp trên Canvas nhưng giữ nhất quán danh sách ghế đang chọn; hiển thị điều kiện đang lọc, số ghế phù hợp, nút `Xóa bộ lọc` và trạng thái không có kết quả.
- Xây dựng `LegendPanel` đóng/mở gọn gàng không che khuất vùng tương tác chính.
- Thêm nút `Đặt lại góc nhìn` (Reset View) có animation mượt, không xóa ghế đang chọn hay bộ lọc.
- Tối ưu bố cục chế độ ngang (landscape) và kiểm tra giữ nguyên trạng thái khi xoay dọc ↔ ngang.

### Rủi ro kỹ thuật
- Ở chế độ ngang, chiều cao hạn chế dễ làm nhãn chữ chồng chéo hoặc thanh lọc chiếm mất diện tích sơ đồ.
- Người dùng chạm nhầm ghế bị làm mờ bởi bộ lọc làm thay đổi lựa chọn ngoài ý muốn (cần quy ước rõ: chỉ xem thông tin, không bật/tắt chọn).

### Tiêu chí nghiệm thu
- Mọi tổ hợp bộ lọc hoạt động chính xác, xử lý rõ trường hợp 0 kết quả.
- Xoay màn hình dọc ↔ ngang giữ nguyên lựa chọn, bộ lọc và không gây crash hay che khuất sơ đồ.

---

## Phase 5 — Kiểm thử tổng thể, tối ưu hiệu năng, tài liệu và trình diễn

### Phạm vi công việc
- Rà soát hiệu năng khung hình (frame timing), loại bỏ cảnh báo compiler và kiểm tra phủ 100% KDoc tiếng Việt.
- Viết/chạy kiểm thử tích hợp cử chỉ (`androidTest`) nếu có emulator hoặc thiết bị thật khả dụng.
- Hoàn thiện `README.md` theo đúng mục 5.4 và 5.5 của đề thi (kiến trúc, công thức tọa độ, hit-testing, quản lý trạng thái, tối ưu hiệu năng, hướng dẫn chạy, đường dẫn video, Nhật ký sử dụng AI Agent).
- Kiểm tra lịch sử Git đạt tối thiểu 5–7 commit rõ ràng, quay video demo 1–5 phút thể hiện đủ yêu cầu rubric.

### Rủi ro kỹ thuật
- Tuyên bố kết quả kiểm thử khi chưa chạy thực tế hoặc quên cập nhật tài liệu sau chỉnh sửa cuối.

### Tiêu chí nghiệm thu
- Toàn bộ mục trong `docs/requirements-checklist.md` đạt `Đã kiểm thử`.
- Ứng dụng biên dịch sạch, ổn định trên luồng chính và đủ hồ sơ nộp bài.
