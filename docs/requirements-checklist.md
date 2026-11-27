# Bảng đối chiếu yêu cầu đề thi giữa kỳ (TixBox)

Tài liệu ánh xạ từng yêu cầu trong `references/De_thi_giua_ky_CNTN2024.pdf` (Đề tài 2: Sơ đồ phòng chiếu rạp phim) sang thiết kế, mô-đun cài đặt, trạng thái hiện tại và phương thức kiểm chứng.

**Quy ước trạng thái:** `Chưa thực hiện` · `Đang thực hiện` · `Đã thực hiện` · `Đã kiểm thử`

## 1. Bản đồ tương tác & Canvas (25%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Quy mô 150–250 đối tượng trên **một Canvas duy nhất** (không tạo View/Composable riêng cho từng ghế) | Sinh chính xác 192 ghế (15 hàng A–O, `4 \| 6 \| 4`, hàng A vát 10 ghế), vẽ toàn bộ trên một Compose `Canvas` | `MockHallRepository.kt`, `HallLayoutEngine.kt`, `SeatMapCanvas.kt`, `SeatMapRenderer.kt` | Đã kiểm thử | Unit test xác nhận đúng 192 ghế, rà soát single-Canvas, build APK debug thành công, kiểm tra trực quan trên emulator `Pixel_9` |
| Bố cục phân khu rõ ràng, có lối đi, màn chiếu, nhãn hàng & nhãn phân khu | 3 phân khu (`Ghế thường`, `Ghế VIP`, `Ghế đôi`), 2 lối đi dọc, 2 khoảng tách ngang, nhãn hàng `A–O` hai bên, màn chiếu cong | `HallLayoutEngine.kt`, `HallGeometry.kt`, `SeatMapRenderer.kt` | Đã kiểm thử | Unit test `HallLayoutEngineTest` (không chồng lấn, lối đi thông thoáng, nhãn tách biệt ghế) |
| Đủ ghế thường, ghế VIP, ghế đôi | 108 `STANDARD`, 70 `VIP`, 14 `COUPLE` (chiếm 2 cột, sức chứa 2 người) | `SeatCategory.kt`, `MockHallRepository.kt`, `SeatMapRenderer.kt` | Đã kiểm thử | Unit test `MockHallRepositoryTest` và `HallLayoutEngineTest` kiểm tra số lượng và bề rộng ghế đôi |
| Tối thiểu 3 trạng thái trực quan phân biệt không chỉ bằng màu sắc | 4 trạng thái (`Còn trống`, `Đang chọn`, `Đã đặt`, `Không khả dụng`) phân biệt bằng nền, viền liền/đứt và ký hiệu (`✓`, `—`, `×`); ghế còn trống có màu nền và viền riêng theo hạng ghế | `SeatAvailability.kt`, `SeatMapRenderer.kt`, `Color.kt` | Đã kiểm thử | Unit test phân bố trạng thái gốc & suy dẫn `SELECTED`, rà soát mã vẽ Clean Ticket |
| Hiệu năng vẽ: không cấp phát nặng trong vòng draw | Precompute `HallGeometry`, cache `TextLayoutResult` (gồm số ghế `1..14`), `Path`, `Stroke`, `PathEffect` trong `SeatMapResources`, có viewport culling và cô lập đọc `viewport` trong pha vẽ; mọi hoạt ảnh (ghế hiện dần, ghế nảy, vòng định vị) đều hữu hạn | `SeatMapResources.kt`, `SeatMapRenderer.kt`, `SeatMapCanvas.kt`, `ViewportController.kt` | Đã kiểm thử | Rà soát `DrawScope` không cấp phát nặng; đo `dumpsys gfxinfo` trên emulator `Pixel_9` khi phóng, thu, kéo liên tục (2.569 khung hình): 1,83% khung hình trễ hạn, phân vị 99% là 27 ms |

