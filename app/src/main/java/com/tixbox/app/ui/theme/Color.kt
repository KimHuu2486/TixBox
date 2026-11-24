package com.tixbox.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Bộ màu ngữ nghĩa dùng chung cho toàn bộ giao diện Compose, Canvas 192 ghế và mẫu ghế chú thích của TixBox.
 *
 * Tác dụng:
 * Tập trung toàn bộ vai trò màu (nền, bề mặt nổi, chữ/viền chính, trung tính, điểm nhấn cam và
 * các sắc độ viền/ký hiệu cho 4 trạng thái ghế) vào một cấu trúc bất biến duy nhất, giúp chuyển đổi
 * mượt giữa chế độ Sáng (Clean Ticket) và chế độ Tối trung tính mà không cấp phát đối tượng mới trong `DrawScope`.
 *
 * Đầu vào:
 * @property surface Màu nền chính của màn hình và bề mặt Canvas.
 * @property surfaceElevated Màu bề mặt cho thành phần nổi (thẻ chú thích, menu, nút nổi, Bottom Sheet).
 * @property ink Màu chữ chính, số ghế và nét vẽ màn chiếu.
 * @property onInk Màu chữ/biểu tượng đặt trên bề mặt đảo màu [ink] (chip đang chọn, Snackbar, nút đậm).
 * @property neutral Màu viền phụ, đường phân cách, nền ghế đã đặt và nền ghế không khả dụng.
 * @property accent Màu điểm nhấn cam cho ghế đang chọn, nút đặt vé, vòng nhấn và hành động nổi bật.
 * @property onAccent Màu chữ và dấu tích (`✓`) đặt trực tiếp trên nền [accent].
 * @property secondaryInk Màu chữ phụ, nhãn hàng và thông tin bổ trợ đạt chuẩn tương phản đọc.
 * @property reservedSeatBorder Màu viền mảnh của ghế đã đặt.
 * @property reservedSeatMark Màu ký hiệu gạch ngang (`—`) của ghế đã đặt.
 * @property unavailableSeatBorder Màu viền nét đứt của ghế không khả dụng.
 * @property unavailableSeatMark Màu ký hiệu dấu nhân (`×`) của ghế không khả dụng.
 * @property standardSeat Màu nền và viền của ghế Thường khi còn trống.
 * @property vipSeat Màu nền và viền của ghế VIP khi còn trống.
 * @property coupleSeat Màu nền và viền của ghế đôi khi còn trống.
 * @property screenLight Màu tô phẳng trong suốt của mỗi lớp trong chùm sáng chiếu từ màn chiếu xuống các hàng ghế phía trước (ba lớp chồng nhau).
 * @property aisleFill Màu dải lối đi dọc phân cách ba khối ghế.
 * @property isDark `true` nếu đây là bảng màu tối; `false` nếu là bảng màu sáng Clean Ticket.
 *
 * Đầu ra:
 * Cung cấp bộ token màu thống nhất cho [TixBoxTheme], [com.tixbox.app.ui.canvas.SeatMapRenderer] và mọi thành phần UI.
 */
@Immutable
data class TixBoxColorPalette(
    val surface: Color,
    val surfaceElevated: Color,
    val ink: Color,
    val onInk: Color,
    val neutral: Color,
    val accent: Color,
    val onAccent: Color,
    val secondaryInk: Color,
    val reservedSeatBorder: Color,
    val reservedSeatMark: Color,
    val unavailableSeatBorder: Color,
    val unavailableSeatMark: Color,
    val standardSeat: SeatTone,
    val vipSeat: SeatTone,
    val coupleSeat: SeatTone,
    val screenLight: Color,
    val aisleFill: Color,
    val isDark: Boolean,
)

/**
 * Cặp màu nền và viền riêng của một hạng ghế khi ghế còn trống.
 *
 * Tác dụng:
 * Giúp ghế còn trống nổi bật so với ghế đã đặt hoặc không khả dụng và cho phép nhận ra hạng ghế
 * ngay từ màu, bên cạnh hình dáng và chi tiết tựa/đệm đã có. Màu hạng ghế không dùng sắc cam của
 * ghế đang chọn để hai trạng thái không bị nhầm.
 *
 * Đầu vào:
 * @property fill Màu nền ruột ghế còn trống.
 * @property outline Màu viền và chi tiết tựa/đệm của ghế còn trống, tương phản cao với nền màn hình.
 *
 * Đầu ra:
 * Cung cấp token màu ghế theo hạng cho [TixBoxColorPalette] và bộ vẽ ghế.
 */
@Immutable
data class SeatTone(
    val fill: Color,
    val outline: Color,
)

/**
 * Bảng màu sáng cố định theo đúng 4 màu cốt lõi của hệ thống thiết kế TixBox — Clean Ticket.
 */
