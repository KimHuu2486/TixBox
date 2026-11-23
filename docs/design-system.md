# Hệ thống thiết kế TixBox — Clean Ticket

## 1. Triết lý thiết kế

**TixBox — Clean Ticket** hướng tới giao diện đặt vé thương mại sáng, hiện đại, tối giản và thân thiện:

- **Khoảng trắng rõ ràng:** Ưu tiên nền trắng thoáng, chia tách thông tin bằng khoảng cách, đường kẻ mảnh và phân cấp chữ thay vì khung màu nặng nề.
- **Phân cấp trực diện:** Thông tin quan trọng (tên phim, vị trí màn chiếu, phân khu ghế, ghế đang chọn) nổi bật tự nhiên bằng độ đậm chữ, hình học và một màu nhấn duy nhất.
- **Kiểm soát chặt yếu tố trang trí:** Không dùng nền tối, không dùng gradient, không dùng màu neon, không dùng hiệu ứng kính mờ (glassmorphism) và hạn chế bóng đổ.

## 2. Bảng màu cố định (4 màu cốt lõi)

Ứng dụng sử dụng chủ đề sáng cố định (`lightColorScheme`) và **tắt `dynamicColor`** để màu hệ thống Material You trên Android 12+ không ghi đè bảng màu thiết kế.

| Vai trò | Mã màu | Tên token | Cách sử dụng |
| --- | --- | --- | --- |
| Nền chính & bề mặt | `#FFFFFF` | `CleanWhite` | Nền màn hình, nền Canvas, bề mặt thanh tiêu đề, nền ghế còn trống, ký hiệu trên ghế đang chọn |
| Chữ & đường viền chính | `#171717` | `CleanInk` | Văn bản chính, viền ghế còn trống, đường màn chiếu, nhãn hàng/phân khu |
| Viền phụ & nền trung tính | `#E5E7EB` | `CleanNeutral` | Đường phân cách, nền ghế đã đặt/không khả dụng, dải lối đi nhẹ |
| Màu nhấn chính & đang chọn | `#D84315` | `TicketAccent` | Ghế đang chọn (`SELECTED`), nút hành động chính, chỉ báo điểm nhấn thương hiệu |

### Quy tắc kiểm soát tương phản và sắc độ phụ

- Không khai báo thêm màu phụ, màu tím, màu xanh mòng két hay bảng màu phụ cho từng loại ghế.
- Để giữ phân cấp cho chữ phụ (suất chiếu, chú thích kỹ thuật) và ký hiệu phụ trên nền `#FFFFFF` hoặc `#E5E7EB` mà không sinh thêm mã màu mới, hệ thống chỉ điều chỉnh độ mờ trên chính màu `CleanInk` (`#171717`):
  - Chữ phụ (`CleanInk` ở alpha `0.64f` trên `#FFFFFF`): độ tương phản ~`5.5:1`, đạt chuẩn WCAG AA cho chữ thường.
  - Đường kẻ phụ / ký hiệu trạng thái không khả dụng (`CleanInk` ở alpha `0.45f`–`0.72f`): dễ nhận biết nhưng không cạnh tranh với ghế còn trống và ghế đang chọn.

## 3. Hệ thống chữ (Typography)

Sử dụng phông chữ hệ thống Android mặc định (`FontFamily.Default` / Roboto), căn lề gọn và dễ quét nhanh trên màn hình nhỏ:

| Vai trò | Kiểu Material 3 | Kích thước | Độ đậm | Ghi chú |
| --- | --- | --- | --- | --- |
| Tiêu đề phim | `titleLarge` | `20 sp` | `SemiBold` | Tối đa 1 dòng, cắt gọn bằng dấu ba chấm nếu dài |
| Tiêu đề khối / Sheet | `titleMedium` | `16 sp` | `SemiBold` | Tiêu đề tóm tắt ở các giai đoạn sau |
| Nội dung chính | `bodyMedium` | `14 sp` | `Normal` | Mô tả trạng thái, thông tin hàng ghế |
| Siêu dữ liệu / Phụ đề | `bodySmall` | `12 sp` | `Normal` | Tên rạp, phòng chiếu, suất chiếu |
| Nhãn phân khu Canvas | `labelMedium` | `11 sp` | `SemiBold` | In hoa nhẹ hoặc rõ khoảng cách chữ, kèm giá VND |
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
  - Đường phân cách mảnh: `1 dp` màu `#E5E7EB`.

## 5. Trực quan hóa ghế trên Canvas

