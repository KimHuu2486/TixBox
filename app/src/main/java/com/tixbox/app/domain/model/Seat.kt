package com.tixbox.app.domain.model

/**
 * Mô hình dữ liệu miền bất biến đại diện cho một đối tượng ghế trong phòng chiếu.
 *
 * Tác dụng:
 * Lưu trữ đầy đủ thông tin định danh, vị trí logic theo hàng/cột, hạng ghế, phân khu,
 * giá giả lập và trạng thái gốc. Mô hình hoàn toàn độc lập với tọa độ pixel hay lớp vẽ Canvas.
 *
 * Đầu vào:
 * @property id Mã định danh duy nhất và ổn định của ghế (ví dụ: "A1", "I7", "N4").
 * @property rowLabel Ký tự nhãn hàng từ 'A' đến 'O'.
 * @property seatNumber Số thứ tự ghế trong hàng, bắt đầu từ 1.
 * @property columnIndex Chỉ số cột lưới bắt đầu của ghế (0..13); ghế đôi chiếm hai cột liên tiếp.
 * @property category Hạng ghế ([SeatCategory]) quy định giá mặc định, độ rộng và sức chứa.
 * @property section Phân khu phòng chiếu ([SeatSection]) chứa ghế này.
 * @property baseAvailability Trạng thái gốc của ghế trong dữ liệu giả lập (không bao giờ là [SeatAvailability.SELECTED]).
 * @property priceVnd Giá vé giả lập của đối tượng ghế, tính bằng VND.
 * @property unavailableReason Lý do chi tiết khi ghế ở trạng thái [SeatAvailability.UNAVAILABLE], hoặc null nếu không áp dụng.
 *
 * Đầu ra:
 * Một đối tượng ghế bất biến đã được kiểm tra tính hợp lệ của các thuộc tính cơ bản ngay khi khởi tạo.
 */
data class Seat(
    val id: String,
    val rowLabel: Char,
    val seatNumber: Int,
    val columnIndex: Int,
    val category: SeatCategory,
    val section: SeatSection,
    val baseAvailability: SeatAvailability,
    val priceVnd: Long,
    val unavailableReason: String? = null,
) {
    init {
        require(id.isNotBlank()) { "Mã ghế không được rỗng." }
        require(seatNumber > 0) { "Số ghế trong hàng phải lớn hơn 0." }
        require(columnIndex >= 0) { "Chỉ số cột phải không âm." }
        require(priceVnd > 0L) { "Giá vé giả lập phải lớn hơn 0." }
        require(baseAvailability != SeatAvailability.SELECTED) {
            "Dữ liệu ghế gốc không được lưu trạng thái SELECTED."
        }
    }

    /**
     * Số cột lưới mà đối tượng ghế chiếm dụng trên sơ đồ.
     *
     * Tác dụng:
     * Cung cấp nhanh độ rộng logic (1 cho ghế đơn, 2 cho ghế đôi) cho lớp hình học.
     *
     * Đầu vào:
     * Đọc từ thuộc tính [category] của đối tượng ghế.
     *
     * Đầu ra:
     * @return Số cột lưới chiếm dụng.
     */
    val columnSpan: Int
        get() = category.columnSpan

    /**
     * Số người ngồi tối đa của đối tượng ghế.
     *
     * Tác dụng:
     * Mô hình hóa rõ ràng sức chứa 2 người cho mỗi đối tượng ghế đôi và 1 người cho ghế đơn.
     *
     * Đầu vào:
     * Đọc từ thuộc tính [category] của đối tượng ghế.
     *
     * Đầu ra:
     * @return Sức chứa người ngồi (1 hoặc 2).
     */
    val viewerCapacity: Int
        get() = category.viewerCapacity
}
