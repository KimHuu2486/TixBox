# TixBox

Ứng dụng Android chọn ghế rạp chiếu phim, thực hiện **Đề tài 2 — Sơ đồ phòng chiếu rạp phim** của đề thi giữa kỳ học phần Phát triển phần mềm cho thiết bị di động. Toàn bộ phòng chiếu 192 ghế được vẽ trên một Compose `Canvas` duy nhất, dữ liệu là dữ liệu giả lập cục bộ.

- Video minh họa (1–5 phút): https://youtu.be/kqj4yEi2ZUo

## Tính năng

- **Sơ đồ 192 ghế** gồm 15 hàng `A–O` theo bố cục `4 | 6 | 4`: 108 ghế thường (75.000 ₫), 70 ghế VIP (115.000 ₫) và 14 ghế đôi (210.000 ₫, chiếm hai cột, sức chứa 2 người). Có màn chiếu, hai lối đi dọc, nhãn hàng và nhãn phân khu.
- **Bốn trạng thái ghế:** `Còn trống`, `Đang chọn`, `Đã đặt`, `Không khả dụng`, phân biệt bằng nền, kiểu viền (liền hoặc đứt) và ký hiệu (`✓`, `—`, `×`) thay vì chỉ bằng màu. Ghế còn trống có màu nền và viền riêng theo hạng ghế.
- **Pan, Pinch-to-Zoom và chạm chọn:** kéo một ngón có giới hạn biên, phóng thu hai ngón quanh tâm hai ngón trong khoảng `0,8x–5,0x` tỷ lệ vừa khít, chạm chọn hoặc bỏ chọn ghế chính xác sau khi đã kéo hoặc phóng.
- **Bảng chú thích, bộ lọc, Reset View:** lọc theo hạng ghế và trạng thái (ghế không khớp bị làm mờ, hiển thị điều kiện đang lọc, nút xóa lọc, thông báo khi không có kết quả); Reset View đưa sơ đồ về góc nhìn mặc định bằng hoạt ảnh và không xóa lựa chọn hay bộ lọc.
- **Bottom Sheet thu gọn và mở rộng:** tóm tắt số ghế và tổng tiền, danh sách ghế đang chọn cuộn được, định vị ghế trên sơ đồ, xóa từng ghế, bỏ chọn hết và đặt vé giả lập (hiển thị thẻ vé). Sheet và Canvas đồng bộ hai chiều.
- **Giữ trạng thái khi xoay màn hình**, hoạt động ở cả chế độ dọc và ngang, kể cả cỡ chữ hệ thống 200%.
- **Chế độ giao diện** `Theo hệ thống`, `Sáng`, `Tối` chọn ngay trên thanh tiêu đề và được lưu lại.

## Hướng dẫn chạy

**Yêu cầu môi trường**

- Android Studio hỗ trợ Android Gradle Plugin 9.4.1 và đã cài Android SDK Platform 37.
- Dự án dùng Gradle Wrapper 9.6.0 và yêu cầu JDK 25 cho Gradle daemon. Thiết lập Gradle JDK trong Android Studio hoặc `JAVA_HOME` khi chạy từ terminal. Có thể dùng JBR đi kèm Android Studio nếu đó là phiên bản 25.
- Ứng dụng hỗ trợ từ Android 8.0 (`minSdk 26`). Dự án đã được kiểm thử trên emulator Pixel_9 (Android 16, API 36).

**Chạy bằng Android Studio:** mở thư mục dự án, đợi Gradle đồng bộ rồi chạy cấu hình `app` trên emulator hoặc thiết bị thật.

**Chạy bằng dòng lệnh** (thư mục gốc dự án):

```bash
./gradlew assembleDebug                # biên dịch bản debug
./gradlew installDebug                 # cài lên thiết bị hoặc emulator đang kết nối
./gradlew testDebugUnitTest            # kiểm thử đơn vị (JVM)
./gradlew connectedDebugAndroidTest    # kiểm thử trên thiết bị hoặc emulator đang chạy
```