## 2. Tương tác & Xử lý tọa độ (25%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Pan một ngón có giới hạn biên | `ViewportController` dùng `ViewportBounds` để kẹp offset độc lập trên hai trục, dựa vào `worldBounds` và `viewportRect` | `ViewportTransform.kt`, `ViewportController.kt`, `SeatMapCanvas.kt` | Đã kiểm thử | `ViewportTransformTest` (32 tổ hợp dọc/ngang × 4 mức phóng × 4 hướng cực đại) & `CanvasGestureInstrumentedTest` trên `Pixel_9` |
| Pinch-to-Zoom quanh tâm hai ngón, có min/max | Neo điểm world dưới tâm hai ngón (`previousCentroid + panDelta - anchor * newScale`), giới hạn `[0.8x, 5.0x]` so với `fitScale` | `ViewportTransform.kt`, `ViewportController.kt`, `SeatMapGestureDetector.kt` | Đã kiểm thử | `ViewportTransformTest` (pinch thuần, pan+pinch, kẹp biên 1 trục) & `CanvasGestureInstrumentedTest` trên `Pixel_9` |
| Chuyển đổi World ↔ Screen chính xác | `ViewportState` khả nghịch dùng chung giữa pha vẽ hình học, vẽ chữ và hit-testing | `ViewportTransform.kt`, `SeatMapRenderer.kt`, `SeatMapCanvas.kt` | Đã kiểm thử | `ViewportTransformTest` & kiểm chứng đối chiếu pixel ảnh thực tế trên `Pixel_9` |
| Tap / Hit-testing chính xác sau Pan/Zoom và gần biên | `SeatHitTester` quét `HallGeometry.seatGeometries` trong tọa độ world với dung sai `3f`, ưu tiên khoảng cách tới `Rect` gốc; cử chỉ hợp nhất 1 `awaitEachGesture` chặn tap ảo | `SeatHitTester.kt`, `SeatMapGestureDetector.kt`, `SeatMapCanvas.kt` | Đã kiểm thử | `SeatHitTesterTest` (ma trận 2.880 phép thử trên 192 ghế × 5 góc nhìn) & `CanvasGestureInstrumentedTest` trên `Pixel_9` |
| Phản hồi trực quan khi chọn/bỏ chọn, khôi phục đúng trạng thái cũ | Chọn/bỏ chọn `AVAILABLE ↔ SELECTED` suy dẫn từ `selectedSeatIds` (không biến đổi dữ liệu gốc); `RESERVED`/`UNAVAILABLE` chỉ xem thông tin + lý do; vòng nhấn `#D84315` đồng bộ từ `SeatTapFeedback` | `SeatMapUiState.kt`, `SeatMapViewModel.kt`, `SeatMapRenderer.kt`, `SelectionBottomSheet.kt` | Đã kiểm thử | `SeatMapViewModelTest` & `SelectionBottomSheetInstrumentedTest` trên `Pixel_9` |

## 3. Công cụ hỗ trợ & Expandable Bottom Sheet (20%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Bảng chú thích (Legend) dễ truy cập, không che bản đồ | Panel nổi `LegendPanel` đóng/mở một chạm giải thích 3 hạng ghế kèm giá + 4 trạng thái, tái sử dụng trực tiếp hàm vẽ ghế `SeatMapRenderer.drawSeatGraphic` | `LegendPanel.kt`, `SelectionBottomSheet.kt`, `SeatMapRenderer.kt`, `SeatMapScreen.kt` | Đã kiểm thử | `FilterLegendLandscapeInstrumentedTest` và kiểm tra trực quan dọc & ngang trên `Pixel_9` |
| Bộ lọc hoặc tìm kiếm, hiển thị điều kiện đang lọc, xóa lọc và thông báo rỗng | `SeatFilter` áp dụng OR trong nhóm và AND giữa hạng ghế với trạng thái. Ghế không khớp bị làm mờ và chỉ xem được thông tin khi chạm. Danh sách chọn vẫn giữ ghế ngoài bộ lọc. Khi có kết quả, `ActiveFilterBanner` hiện điều kiện lọc. Khi có 0 kết quả, `EmptyFilterCard` hoặc `EmptyFilterInlineBar` hiển thị thông báo và nút `Xóa bộ lọc`. Thanh thông báo nằm trong khe lọc có chiều cao cố định khi vùng phía trên sheet quá hẹp, giúp giữ góc nhìn. | `SeatFilter.kt`, `FilterBar.kt`, `SeatMapUiState.kt`, `SeatMapViewModel.kt`, `SeatMapScreen.kt` | Đã kiểm thử | `SeatMapViewModelTest` & `FilterLegendLandscapeInstrumentedTest` trên `Pixel_9` |
| Reset View mượt, không tự xóa lựa chọn/bộ lọc | Nút `Đặt lại góc nhìn` chạy hoạt ảnh mượt về `defaultViewport()` (hủy tức thì khi chạm giữa chừng), chỉ tác động camera | `ViewportController.kt`, `SeatMapScreen.kt` | Đã kiểm thử | `ViewportTransformTest` & `FilterLegendLandscapeInstrumentedTest` (kể cả hủy hoạt ảnh ở mốc `160 ms`) trên `Pixel_9` |
| Expandable Bottom Sheet (thu gọn, mở rộng cuộn được, định vị, xóa mục, đặt vé mẫu) | Material 3 `BottomSheetScaffold` giới hạn chiều cao tối đa ~54–56%, tóm tắt thu gọn + `LazyColumn` mở rộng, định vị thu gọn sheet rồi phóng + vòng nhấn (kể cả `O7`), xóa tức thì (kể cả ghế ngoài bộ lọc), bỏ chọn hết, đặt vé giả lập và hiển thị thẻ vé | `SelectionBottomSheet.kt`, `SeatMapScreen.kt`, `ViewportController.kt` | Đã kiểm thử | `SelectionBottomSheetInstrumentedTest` & `FilterLegendLandscapeInstrumentedTest` trên `Pixel_9` |

