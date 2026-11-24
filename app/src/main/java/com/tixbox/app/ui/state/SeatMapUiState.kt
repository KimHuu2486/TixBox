package com.tixbox.app.ui.state

import com.tixbox.app.domain.model.Seat
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.domain.model.ShowtimeInfo

/**
 * Nguồn trạng thái duy nhất biểu diễn kết quả lần chạm gần nhất trên sơ đồ phòng chiếu.
 *
 * Tác dụng:
 * Đồng bộ đồng thời dòng thông tin ghế vừa chạm trên Bottom Sheet và vòng nhấn `#D84315` trên Canvas
 * mà không tạo thêm trường trùng lặp.
 *
 * Đầu vào:
 * Được phát bởi [com.tixbox.app.ui.viewmodel.SeatMapViewModel].
 *
 * Đầu ra:
 * Một trong ba trạng thái khép kín: [None], [EmptySpace] hoặc [SeatHit].
 */
sealed interface SeatTapFeedback {
    /**
     * Trạng thái ban đầu trước khi người dùng thực hiện thao tác chạm nào lên sơ đồ.
     *
     * Tác dụng:
     * Hiển thị hướng dẫn ngắn bằng tiếng Việt trên Bottom Sheet và không vẽ vòng nhấn trên Canvas.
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
     * Lần chạm gần nhất trúng một đối tượng ghế hợp lệ trên sơ đồ (hoặc đang định vị từ Bottom Sheet).
     *
     * Tác dụng:
     * Mang mã ghế duy nhất để cả lớp vẽ Canvas và Bottom Sheet cùng tra cứu và đồng bộ hiển thị.
     *
     * Đầu vào:
     * @property seatId Mã định danh ổn định của ghế vừa chạm (ví dụ: `"E5"`, `"O7"`).
     *
     * Đầu ra:
     * Trạng thái phản hồi ghế bất biến.
     */
    data class SeatHit(val seatId: String) : SeatTapFeedback
}

/**
 * Kết quả xác nhận đặt vé giả lập cho một phiên chọn ghế.
 *
 * Tác dụng:
 * Đóng gói số lượng đối tượng ghế vừa đặt và tổng tiền tương ứng để màn hình hiển thị thông báo tiếng Việt.
 *
 * Đầu vào:
 * @property seatCount Số đối tượng ghế vừa chuyển sang trạng thái đã đặt.
 * @property totalPriceVnd Tổng giá trị đơn vé giả lập (VND).
 *
 * Đầu ra:
 * Đối tượng kết quả bất biến dùng cho thông báo xác nhận đặt vé.
 */
data class BookingConfirmation(
    val seatCount: Int,
    val totalPriceVnd: Long,
)

/**
 * Trạng thái bất biến đại diện cho nguồn dữ liệu duy nhất của màn hình sơ đồ ghế và Bottom Sheet.
 *
 * Tác dụng:
 * Hợp nhất thông tin suất chiếu, danh sách 192 ghế gốc bất biến, trạng thái phản hồi chạm [tapFeedback],
 * danh sách ghế đang chọn [selectedSeatIds] và tập ghế đã đặt trong phiên [bookedSeatIds] để Canvas
 * và Bottom Sheet luôn đồng bộ hai chiều tức thì.
 *
 * Đầu vào:
 * @property showtime Thông tin phim, rạp, phòng chiếu và suất chiếu hiện tại.
 * @property seats Danh sách bất biến 192 đối tượng ghế gốc từ kho dữ liệu giả lập.
 * @property tapFeedback Trạng thái duy nhất của lần chạm/định vị gần nhất.
 * @property selectedSeatIds Danh sách mã ghế người dùng đang chọn theo đúng thứ tự chọn (không trùng lặp).
 * @property bookedSeatIds Tập mã ghế đã xác nhận đặt giả lập trong phiên hiện tại.
 * @property filter Điều kiện lọc hiện hành theo hạng ghế và trạng thái hiển thị hiệu lực.
 *
 * Đầu ra:
 * Cung cấp danh sách [selectedSeats], tổng tiền [totalPriceVnd], hàm suy dẫn [effectiveAvailability],
 * số ghế khớp lọc [matchingSeatCount], số ghế chọn đang nằm ngoài bộ lọc [hiddenSelectedCount]
 * và các chỉ số thống kê phòng chiếu nhất quán.
 */
