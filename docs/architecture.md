# Kiến trúc ứng dụng TixBox

## 1. Tổng quan

TixBox là ứng dụng Android chọn ghế rạp chiếu phim xây dựng bằng Kotlin, Jetpack Compose, Material Design 3, Compose `Canvas` và MVVM (`ViewModel` + `StateFlow`) trên dữ liệu giả lập cục bộ.

Ứng dụng áp dụng **Kiến trúc phân tầng (Layered Architecture)** tách biệt 4 mối quan tâm độc lập:

1. **Dữ liệu miền (`domain/model/` & `data/`):** Định nghĩa mô hình ghế bất biến và bộ sinh dữ liệu giả lập xác định (deterministic) gồm 192 đối tượng ghế, không phụ thuộc giao diện hay tọa độ vẽ.
2. **Hình học và bố cục (`geometry/`):** Tính toán trước toàn bộ tọa độ thế giới (world coordinates) cho ghế, lối đi, nhãn hàng, nhãn phân khu và màn chiếu một lần duy nhất từ dữ liệu miền.
3. **Trạng thái ứng dụng (`ui/state/` & `ui/viewmodel/`):** Quản lý nguồn dữ liệu duy nhất (`StateFlow<SeatMapUiState>`) cho toàn màn hình; tách trạng thái lựa chọn phiên làm việc khỏi trạng thái gốc của dữ liệu giả lập.
4. **Trình bày và vẽ (`ui/canvas/`, `ui/screen/`, `ui/theme/`):** Vẽ toàn bộ phòng chiếu trên một `Canvas` duy nhất bằng hàm vẽ thuần tách biệt khỏi logic nghiệp vụ, tái sử dụng tài nguyên đồ họa và văn bản đã đo sẵn.

## 2. Kết quả rà soát ứng dụng tham khảo và ràng buộc học thuật

Trước khi thiết kế TixBox, dự án đã phân tích `references/cineseat/` và đề thi `references/De_thi_giua_ky_CNTN2024.pdf`:

- **Giấy phép kho mã tham khảo:** `references/cineseat/` không chứa tệp `LICENSE` hay điều khoản cấp phép mở (chỉ có thông báo Apache-2.0 tiêu chuẩn trong script Gradle Wrapper). Theo luật bản quyền mặc định (**All Rights Reserved**) và quy định chống sao chép của đề thi, toàn bộ mã nguồn, bố cục, dữ liệu và giao diện TixBox được thiết kế và cài đặt mới hoàn toàn (clean-room).
- **Kỹ thuật kế thừa ở mức nguyên lý:**
  - Dùng một Compose `Canvas` duy nhất, bọc hình học trong `withTransform` và vẽ nhãn chữ bằng `TextLayoutResult` đo sẵn ở tọa độ màn hình để chữ rõ nét ở mọi mức phóng.
  - Tính `Rect` của từng ghế một lần trong lớp hình học; cả lớp vẽ và bộ hit-testing dùng chung tập `Rect` đó để đảm bảo hình vẽ và vùng chạm khớp tuyệt đối.
  - Tách trạng thái `SELECTED` khỏi dữ liệu gốc để khi bỏ chọn luôn khôi phục đúng trạng thái ban đầu.
  - Lưu ý kỹ thuật về cử chỉ: `detectTransformGestures` của Compose truyền `centroid` ở sự kiện trước đó (`useCurrent = false`), nên công thức zoom kết hợp pan phải neo theo `centroid + pan - anchor * newScale` để không cộng đôi độ dịch chuyển. Ngoài ra, việc xếp chồng riêng `detectTapGestures` và `detectTransformGestures` dễ phát sinh tap ảo khi hai ngón chạm dưới ngưỡng `touchSlop` rồi nhấc lần lượt; TixBox sử dụng một `awaitEachGesture` hợp nhất kiểm soát cả lượt `Main` và `Final` để tránh lỗi này.
