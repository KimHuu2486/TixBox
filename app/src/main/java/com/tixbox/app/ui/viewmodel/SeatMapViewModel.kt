package com.tixbox.app.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.ui.state.BookingConfirmation
import com.tixbox.app.ui.state.SeatFilter
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.state.SeatTapFeedback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel dùng chung giữa Canvas và Bottom Sheet theo kiến trúc MVVM kèm [SavedStateHandle].
 *
 * Tác dụng:
 * Quản lý toàn bộ nghiệp vụ chọn/bỏ chọn ghế, xóa ghế từ Bottom Sheet, định vị xem thông tin,
 * xác nhận đặt vé giả lập và lưu bền vững trạng thái phiên vào [SavedStateHandle] dưới dạng
 * các kiểu tương thích `Bundle` (`ArrayList<String>`, `String`) để giữ nguyên lựa chọn khi xoay
 * màn hình hoặc tái tạo Activity. Dữ liệu gốc từ [MockHallRepository] luôn được giữ bất biến.
 *
 * Đầu vào:
 * @property savedStateHandle Tay cầm lưu trạng thái vòng đời Android do `SavedStateViewModelFactory` cấp.
 * @property repository Kho dữ liệu giả lập 192 ghế (mặc định dùng [MockHallRepository] chuẩn).
 *
 * Đầu ra:
 * Phát luồng trạng thái duy nhất [uiState] và các hàm xử lý thao tác hai chiều Canvas ↔ Bottom Sheet.
 */
