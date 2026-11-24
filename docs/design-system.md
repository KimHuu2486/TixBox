# Hệ thống thiết kế TixBox — Clean Ticket

## 1. Triết lý thiết kế

**TixBox — Clean Ticket** hướng tới giao diện đặt vé thương mại hiện đại, tối giản, dễ đọc và thống nhất trên cả chế độ **Sáng** lẫn chế độ **Tối**:

- **Khoảng thoáng rõ ràng:** Chia tách thông tin bằng khoảng cách, đường kẻ mảnh và phân cấp chữ thay vì khung màu nặng nề.
- **Phân cấp trực diện:** Thông tin quan trọng (tên phim, rạp và phòng chiếu, vị trí màn chiếu, phân khu ghế, ghế đang chọn) nổi bật tự nhiên bằng độ đậm chữ, hình học, màu theo hạng ghế cho ghế còn trống và một điểm nhấn cam duy nhất cho thao tác và ghế đang chọn.
- **Kiểm soát chặt yếu tố trang trí:** Không dùng gradient, không dùng màu neon, không dùng hiệu ứng kính mờ (glassmorphism) và hạn chế bóng đổ.

## 2. Bảng màu theo chủ đề (`TixBoxColorPalette`)

Ứng dụng tắt hoàn toàn `dynamicColor` (Material You) để màu hệ thống không ghi đè nhận diện thiết kế, đồng thời cung cấp menu **Giao diện** ngay trên thanh tiêu đề gồm ba tùy chọn: **Theo hệ thống** (mặc định), **Sáng** và **Tối** (lưu bằng `SharedPreferences.apply()`).

Toàn bộ giao diện Compose, `Canvas` 192 ghế, mẫu ghế trong bảng chú thích và Bottom Sheet, nút hành động và `Snackbar` dùng chung một bảng màu `TixBoxColorPalette` (`app/src/main/java/com/tixbox/app/ui/theme/Color.kt`) phân phối qua `TixBoxTheme.colors`. Biểu tượng thanh trạng thái và thanh điều hướng hệ thống luôn đồng bộ theo chế độ Sáng/Tối thực tế của ứng dụng, kể cả khi khác cài đặt hiện hành của Android.

### 2.1. Chế độ Sáng (`LightTixBoxColors` — Clean Ticket)

| Vai trò | Mã màu | Token | Cách sử dụng |
| --- | --- | --- | --- |
| Nền chính & bề mặt | `#FFFFFF` | `surface`, `surfaceElevated` | Nền màn hình, nền Canvas, Bottom Sheet, thẻ nổi |
| Chữ & đường viền chính | `#171717` | `ink` | Văn bản chính, số ghế, đường màn chiếu, chip lọc đang bật, nền Snackbar |
| Chữ trên bề mặt đảo màu | `#FFFFFF` | `onInk` | Chữ trên chip lọc đang bật, nút `Xóa bộ lọc` trong thẻ nổi, nội dung Snackbar |
| Viền phụ & nền trung tính | `#E5E7EB` | `neutral` | Đường phân cách, viền thẻ, nền ghế đã đặt và không khả dụng, dải màn chiếu |
| Màu nhấn chính & đang chọn | `#D84315` | `accent` | Ghế đang chọn (`SELECTED`), vòng nhấn, nút `Đặt vé`, tổng tiền và nút `Xóa bộ lọc` |
| Chữ & ký hiệu trên nền cam | `#FFFFFF` | `onAccent` | Dấu tích (`✓`) và chi tiết tựa trên ghế đang chọn, chữ nút `Đặt vé` |
| Ghế thường còn trống | Nền `#D6E6FF` / viền `#1D4ED8` | `standardSeat` | Ruột, viền và chi tiết tựa của ghế thường còn trống |
| Ghế VIP còn trống | Nền `#E4D9FF` / viền `#6D28D9` | `vipSeat` | Ruột, viền và chi tiết tựa của ghế VIP còn trống |
| Ghế đôi còn trống | Nền `#CDF3E4` / viền `#047857` | `coupleSeat` | Ruột, viền và chi tiết đệm của ghế đôi còn trống |

### 2.2. Chế độ Tối (`DarkTixBoxColors`)

