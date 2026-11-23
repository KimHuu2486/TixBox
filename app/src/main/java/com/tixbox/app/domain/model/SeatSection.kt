package com.tixbox.app.domain.model

/**
 * Các phân khu chỗ ngồi theo chiều dọc trong phòng chiếu TixBox.
 *
 * Tác dụng:
 * Nhóm các hàng ghế thành ba vùng trực quan riêng biệt có hành lang phân tách
 * và tiêu đề phân khu rõ ràng trên Canvas.
 *
 * Đầu vào:
 * @property category Hạng ghế chính gắn với phân khu.
 *
 * Đầu ra:
 * Các hằng số phân khu bất biến sắp xếp theo thứ tự từ gần màn chiếu đến cuối phòng.
 */
enum class SeatSection(val category: SeatCategory) {
    /** Phân khu ghế thường gồm các hàng A đến H (108 ghế). */
    STANDARD_ZONE(SeatCategory.STANDARD),

    /** Phân khu ghế VIP gồm các hàng I đến M (70 ghế). */
    VIP_ZONE(SeatCategory.VIP),

    /** Phân khu ghế đôi gồm hai hàng cuối N và O (14 đối tượng ghế đôi). */
    COUPLE_ZONE(SeatCategory.COUPLE),
}