class SeatMapViewModel internal constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: MockHallRepository,
) : ViewModel() {

    /**
     * Hàm dựng công khai 1 tham số tương thích trực tiếp với `SavedStateViewModelFactory`.
     *
     * Tác dụng:
     * Cho phép `ViewModelProvider(activity)[SeatMapViewModel::class.java]` khởi tạo ViewModel
     * gắn [SavedStateHandle] mà không cần viết Factory riêng và tránh lỗi `NoSuchMethodException`.
     *
     * Đầu vào:
     * @param savedStateHandle Tay cầm lưu trạng thái phiên do hệ thống Android truyền vào.
     *
     * Đầu ra:
     * Thể hiện [SeatMapViewModel] đã khôi phục và làm sạch trạng thái từ [savedStateHandle].
     */
    constructor(savedStateHandle: SavedStateHandle) : this(
        savedStateHandle = savedStateHandle,
        repository = MockHallRepository(),
    )

    /** Luồng trạng thái nội bộ chỉ cho phép cập nhật qua [updateState]. */
    private val _uiState = MutableStateFlow(restoreSanitizedState())

    /** Luồng trạng thái công khai chỉ đọc làm nguồn dữ liệu duy nhất cho Canvas và Bottom Sheet. */
    val uiState: StateFlow<SeatMapUiState> = _uiState.asStateFlow()

    init {
        persistState(_uiState.value)
    }

    /**
     * Xử lý một lần chạm hợp lệ lên bề mặt Canvas.
     *
     * Tác dụng:
     * Chạm ghế `AVAILABLE` sẽ thêm vào danh sách chọn (`SELECTED`); chạm ghế `SELECTED` sẽ bỏ chọn
     * và tự động khôi phục trạng thái gốc `AVAILABLE`; chạm ghế `RESERVED` hoặc `UNAVAILABLE` chỉ cập nhật
     * [SeatTapFeedback.SeatHit] để xem thông tin/lý do mà không thay đổi danh sách chọn; chạm vùng trống
     * (`seatId == null`) đặt [SeatTapFeedback.EmptySpace] và giữ nguyên danh sách chọn.
     *
     * Đầu vào:
     * @param seatId Mã ghế trả về từ [com.tixbox.app.geometry.SeatHitTester], hoặc `null` nếu chạm vùng trống.
     *
     * Đầu ra:
     * Cập nhật [uiState] và ghi bền vững vào [savedStateHandle].
     */
    fun onCanvasTapped(seatId: String?) {
        val seat = seatId?.let(repository::findSeatById)
        if (seat == null) {
            updateState { it.copy(tapFeedback = SeatTapFeedback.EmptySpace) }
            return
        }
        updateState { current ->
            val nextSelected = if (current.isSeatDimmed(seat)) {
                // Ghế bị làm mờ ngoài bộ lọc chỉ xem thông tin khi chạm, không thay đổi danh sách chọn.
                current.selectedSeatIds
            } else {
                when (current.effectiveAvailability(seat)) {
                    SeatAvailability.AVAILABLE -> current.selectedSeatIds + seat.id
                    SeatAvailability.SELECTED -> current.selectedSeatIds - seat.id
                    SeatAvailability.RESERVED, SeatAvailability.UNAVAILABLE -> current.selectedSeatIds
                }
            }
            current.copy(
                selectedSeatIds = nextSelected,
                tapFeedback = SeatTapFeedback.SeatHit(seatId = seat.id),
            )
        }
    }

    /**
     * Bật hoặc tắt một tiêu chí lọc theo hạng ghế mà không làm mất danh sách ghế đang chọn.
     *
     * Tác dụng:
     * Cập nhật tập [SeatFilter.categories] theo quy tắc bật/tắt (toggle) và ghi bền vững vào [savedStateHandle].
     *
     * Đầu vào:
     * @param category Hạng ghế cần thêm hoặc gỡ khỏi bộ lọc hiện hành.
     *
     * Đầu ra:
     * Phát [uiState] mới với bộ lọc đã cập nhật và giữ nguyên `selectedSeatIds`.
     */
    fun toggleCategoryFilter(category: SeatCategory) {
        updateState { current ->
            val updatedCategories = if (category in current.filter.categories) {
                current.filter.categories - category
            } else {
                current.filter.categories + category
            }
            current.copy(filter = current.filter.copy(categories = updatedCategories))
        }
    }

    /**
     * Bật hoặc tắt một tiêu chí lọc theo trạng thái hiển thị hiệu lực của ghế.
     *
     * Tác dụng:
     * Cập nhật tập [SeatFilter.availabilities] theo quy tắc bật/tắt (toggle) và lưu bền vững
     * vào [savedStateHandle] mà không thay đổi danh sách chọn.
     *
     * Đầu vào:
     * @param availability Trạng thái ghế cần thêm hoặc gỡ khỏi bộ lọc hiện hành.
     *
     * Đầu ra:
     * Phát [uiState] mới với bộ lọc trạng thái đã cập nhật.
     */
    fun toggleAvailabilityFilter(availability: SeatAvailability) {
        updateState { current ->
            val updatedAvailabilities = if (availability in current.filter.availabilities) {
                current.filter.availabilities - availability
            } else {
                current.filter.availabilities + availability
            }
            current.copy(filter = current.filter.copy(availabilities = updatedAvailabilities))
        }
    }

    /**
     * Xóa toàn bộ điều kiện lọc đang bật để hiển thị rõ trở lại cả 192 ghế trên Canvas.
     *
     * Tác dụng:
     * Đặt [SeatMapUiState.filter] về trạng thái rỗng mặc định và giữ nguyên danh sách ghế đang chọn.
     *
     * Đầu vào:
     * Không nhận tham số.
     *
     * Đầu ra:
     * Cập nhật [uiState] và [savedStateHandle] nếu bộ lọc hiện đang bật.
     */
    fun clearFilter() {
        if (!_uiState.value.filter.isActive) return
        updateState { it.copy(filter = SeatFilter()) }
    }

    /**
     * Đánh dấu xem chi tiết và làm nổi bật một ghế mà không thay đổi trạng thái chọn.
     *
     * Tác dụng:
     * Được gọi khi người dùng chạm vào một mục trong danh sách Bottom Sheet để định vị ghế trên Canvas.
     *
     * Đầu vào:
     * @param seatId Mã ghế cần làm nổi bật.
     *
     * Đầu ra:
     * Cập nhật [SeatMapUiState.tapFeedback] sang [SeatTapFeedback.SeatHit] nếu mã ghế hợp lệ.
     */
    fun inspectSeat(seatId: String) {
        if (repository.findSeatById(seatId) == null) return
        updateState { it.copy(tapFeedback = SeatTapFeedback.SeatHit(seatId = seatId)) }
    }

    /**
     * Xóa một ghế khỏi danh sách đang chọn từ Bottom Sheet.
     *
     * Tác dụng:
     * Đồng bộ ngay lập tức về Canvas để ghế trở về trạng thái gốc `AVAILABLE` và giảm tổng tiền.
     *
     * Đầu vào:
     * @param seatId Mã ghế cần bỏ chọn.
     *
     * Đầu ra:
     * Cập nhật [uiState] với [seatId] đã bị loại khỏi `selectedSeatIds` và lưu vào [savedStateHandle].
     */
    fun removeSelectedSeat(seatId: String) {
        if (seatId !in _uiState.value.selectedSeatIds) return
        updateState { current ->
            current.copy(selectedSeatIds = current.selectedSeatIds - seatId)
        }
    }

    /**
     * Xóa toàn bộ danh sách ghế đang chọn trong phiên hiện tại.
     *
     * Tác dụng:
     * Đưa tất cả ghế đang chọn về trạng thái gốc `AVAILABLE` trên Canvas và đặt tổng tiền về `0 ₫`.
     *
     * Đầu vào:
     * Không nhận tham số.
     *
     * Đầu ra:
     * Làm rỗng `selectedSeatIds` nếu hiện đang có ghế được chọn và lưu vào [savedStateHandle].
     */
    fun clearSelection() {
        if (_uiState.value.selectedSeatIds.isEmpty()) return
        updateState { it.copy(selectedSeatIds = emptyList()) }
    }

    /**
     * Xác nhận đặt vé giả lập cho toàn bộ ghế đang nằm trong danh sách chọn.
     *
     * Tác dụng:
     * Chuyển toàn bộ `selectedSeatIds` sang `bookedSeatIds` (hiển thị thành `RESERVED` trên Canvas
     * mà không biến đổi danh sách ghế gốc trong [repository]), xóa danh sách đang chọn và trả về
     * thông tin tóm tắt để hiển thị thông báo tiếng Việt.
     *
     * Đầu vào:
     * Đọc danh sách ghế đang chọn hiện tại từ [uiState].
     *
     * Đầu ra:
     * @return [BookingConfirmation] chứa số ghế và tổng tiền vừa đặt, hoặc `null` nếu chưa chọn ghế nào.
     */
    fun confirmBooking(): BookingConfirmation? {
        val current = _uiState.value
        if (current.selectedSeatIds.isEmpty()) return null
        val confirmation = BookingConfirmation(
            seatCount = current.selectedSeats.size,
            totalPriceVnd = current.totalPriceVnd,
        )
        updateState { state ->
            state.copy(
                bookedSeatIds = state.bookedSeatIds + state.selectedSeatIds,
                selectedSeatIds = emptyList(),
                tapFeedback = SeatTapFeedback.None,
            )
        }
        return confirmation
    }

    /**
     * Khôi phục và làm sạch toàn bộ trạng thái phiên từ [savedStateHandle].
     *
     * Tác dụng:
     * Đọc các khóa tương thích `Bundle`, loại bỏ mã lạ, mã trùng, ghế vốn đã đặt hoặc bị khóa
     * khỏi cả `bookedSeatIds` lẫn `selectedSeatIds`, đồng thời loại các ghế đã đặt trong phiên
     * khỏi `selectedSeatIds` để bảo đảm tính nhất quán tuyệt đối.
     *
     * Đầu vào:
     * Đọc từ [savedStateHandle] và kiểm tra hợp lệ đối chiếu với [repository].
     *
     * Đầu ra:
     * @return Thể hiện [SeatMapUiState] hợp lệ đã được làm sạch hoàn toàn.
     */
    private fun restoreSanitizedState(): SeatMapUiState {
        val rawBooked = savedStateHandle.get<ArrayList<String>>(KEY_BOOKED_IDS).orEmpty()
        val cleanBooked = rawBooked.filterTo(LinkedHashSet()) { id ->
            val seat = repository.findSeatById(id)
            seat != null && seat.baseAvailability == SeatAvailability.AVAILABLE
        }

        val rawSelected = savedStateHandle.get<ArrayList<String>>(KEY_SELECTED_IDS).orEmpty()
        val cleanSelected = rawSelected.asSequence()
            .filter { id ->
                val seat = repository.findSeatById(id)
                seat != null &&
                    seat.baseAvailability == SeatAvailability.AVAILABLE &&
                    id !in cleanBooked
            }
            .distinct()
            .toList()

        val rawKind = savedStateHandle.get<String>(KEY_TAP_FEEDBACK_KIND)
        val rawSeatId = savedStateHandle.get<String>(KEY_TAP_FEEDBACK_SEAT_ID)
        val cleanFeedback = when (rawKind) {
            FEEDBACK_KIND_SEAT -> {
                if (rawSeatId != null && repository.findSeatById(rawSeatId) != null) {
                    SeatTapFeedback.SeatHit(seatId = rawSeatId)
                } else {
                    SeatTapFeedback.None
                }
            }
            FEEDBACK_KIND_EMPTY -> SeatTapFeedback.EmptySpace
            else -> SeatTapFeedback.None
        }

        val rawCategories = savedStateHandle.get<ArrayList<String>>(KEY_FILTER_CATEGORIES).orEmpty()
        val cleanCategories = rawCategories.mapNotNullTo(LinkedHashSet()) { name ->
            SeatCategory.entries.firstOrNull { it.name == name }
        }
        val rawAvailabilities = savedStateHandle.get<ArrayList<String>>(KEY_FILTER_AVAILABILITIES).orEmpty()
        val cleanAvailabilities = rawAvailabilities.mapNotNullTo(LinkedHashSet()) { name ->
            SeatAvailability.entries.firstOrNull { it.name == name }
        }

        return SeatMapUiState(
            showtime = repository.getShowtimeInfo(),
            seats = repository.getSeats(),
            tapFeedback = cleanFeedback,
            selectedSeatIds = cleanSelected,
            bookedSeatIds = cleanBooked,
            filter = SeatFilter(
                categories = cleanCategories,
                availabilities = cleanAvailabilities,
            ),
        )
    }

    /**
     * Cập nhật trạng thái mới và đồng bộ tức thì xuống [savedStateHandle].
     *
     * Tác dụng:
     * Tập trung mọi phép biến đổi trạng thái vào một đường dẫn duy nhất để không bỏ sót việc lưu `Bundle`.
     *
     * Đầu vào:
     * @param transform Hàm thuần ánh xạ trạng thái hiện tại sang trạng thái mới.
     *
     * Đầu ra:
     * Ghi nhận trạng thái mới vào [_uiState] và [savedStateHandle].
     */
    private inline fun updateState(transform: (SeatMapUiState) -> SeatMapUiState) {
        val next = transform(_uiState.value)
        _uiState.value = next
        persistState(next)
    }

    /**
     * Lưu các trường phiên của [state] vào [savedStateHandle] bằng kiểu tương thích `Bundle`.
     *
     * Tác dụng:
     * Chuyển đổi sang `ArrayList<String>` và `String` để Android có thể tuần tự hóa an toàn khi tái tạo Activity.
     *
     * Đầu vào:
     * @param state Trạng thái UI hiện hành cần lưu.
     *
     * Đầu ra:
     * Ghi các khóa trạng thái vào [savedStateHandle].
     */
    private fun persistState(state: SeatMapUiState) {
        savedStateHandle[KEY_SELECTED_IDS] = ArrayList(state.selectedSeatIds)
        savedStateHandle[KEY_BOOKED_IDS] = ArrayList(state.bookedSeatIds)
        savedStateHandle[KEY_FILTER_CATEGORIES] = ArrayList(state.filter.categories.map(SeatCategory::name))
        savedStateHandle[KEY_FILTER_AVAILABILITIES] = ArrayList(state.filter.availabilities.map(SeatAvailability::name))
        when (val feedback = state.tapFeedback) {
            SeatTapFeedback.None -> {
                savedStateHandle[KEY_TAP_FEEDBACK_KIND] = FEEDBACK_KIND_NONE
                savedStateHandle[KEY_TAP_FEEDBACK_SEAT_ID] = null
            }
            SeatTapFeedback.EmptySpace -> {
                savedStateHandle[KEY_TAP_FEEDBACK_KIND] = FEEDBACK_KIND_EMPTY
                savedStateHandle[KEY_TAP_FEEDBACK_SEAT_ID] = null
            }
            is SeatTapFeedback.SeatHit -> {
                savedStateHandle[KEY_TAP_FEEDBACK_KIND] = FEEDBACK_KIND_SEAT
                savedStateHandle[KEY_TAP_FEEDBACK_SEAT_ID] = feedback.seatId
            }
        }
    }

    /**
     * Các hằng số khóa `Bundle` dùng để lưu và khôi phục trạng thái trong [SavedStateHandle].
     *
     * Tác dụng:
     * Chia sẻ tên khóa cố định giữa lớp sản phẩm và bộ kiểm thử khôi phục trạng thái.
     *
     * Đầu vào:
     * Không nhận tham số khởi tạo.
     *
     * Đầu ra:
     * Các hằng số chuỗi khóa và mã loại phản hồi chạm.
     */
    companion object {
        /** Khóa lưu `ArrayList<String>` danh sách mã ghế đang chọn. */
        internal const val KEY_SELECTED_IDS = "tixbox_selected_ids"

        /** Khóa lưu `ArrayList<String>` tập mã ghế đã xác nhận đặt trong phiên. */
        internal const val KEY_BOOKED_IDS = "tixbox_booked_ids"

        /** Khóa lưu chuỗi loại phản hồi chạm (`NONE`, `EMPTY`, `SEAT`). */
        internal const val KEY_TAP_FEEDBACK_KIND = "tixbox_tap_feedback_kind"

        /** Khóa lưu mã ghế của phản hồi `SeatHit` hoặc `null`. */
        internal const val KEY_TAP_FEEDBACK_SEAT_ID = "tixbox_tap_feedback_seat_id"

        /** Khóa lưu `ArrayList<String>` tên enum các hạng ghế đang bật lọc. */
        internal const val KEY_FILTER_CATEGORIES = "tixbox_filter_categories"

        /** Khóa lưu `ArrayList<String>` tên enum các trạng thái ghế đang bật lọc. */
        internal const val KEY_FILTER_AVAILABILITIES = "tixbox_filter_availabilities"

        internal const val FEEDBACK_KIND_NONE = "NONE"
        internal const val FEEDBACK_KIND_EMPTY = "EMPTY"
        internal const val FEEDBACK_KIND_SEAT = "SEAT"
    }
}