| Vai trò | Mã màu | Token | Cách sử dụng |
| --- | --- | --- | --- |
| Nền chính | `#121212` | `surface` | Nền màn hình, nền Canvas |
| Bề mặt nổi | `#1C1C1F` | `surfaceElevated` | Bottom Sheet, menu chọn giao diện, bảng chú thích, thẻ lọc nổi, cụm nút nổi |
| Chữ & đường viền chính | `#F3F4F6` | `ink` | Văn bản chính, số ghế, đường màn chiếu, chip lọc đang bật, nền Snackbar |
| Chữ trên bề mặt đảo màu | `#121212` | `onInk` | Chữ trên chip lọc đang bật, nút trong thẻ nổi và nội dung Snackbar |
| Viền phụ & nền trung tính | `#27272B` | `neutral` | Đường phân cách, viền thẻ, nền ghế đã đặt và không khả dụng, dải màn chiếu |
| Màu nhấn cam | `#F26430` | `accent` | Ghế đang chọn (`SELECTED`), vòng nhấn, nút `Đặt vé`, tổng tiền và nút `Xóa bộ lọc` (tương phản ~5,9:1 trên `#121212`) |
| Chữ & ký hiệu trên nền cam | `#121212` | `onAccent` | Chữ nút `Đặt vé`, dấu tích (`✓`) và chi tiết tựa trên ghế đang chọn (tương phản ~5,9:1 trên `#F26430`) |
| Ghế thường còn trống | Nền `#1F3F7A` / viền `#7FB0FF` | `standardSeat` | Ruột, viền và chi tiết tựa của ghế thường còn trống |
| Ghế VIP còn trống | Nền `#3F2B78` / viền `#B9A0FF` | `vipSeat` | Ruột, viền và chi tiết tựa của ghế VIP còn trống |
| Ghế đôi còn trống | Nền `#0E5744` / viền `#4FD6A8` | `coupleSeat` | Ruột, viền và chi tiết đệm của ghế đôi còn trống |

### 2.3. Quy tắc kiểm soát tương phản và sắc độ phụ

- Màu theo hạng ghế chỉ dùng cho ghế còn trống và không dùng sắc cam, để không nhầm với ghế đang chọn. Viền của mỗi hạng đạt tương phản tối thiểu `3:1` với nền màn hình và với ruột ghế (kiểm bằng `ThemeModeTest`).
- Chữ phụ và ký hiệu trạng thái suy dẫn từ màu `ink` của từng chế độ để duy trì chuẩn đọc trên cả nền sáng lẫn nền tối:
  - Chữ phụ (`secondaryInk`): `ink` ở alpha `0.64f` (Sáng, tương phản ~`5.5:1`) và `0.68f` (Tối, tương phản ~`7.6:1`).
  - Lối đi dọc (`aisleFill`): `neutral` ở alpha `0.55f` (Sáng) và `0.60f` (Tối).
  - Ghế đã đặt và không khả dụng giữ phân biệt rõ qua nền `neutral`, kiểu viền liền/đứt và ký hiệu (`—`, `×`).

## 3. Hệ thống chữ (Typography)

Sử dụng phông chữ hệ thống Android mặc định (`FontFamily.Default` / Roboto), căn lề gọn và dễ quét nhanh trên màn hình nhỏ:

| Vai trò | Kiểu Material 3 | Kích thước | Độ đậm | Ghi chú |
| --- | --- | --- | --- | --- |
| Tiêu đề phim | `titleMedium` | `16 sp` | `SemiBold` | Một dòng ở cỡ chữ thường, cho phép xuống tối đa 2 dòng khi cỡ chữ hệ thống 200% |
| Tiêu đề khối / Sheet | `titleMedium` | `16 sp` | `SemiBold` | Tên phim ở chế độ ngang, tổng tiền trong chân sheet |
| Nội dung chính | `bodyMedium` | `14 sp` | `Normal` | Mô tả ghế, mục chọn trong menu giao diện |
| Siêu dữ liệu / Phụ đề | `bodySmall` | `12 sp` | `Normal` | Tên rạp, phòng chiếu, định dạng chiếu và khung giờ |
| Nhãn phân khu Canvas | `labelMedium` | `11 sp` | `SemiBold` | Kèm đơn giá VND (`75.000 ₫`, `115.000 ₫`, `210.000 ₫`) |
| Nhãn hàng Canvas | `labelSmall` | `11 sp` | `SemiBold` | Chữ cái `A` đến `O` hai bên sơ đồ |

## 4. Khoảng cách và bo góc