- **Điểm cải tiến và khác biệt của TixBox:**
  - Bố cục phòng chiếu 192 ghế riêng (`4 | 6 | 4`, 15 hàng `A–O`, hàng đầu `A` vát hai góc 10 ghế, 70 ghế VIP, 14 ghế đôi) có tỷ lệ khung hình world `~0.80`, cân đối hơn cho cả màn hình dọc (kể cả khi có Bottom Sheet) lẫn màn hình ngang.
  - Tách riêng tài nguyên đồ họa (`SeatMapResources`), bộ vẽ thuần (`SeatMapRenderer`) và thành phần `Canvas` (`SeatMapCanvas`) thay vì gộp chung trong một tệp lớn.
  - Sử dụng hệ thống giao diện tối giản **TixBox — Clean Ticket** với ba chế độ `Theo hệ thống`, `Sáng` và `Tối` dùng chung một bảng màu cho Compose và Canvas.

## 3. Tổ chức gói mã nguồn

```text
com.tixbox.app/
├── domain/
│   └── model/
│       ├── SeatCategory.kt         # Phân loại ghế (STANDARD, VIP, COUPLE), giá & sức chứa
│       ├── SeatAvailability.kt     # Trạng thái khả dụng (AVAILABLE, SELECTED, RESERVED, UNAVAILABLE)
│       ├── SeatSection.kt          # Phân khu phòng chiếu (STANDARD_ZONE, VIP_ZONE, COUPLE_ZONE)
│       ├── Seat.kt                 # Mô hình đối tượng ghế bất biến (không chứa tọa độ màn hình)
│       └── ShowtimeInfo.kt         # Thông tin phim, rạp, phòng chiếu, suất chiếu giả lập
├── data/
│   ├── MockHallRepository.kt       # Sinh 192 ghế giả lập xác định (fixed seed) và truy vấn theo ID
│   └── ThemePreferenceStore.kt     # Lưu và đọc chế độ giao diện bằng SharedPreferences
├── geometry/
│   ├── HallGeometry.kt             # Cấu trúc kết quả hình học bất biến (Rect ghế, lối đi, nhãn, màn chiếu)
│   ├── HallLayoutEngine.kt         # Thuật toán bố trí tọa độ world 15 hàng A–O (4 | 6 | 4)
│   ├── ViewportTransform.kt        # ViewportState (world ↔ screen, zoomAndPan) và ViewportBounds (giới hạn pan/zoom)
│   └── SeatHitTester.kt            # Hit-testing trong tọa độ thế giới theo Rect gốc + dung sai 3f
├── ui/
│   ├── canvas/
│   │   ├── SeatMapResources.kt     # Cache TextLayoutResult một dòng (gồm số ghế 1..14), Path, Stroke, PathEffect ngoài vòng vẽ
│   │   ├── SeatMapRenderer.kt      # Hàm vẽ thuần trên DrawScope, drawSeatGraphic dùng chung, làm mờ lọc và co nhãn an toàn 200% fontScale
│   │   ├── SeatMapGestureDetector.kt # Bộ nhận dạng cử chỉ hợp nhất trên 1 awaitEachGesture (Main + Final, hủy hoạt ảnh khi chạm)
│   │   ├── ViewportController.kt   # Trạng thái camera UI, hoạt ảnh định vị focusOn, resetView và vòng nhấn focusPulse
│   │   └── SeatMapCanvas.kt        # Compose Canvas duy nhất hiển thị 192 ghế + Pan/Zoom/Hit-testing cắt theo mép Bottom Sheet, hoạt ảnh ghế hiện dần và nảy khi chọn
│   ├── components/
│   │   ├── TixBoxIcons.kt          # Bộ biểu tượng vector nét mảnh 24 dp nội bộ theo Clean Ticket
│   │   ├── FilterBar.kt            # Thanh chip lọc hạng ghế/trạng thái, dải lọc nổi và thẻ không có kết quả
│   │   ├── LegendPanel.kt          # Bảng chú thích nổi 3 hạng ghế + 4 trạng thái dùng lại SeatSwatchCanvas
│   │   ├── SelectionBottomSheet.kt # Material 3 Bottom Sheet thu gọn/mở rộng, danh sách cuộn, định vị, xóa ghế, đặt vé mẫu
│   │   └── BookingTicketDialog.kt  # Thẻ vé hiển thị sau khi đặt vé thành công
│   ├── format/
│   │   ├── PriceFormatter.kt       # Định dạng tiền tệ tiếng Việt (ví dụ: 75.000 ₫)
│   │   ├── SeatLabels.kt           # Ánh xạ enum miền sang chuỗi tiếng Việt trong strings.xml
│   │   └── BookingTicketFormatter.kt # Sinh mã đặt chỗ và dãy vạch mã vạch trang trí xác định từ danh sách ghế
│   ├── screen/
│   │   └── SeatMapScreen.kt        # Màn hình chính dùng BottomSheetScaffold thích ứng dọc/ngang, đồng bộ Canvas, lọc, chú thích và Sheet
│   ├── state/
│   │   ├── SeatFilter.kt           # Điều kiện lọc bất biến (OR trong nhóm, AND giữa hạng ghế và trạng thái)
│   │   └── SeatMapUiState.kt       # Trạng thái UI bất biến + SeatTapFeedback + BookingConfirmation + lọc
│   ├── theme/
│   │   ├── Color.kt                # Bảng màu Sáng/Tối (TixBoxColorPalette), màu ghế còn trống theo hạng ghế
│   │   ├── ThemeMode.kt            # Chế độ giao diện Theo hệ thống / Sáng / Tối
│   │   ├── Type.kt                 # Hệ thống chữ Roboto phân cấp rõ ràng
│   │   └── Theme.kt                # Material 3 Light/Dark theo bảng màu hiện hành (tắt dynamicColor)
│   └── viewmodel/
│       └── SeatMapViewModel.kt     # ViewModel + SavedStateHandle giữ StateFlow<SeatMapUiState> dùng chung Canvas ↔ Lọc ↔ Sheet
└── MainActivity.kt                 # Khởi tạo TixBoxTheme theo ThemeMode, đồng bộ thanh hệ thống, ViewModel và SeatMapScreen
```

