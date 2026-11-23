package com.tixbox.app.ui.state

import com.tixbox.app.domain.model.Seat
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.domain.model.ShowtimeInfo

/**
 * Nguồn trạng thái duy nhất biểu diễn kết quả lần chạm gần nhất trên sơ đồ phòng chiếu.
 *
 * Tác dụng:
 * Đồng bộ đồng thời dòng phản hồi tiếng Việt ở chân trang và vòng nhấn `#D84315` trên Canvas
 * mà không tạo thêm trường trùng lặp hay làm thay đổi trạng thái chọn ghế ở Phase 2.
 *
 * Đầu vào:
 * Được phát bởi [com.tixbox.app.ui.viewmodel.SeatMapViewModel.onCanvasTapped].
 *
 * Đầu ra:
 * Một trong ba trạng thái khép kín: [None], [EmptySpace] hoặc [SeatHit].
 */
sealed interface SeatTapFeedback {
    /**
     * Trạng thái ban đầu trước khi người dùng thực hiện thao tác chạm nào lên sơ đồ.
     *
     * Tác dụng:
     * Hiển thị hướng dẫn ngắn bằng tiếng Việt ở chân trang và không vẽ vòng nhấn trên Canvas.
     *
     * Đầu vào:
     * Không nhận tham số khởi tạo.
     *
     * Đầu ra:
     * Đối tượng đơn trị [None] đại diện cho trạng thái chưa chạm.
     */
    data object None : SeatTapFeedback

    /**
     * Trạng thái phản hồi khi lần chạm gần nhất rơi vào lối đi hoặc vùng trống ngoài phạm vi ghế.
     *
     * Tác dụng:
     * Thông báo bằng tiếng Việt rằng người dùng chạm ngoài ghế và gỡ bỏ vòng nhấn trên Canvas.
     *
     * Đầu vào:
     * Không nhận tham số khởi tạo.
     *
     * Đầu ra:
     * Đối tượng đơn trị [EmptySpace] đại diện cho lần chạm vùng trống.
     */
    data object EmptySpace : SeatTapFeedback

    /**
     * Lần chạm gần nhất trúng một đối tượng ghế hợp lệ trên sơ đồ.
     *
     * Tác dụng:
     * Mang mã ghế duy nhất để cả lớp vẽ Canvas và vùng phản hồi footer cùng tra cứu và hiển thị.
     *
     * Đầu vào:
     * @property seatId Mã định danh ổn định của ghế vừa chạm (ví dụ: `"E5"`, `"N3"`).
     *
     * Đầu ra:
     * Trạng thái phản hồi ghế vừa chạm bất biến.
     */
    data class SeatHit(val seatId: String) : SeatTapFeedback
}

/**
 * Trạng thái bất biến đại diện cho nguồn dữ liệu duy nhất của màn hình sơ đồ ghế.
 *
 * Tác dụng:
 * Hợp nhất thông tin suất chiếu, danh sách 192 ghế gốc, trạng thái phản hồi chạm [tapFeedback]
 * và các tập trạng thái phiên làm việc ([selectedSeatIds], [bookedSeatIds]) để toàn bộ UI
 * và Canvas đọc đồng bộ.
 *
 * Đầu vào:
 * @property showtime Thông tin phim, rạp, phòng chiếu và suất chiếu hiện tại.
 * @property seats Danh sách bất biến 192 đối tượng ghế gốc từ kho dữ liệu giả lập.
 * @property tapFeedback Trạng thái duy nhất của lần chạm gần nhất dùng chung cho footer và vòng nhấn Canvas.
 * @property selectedSeatIds Danh sách mã ghế người dùng đang chọn theo thứ tự chọn (dành cho Phase 3).
 * @property bookedSeatIds Tập mã ghế đã xác nhận đặt trong phiên hiện tại (dành cho Phase 3).
 *
 * Đầu ra:
 * Cung cấp hàm suy dẫn trạng thái hiệu lực [effectiveAvailability], tra cứu [findSeatById],
 * mã ghế đang được nhấn [focusedSeatId] và các số liệu thống kê phòng chiếu.
 */