- **Lưới khoảng cách:** Chuẩn hóa theo bội số `4 dp` và `8 dp`:
  - Lề ngang màn hình: `16 dp`
  - Khoảng cách giữa các phần tử liên quan: `4 dp` hoặc `8 dp`
  - Khoảng cách giữa các khối chức năng: `12 dp` hoặc `16 dp`
- **Bo góc vừa phải:**
  - Ghế đơn trên Canvas: bán kính góc `5f` (Standard) / `6f` (VIP) theo hệ tọa độ world.
  - Ghế đôi trên Canvas: bán kính góc `7f` theo hệ tọa độ world.
  - Thẻ / thanh giao diện Compose: `8 dp` đến `12 dp`.
  - Đường phân cách mảnh: `1 dp` màu `neutral`.

## 5. Trực quan hóa ghế trên Canvas

Hệ thống tách biệt rõ **Loại ghế (Category)** và **Trạng thái khả dụng (Availability)** để người dùng (kể cả người gặp khó khăn phân biệt màu sắc) luôn nhận ra đồng thời cả hai thuộc tính ở mọi mức phóng và ở cả hai chế độ Sáng/Tối.

### 5.1. Phân biệt Loại ghế (bằng hình học & cấu trúc khung, kèm màu theo hạng khi còn trống)

| Loại ghế | Tên hiển thị | Hình dáng trên Canvas |
| --- | --- | --- |
| `STANDARD` | Ghế thường | Khung ghế đơn bo góc gọn, viền mảnh (`1.5f`), thanh tựa chân ghế mảnh ở cạnh dưới |
| `VIP` | Ghế VIP | Khung ghế đơn bo góc với viền dày hơn (`2.2f`), có thanh tựa đầu nổi bật phía trên và viền đệm đáy rõ hơn |
| `COUPLE` | Ghế đôi | Khung ghế đôi nối liền rộng đúng bằng `2 * chiều rộng ghế đơn + khoảng hở`, có hai đệm tựa chân song song đại diện cho 2 vị trí ngồi |

### 5.2. Phân biệt Trạng thái ghế (bằng nền, đường viền và ký hiệu bên trong)

| Trạng thái | Tên hiển thị | Sáng (Nền / Viền / Ký hiệu) | Tối (Nền / Viền / Ký hiệu) |
| --- | --- | --- | --- |
| `AVAILABLE` | Còn trống | Màu nền và viền theo hạng (`standardSeat`, `vipSeat`, `coupleSeat`) / viền liền / trống giữa | Màu nền và viền theo hạng (bảng chế độ Tối) / viền liền / trống giữa |
| `SELECTED` | Đang chọn | `#D84315` / không viền / `✓` `#FFFFFF` | `#F26430` / không viền / `✓` `#121212` |
| `RESERVED` | Đã đặt | `#E5E7EB` / `#171717` (`0.18f`) / `—` (`0.38f`) | `#27272B` / `#F3F4F6` (`0.24f`) / `—` (`0.48f`) |
| `UNAVAILABLE` | Không khả dụng | `#E5E7EB` / `#171717` nét đứt (`0.55f`) / `×` (`0.72f`) | `#27272B` / `#F3F4F6` nét đứt (`0.58f`) / `×` (`0.78f`) |

### 5.3. Thành phần phụ trợ trên sơ đồ

- **Màn chiếu (`MÀN CHIẾU`):** Đường cong nhẹ đơn sắc màu `ink` nét dày đầu bo tròn kèm dải nền mỏng phẳng màu `neutral` phía dưới — không sử dụng gradient.
- **Chùm sáng màn chiếu:** Ba hình thang phẳng trong suốt chồng nhau (dài ngắn khác nhau) chiếu từ màn chiếu xuống khoảng năm hàng ghế đầu, tạo độ mờ dần theo bậc mà không dùng gradient. Màu lấy từ token `screenLight` (cam rất nhạt ở chế độ Sáng, trắng nhạt ở chế độ Tối) và được vẽ trước ghế.
- **Lối đi dọc:** Hai dải lối đi thẳng đứng giữa các khối `4 | 6 | 4`, tô màu `aisleFill` để định hướng không gian rõ ràng mà không gây rối mắt.
- **Nhãn hàng và nhãn phân khu:** Chữ cái `A–O` căn thẳng hàng ở hai mép trái/phải; nhãn phân khu đặt giữa hành lang ngang kèm đơn giá chuẩn Việt Nam (`75.000 ₫`, `115.000 ₫`, `210.000 ₫`).

