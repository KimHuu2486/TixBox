package com.tixbox.app.geometry

import androidx.compose.ui.geometry.Rect
import com.tixbox.app.domain.model.Seat
import com.tixbox.app.domain.model.SeatSection

/**
 * Thông tin hình học của một đối tượng ghế trong hệ tọa độ thế giới (world coordinates).
 *
 * Tác dụng:
 * Gắn kết một đối tượng [Seat] miền với hình chữ nhật [Rect] chính xác trên mặt phẳng sơ đồ.
 * Cả lớp vẽ Canvas và bộ hit-testing (Phase 2) cùng sử dụng trực tiếp [rect] này để bảo đảm
 * hình hiển thị và vùng nhận chạm trùng khớp hoàn toàn.
 *
 * Đầu vào:
 * @property seat Đối tượng ghế miền bất biến.
 * @property rect Khung hình chữ nhật của ghế trong hệ tọa độ thế giới (1 đơn vị = 1 px ở scale 1).
 *
 * Đầu ra:
 * Bản ghi hình học bất biến cho một ghế.
 */
data class SeatGeometry(
    val seat: Seat,
    val rect: Rect,
)

/**
 * Tọa độ đặt nhãn ký tự hàng ghế ở hai bên trái và phải sơ đồ.
 *
 * Tác dụng:
 * Cho phép lớp vẽ căn giữa chính xác ký tự hàng (A–O) theo trục dọc của hàng ghế tương ứng
 * mà không cần tính lại vị trí trong vòng lặp vẽ.
 *
 * Đầu vào:
 * @property rowLabel Ký tự nhãn hàng ('A'..'O').
 * @property centerY Tọa độ Y trung tâm của hàng trong hệ tọa độ thế giới.
 * @property leftX Tọa độ X trung tâm cột nhãn bên trái trong hệ tọa độ thế giới.
 * @property rightX Tọa độ X trung tâm cột nhãn bên phải trong hệ tọa độ thế giới.
 *
 * Đầu ra:
 * Bản ghi điểm neo bất biến cho nhãn một hàng ghế.
 */
data class RowLabelAnchor(
    val rowLabel: Char,
    val centerY: Float,
    val leftX: Float,
    val rightX: Float,
)

/**
 * Tọa độ đặt tiêu đề phân khu và đường phân cách ngang giữa các phân khu ghế.
 *
 * Tác dụng:
 * Xác định vị trí tiêu đề cho từng khu (`Ghế thường`, `Ghế VIP`, `Ghế đôi`) và tọa độ
 * đường kẻ phân khu mảnh nằm gọn trong hành lang ngang giữa hai khu liên tiếp.
 *
 * Đầu vào:
 * @property section Phân khu ghế tương ứng.
 * @property centerX Tọa độ X trung tâm để căn giữa nhãn phân khu.
 * @property labelY Tọa độ Y trung tâm nhãn phân khu trong hệ tọa độ thế giới.
 * @property dividerY Tọa độ Y của đường kẻ phân cách ngang phía trên phân khu, hoặc `null` đối với phân khu đầu tiên.
 *
 * Đầu ra:
 * Bản ghi điểm neo bất biến cho tiêu đề một phân khu.
 */
data class SectionHeaderAnchor(
    val section: SeatSection,
    val centerX: Float,
    val labelY: Float,
    val dividerY: Float?,
)

/**
 * Hình học màn chiếu ở phía trên cùng của phòng chiếu trong hệ tọa độ thế giới.
 *
 * Tác dụng:
 * Lưu các điểm neo chính của đường cong màn chiếu và nhãn `MÀN CHIẾU` để tạo sẵn [androidx.compose.ui.graphics.Path]
 * ngoài vòng vẽ Canvas.
 *
 * Đầu vào:
 * @property leftX Tọa độ X đầu trái của màn chiếu.
 * @property rightX Tọa độ X đầu phải của màn chiếu.
 * @property centerX Tọa độ X chính giữa của màn chiếu.
 * @property baselineY Tọa độ Y hai đầu trái/phải của đường cong màn chiếu.
 * @property arcPeakY Tọa độ Y đỉnh cong hướng lên trên của màn chiếu.
 * @property labelY Tọa độ Y trung tâm để đặt chữ `MÀN CHIẾU`.
 *
 * Đầu ra:
 * Bản ghi hình học bất biến cho màn chiếu.
 */
data class ScreenGeometry(
    val leftX: Float,
    val rightX: Float,
    val centerX: Float,
    val baselineY: Float,
    val arcPeakY: Float,
    val labelY: Float,
)

/**
 * Toàn bộ hình học đã tính sẵn của phòng chiếu trong hệ tọa độ thế giới (world coordinates).
 *
 * Tác dụng:
 * Đóng gói tất cả khung ghế, lối đi dọc, điểm neo nhãn hàng, điểm neo phân khu, màn chiếu
 * và khung bao tổng thể [worldBounds]. Tách hoàn toàn phép tính bố cục khỏi mã vẽ Canvas
 * để tối ưu hiệu năng và thuận tiện viết unit test thuần JVM.
 *
 * Đầu vào:
 * @property seatGeometries Danh sách hình học của toàn bộ 192 ghế theo đúng thứ tự dữ liệu.
 * @property seatById Bảng tra cứu nhanh [SeatGeometry] theo mã ghế.
 * @property rowAnchors Điểm neo nhãn cho 15 hàng ghế từ A đến O.
 * @property sectionAnchors Điểm neo tiêu đề và đường phân cách cho 3 phân khu ghế.
 * @property verticalAisles Khung hình chữ nhật của hai lối đi dọc phân tách ba khối `4 | 6 | 4`.
 * @property screen Hình học của màn chiếu phía trước phòng chiếu.
 * @property worldBounds Hình chữ nhật bao trọn toàn bộ cảnh phòng chiếu trong tọa độ thế giới.
 *
 * Đầu ra:
 * Đối tượng hình học phòng chiếu bất biến sẵn sàng cho lớp vẽ và phép biến đổi viewport.
 */
data class HallGeometry(
    val seatGeometries: List<SeatGeometry>,
    val seatById: Map<String, SeatGeometry>,
    val rowAnchors: List<RowLabelAnchor>,
    val sectionAnchors: List<SectionHeaderAnchor>,
    val verticalAisles: List<Rect>,
    val screen: ScreenGeometry,
    val worldBounds: Rect,
)
