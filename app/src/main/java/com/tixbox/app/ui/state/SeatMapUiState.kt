package com.tixbox.app.ui.state

import com.tixbox.app.domain.model.Seat
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.domain.model.ShowtimeInfo

/**
 * Trạng thái bất biến đại diện cho nguồn dữ liệu duy nhất của màn hình sơ đồ ghế.
 *
 * Tác dụng:
 * Hợp nhất thông tin suất chiếu, danh sách 192 ghế gốc và các tập trạng thái phiên làm việc
 * ([selectedSeatIds], [bookedSeatIds]) để toàn bộ UI và Canvas đọc đồng bộ.
 * Ở Phase 1, [selectedSeatIds] và [bookedSeatIds] để trống và sẵn sàng mở rộng ở Phase 3.
 *
 * Đầu vào:
 * @property showtime Thông tin phim, rạp, phòng chiếu và suất chiếu hiện tại.
 * @property seats Danh sách bất biến 192 đối tượng ghế gốc từ kho dữ liệu giả lập.
 * @property selectedSeatIds Danh sách mã ghế người dùng đang chọn theo thứ tự chọn (dành cho Phase 3).
 * @property bookedSeatIds Tập mã ghế đã xác nhận đặt trong phiên hiện tại (dành cho Phase 3).
 *
 * Đầu ra:
 * Cung cấp hàm suy dẫn trạng thái hiệu lực [effectiveAvailability] và các số liệu thống kê phòng chiếu.
 */
data class SeatMapUiState(
    val showtime: ShowtimeInfo,
    val seats: List<Seat>,
    val selectedSeatIds: List<String> = emptyList(),
    val bookedSeatIds: Set<String> = emptySet(),
) {
    /** Tập tra cứu nhanh các mã ghế đang chọn với độ phức tạp O(1). */
    private val selectedSeatIdSet: Set<String> = selectedSeatIds.toHashSet()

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