## 4. Luồng dữ liệu và quyền sở hữu trạng thái

```mermaid
flowchart LR
    Repo["MockHallRepository (192 ghế)"] --> VM["SeatMapViewModel"]
    VM -->|"StateFlow<SeatMapUiState>"| Screen["SeatMapScreen"]
    Repo --> Layout["HallLayoutEngine -> HallGeometry"]
    Screen --> Canvas["SeatMapCanvas"]
    Layout --> Canvas
    Canvas -->|"DrawScope + SeatMapResources"| Renderer["SeatMapRenderer"]
```

- **Quyền sở hữu dữ liệu gốc:** `MockHallRepository` sở hữu danh sách 192 `Seat` bất biến, sinh một lần bằng seed cố định. `Seat.baseAvailability` chỉ nhận các giá trị `AVAILABLE`, `RESERVED` hoặc `UNAVAILABLE`.
- **Quyền sở hữu trạng thái ứng dụng:** `SeatMapViewModel` sở hữu `StateFlow<SeatMapUiState>`. Từ Phase 3 trở đi, `selectedSeatIds`, `bookedSeatIds`, `inspectedSeatId` và bộ lọc được lưu trong `SeatMapUiState` và đồng bộ qua `SavedStateHandle` để bền vững khi xoay màn hình hoặc tiến trình bị hệ thống thu hồi. Trạng thái hiển thị hiệu lực của mỗi ghế được suy dẫn theo thứ tự ưu tiên:
  1. Nếu `seat.id` thuộc `selectedSeatIds` → `SELECTED`
  2. Nếu `seat.id` thuộc `bookedSeatIds` → `RESERVED`
  3. Ngược lại → `seat.baseAvailability`