data class SeatMapUiState(
    val showtime: ShowtimeInfo,
    val seats: List<Seat>,
    val tapFeedback: SeatTapFeedback = SeatTapFeedback.None,
    val selectedSeatIds: List<String> = emptyList(),
    val bookedSeatIds: Set<String> = emptySet(),
) {
    /** Tập tra cứu nhanh các mã ghế đang chọn với độ phức tạp O(1). */
    private val selectedSeatIdSet: Set<String> = selectedSeatIds.toHashSet()

    /** Bảng ánh xạ mã ghế sang [Seat] giúp footer tra cứu O(1) theo [tapFeedback]. */
    private val seatByIdMap: Map<String, Seat> = seats.associateBy(Seat::id)

    /** Mã ghế đang được đánh dấu vòng nhấn trên Canvas, suy dẫn trực tiếp từ [tapFeedback]. */
    val focusedSeatId: String?
        get() = (tapFeedback as? SeatTapFeedback.SeatHit)?.seatId

    /** Tổng số đối tượng ghế trong phòng chiếu. */
    val totalSeatCount: Int
        get() = seats.size

    /** Số lượng ghế đang ở trạng thái còn trống. */
    val availableCount: Int = seats.count { effectiveAvailability(it) == SeatAvailability.AVAILABLE }

    /** Số lượng ghế đang ở trạng thái đã đặt. */
    val reservedCount: Int = seats.count { effectiveAvailability(it) == SeatAvailability.RESERVED }

    /** Số lượng ghế đang ở trạng thái không khả dụng. */
    val unavailableCount: Int = seats.count { effectiveAvailability(it) == SeatAvailability.UNAVAILABLE }

    /** Số lượng ghế thường trong phòng chiếu. */
    val standardSeatCount: Int = seats.count { it.category == SeatCategory.STANDARD }

    /** Số lượng ghế VIP trong phòng chiếu. */
    val vipSeatCount: Int = seats.count { it.category == SeatCategory.VIP }

    /** Số lượng đối tượng ghế đôi trong phòng chiếu. */
    val coupleSeatCount: Int = seats.count { it.category == SeatCategory.COUPLE }

    /**
     * Tra cứu nhanh đối tượng [Seat] theo mã định danh trong trạng thái hiện tại.
     *
     * Tác dụng:
     * Phục vụ hiển thị chi tiết ghế vừa chạm tại footer mà không cần duyệt tuyến tính danh sách.
     *
     * Đầu vào:
     * @param seatId Mã định danh ghế cần tìm.
     *
     * Đầu ra:
     * @return Đối tượng [Seat] tương ứng hoặc `null` nếu không tồn tại.
     */
    fun findSeatById(seatId: String): Seat? = seatByIdMap[seatId]

    /**
     * Suy dẫn trạng thái hiển thị hiệu lực của một ghế tại thời điểm hiện tại.
     *
     * Tác dụng:
     * Ưu tiên trạng thái phiên làm việc ([SeatAvailability.SELECTED], sau đó [SeatAvailability.RESERVED])
     * trước khi quay về [Seat.baseAvailability], bảo đảm dữ liệu gốc không bao giờ bị biến đổi.
     *
     * Đầu vào:
     * @param seat Đối tượng ghế cần xác định trạng thái hiển thị.
     *
     * Đầu ra:
     * @return Trạng thái [SeatAvailability] dùng để lớp vẽ hiển thị ghế đó.
     */
    fun effectiveAvailability(seat: Seat): SeatAvailability = when {
        seat.id in selectedSeatIdSet -> SeatAvailability.SELECTED
        seat.id in bookedSeatIds -> SeatAvailability.RESERVED
        else -> seat.baseAvailability
    }
}
