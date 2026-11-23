package com.tixbox.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.state.SeatTapFeedback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel quản lý trạng thái màn hình sơ đồ ghế của TixBox theo kiến trúc MVVM.
 *
 * Tác dụng:
 * Nạp dữ liệu 192 ghế giả lập cùng thông tin suất chiếu từ [MockHallRepository],
 * xử lý kết quả chạm kiểm chứng vị trí ở Phase 2 thông qua [onCanvasTapped] và phát
 * trạng thái bất biến qua [StateFlow] làm nguồn dữ liệu duy nhất cho giao diện.
 * (Chọn/bỏ chọn, tính tiền và `SavedStateHandle` sẽ được bổ sung ở Phase 3.)
 *
 * Đầu vào:
 * @property repository Kho dữ liệu giả lập phòng chiếu; mặc định dùng [MockHallRepository] chuẩn.
 * Chú thích `@JvmOverloads` sinh thêm hàm dựng không tham số để tương thích hoàn toàn với `ViewModelProvider`.
 *
 * Đầu ra:
 * Cung cấp luồng trạng thái [uiState] bất biến và hàm cập nhật phản hồi chạm [onCanvasTapped].
 */
class SeatMapViewModel @JvmOverloads constructor(
    private val repository: MockHallRepository = MockHallRepository(),
) : ViewModel() {

    /** Luồng trạng thái nội bộ chỉ cho phép thay đổi trong nội bộ ViewModel. */
    private val _uiState = MutableStateFlow(
        SeatMapUiState(
            showtime = repository.getShowtimeInfo(),
            seats = repository.getSeats(),
        ),
    )

    /** Luồng trạng thái công khai chỉ đọc cung cấp dữ liệu phòng chiếu cho giao diện. */
    val uiState: StateFlow<SeatMapUiState> = _uiState.asStateFlow()

    /**
     * Ghi nhận kết quả một lần chạm hợp lệ lên Canvas để cập nhật nguồn phản hồi [SeatTapFeedback].
     *
     * Tác dụng:
     * Cập nhật [SeatMapUiState.tapFeedback] sang [SeatTapFeedback.SeatHit] nếu [seatId] hợp lệ
     * hoặc [SeatTapFeedback.EmptySpace] nếu người dùng chạm lối đi/vùng trống.
     * Không làm thay đổi `selectedSeatIds`, `bookedSeatIds` hay trạng thái gốc của ghế.
     *
     * Đầu vào:
     * @param seatId Mã ghế trả về từ [com.tixbox.app.geometry.SeatHitTester], hoặc `null` nếu không trúng ghế nào.
     *
     * Đầu ra:
     * Cập nhật giá trị mới cho [uiState] để footer và vòng nhấn Canvas đồng bộ tức thì.
     */
    fun onCanvasTapped(seatId: String?) {
        val nextFeedback = if (seatId != null && repository.findSeatById(seatId) != null) {
            SeatTapFeedback.SeatHit(seatId = seatId)
        } else {
            SeatTapFeedback.EmptySpace
        }
        _uiState.value = _uiState.value.copy(tapFeedback = nextFeedback)
    }
}