### 5.4. Chuyển động và phản hồi

Mọi hiệu ứng đều hữu hạn: không có vòng lặp vô hạn, nên Canvas chỉ vẽ lại khi dữ liệu thay đổi hoặc trong vài trăm mili giây của một hiệu ứng.

| Hiệu ứng | Thời lượng | Mô tả |
| --- | --- | --- |
| Ghế hiện dần theo hàng | `900 ms`, chỉ một lần khi mở màn hình | Hàng `A` hiện trước, các hàng sau hiện dần theo. Trạng thái "đã chạy" được lưu nên xoay màn hình không phát lại. |
| Ghế nảy khi được chọn | `260 ms` | Ghế vừa chọn phóng tối đa `1.22x` rồi về kích thước cũ. Không nảy khi khôi phục trạng thái. |
| Tổng tiền đếm số | `320 ms` | Chuỗi tiền tệ chạy qua các giá trị làm tròn đến nghìn đồng khi chọn hoặc bỏ ghế. |
| Rung nhẹ | tức thời | Phản hồi xúc giác khi chạm trúng một ghế. |

### 5.5. Thẻ vé sau khi đặt

Khi đặt vé giả lập thành công, ứng dụng hiện thẻ vé (hộp thoại) thay cho thông báo ngắn: dải màu nhấn ở mép trên, tên phim, rạp, phòng, giờ chiếu, danh sách ghế đã đặt (mỗi ghế mang màu nền và viền của hạng ghế), dòng `Đã đặt N ghế · tổng tiền`, mã đặt chỗ dạng `TB` kèm 6 ký tự và mã vạch trang trí. Thẻ có hai khuyết tròn hai bên đường đục lỗ, phóng nhẹ và hiện dần khi xuất hiện, cuộn được khi cỡ chữ lớn. Mã đặt chỗ và mã vạch sinh xác định từ danh sách ghế và tổng tiền (`BookingTicketFormatter`), nên giữ nguyên sau khi xoay màn hình. Mã vạch chỉ là hình trang trí, không mã hóa dữ liệu thật.

## 6. Thiết kế đáp ứng hướng màn hình (Dọc & Ngang)

- **Chế độ dọc (Portrait):** Thanh tiêu đề hiển thị tên phim, nút **Giao diện**, dòng `TixBox Gigamall · Phòng chiếu 08 · 2D Phụ đề` (cho phép xuống tối đa 2 dòng ở cỡ chữ 200% để đọc đủ tên rạp, số phòng và định dạng chiếu) và khung giờ chiếu. Nút **Chú thích** và **Đặt lại góc nhìn** nằm cuối hàng thanh lọc, không đè lên bản đồ. Các nút **Giao diện**, **Chú thích** và **Đặt lại góc nhìn** có vùng chạm `48 dp` trong khi hình hiển thị chỉ `34–38 dp`.
- **Chế độ ngang (Landscape):** Thanh tiêu đề thu gọn hai dòng siêu mảnh (dòng 1 gồm tên phim, `192 ghế`, nút **Giao diện**; dòng 2 trải toàn bề rộng cho `TixBox Gigamall · Phòng chiếu 08 · 2D Phụ đề · giờ chiếu`, cho phép xuống dòng khi cần). Thanh lọc dùng khe chiều cao cố định không làm co Canvas khi bật/xóa bộ lọc, giữ vùng Canvas tương tác phía trên Bottom Sheet mở rộng và cuộn hợp nhất mượt khi cỡ chữ 200%.

## 7. Quy chuẩn Việt hóa giao diện

- Toàn bộ chuỗi hiển thị cho người dùng viết bằng **tiếng Việt có dấu chuẩn**, ngắn gọn, không ngoặc đơn thừa hay lặp thông tin, khai báo tập trung trong `app/src/main/res/values/strings.xml`.
- Định dạng giá tiền thống nhất dấu chấm phân cách hàng nghìn, khoảng trắng và ký hiệu đồng: `75.000 ₫`, `115.000 ₫`, `210.000 ₫`.
- Mã nguồn (tên lớp, hàm, biến, hằng số enum, gói) sử dụng tiếng Anh chuẩn kỹ thuật; KDoc giải thích mã nguồn viết hoàn toàn bằng tiếng Việt.
