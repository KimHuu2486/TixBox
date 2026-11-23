package com.tixbox.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.ui.state.SeatMapUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel quản lý trạng thái màn hình sơ đồ ghế của TixBox theo kiến trúc MVVM.
 *
 * Tác dụng:
 * Nạp dữ liệu 192 ghế giả lập cùng thông tin suất chiếu từ [MockHallRepository]
 * và phát ra dưới dạng [StateFlow] chỉ đọc làm nguồn dữ liệu duy nhất cho giao diện.
 * Kiến trúc sẵn sàng bổ sung thao tác chọn ghế, lọc, đặt vé và `SavedStateHandle` ở các giai đoạn sau.
 *
 * Đầu vào:
 * @property repository Kho dữ liệu giả lập phòng chiếu; mặc định dùng [MockHallRepository] chuẩn.
 * Chú thích `@JvmOverloads` sinh thêm hàm dựng không tham số để tương thích hoàn toàn với `ViewModelProvider`.
 *
 * Đầu ra:
 * Cung cấp luồng trạng thái [uiState] bất biến cho tầng màn hình Compose.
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
}