data class SeatMapUiState(
    val showtime: ShowtimeInfo,
    val seats: List<Seat>,
    val tapFeedback: SeatTapFeedback = SeatTapFeedback.None,
    val selectedSeatIds: List<String> = emptyList(),
    val bookedSeatIds: Set<String> = emptySet(),
    val filter: SeatFilter = SeatFilter(),
) {
    /** Tập tra cứu nhanh các mã ghế đang chọn với độ phức tạp O(1). */
    private val selectedSeatIdSet: Set<String> = selectedSeatIds.toHashSet()

    /** Bảng ánh xạ mã ghế sang [Seat] giúp tra cứu O(1) theo [tapFeedback] và [selectedSeatIds]. */
    private val seatByIdMap: Map<String, Seat> = seats.associateBy(Seat::id)

    /** Mã ghế đang được đánh dấu vòng nhấn trên Canvas, suy dẫn trực tiếp từ [tapFeedback]. */
    val focusedSeatId: String?
        get() = (tapFeedback as? SeatTapFeedback.SeatHit)?.seatId

    /** Danh sách các đối tượng [Seat] đang được chọn theo đúng thứ tự chọn và không trùng lặp. */
    val selectedSeats: List<Seat> = selectedSeatIds.mapNotNull(seatByIdMap::get)

    /** Tổng số tiền tạm tính (VND) của các ghế đang chọn; mỗi ghế đôi tính một đơn giá. */
    val totalPriceVnd: Long = selectedSeats.sumOf(Seat::priceVnd)

    /** Tổng sức chứa người ngồi của danh sách ghế đang chọn (ghế đôi = 2 chỗ). */
    val totalViewerCapacity: Int = selectedSeats.sumOf(Seat::viewerCapacity)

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

    /** Số lượng đối tượng ghế thỏa mãn điều kiện [filter] hiện tại (192 nếu bộ lọc không bật). */
    val matchingSeatCount: Int = seats.count { matchesFilter(it) }

    /** Số lượng ghế đang được chọn nhưng hiện nằm ngoài bộ lọc và đang bị làm mờ trên Canvas. */
    val hiddenSelectedCount: Int = selectedSeats.count { isSeatDimmed(it) }

    /**
     * Kiểm tra một ghế có thỏa mãn điều kiện [filter] hiện hành hay không.
     *
     * Tác dụng:
     * Đánh giá đối chiếu theo hạng ghế và trạng thái hiệu lực hiện tại của ghế.
     *
     * Đầu vào:
     * @param seat Đối tượng ghế cần kiểm tra điều kiện lọc.
     *
     * Đầu ra:
     * @return `true` nếu ghế phù hợp bộ lọc (hoặc bộ lọc đang tắt); `false` nếu nằm ngoài bộ lọc.
     */
    fun matchesFilter(seat: Seat): Boolean = filter.matches(
        category = seat.category,
        availability = effectiveAvailability(seat),
    )

    /**
     * Kiểm tra một ghế có đang bị làm mờ do nằm ngoài bộ lọc kích hoạt hay không.
     *
     * Tác dụng:
     * Dùng thống nhất cho lớp vẽ Canvas (giảm alpha), hành vi chỉ xem khi chạm và huy hiệu
     * `"Ngoài bộ lọc"` trên Bottom Sheet.
     *
     * Đầu vào:
     * @param seat Đối tượng ghế cần kiểm tra.
     *
     * Đầu ra:
     * @return `true` khi bộ lọc đang bật và [seat] không thỏa mãn [filter].
     */
    fun isSeatDimmed(seat: Seat): Boolean = filter.isActive && !matchesFilter(seat)

    /**
     * Tra cứu nhanh đối tượng [Seat] theo mã định danh trong trạng thái hiện tại.
     *
     * Tác dụng:
     * Phục vụ hiển thị chi tiết ghế vừa chạm hoặc danh sách chọn mà không cần duyệt tuyến tính.
     *
     * Đầu vào:
     * @param seatId Mã định danh ghế cần tìm.
     *
     * Đầu ra:
     * @return Đối tượng [Seat] tương ứng hoặc `null` nếu không tồn tại.
     */
    fun findSeatById(seatId: String): Seat? = seatByIdMap[seatId]

    /**
     * Kiểm tra một mã ghế có vừa được người dùng xác nhận đặt trong phiên hiện tại hay không.
     *
     * Tác dụng:
     * Phân biệt lý do hiển thị giữa ghế đã có khách đặt trước với ghế người dùng vừa đặt mẫu.
     *
     * Đầu vào:
     * @param seatId Mã định danh ghế cần kiểm tra.
     *
     * Đầu ra:
     * @return `true` nếu [seatId] thuộc [bookedSeatIds].
     */
    fun isBookedInSession(seatId: String): Boolean = seatId in bookedSeatIds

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
     * @return Trạng thái [SeatAvailability] dùng để lớp vẽ và Bottom Sheet hiển thị ghế đó.
     */
    fun effectiveAvailability(seat: Seat): SeatAvailability = when {
        seat.id in selectedSeatIdSet -> SeatAvailability.SELECTED
        seat.id in bookedSeatIds -> SeatAvailability.RESERVED
        else -> seat.baseAvailability
    }
}