Lệnh `connectedDebugAndroidTest` gỡ ứng dụng khỏi thiết bị sau khi chạy xong; chạy lại `installDebug` để cài lại.

**Công nghệ:** Kotlin 2.2.10, Jetpack Compose (BOM 2026.02.01), Material 3, Compose `Canvas`, `ViewModel` với `StateFlow`. Dự án không dùng thư viện ngoài nào khác.

## Kiến trúc mã nguồn

Mã nguồn chia thành bốn tầng độc lập: dữ liệu miền, hình học, trạng thái và trình bày.

```text
com.tixbox.app/
├── domain/model/    Seat, SeatCategory, SeatAvailability, SeatSection, ShowtimeInfo
├── data/            MockHallRepository, ThemePreferenceStore
├── geometry/        HallLayoutEngine, HallGeometry, ViewportTransform, SeatHitTester
├── ui/
│   ├── state/       SeatMapUiState, SeatFilter
│   ├── viewmodel/   SeatMapViewModel
│   ├── canvas/      SeatMapCanvas, SeatMapRenderer, SeatMapResources,
│   │                SeatMapGestureDetector, ViewportController
│   ├── components/  FilterBar, LegendPanel, SelectionBottomSheet, BookingTicketDialog, TixBoxIcons
│   ├── format/      PriceFormatter, SeatLabels, BookingTicketFormatter
│   ├── screen/      SeatMapScreen
│   └── theme/       Color, Theme, ThemeMode, Type
└── MainActivity.kt
```

- **Dữ liệu miền** không chứa tọa độ hay logic vẽ.
- **Hình học** tính toàn bộ tọa độ thế giới một lần từ dữ liệu miền.
- **Trạng thái** nằm trong `SeatMapViewModel`, phát ra `StateFlow<SeatMapUiState>` dùng chung cho Canvas, bộ lọc và Bottom Sheet.
- **Trình bày** là hàm vẽ thuần `SeatMapRenderer` trên `DrawScope`, tách khỏi logic nghiệp vụ.

Chi tiết từng tầng nằm trong [docs/architecture.md](docs/architecture.md); hệ thống thiết kế (màu, chữ, hình dạng ghế) nằm trong [docs/design-system.md](docs/design-system.md).

## Cách tổ chức dữ liệu

- `Seat` là đối tượng bất biến gồm mã ghế (ví dụ `E2`), nhãn hàng, số ghế, chỉ số cột, hạng ghế, phân khu, trạng thái gốc, đơn giá và lý do không khả dụng (nếu có). Trạng thái gốc chỉ nhận `AVAILABLE`, `RESERVED` hoặc `UNAVAILABLE`.
- `MockHallRepository` sinh 192 ghế một cách xác định (seed cố định), nên mọi lần chạy cho cùng một sơ đồ.
- `HallLayoutEngine` tính `HallGeometry` một lần: `Rect` của từng ghế, lối đi, nhãn hàng, nhãn phân khu và màn chiếu trong hệ tọa độ thế giới (`worldBounds` rộng 626, cao 780). Lớp vẽ và bộ hit-testing dùng chung tập `Rect` này nên hình vẽ và vùng chạm luôn khớp nhau.
- Trạng thái hiển thị của mỗi ghế được suy ra theo thứ tự ưu tiên: thuộc `selectedSeatIds` thì là `SELECTED`; thuộc `bookedSeatIds` thì là `RESERVED`; còn lại lấy trạng thái gốc. Nhờ vậy dữ liệu gốc không bị sửa và bỏ chọn luôn trả ghế về đúng trạng thái trước đó.

## Công thức chuyển đổi tọa độ

`ViewportState` giữ tỷ lệ phóng `scale` và độ dịch `offset`, dùng chung cho lớp vẽ, vẽ nhãn chữ và hit-testing:

```text
worldToScreen(w) = w * scale + offset
screenToWorld(p) = (p - offset) / scale
fitScale         = min(viewportWidth / worldWidth, viewportHeight / worldHeight)
```

**Pinch-to-Zoom quanh tâm hai ngón.** Với `previousCentroid` (tâm hai ngón ở sự kiện trước), `panDelta` và `zoomFactor`:

```text
newScale  = clamp(scale * zoomFactor, 0.8 * fitScale, 5.0 * fitScale)
anchor    = (previousCentroid - offset) / scale
rawOffset = (previousCentroid + panDelta) - anchor * newScale
```

Trước khi kẹp biên, điểm thế giới `anchor` được ánh xạ đến tâm hai ngón ở sự kiện hiện tại (`previousCentroid + panDelta`). Khi chỉ pinch tại chỗ, tâm này giữ nguyên. Nếu offset chạm giới hạn, điểm neo có thể lệch trên trục bị kẹp.

**Giới hạn Pan.** Offset được kẹp độc lập trên từng trục. Với `v0`, `v1` là hai biên vùng nhìn, `w0`, `w1` là hai biên thế giới trên trục đó và `s` là tỷ lệ phóng:

```text
lo = min(v0 - w0 * s, v1 - w1 * s)
hi = max(v0 - w0 * s, v1 - w1 * s)
offset ∈ [lo, hi]
```

Khi sơ đồ nhỏ hơn vùng nhìn, sơ đồ nằm trọn bên trong; khi lớn hơn, sơ đồ luôn phủ kín trục đó nên không thể bị kéo ra khỏi màn hình.

## Phương pháp hit-testing

1. Bộ nhận dạng cử chỉ dùng một `awaitEachGesture` duy nhất kiểm tra cả lượt `Main` và `Final`: nhánh Pan/Pinch chỉ cập nhật camera, nhánh chạm chỉ chạy khi có đúng một ngón, không vượt `touchSlop` và sự kiện chưa bị thành phần cha tiêu thụ. Cách này loại bỏ chạm ảo khi hai ngón dưới `touchSlop` nhấc lên lần lượt.
2. Điểm chạm trên màn hình được đổi sang tọa độ thế giới bằng `screenToWorld`.
3. `SeatHitTester` duyệt `HallGeometry.seatGeometries`, chỉ xét ghế có `Rect` giao với vùng thế giới đang nhìn thấy (cùng điều kiện `rect.overlaps(visibleWorld)` mà lớp vẽ dùng) và chấp nhận dung sai `3f` đơn vị thế giới quanh `Rect` gốc.
4. Nếu nhiều ghế cùng thỏa, chọn ghế có khoảng cách tới biên `Rect` nhỏ nhất, hòa thì chọn ghế có tâm gần điểm chạm nhất.

Do hit-testing chạy trong không gian thế giới bằng đúng phép biến đổi đang dùng để vẽ, kết quả vẫn chính xác sau khi Pan, Zoom và khi chạm sát biên ghế. Ghế bị khuất hoàn toàn ngoài biên hoặc dưới Bottom Sheet không nhận chạm.

## Quản lý trạng thái

- `SeatMapViewModel` sở hữu `StateFlow<SeatMapUiState>` gồm danh sách ghế, `selectedSeatIds`, `bookedSeatIds`, phản hồi chạm và bộ lọc. Canvas, bộ lọc và Bottom Sheet cùng đọc nguồn này nên chọn, bỏ chọn, xóa hoặc đặt vé ở nơi nào cũng cập nhật ngay nơi còn lại.
- Trạng thái trên được lưu qua `SavedStateHandle` bằng kiểu tương thích `Bundle` và được làm sạch khi khôi phục (loại mã ghế lạ, trùng, ghế vốn đã đặt hoặc không khả dụng), nên xoay màn hình không làm mất danh sách chọn và bộ lọc.
- Camera (`scale`, `offset`) do `ViewportController` quản lý ở tầng giao diện, tách khỏi dữ liệu nghiệp vụ. Chiều cao phần Canvas nhìn thấy phía trên Bottom Sheet chỉ được đọc trong pha vẽ và callback cử chỉ, nên kéo hay mở sheet không làm camera bị đặt lại.
- Chế độ giao diện (`Theo hệ thống`, `Sáng`, `Tối`) lưu bằng `SharedPreferences` qua `ThemePreferenceStore`.

