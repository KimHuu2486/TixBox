package com.tixbox.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Bảng màu cố định của hệ thống thiết kế TixBox — Clean Ticket.
 *
 * Tác dụng:
 * Tập trung đúng bốn màu cốt lõi dùng thống nhất cho toàn bộ giao diện Compose
 * và lớp vẽ Canvas nhằm bảo đảm phong cách sáng, tối giản, tương phản cao và không
 * phát sinh thêm sắc độ phụ tùy tiện.
 *
 * Đầu vào:
 * Không nhận tham số khởi tạo.
 *
 * Đầu ra:
 * Cung cấp bốn hằng số [Color] gốc và các độ mờ có kiểm soát trên màu chữ chính
 * nhằm giữ tương phản đạt chuẩn đọc trên nền trắng và nền trung tính.
 */
object TixBoxColors {
    /** Màu nền chính và bề mặt sạch (#FFFFFF). */
    val CleanWhite = Color(0xFFFFFFFF)

    /** Màu chữ chính và đường viền chính (#171717). */
    val CleanInk = Color(0xFF171717)

    /** Màu viền phụ, đường phân cách và nền trung tính (#E5E7EB). */
    val CleanNeutral = Color(0xFFE5E7EB)

    /** Màu nhấn chính và trạng thái ghế đang chọn (#D84315). */
    val TicketAccent = Color(0xFFD84315)

    /** Màu chữ phụ suy dẫn bằng độ mờ trên [CleanInk] (độ tương phản ~5.5:1 trên nền trắng). */
    val SecondaryInk = CleanInk.copy(alpha = 0.64f)

    /** Đường viền nhẹ cho ghế đã đặt trên nền trung tính. */
    val ReservedSeatBorder = CleanInk.copy(alpha = 0.18f)

    /** Ký hiệu gạch ngang tinh gọn bên trong ghế đã đặt. */
    val ReservedSeatMark = CleanInk.copy(alpha = 0.38f)

    /** Đường viền nét đứt cho ghế không khả dụng. */
    val UnavailableSeatBorder = CleanInk.copy(alpha = 0.55f)

    /** Ký hiệu dấu X rõ ràng bên trong ghế không khả dụng. */
    val UnavailableSeatMark = CleanInk.copy(alpha = 0.72f)

    /** Dải lối đi dọc trung tính suy dẫn từ [CleanNeutral]. */
    val AisleFill = CleanNeutral.copy(alpha = 0.55f)
}
