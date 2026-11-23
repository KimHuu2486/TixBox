package com.tixbox.app.ui.format

import androidx.annotation.StringRes
import com.tixbox.app.R
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.domain.model.SeatSection

/**
 * Tiện ích ánh xạ các kiểu phân loại miền sang mã tài nguyên chuỗi tiếng Việt.
 *
 * Tác dụng:
 * Giữ cho tầng miền (`domain/model`) thuần Kotlin không phụ thuộc Android `R`,
 * đồng thời tập trung toàn bộ ánh xạ nhãn hiển thị vào `strings.xml`.
 *
 * Đầu vào:
 * Nhận các giá trị enum [SeatCategory], [SeatSection] hoặc [SeatAvailability].
 *
 * Đầu ra:
 * Trả về mã tài nguyên `@StringRes` tương ứng để giao diện đọc bằng `stringResource`.
 */
object SeatLabels {
    /**
     * Lấy mã tài nguyên chuỗi tiếng Việt cho hạng ghế.
     *
     * Tác dụng:
     * Ánh xạ [SeatCategory] sang nhãn hiển thị chuẩn trong `strings.xml`.
     *
     * Đầu vào:
     * @param category Hạng ghế cần lấy nhãn hiển thị.
     *
     * Đầu ra:
     * @return Mã tài nguyên `@StringRes` của hạng ghế tương ứng.
     */
    @StringRes
    fun categoryLabelRes(category: SeatCategory): Int = when (category) {
        SeatCategory.STANDARD -> R.string.seat_category_standard
        SeatCategory.VIP -> R.string.seat_category_vip
        SeatCategory.COUPLE -> R.string.seat_category_couple
    }

    /**
     * Lấy mã tài nguyên chuỗi tiếng Việt cho phân khu ghế.
     *
     * Tác dụng:
     * Ánh xạ [SeatSection] sang tên phân khu hiển thị trên Canvas.
     *
     * Đầu vào:
     * @param section Phân khu phòng chiếu cần lấy nhãn.
     *
     * Đầu ra:
     * @return Mã tài nguyên `@StringRes` của phân khu tương ứng.
     */
    @StringRes
    fun sectionLabelRes(section: SeatSection): Int = categoryLabelRes(section.category)

    /**
     * Lấy mã tài nguyên chuỗi tiếng Việt cho trạng thái khả dụng của ghế.
     *
     * Tác dụng:
     * Ánh xạ [SeatAvailability] sang nhãn trạng thái thống nhất cho toàn ứng dụng.
     *
     * Đầu vào:
     * @param availability Trạng thái ghế cần lấy nhãn hiển thị.
     *
     * Đầu ra:
     * @return Mã tài nguyên `@StringRes` của trạng thái tương ứng.
     */
    @StringRes
    fun availabilityLabelRes(availability: SeatAvailability): Int = when (availability) {
        SeatAvailability.AVAILABLE -> R.string.seat_availability_available
        SeatAvailability.SELECTED -> R.string.seat_availability_selected
        SeatAvailability.RESERVED -> R.string.seat_availability_reserved
        SeatAvailability.UNAVAILABLE -> R.string.seat_availability_unavailable
    }
}
