package com.tixbox.app.domain.model

/**
 * Trạng thái khả dụng trực quan của một ghế trên sơ đồ phòng chiếu.
 *
 * Tác dụng:
 * Biểu diễn tình trạng đặt vé tại thời điểm hiển thị, độc lập với hạng ghế ([SeatCategory]).
 * Dữ liệu gốc giả lập chỉ lưu [AVAILABLE], [RESERVED] hoặc [UNAVAILABLE]; trạng thái [SELECTED]
 * chỉ được suy dẫn từ trạng thái phiên làm việc để khi bỏ chọn luôn khôi phục đúng trạng thái cũ.
 *
 * Đầu vào:
 * Không nhận tham số khởi tạo.
 *
 * Đầu ra:
 * Tập bốn trạng thái trực quan chuẩn dùng cho tầng trạng thái và lớp vẽ Canvas.
 */
enum class SeatAvailability {
    /** Ghế còn trống và có thể được người dùng chọn đặt. */
    AVAILABLE,

    /** Ghế đang nằm trong danh sách lựa chọn tạm thời của người dùng ở phiên hiện tại. */
    SELECTED,

    /** Ghế đã có khách đặt trước hoặc vừa được xác nhận đặt trong phiên. */
    RESERVED,

    /** Ghế bị khóa kỹ thuật hoặc đang bảo trì, không mở bán. */
    UNAVAILABLE,
}