Hệ thống tách biệt rõ **Loại ghế (Category)** và **Trạng thái khả dụng (Availability)** để người dùng (kể cả người gặp khó khăn phân biệt màu sắc) luôn nhận ra đồng thời cả hai thuộc tính ở mọi mức phóng.

### 5.1. Phân biệt Loại ghế (bằng hình học & cấu trúc khung, không gán màu riêng)

| Loại ghế | Tên hiển thị | Hình dáng trên Canvas |
| --- | --- | --- |
| `STANDARD` | Ghế thường | Khung ghế đơn bo góc gọn, viền mảnh (`1.5f`), thanh tựa chân ghế mảnh ở cạnh dưới |
| `VIP` | Ghế VIP | Khung ghế đơn bo góc với viền dày hơn (`2.2f`), có thanh tựa đầu nổi bật phía trên và viền đệm đáy rõ hơn |
| `COUPLE` | Ghế đôi | Khung ghế đôi nối liền rộng đúng bằng `2 * chiều rộng ghế đơn + khoảng hở`, có hai đệm tựa chân song song đại diện cho 2 vị trí ngồi |

### 5.2. Phân biệt Trạng thái ghế (bằng nền, đường viền và ký hiệu bên trong)

| Trạng thái | Tên hiển thị | Màu nền | Viền | Ký hiệu / Đặc điểm |
| --- | --- | --- | --- | --- |
| `AVAILABLE` | Còn trống | `#FFFFFF` | `#171717` (nét liền) | Hình dáng ghế sắc nét, trống phần giữa để nổi bật trên nền trắng |
| `SELECTED` | Đang chọn | `#D84315` | `#D84315` | Dấu tích (`✓`) màu `#FFFFFF` rõ ràng ở trung tâm ghế |
| `RESERVED` | Đã đặt | `#E5E7EB` | `#171717` (alpha `0.18f`) | Thanh ngang mảnh ở giữa (`#171717`, alpha `0.38f`) giúp ghế lùi về nền sau |
| `UNAVAILABLE` | Không khả dụng | `#E5E7EB` | `#171717` nét đứt (alpha `0.55f`) | Dấu `×` rõ ràng màu `#171717` (alpha `0.72f`) |

### 5.3. Thành phần phụ trợ trên sơ đồ

- **Màn chiếu (`MÀN CHIẾU`):** Đường cong nhẹ đơn sắc `#171717` nét dày đầu bo tròn kèm dải nền mỏng phẳng `#E5E7EB` phía trên — không sử dụng gradient.
- **Lối đi dọc:** Hai dải lối đi thẳng đứng giữa các khối `4 | 6 | 4`, tô màu `#E5E7EB` với độ mờ nhẹ để định hướng không gian mà không gây rối mắt.
- **Nhãn hàng và nhãn phân khu:** Chữ cái `A–O` căn thẳng hàng ở hai mép trái/phải; nhãn phân khu đặt giữa hành lang ngang kèm đơn giá chuẩn Việt Nam (`75.000 ₫`, `115.000 ₫`, `210.000 ₫`).

## 6. Thiết kế đáp ứng hướng màn hình (Dọc & Ngang)

- **Chế độ dọc (Portrait — ưu tiên Phase 1B):** Thanh tiêu đề suất chiếu gọn ở trên cùng, `SeatMapCanvas` chiếm phần lớn chiều cao màn hình và tự động tính tỷ lệ vừa khít toàn bộ sơ đồ `626 × 780` (tỷ lệ `~0.80`), thanh thông tin tổng quan mỏng ở cạnh dưới.
- **Chế độ ngang (Landscape — hoàn thiện đầy đủ ở Phase 3–4):** Thanh tiêu đề thu gọn một hàng, chiều cao Bottom Sheet mở rộng giới hạn tối đa ~60% màn hình để luôn chừa khoảng tương tác với Canvas, và chữ nhãn trên Canvas tự co theo tỷ lệ zoom để không chồng lên ghế.

## 7. Quy chuẩn Việt hóa giao diện

- Toàn bộ chuỗi hiển thị cho người dùng viết bằng **tiếng Việt có dấu chuẩn**, ưu tiên khai báo trong `app/src/main/res/values/strings.xml`.
- Định dạng giá tiền thống nhất dấu chấm phân cách hàng nghìn, khoảng trắng và ký hiệu đồng: `75.000 ₫`, `115.000 ₫`, `210.000 ₫`.
- Mã nguồn (tên lớp, hàm, biến, hằng số enum, gói) sử dụng tiếng Anh chuẩn kỹ thuật; KDoc giải thích mã nguồn viết hoàn toàn bằng tiếng Việt.