- **Quyền sở hữu trạng thái trình bày (View State):** Các tham số camera (tỷ lệ phóng `scale`, độ dịch chuyển `offset` ở Phase 2), trạng thái mở/thu gọn Bottom Sheet (Phase 3) và trạng thái đóng/mở bảng chú thích (Phase 4) thuộc tầng UI, tách khỏi dữ liệu nghiệp vụ trong `ViewModel`.

## 5. Trách nhiệm lớp vẽ (Canvas Rendering)

- **Hệ tọa độ thế giới (World Coordinates):** Quy ước 1 đơn vị world tương ứng 1 pixel khi `scale = 1.0f`. Không gian phòng chiếu nằm trong `worldBounds = Rect(0f, 0f, 626f, 780f)`.
- **Phép ánh xạ ở Phase 1:** `SeatMapCanvas` tính tỷ lệ vừa khít (`fitScale = min(availableWidth / worldWidth, availableHeight / worldHeight)`) và căn giữa sơ đồ trong vùng hiển thị dọc với lề an toàn.
- **Tách pha vẽ hình học và pha vẽ chữ:**
  1. Hình học (màn chiếu, lối đi, đường phân cách khu, 192 ghế) được vẽ trong một khối `withTransform { translate(offset); scale(scale, pivot = Offset.Zero) }`.
  2. Nhãn chữ (`MÀN CHIẾU`, tên và giá từng phân khu, nhãn hàng `A–O` hai bên) được vẽ sau ở tọa độ màn hình đã biến đổi (`world * scale + offset`) với hệ số thu chữ an toàn khi khung nhìn hẹp, giữ độ sắc nét và tránh chồng lấn.

## 6. Cử chỉ, chuyển đổi tọa độ và Hit-Testing (Phase 2)

- **Chuyển đổi tọa độ hai chiều dùng chung (`ViewportState`):**
  - `worldToScreen(w) = w * scale + offset`
  - `screenToWorld(p) = (p - offset) / scale`
- **Pan có giới hạn biên độc lập hai trục (`ViewportBounds`):** Ràng buộc riêng từng trục X và Y với `edgeMargin = 0f` trực tiếp trên `worldBounds` (vốn đã bao gồm `CANVAS_PADDING = 20f`): `lo = min(v0 - w0 * s, v1 - w1 * s)`, `hi = max(v0 - w0 * s, v1 - w1 * s)`. Khi kích thước sơ đồ nhỏ hơn khung nhìn, sơ đồ nằm trọn bên trong; khi lớn hơn, sơ đồ luôn phủ kín trục đó và không thể bị kéo ra khỏi màn hình.
- **Pinch-to-Zoom quanh tâm hai ngón:** Giới hạn `scale ∈ [0.8 * fitScale, 5.0 * fitScale]`. Với `previousCentroid` (`calculateCentroid(useCurrent = false)`), `panDelta` và `zoomFactor`:
  - `newScale = (scale * zoomFactor).coerceIn(minScale, maxScale)`
  - `anchor = (previousCentroid - offset) / scale`
  - `rawOffset = (previousCentroid + panDelta) - anchor * newScale`
  - Sau đó kẹp độc lập X/Y; nếu một trục chạm biên, `newScale` vẫn cập nhật mượt và trục còn lại giữ nguyên điểm neo.
