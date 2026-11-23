# Bảng đối chiếu yêu cầu đề thi giữa kỳ (TixBox)

Tài liệu ánh xạ từng yêu cầu trong `references/De_thi_giua_ky_CNTN2024.pdf` (Đề tài 2: Sơ đồ phòng chiếu rạp phim) sang thiết kế, mô-đun cài đặt, trạng thái hiện tại và phương thức kiểm chứng.

**Quy ước trạng thái:** `Chưa thực hiện` · `Đang thực hiện` · `Đã thực hiện` · `Đã kiểm thử`

## 1. Bản đồ tương tác & Canvas (25%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Quy mô 150–250 đối tượng trên **một Canvas duy nhất** (không tạo View/Composable riêng cho từng ghế) | Sinh chính xác 192 ghế (15 hàng A–O, `4 \| 6 \| 4`, hàng A vát 10 ghế), vẽ toàn bộ trên một Compose `Canvas` | `MockHallRepository.kt`, `HallLayoutEngine.kt`, `SeatMapCanvas.kt`, `SeatMapRenderer.kt` | Đã kiểm thử | Unit test xác nhận đúng 192 ghế, rà soát single-Canvas, build APK debug thành công (chưa test trực quan trên emulator) |
| Bố cục phân khu rõ ràng, có lối đi, màn chiếu, nhãn hàng & nhãn phân khu | 3 phân khu (`Ghế thường`, `Ghế VIP`, `Ghế đôi`), 2 lối đi dọc, 2 khoảng tách ngang, nhãn hàng `A–O` hai bên, màn chiếu cong | `HallLayoutEngine.kt`, `HallGeometry.kt`, `SeatMapRenderer.kt` | Đã kiểm thử | Unit test `HallLayoutEngineTest` (không chồng lấn, lối đi thông thoáng, nhãn tách biệt ghế) |
| Đủ ghế thường, ghế VIP, ghế đôi | 108 `STANDARD`, 70 `VIP`, 14 `COUPLE` (chiếm 2 cột, sức chứa 2 người) | `SeatCategory.kt`, `MockHallRepository.kt`, `SeatMapRenderer.kt` | Đã kiểm thử | Unit test `MockHallRepositoryTest` và `HallLayoutEngineTest` kiểm tra số lượng và bề rộng ghế đôi |
| Tối thiểu 3 trạng thái trực quan phân biệt không chỉ bằng màu sắc | 4 trạng thái (`Còn trống`, `Đang chọn`, `Đã đặt`, `Không khả dụng`) phân biệt bằng nền, viền liền/đứt và ký hiệu (`✓`, `—`, `×`) | `SeatAvailability.kt`, `SeatMapRenderer.kt`, `Color.kt` | Đã kiểm thử | Unit test phân bố trạng thái gốc & suy dẫn `SELECTED`, rà soát mã vẽ Clean Ticket |
| Hiệu năng vẽ: không cấp phát nặng trong vòng draw | Precompute `HallGeometry`, cache `TextLayoutResult`, `Path`, `Stroke`, `PathEffect` trong `SeatMapResources`, có viewport culling | `SeatMapResources.kt`, `SeatMapRenderer.kt`, `SeatMapCanvas.kt` | Đã thực hiện | Đã rà soát không cấp phát nặng trong `DrawScope`; độ mượt tương tác sẽ đo tiếp khi gắn Pan/Zoom ở Phase 2 |

## 2. Tương tác & Xử lý tọa độ (25%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Pan một ngón có giới hạn biên | `ViewportController` + `ViewportLimits` giới hạn riêng trục X/Y ở Phase 2 | `ViewportTransform.kt`, `ViewportController.kt`, `SeatMapCanvas.kt` | Chưa thực hiện | Unit test giới hạn biên & kiểm thử cử chỉ trên thiết bị (Phase 2) |
| Pinch-to-Zoom quanh tâm hai ngón, có min/max | Neo điểm world dưới tâm hai ngón (`centroid + pan - anchor * newScale`), giới hạn `[0.8x, 5.0x]` so với `fitScale` | `ViewportTransform.kt`, `ViewportController.kt` | Chưa thực hiện | Unit test toán học zoom & instrumented gesture test (Phase 2) |
| Chuyển đổi World ↔ Screen chính xác | Phép biến đổi tuyến tính khả nghịch dùng chung giữa vẽ và hit-testing | `ViewportTransform.kt` | Chưa thực hiện | Unit test tính nghịch đảo `screenToWorld(worldToScreen(p)) ≈ p` (Phase 2) |
| Tap / Hit-testing chính xác sau Pan/Zoom và gần biên | Quét `HallGeometry.seatGeometries` trong tọa độ world với dung sai `SEAT_GAP / 2` | `SeatHitTester.kt`, `SeatMapCanvas.kt` | Chưa thực hiện | Unit test toàn bộ 192 ghế trên nhiều mức pan/zoom (Phase 2) |
| Phản hồi trực quan khi chọn/bỏ chọn, khôi phục đúng trạng thái cũ | Suy dẫn `SELECTED` từ `selectedSeatIds` trong `SeatMapUiState`, không sửa dữ liệu gốc | `SeatMapUiState.kt`, `SeatMapViewModel.kt`, `SeatMapRenderer.kt` | Chưa thực hiện | Unit test `SeatMapViewModel` chọn/bỏ chọn tương tác (Phase 3) |