## 4. Kiến trúc & Quản lý trạng thái (15%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Tách biệt dữ liệu, hình học, trạng thái và lớp vẽ | Kiến trúc phân tầng `domain/`, `data/`, `geometry/`, `ui/state`, `ui/viewmodel`, `ui/canvas`, `ui/components` | Toàn bộ cây `com.tixbox.app` | Đã kiểm thử | Rà soát phụ thuộc giữa các lớp và unit test độc lập từng tầng |
| Nguồn dữ liệu thống nhất (`StateFlow`) | `SeatMapViewModel` phát `StateFlow<SeatMapUiState>` dùng chung cho Canvas, bộ lọc và Bottom Sheet | `SeatMapViewModel.kt`, `SeatMapUiState.kt`, `SeatFilter.kt` | Đã kiểm thử | Unit test `SeatMapViewModelTest` và kiểm thử tích hợp hai chiều |
| Giữ nguyên danh sách đang chọn khi xoay màn hình | `SeatMapViewModel(SavedStateHandle)` lưu khóa tương thích `Bundle` cho danh sách chọn, danh sách đặt, phản hồi chạm và bộ lọc (làm sạch dữ liệu khi khôi phục); `BottomSheetScaffoldState` giữ trạng thái mở rộng | `SeatMapViewModel.kt`, `SeatMapScreen.kt` | Đã kiểm thử | `SeatMapViewModelTest` (round-trip & dữ liệu bẩn) và `MainActivityStateRestorationInstrumentedTest` (`recreate` + xoay dọc/ngang với ghế chọn, bộ lọc và sheet mở rộng trên `Pixel_9`) |
| Giao diện ổn định ở cả chế độ dọc và ngang | Bố cục thích ứng theo hướng màn hình. Chế độ ngang dùng tiêu đề gọn, thanh lọc riêng và Bottom Sheet có thể cuộn chung khi thiếu chiều cao. Nhãn Canvas co theo khoảng trống khi dùng cỡ chữ lớn. | `SeatMapScreen.kt`, `SeatMapRenderer.kt`, `SeatMapResources.kt`, `SelectionBottomSheet.kt` | Đã kiểm thử | `SeatHitTesterTest` ở cỡ chữ 200%, `MainActivityStateRestorationInstrumentedTest` và kiểm tra trực quan chế độ ngang trên `Pixel_9` |

## 5. Chất lượng mã nguồn & Hồ sơ nộp bài (15%)

| Hạng mục đề thi | Kế hoạch triển khai trong TixBox | Mô-đun / Tệp liên quan | Trạng thái | Phương thức kiểm chứng |
| --- | --- | --- | --- | --- |
| Mã nguồn sạch, KDoc tiếng Việt đầy đủ, kiểm thử đơn vị | Phủ 100% KDoc tiếng Việt (`Tác dụng`, `Đầu vào`, `Đầu ra`) và chạy kiểm thử tự động | Toàn bộ `app/src/main`, `app/src/test`, `app/src/androidTest` | Đã kiểm thử | Audit KDoc đạt 100% (48 tệp / 278 khai báo); 49/49 unit test JVM và 24/24 instrumented test trên `Pixel_9` đạt ở cả chế độ Sáng và Tối của hệ thống |
| Lịch sử Git tối thiểu 5–7 commit có ý nghĩa | Thực hiện từng mốc Phase 1 → Phase 5 theo chủ động của sinh viên | Git repository | Đã thực hiện | `git log`: các commit tách theo từng Phase và nhóm tính năng; kiểm tra lại trước khi nộp |
| Video minh họa 1–5 phút đầy đủ tính năng | Quay luồng đầy đủ trên thiết bị/emulator sau Phase 4 | Kịch bản demo & video ngoài repo | Đã thực hiện | Video 1 phút 52 giây, đủ các chức năng theo mục 5.3, đã tải lên YouTube (đường dẫn trong README) |
| `README.md` và Nhật ký sử dụng AI Agent đầy đủ | Trình bày kiến trúc, công thức tọa độ, hit-testing, hiệu năng, link video, nhật ký AI | `README.md` | Đã thực hiện | Đối chiếu mục 5.4 & 5.5 của đề thi: đủ nội dung, có đường dẫn video và nhật ký AI |