- **Nhận dạng cử chỉ hợp nhất (`SeatMapGestureDetector`):** Dùng **một `awaitEachGesture` duy nhất** kiểm tra cả lượt `Main` và `Final` để tách bạch hai nhánh: nhánh Pan/Pinch chỉ cập nhật camera, còn nhánh Tap chỉ chuyển tọa độ và gọi `SeatHitTester` khi duy nhất 1 ngón, không vượt `touchSlop` và không bị tiêu thụ (loại bỏ tap ảo khi hai ngón dưới `touchSlop` nhấc theo thứ tự FIFO hoặc LIFO).
- **Hit-testing trong không gian world (`SeatHitTester`):** Dùng chung `ViewportState.visibleWorldRect(canvasWidth, canvasHeight)` và điều kiện `rect.overlaps(visibleWorld)` với lớp vẽ Canvas để loại hoàn toàn các ghế đang khuất ngoài biên khỏi tập ứng viên (trong khi ghế còn hiển thị một phần vẫn nhận chạm hợp lệ). Chuyển điểm chạm sang world qua `ViewportState.screenToWorld` rồi kiểm tra trên `HallGeometry.seatGeometries` với dung sai `SEAT_GAP / 2` (`3f`), ưu tiên bình phương khoảng cách tới biên `Rect` gốc nhỏ nhất (bằng `0` trên toàn bộ bề rộng ghế kể cả hai đầu ghế đôi `62f`), sau đó xét khoảng cách tới tâm.
- **Phản hồi chạm một nguồn (`SeatTapFeedback`) & số ghế khi phóng lớn:** `SeatMapUiState.tapFeedback` (`None` | `EmptySpace` | `SeatHit(seatId)`) đồng bộ đồng thời dòng phản hồi tiếng Việt cố định 1 dòng ở chân trang (đặt mã ghế ở đầu dòng để chiều cao không đổi và camera không bật lại góc nhìn mặc định) và vòng nhấn `#D84315` trên Canvas. Số ghế `1..14` chỉ vẽ trên ghế `AVAILABLE` khi `SEAT_WIDTH * scale >= 24.dp` và `TextLayoutResult` đã đo vừa gọn vùng trống bên trong từng hạng ghế.

## 7. Chọn ghế, Bottom Sheet, Bộ lọc, Chú thích và Chế độ ngang (Phase 3–4)

- **Vùng Canvas khả kiến thống nhất với Bottom Sheet:** Nội dung `BottomSheetScaffold` bỏ qua `innerPadding` đáy để chiều cao sheet thu gọn chỉ được khấu trừ đúng một lần trong `ViewportBounds` (`bottomInsetPx`). Khi sheet trượt hoặc mở rộng, chiều cao phần Canvas nhìn thấy phía trên mép thực tế của sheet (`scaffoldTopInRoot + sheetOffset - canvasTopInRoot`) chỉ được đọc trong pha vẽ (`DrawScope`), pha hit-testing (`onTap`) và pha bố cục lớp phủ (`VisibleCanvasOverlayBox`), giúp camera không bao giờ bị reset trong lúc kéo/mở/đóng sheet và loại hoàn toàn các ghế bị che phía sau sheet khỏi cả hình vẽ lẫn hit-testing. Tap rơi ngoài vùng Canvas còn nhìn thấy giữ nguyên `tapFeedback` và lựa chọn; chỉ tap vào vùng trống bên trong phần còn nhìn thấy mới cập nhật `EmptySpace`. Mọi `down` hợp lệ trên Canvas hủy ngay cả hoạt ảnh camera (`ViewportController.cancelAnimation`) lẫn yêu cầu định vị đang chờ `partialExpand()` (`PendingLocateToken`).
- **Lưu và khôi phục trạng thái (`SavedStateHandle`):** Danh sách chọn (`ArrayList<String>`), tập ghế đã đặt trong phiên (`ArrayList<String>`), loại/mã phản hồi chạm (`String`) và bộ lọc hạng ghế/trạng thái (`ArrayList<String>`) đều lưu dưới kiểu tương thích `Bundle` và được làm sạch khi khôi phục (loại mã lạ, mã trùng, ghế vốn `RESERVED`/`UNAVAILABLE`, phần chồng lấn giữa đã đặt và đang chọn, cũng như tên enum không hợp lệ).
- **Bộ lọc, bảng chú thích và đặt lại góc nhìn:** `SeatFilter` áp dụng `OR` trong từng nhóm và `AND` giữa hạng ghế với trạng thái. Ghế không khớp giảm độ mờ còn `alpha = 0.18f` và chuyển sang chỉ xem thông tin khi chạm trên Canvas (trong khi Bottom Sheet vẫn hiển thị huy hiệu `Ngoài bộ lọc` và cho phép xóa bình thường). `ActiveFilterBanner` và `EmptyFilterCard` nằm trong `VisibleCanvasOverlayBox`; khi chiều cao Canvas phía trên sheet mở rộng quá hẹp cho thẻ nổi (như chế độ ngang hoặc màn hình dọc hẹp ở `fontScale = 2.0`), thông báo 0 kết quả và nút `Xóa bộ lọc` tự chuyển vào `EmptyFilterInlineBar` bên trong cùng khe thanh lọc có chiều cao cố định (đặt cạnh dải chip trên màn hình rộng `>= 600 dp` hoặc thay thế tại chỗ trên màn hình hẹp) để luôn bấm được mà không làm thay đổi kích thước `SeatMapCanvas` hay reset góc nhìn đang phóng. `LegendPanel` tái sử dụng trực tiếp `SeatMapRenderer.drawSeatGraphic`. `ViewportController.resetView()` chỉ điều khiển camera về `defaultViewport()` và hủy tức thì ngay tại `down` nếu người dùng chạm giữa chừng.
- **Thích ứng chế độ ngang và `fontScale = 2.0`:** Ở `ORIENTATION_LANDSCAPE`, màn hình chuyển sang tiêu đề một dòng, `FilterBar` co giãn chiều cao theo `fontScale`, thẻ lọc nổi góc dưới-trái và Bottom Sheet mật độ gọn (tự chuyển sang `LazyColumn` cuộn hợp nhất cho thông báo, danh sách ghế và thanh nút hành động khi chiều cao khả dụng hẹp để vẫn cuộn tới từng ghế và hiển thị đầy đủ nhãn nút trong khi vẫn chừa vùng Canvas tương tác). Lớp vẽ đo nhãn một dòng (`softWrap = false, maxLines = 1`) và tính hệ số thu riêng cho từng nhóm nhãn (nhãn hàng, màn chiếu, tiêu đề phân khu) theo kích thước khe trống thế giới thực tế mà không áp ngưỡng sàn `0.55f`, tránh chồng chữ hoàn toàn ở chế độ ngang với `fontScale = 2.0`.