## Tối ưu hiệu năng

- Chỉ một `Canvas` cho cả 192 ghế; không tạo View hay Composable riêng cho từng ghế.
- `SeatMapScreen` tạo và lưu `HallGeometry` theo danh sách ghế. `SeatMapCanvas` lưu `SeatMapResources` để tái sử dụng `Path`, `Stroke`, `PathEffect`, `CornerRadius` và các `TextLayoutResult` (gồm số ghế `1..14`) giữa các lần vẽ.
- Vòng vẽ cắt theo vùng nhìn thấy (`clipRect` và `visibleWorldRect`) và bỏ qua ghế nằm ngoài màn hình hoặc bị Bottom Sheet che.
- Trạng thái camera, vòng nhấn định vị, tiến độ hoạt ảnh và chiều cao vùng nhìn thấy chỉ được đọc trong pha vẽ hoặc callback cử chỉ, tránh recomposition toàn màn hình khi kéo, phóng hay trượt sheet.
- Số liệu đo bằng `dumpsys gfxinfo` trên emulator Pixel_9 (API 36) khi phóng, thu và kéo liên tục (2.569 khung hình): 1,83% khung hình trễ hạn; thời gian khung hình ở phân vị 50%, 90%, 95%, 99% lần lượt là 16, 16, 22 và 27 ms. Đây là số đo trên máy ảo nên chỉ mang tính tham khảo.
- Mọi hoạt ảnh (ghế hiện dần khi mở màn hình, ghế nảy khi chọn, vòng định vị, Reset View) đều hữu hạn; không có hoạt ảnh lặp vô hạn, nên Canvas chỉ vẽ lại khi dữ liệu thay đổi hoặc trong thời gian hoạt ảnh đang chạy.

## Kiểm thử

- **49 kiểm thử đơn vị (JVM):** dữ liệu giả lập, bố cục hình học, chuyển đổi tọa độ, hit-testing (ma trận 2.880 phép thử trên 192 ghế ở 5 góc nhìn), `SeatMapViewModel` (chọn, lọc, đặt vé, khôi phục trạng thái), bộ sinh mã vé và bảng màu (độ tương phản).
- **24 kiểm thử trên emulator** (`androidTest`): cử chỉ Pan/Zoom và hit-testing đối chiếu bằng ảnh chụp thực tế, Bottom Sheet, bộ lọc, chú thích, Reset View, bố cục ngang với cỡ chữ 200%, khôi phục trạng thái sau `recreate()` và qua `Bundle`, chế độ Sáng/Tối.

Cả hai nhóm đều đạt, nhóm kiểm thử trên emulator đạt ở cả chế độ Sáng và Tối của hệ thống. Bảng đối chiếu từng yêu cầu của đề với mã nguồn và cách kiểm chứng nằm trong [docs/requirements-checklist.md](docs/requirements-checklist.md).

## Nhật ký sử dụng AI Agent