## 3. Công cụ hỗ trợ & Expandable Bottom Sheet (20%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Bảng chú thích (Legend) dễ truy cập, không che bản đồ | Panel chú thích đóng/mở gọn giải thích 3 loại ghế + 4 trạng thái | `LegendPanel.kt`, `SeatMapScreen.kt` | Chưa thực hiện | Kiểm tra trực quan dọc & ngang (Phase 4) |
| Bộ lọc hoặc tìm kiếm, hiển thị điều kiện đang lọc, xóa lọc và thông báo rỗng | Chip lọc theo loại ghế và trạng thái; làm mờ ghế không khớp, giữ nguyên danh sách đang chọn | `FilterBar.kt`, `SeatMapUiState.kt`, `SeatMapViewModel.kt` | Chưa thực hiện | Unit test bộ lọc & trường hợp 0 kết quả (Phase 4) |
| Reset View mượt, không tự xóa lựa chọn/bộ lọc | Nút đặt lại góc nhìn chạy animation về `defaultViewport` | `ViewportController.kt`, `SeatMapScreen.kt` | Chưa thực hiện | Kiểm thử trạng thái sau reset (Phase 4) |
| Expandable Bottom Sheet (thu gọn, mở rộng cuộn được, định vị, xóa mục, đặt vé mẫu) | Material 3 `BottomSheetScaffold` giới hạn chiều cao tối đa ~60%, danh sách `LazyColumn` | `SelectionBottomSheet.kt`, `SeatMapScreen.kt` | Chưa thực hiện | Kiểm thử đồng bộ 2 chiều Canvas ↔ Bottom Sheet (Phase 3) |

## 4. Kiến trúc & Quản lý trạng thái (15%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Tách biệt dữ liệu, hình học, trạng thái và lớp vẽ | Kiến trúc phân tầng `domain/`, `data/`, `geometry/`, `ui/state`, `ui/viewmodel`, `ui/canvas` | Toàn bộ cây `com.tixbox.app` | Đã kiểm thử | Rà soát phụ thuộc giữa các lớp và unit test độc lập từng tầng |
| Nguồn dữ liệu thống nhất (`StateFlow`) | `SeatMapViewModel` phát `StateFlow<SeatMapUiState>` | `SeatMapViewModel.kt`, `SeatMapUiState.kt` | Đã kiểm thử | Unit test `SeatMapViewModelTest` và biên dịch tích hợp màn hình |
| Giữ nguyên danh sách đang chọn khi xoay màn hình | Lưu trữ trạng thái trong `ViewModel` + `SavedStateHandle` | `SeatMapViewModel.kt` | Chưa thực hiện | Unit test khôi phục trạng thái & kiểm tra xoay máy (Phase 3–4) |
| Giao diện ổn định ở cả chế độ dọc và ngang | Bố cục thích ứng theo `LocalConfiguration.current.orientation` | `SeatMapScreen.kt`, `SeatMapCanvas.kt` | Chưa thực hiện | Kiểm tra hiển thị trên emulator dọc & ngang (Phase 4) |

## 5. Chất lượng mã nguồn & Hồ sơ nộp bài (15%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Mã nguồn sạch, KDoc tiếng Việt đầy đủ, kiểm thử đơn vị | Phủ 100% KDoc tiếng Việt (`Tác dụng`, `Đầu vào`, `Đầu ra`) và chạy unit test JVM | Toàn bộ `app/src/main`, `app/src/test`, `app/src/androidTest` | Đã kiểm thử | Audit KDoc đạt 100% cho toàn bộ file `.kt`; 15/15 unit test pass ở Phase 1 |
| Lịch sử Git tối thiểu 5–7 commit có ý nghĩa | Thực hiện từng mốc Phase 1 → Phase 5 theo chủ động của sinh viên | Git repository | Chưa thực hiện | Kiểm tra `git log` trước khi nộp (Phase 5) |
| Video minh họa 1–5 phút đầy đủ tính năng | Quay luồng đầy đủ trên thiết bị/emulator sau Phase 4 | Kịch bản demo & video ngoài repo | Chưa thực hiện | Xem lại toàn bộ video theo checklist đề thi (Phase 5) |
| `README.md` và Nhật ký sử dụng AI Agent đầy đủ | Trình bày kiến trúc, công thức tọa độ, hit-testing, hiệu năng, link video, nhật ký AI | `README.md` | Chưa thực hiện | Đối chiếu mục 5.4 & 5.5 của đề thi (Phase 5) |