## 8. Tối ưu hóa hiệu năng

- **Một `Canvas` duy nhất:** Không tạo 192 Composable/View cho từng ghế.
- **Không cấp phát lặp trong `DrawScope`:** `HallGeometry`, `Path` màn chiếu, `Stroke`, `PathEffect`, `CornerRadius` và toàn bộ `TextLayoutResult` (`rememberTextMeasurer`) được khởi tạo một lần ngoài vòng vẽ thông qua `SeatMapResources` và các hằng số dùng chung trong `SeatMapRenderer`.
- **Cô lập pha đọc trạng thái:** `ViewportController.viewport`, `focusPulse` và `visibleHeightProvider` chỉ được đọc trong pha vẽ, pha bố cục lớp phủ và callback cử chỉ, tránh recomposition toàn màn hình khi kéo, phóng, chạy hoạt ảnh hoặc trượt Bottom Sheet.
- **Hoạt ảnh hữu hạn:** Hiệu ứng ghế hiện dần khi mở màn hình, ghế nảy khi được chọn và vòng định vị đều có thời lượng xác định; tiến độ của chúng chỉ được đọc trong pha vẽ nên Canvas chỉ vẽ lại trong lúc hoạt ảnh chạy hoặc khi dữ liệu thay đổi. Chùm sáng màn chiếu dùng ba `Path` tạo sẵn trong `SeatMapResources`.
- **Cắt vùng nhìn (Viewport Culling):** Bộ vẽ kiểm tra `clipRect` theo chiều cao khả kiến phía trên Bottom Sheet và cắt lọc theo `visibleWorldRect` trước khi vẽ từng ghế để bỏ qua các đối tượng nằm ngoài màn hình hoặc bị sheet che khuất.