| AI Agent | Nhiệm vụ được giao | Phần mã AI tác động | Lỗi, hạn chế | Cách kiểm tra, điều chỉnh |
| --- | --- | --- | --- | --- |
| Antigravity | Phân tích yêu cầu đề thi, rà soát giấy phép dự án tham khảo và lập tài liệu kiến trúc phân tầng, hệ thống giao diện Clean Ticket, kế hoạch triển khai và bảng đối chiếu yêu cầu (Phase 1A). | `docs/architecture.md`, `docs/design-system.md`, `docs/implementation-plan.md`, `docs/requirements-checklist.md` | Cần đối chiếu chặt chẽ để không sao chép cấu trúc mã, bố cục hay màu sắc của dự án tham khảo không có tệp `LICENSE`, đồng thời giữ bảng 4 màu cố định ở Light Theme. | Đọc đối chiếu trực tiếp từng tiêu chí trong `references/De_thi_giua_ky_CNTN2024.pdf`, chốt kiến trúc clean-room 4 tầng (`domain/data`, `geometry`, `ui/state + viewmodel`, `ui/canvas + screen`) và bố cục riêng 192 ghế (`4 \| 6 \| 4`, 15 hàng `A–O`). |
| Antigravity | Cài đặt nền tảng phòng chiếu 192 ghế trên một Compose `Canvas`, dữ liệu giả lập xác định, bộ tính hình học thế giới, bộ vẽ thuần, bảng màu Clean Ticket và bộ kiểm thử đơn vị ban đầu (Phase 1B). | `app/src/main/java/com/tixbox/app/domain/model/*`, `data/MockHallRepository.kt`, `geometry/HallGeometry.kt`, `geometry/HallLayoutEngine.kt`, `ui/canvas/SeatMapResources.kt`, `ui/canvas/SeatMapRenderer.kt`, `ui/canvas/SeatMapCanvas.kt`, `ui/theme/*`, `ui/viewmodel/SeatMapViewModel.kt`, `app/src/test/...` | Bản dựng ban đầu chỉ mới kiểm chứng bằng unit test JVM và build debug, chưa kiểm tra tương tác cảm ứng và hiển thị trực quan trên emulator. | Kiểm tra không cấp phát nặng trong `DrawScope` (cache `TextLayoutResult`, `Path`, `Stroke`, `PathEffect` trong `SeatMapResources`), chạy unit test xác nhận đúng 192 ghế (108 Thường, 70 VIP, 14 Đôi, không chồng lấn) và chuyển bước xác minh trực quan sang emulator `Pixel_9` từ Phase 2. |
| Antigravity (triển khai), Codex (review đặc tả & mã nguồn) | Thiết kế và triển khai Pan giới hạn biên độc lập hai trục, Pinch-to-Zoom quanh tâm hai ngón (`0,8x–5,0x`), chuyển đổi `world ↔ screen` dùng chung, hit-testing và bộ cử chỉ hợp nhất trên 1 `awaitEachGesture` (Phase 2). | `geometry/ViewportTransform.kt`, `geometry/SeatHitTester.kt`, `ui/canvas/SeatMapGestureDetector.kt`, `ui/canvas/ViewportController.kt`, `ui/canvas/SeatMapCanvas.kt`, `ui/canvas/SeatMapRenderer.kt`, `ui/screen/SeatMapScreen.kt`, `app/src/test/...`, `app/src/androidTest/java/com/tixbox/app/ui/canvas/CanvasGestureInstrumentedTest.kt` | Review phát hiện 3 vấn đề: (1) hit-testing chưa dùng chung điều kiện giao vùng nhìn với renderer nên vẫn bắt nhầm ghế đã khuất hoàn toàn ngoài biên (ca ghế `E6` ngoài biên trái); (2) bằng chứng đọc đúng mã ghế sau Pan/Zoom chưa đối chiếu trực tiếp từ ảnh trước/sau trên màn hình; (3) ca kiểm thử sự kiện bị consume gộp chung lượt `Initial` và `Final`. | Đồng bộ `ViewportState.visibleWorldRect` và điều kiện `rect.overlaps(visibleWorld)` giữa `SeatMapRenderer` và `SeatHitTester` để loại ghế khuất hoàn toàn nhưng giữ ghế lộ một phần; thêm kiểm thử hồi quy ca `E6` và ma trận 2.880 phép thử hit-testing; tách riêng fixture kiểm thử consume lượt `Initial` và `Final`; chụp ảnh trước/sau trên `Pixel_9` xác nhận đúng mã ghế và vòng nhấn. |
| Antigravity (triển khai), Codex (review đặc tả & mã nguồn) | Triển khai chọn/bỏ chọn suy dẫn `SELECTED` từ `selectedSeatIds`, tính tổng tiền (ghế đôi 1 đơn giá), đặt vé giả lập, Material 3 `BottomSheetScaffold` đồng bộ hai chiều, định vị ghế và lưu/khôi phục trạng thái bằng `SavedStateHandle` (Phase 3). | `ui/state/SeatMapUiState.kt`, `ui/viewmodel/SeatMapViewModel.kt`, `ui/components/SelectionBottomSheet.kt`, `ui/canvas/SeatMapCanvas.kt`, `ui/canvas/ViewportController.kt`, `ui/screen/SeatMapScreen.kt`, `app/src/test/java/com/tixbox/app/ui/viewmodel/SeatMapViewModelTest.kt`, `app/src/androidTest/java/com/tixbox/app/ui/screen/SelectionBottomSheetInstrumentedTest.kt`, `MainActivityStateRestorationInstrumentedTest.kt` | Review phát hiện: (1) chạm `down` trên Canvas chưa hủy yêu cầu `locateSeat` đang chờ `partialExpand()` và bài test chưa xác nhận camera dừng hẳn trước `up`; (2) tap rơi ngoài vùng Canvas nhìn thấy ghi đè `tapFeedback` sang `EmptySpace`; (3) chỉ kiểm tra `recreate()` (giữ nguyên `ViewModelStore`) chưa chứng minh khôi phục từ `Bundle`/`Parcel`; (4) bản vá Phase 3 ban đầu bị lẫn mã Phase 4. | Thêm `PendingLocateToken` + `onInteractionStart` tại `down` để hủy cả hoạt ảnh lẫn yêu cầu định vị đang chờ; giữ nguyên `tapFeedback` và lựa chọn khi tap ngoài vùng nhìn thấy; bổ sung kiểm thử round-trip qua Android `SavedStateRegistry` → `Bundle` → `Parcel` → owner/ViewModel mới; dựng snapshot Phase 3 thuần và kiểm chứng đạt `37/37` unit test, `16/16` instrumentation test trên `Pixel_9`. |
| Antigravity (triển khai), Codex (review đặc tả & mã nguồn) | Triển khai bộ lọc `SeatFilter` (OR trong nhóm, AND giữa hạng ghế và trạng thái), làm mờ ghế ngoài lọc (`alpha = 0.18f`, chỉ xem trên Canvas nhưng vẫn xóa được từ Bottom Sheet), bảng chú thích `LegendPanel` dùng lại hàm vẽ ghế, nút `Reset View`, bố cục ngang (`ORIENTATION_LANDSCAPE`) và co nhãn ở `fontScale = 2.0` (Phase 4). | `ui/state/SeatFilter.kt`, `ui/components/FilterBar.kt`, `ui/components/LegendPanel.kt`, `ui/components/TixBoxIcons.kt`, `ui/canvas/SeatMapRenderer.kt`, `ui/canvas/SeatMapResources.kt`, `ui/canvas/ViewportController.kt`, `ui/screen/SeatMapScreen.kt`, `ui/viewmodel/SeatMapViewModel.kt`, `app/src/androidTest/java/com/tixbox/app/ui/screen/FilterLegendLandscapeInstrumentedTest.kt` | Ở độ phóng chữ `fontScale = 2.0` và màn hình ngang, nhãn hàng/phân khu dễ chồng nếu giữ ngưỡng co sàn `0.55f`, và thẻ lọc rỗng nổi `EmptyFilterCard` bị cắt khi Bottom Sheet mở rộng trên màn hình thấp. | Đo nhãn một dòng (`softWrap = false, maxLines = 1`) và bỏ ngưỡng sàn `0.55f` để co theo đúng khe trống thế giới; chuyển tiêu đề ngang thành một dòng gọn; bổ sung `VisibleCanvasOverlayBox` bám mép trên thực tế của sheet và unit/instrumented test cho `Reset View`, `Legend`, bộ lọc và chế độ ngang. |
| Antigravity (khắc phục), Codex (tái hiện lỗi & review) | Hậu kiểm và xử lý các lỗi bố cục đa cấu hình ở `fontScale = 2.0`: chế độ ngang mở rộng Bottom Sheet kèm bộ lọc `0` kết quả và màn hình dọc hẹp (`1080 × 1500`) bị mất mức zoom khi lọc về `0` kết quả. | `ui/components/FilterBar.kt`, `ui/components/SelectionBottomSheet.kt`, `ui/screen/SeatMapScreen.kt`, `docs/architecture.md`, `app/src/androidTest/java/com/tixbox/app/ui/screen/FilterLegendLandscapeInstrumentedTest.kt` | Tái hiện thực tế chỉ ra: (1) ở ngang `fontScale = 2.0` khi mở rộng sheet và lọc `0` kết quả, thẻ nổi bị chật và danh sách sheet/nút hành động bị ép chiều cao; (2) trên màn hình dọc hẹp `1080 × 1500` ở `fontScale = 2.0`, `EmptyFilterInlineBar` chèn thêm hàng mới làm co `SeatMapCanvas`, kích hoạt `ViewportController.updateBounds()` và làm mất góc nhìn đang phóng vào ghế `E2`. | Thêm `EmptyFilterInlineBar` đặt trong khe thanh lọc cố định chiều cao `filterBarSlotHeight` (cạnh chip trên màn hình `>= 600 dp`, thay thế tại chỗ trên màn hình `< 600 dp`) giúp kích thước Canvas thay đổi `0 px` khi bật/xóa lọc mà vẫn giữ reset camera khi xoay màn hình; bật `LazyColumn` cuộn hợp nhất trong sheet khi chiều cao hẹp; kiểm chứng đạt `41/41` unit test, `21/21` instrumentation test, kiểm tra KDoc 100% (`40` tệp / `234` khai báo) và đối chiếu ảnh chụp thực tế trên `Pixel_9`. |
| Antigravity (triển khai), Claude Code (review) | Đổi thông tin suất chiếu, dọn chuỗi hiển thị, thêm chế độ giao diện `Theo hệ thống` / `Sáng` / `Tối` lưu bằng `SharedPreferences`, bảng màu dùng chung cho Compose và Canvas, đồng bộ biểu tượng thanh hệ thống theo chế độ thực tế của ứng dụng (vòng hoàn thiện giao diện). | `ui/theme/Color.kt`, `ui/theme/Theme.kt`, `ui/theme/ThemeMode.kt`, `data/ThemePreferenceStore.kt`, `MainActivity.kt`, `res/values-night/themes.xml`, `ui/screen/SeatMapScreen.kt`, `ui/canvas/SeatMapRenderer.kt`, `ui/components/*`, `app/src/test/java/com/tixbox/app/ui/theme/ThemeModeTest.kt`, `ThemeModeInstrumentedTest.kt`, `MainActivityThemePersistenceInstrumentedTest.kt` | Review phát hiện: (1) hai test so khớp màu pixel vẫn dùng theme mặc định theo hệ thống nên kết quả phụ thuộc chế độ tối của thiết bị; (2) `enableEdgeToEdge` và màu nền cửa sổ chỉ được áp sau lần compose đầu nên khung hình đầu có thể sai biểu tượng thanh hệ thống khi theme của ứng dụng ngược với Android; (3) khung khởi động do hệ điều hành vẽ trước `onCreate` vẫn theo chế độ của hệ thống, không sửa được từ mã ứng dụng. | Ép `darkTheme = false` cho các test pixel; tách hàm `applySystemAppearance` và gọi trong `onCreate` trước `setContent`; chạy toàn bộ test ở cả `night yes` lẫn `night no` và kiểm tay hai tổ hợp ngược theme (Android tối với ứng dụng sáng và ngược lại) trên `Pixel_9`. |
| Claude Code | Làm gọn tiêu đề và thanh lọc ở chế độ dọc, chuyển nút `Chú thích` và `Đặt lại góc nhìn` vào hàng thanh lọc, vùng chạm `48 dp`, màu nền và viền riêng theo hạng ghế còn trống, chùm sáng màn chiếu, hiệu ứng ghế hiện dần và nảy khi chọn, đếm số tổng tiền, phản hồi rung, thẻ vé sau khi đặt (mã đặt chỗ và mã vạch trang trí). | `ui/screen/SeatMapScreen.kt`, `ui/canvas/SeatMapRenderer.kt`, `ui/canvas/SeatMapResources.kt`, `ui/canvas/SeatMapCanvas.kt`, `ui/theme/Color.kt`, `ui/components/SelectionBottomSheet.kt`, `ui/components/BookingTicketDialog.kt`, `ui/format/BookingTicketFormatter.kt`, `res/values/strings.xml`, `docs/design-system.md`, các test `BookingTicketFormatterTest`, `ThemeModeTest`, `CanvasGestureInstrumentedTest`, `SelectionBottomSheetInstrumentedTest`, `FilterLegendLandscapeInstrumentedTest` | Bộ dò pixel trong test tìm ghế trống theo "viền đen, ruột trắng" nên hỏng khi ghế đổi màu theo hạng; thu hẹp hàng chip khiến chip `Ghế VIP` không còn được compose và một test lọc thất bại ở lần chạy đầu; emulator đang ở `font_scale = 2.0` do các lần chạy test trước nên chữ lớn bất thường; chưa đo thời gian khung hình bằng công cụ profiling. | Viết lại bộ dò pixel theo màu viền và ruột của từng hạng ghế; cuộn thanh lọc tới chip trước khi bấm; đặt `font_scale` về `1.0`; chạy 49 unit test và 24 instrumentation test ở cả chế độ Sáng và Tối; chụp ảnh thực tế trên `Pixel_9` để kiểm tra chế độ Sáng/Tối, hiệu ứng vào cảnh và thẻ vé; thêm unit test cho bộ sinh mã vé; kiểm tra KDoc 100% (`48` tệp / `278` khai báo). |
| Claude Code | Cập nhật bảng đối chiếu yêu cầu, tài liệu kiến trúc và viết `README.md` theo mục 5.4 và 5.5 của đề thi. | `README.md`, `docs/requirements-checklist.md`, `docs/architecture.md` | Đường dẫn video lấy từ trang tải lên của YouTube, cần kiểm tra video đã ở chế độ truy cập được. | Đối chiếu từng mục với mã nguồn (công thức trong `ViewportTransform.kt`, thuật toán trong `SeatHitTester.kt`), với kết quả các lệnh kiểm thử đã chạy và với mục 5.4, 5.5 của đề. |
| Claude Code | Quay và dựng video minh họa (không lời, có nhạc nền tổng hợp bằng mã) và đo thời gian khung hình khi phóng, thu, kéo. | Không có mã trong ứng dụng: bộ lái cử chỉ tạm trong `androidTest` đã xóa trước khi commit; video và clip thô nằm ngoài kho mã. | `adb input` không giả lập được hai ngón nên cảnh Pinch phải dùng bộ lái `UiAutomation` tạm; `screenrecord` chỉ ghi khung hình khi màn hình đổi nên clip tĩnh bị ngắn và phải điền lại khung hình; lần dựng đầu căn lệch logo; số liệu hiệu năng chỉ đo trên emulator. | Xem ảnh khung hình từng phân đoạn, kiểm tra `ffprobe` và khung hình đen, đo vị trí chữ trên khung hình thật (tâm `960 px`) và độ lớn nhạc (`−16,8 LUFS`); đo hiệu năng bằng `dumpsys gfxinfo` trên 2.569 khung hình. |