val LightTixBoxColors = TixBoxColorPalette(
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    ink = Color(0xFF171717),
    onInk = Color(0xFFFFFFFF),
    neutral = Color(0xFFE5E7EB),
    accent = Color(0xFFD84315),
    onAccent = Color(0xFFFFFFFF),
    secondaryInk = Color(0xFF171717).copy(alpha = 0.64f),
    reservedSeatBorder = Color(0xFF171717).copy(alpha = 0.18f),
    reservedSeatMark = Color(0xFF171717).copy(alpha = 0.38f),
    unavailableSeatBorder = Color(0xFF171717).copy(alpha = 0.55f),
    unavailableSeatMark = Color(0xFF171717).copy(alpha = 0.72f),
    standardSeat = SeatTone(fill = Color(0xFFD6E6FF), outline = Color(0xFF1D4ED8)),
    vipSeat = SeatTone(fill = Color(0xFFE4D9FF), outline = Color(0xFF6D28D9)),
    coupleSeat = SeatTone(fill = Color(0xFFCDF3E4), outline = Color(0xFF047857)),
    screenLight = Color(0xFFD84315).copy(alpha = 0.04f),
    aisleFill = Color(0xFFE5E7EB).copy(alpha = 0.55f),
    isDark = false,
)

/**
 * Bảng màu tối trung tính của TixBox với nền `#121212`, chữ sáng `#F3F4F6` và điểm nhấn cam `#F26430`.
 *
 * Trên nền cam `#F26430`, chữ và dấu tích sử dụng `#121212` để đạt độ tương phản cao (~5.9:1)
 * đồng thời giữ 4 trạng thái ghế phân biệt rõ bằng nền, kiểu viền và ký hiệu (`✓`, `—`, `×`).
 */
val DarkTixBoxColors = TixBoxColorPalette(
    surface = Color(0xFF121212),
    surfaceElevated = Color(0xFF1C1C1F),
    ink = Color(0xFFF3F4F6),
    onInk = Color(0xFF121212),
    neutral = Color(0xFF27272B),
    accent = Color(0xFFF26430),
    onAccent = Color(0xFF121212),
    secondaryInk = Color(0xFFF3F4F6).copy(alpha = 0.68f),
    reservedSeatBorder = Color(0xFFF3F4F6).copy(alpha = 0.24f),
    reservedSeatMark = Color(0xFFF3F4F6).copy(alpha = 0.48f),
    unavailableSeatBorder = Color(0xFFF3F4F6).copy(alpha = 0.58f),
    unavailableSeatMark = Color(0xFFF3F4F6).copy(alpha = 0.78f),
    standardSeat = SeatTone(fill = Color(0xFF1F3F7A), outline = Color(0xFF7FB0FF)),
    vipSeat = SeatTone(fill = Color(0xFF3F2B78), outline = Color(0xFFB9A0FF)),
    coupleSeat = SeatTone(fill = Color(0xFF0E5744), outline = Color(0xFF4FD6A8)),
    screenLight = Color(0xFFF3F4F6).copy(alpha = 0.045f),
    aisleFill = Color(0xFF27272B).copy(alpha = 0.60f),
    isDark = true,
)

/**
 * Các hằng số màu cốt lõi của bảng sáng Clean Ticket giữ lại để tương thích và tham chiếu trong kiểm thử.
 *
 * Tác dụng:
 * Ánh xạ trực tiếp từ [LightTixBoxColors] nhằm bảo toàn tên hằng số gốc của hệ thống Clean Ticket.
 * Giao diện theo chủ đề động đọc thông qua [TixBoxTheme.colors].
 *
 * Đầu vào:
 * Không nhận tham số khởi tạo.
 *
 * Đầu ra:
 * Cung cấp các hằng số màu [Color] của bảng sáng Clean Ticket.
 */
object TixBoxColors {
    /** Màu nền chính và bề mặt sạch (#FFFFFF). */
    val CleanWhite = LightTixBoxColors.surface

    /** Màu chữ chính và đường viền chính (#171717). */
    val CleanInk = LightTixBoxColors.ink

    /** Màu viền phụ, đường phân cách và nền trung tính (#E5E7EB). */
    val CleanNeutral = LightTixBoxColors.neutral

    /** Màu nhấn chính và trạng thái ghế đang chọn (#D84315). */
    val TicketAccent = LightTixBoxColors.accent

    /** Màu chữ phụ suy dẫn bằng độ mờ trên [CleanInk]. */
    val SecondaryInk = LightTixBoxColors.secondaryInk

    /** Đường viền nhẹ cho ghế đã đặt trên nền trung tính. */
    val ReservedSeatBorder = LightTixBoxColors.reservedSeatBorder

    /** Ký hiệu gạch ngang tinh gọn bên trong ghế đã đặt. */
    val ReservedSeatMark = LightTixBoxColors.reservedSeatMark

    /** Đường viền nét đứt cho ghế không khả dụng. */
    val UnavailableSeatBorder = LightTixBoxColors.unavailableSeatBorder

    /** Ký hiệu dấu X rõ ràng bên trong ghế không khả dụng. */
    val UnavailableSeatMark = LightTixBoxColors.unavailableSeatMark

    /** Dải lối đi dọc trung tính suy dẫn từ [CleanNeutral]. */
    val AisleFill = LightTixBoxColors.aisleFill
}
