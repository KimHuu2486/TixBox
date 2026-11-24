package com.tixbox.app.ui.state

import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory

/**
 * Điều kiện lọc ghế bất biến theo hạng ghế và trạng thái hiển thị hiệu lực.
 *
 * Tác dụng:
 * Cho phép kết hợp nhiều tiêu chí theo quy tắc logic `OR` bên trong cùng một nhóm
 * (ví dụ: `Ghế thường` HOẶC `Ghế VIP`) và `AND` giữa hai nhóm hạng ghế và trạng thái
 * (ví dụ: (`Ghế VIP` HOẶC `Ghế đôi`) VÀ `Còn trống`). Khi cả hai tập đều rỗng, bộ lọc
 * ở trạng thái không kích hoạt và khớp toàn bộ 192 ghế.
 *
 * Đầu vào:
 * @property categories Tập các [SeatCategory] đang được bật lọc (rỗng nghĩa là chấp nhận mọi hạng ghế).
 * @property availabilities Tập các [SeatAvailability] đang được bật lọc (rỗng nghĩa là chấp nhận mọi trạng thái).
 *
 * Đầu ra:
 * Cung cấp thuộc tính [isActive] và hàm kiểm tra khớp [matches] thuần khiết, không phụ thuộc UI.
 */
data class SeatFilter(
    val categories: Set<SeatCategory> = emptySet(),
    val availabilities: Set<SeatAvailability> = emptySet(),
) {
    /** `true` khi có ít nhất một điều kiện lọc theo hạng ghế hoặc theo trạng thái đang được bật. */
    val isActive: Boolean
        get() = categories.isNotEmpty() || availabilities.isNotEmpty()

    /**
     * Kiểm tra một cặp hạng ghế và trạng thái hiệu lực có thỏa mãn bộ lọc hiện hành hay không.
     *
     * Tác dụng:
     * Áp dụng quy tắc `OR` trong từng nhóm và `AND` giữa hai nhóm; luôn trả về `true` nếu bộ lọc rỗng.
     *
     * Đầu vào:
     * @param category Hạng ghế cần kiểm tra.
     * @param availability Trạng thái hiển thị hiệu lực hiện tại của ghế.
     *
     * Đầu ra:
     * @return `true` nếu ghế phù hợp với toàn bộ điều kiện lọc đang bật; `false` nếu bị làm mờ ngoài bộ lọc.
     */
    fun matches(
        category: SeatCategory,
        availability: SeatAvailability,
    ): Boolean {
        val categoryMatches = categories.isEmpty() || category in categories
        val availabilityMatches = availabilities.isEmpty() || availability in availabilities
        return categoryMatches && availabilityMatches
    }
}
