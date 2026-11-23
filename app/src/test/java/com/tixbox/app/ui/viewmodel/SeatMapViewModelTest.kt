package com.tixbox.app.ui.viewmodel

import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.state.SeatTapFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ kiểm thử đơn vị cho [SeatMapViewModel], [SeatMapUiState] và [PriceFormatter].
 *
 * Tác dụng:
 * Xác minh ViewModel cung cấp đúng trạng thái ban đầu gồm 192 ghế và thông tin suất chiếu tiếng Việt,
 * xử lý phản hồi chạm [SeatTapFeedback] từ một nguồn duy nhất mà không biến đổi dữ liệu gốc,
 * và hàm định dạng tiền VND chính xác.
 *
 * Đầu vào:
 * Khởi tạo [SeatMapViewModel] mặc định và các trạng thái [SeatMapUiState] mẫu.
 *
 * Đầu ra:
 * Xác nhận tính đúng đắn của tầng trạng thái và tiện ích định dạng giá vé.
 */
class SeatMapViewModelTest {

    /**
     * Kiểm tra [SeatMapViewModel] khởi tạo `StateFlow` với đầy đủ 192 ghế, thống kê khớp và `tapFeedback = None`.
     *
     * Tác dụng:
     * Xác minh nguồn dữ liệu duy nhất của màn hình sẵn sàng ngay khi mở ứng dụng
     * và tổng các bộ đếm theo hạng/trạng thái bằng chính xác 192.
     *
     * Đầu vào:
     * Giá trị hiện tại của [SeatMapViewModel.uiState].
     *
     * Đầu ra:
     * Xác nhận 192 ghế, phân khu 108/70/14, `tapFeedback == None`, danh sách chọn ban đầu rỗng và suất chiếu không rỗng.
     */
    @Test
    fun initialUiStateContains192SeatsAndConsistentCounts() {
        val viewModel = SeatMapViewModel()
        val state = viewModel.uiState.value

        assertEquals(192, state.totalSeatCount)
        assertEquals(108, state.standardSeatCount)
        assertEquals(70, state.vipSeatCount)
        assertEquals(14, state.coupleSeatCount)
        assertEquals(
            state.totalSeatCount,
            state.availableCount + state.reservedCount + state.unavailableCount,
        )
        assertEquals(SeatTapFeedback.None, state.tapFeedback)
        assertNull(state.focusedSeatId)
        assertTrue(state.selectedSeatIds.isEmpty())
        assertTrue(state.bookedSeatIds.isEmpty())
        assertTrue(state.showtime.movieTitle.isNotBlank())
    }

    /**
     * Kiểm tra [SeatMapViewModel.onCanvasTapped] cập nhật đúng nguồn phản hồi [SeatTapFeedback] mà không chọn ghế.
     *
     * Tác dụng:
     * Xác minh chạm trúng ghế chuyển trạng thái sang [SeatTapFeedback.SeatHit], chạm ghế khác cập nhật mã mới,
     * chạm vùng trống (`null`) hoặc mã không tồn tại chuyển sang [SeatTapFeedback.EmptySpace] và xóa vòng nhấn,
     * đồng thời giữ `selectedSeatIds` rỗng và không sửa `baseAvailability`.
     *
     * Đầu vào:
     * Chuỗi gọi `onCanvasTapped("E5")`, `onCanvasTapped("N3")`, `onCanvasTapped(null)` và `onCanvasTapped("Z99")`.
     *
     * Đầu ra:
     * Xác nhận [SeatMapUiState.tapFeedback] và [SeatMapUiState.focusedSeatId] đồng bộ ở mọi bước.
     */
    @Test
    fun onCanvasTappedUpdatesSingleFeedbackSourceWithoutSelectingSeats() {
        val viewModel = SeatMapViewModel()
        val e5Before = viewModel.uiState.value.findSeatById("E5")!!.baseAvailability

        viewModel.onCanvasTapped("E5")
        assertEquals(SeatTapFeedback.SeatHit("E5"), viewModel.uiState.value.tapFeedback)
        assertEquals("E5", viewModel.uiState.value.focusedSeatId)
        assertTrue(viewModel.uiState.value.selectedSeatIds.isEmpty())
        assertEquals(e5Before, viewModel.uiState.value.findSeatById("E5")!!.baseAvailability)

        viewModel.onCanvasTapped("N3")
        assertEquals(SeatTapFeedback.SeatHit("N3"), viewModel.uiState.value.tapFeedback)
        assertEquals("N3", viewModel.uiState.value.focusedSeatId)

        viewModel.onCanvasTapped(null)
        assertEquals(SeatTapFeedback.EmptySpace, viewModel.uiState.value.tapFeedback)
        assertNull(viewModel.uiState.value.focusedSeatId)

        viewModel.onCanvasTapped("Z99")
        assertEquals(SeatTapFeedback.EmptySpace, viewModel.uiState.value.tapFeedback)
        assertNull(viewModel.uiState.value.focusedSeatId)
    }

    /**
     * Kiểm tra quy tắc suy dẫn trạng thái hiệu lực giữ nguyên dữ liệu gốc của ghế.
     *
     * Tác dụng:
     * Xác minh khi mã ghế xuất hiện trong `selectedSeatIds` thì trạng thái hiệu lực là `SELECTED`,
     * khi xuất hiện trong `bookedSeatIds` là `RESERVED`, trong khi `seat.baseAvailability` không đổi.
     *
     * Đầu vào:
     * Một ghế `AVAILABLE` từ [MockHallRepository] đặt vào hai phiên bản [SeatMapUiState] khác nhau.
     *
     * Đầu ra:
     * Xác nhận ưu tiên `SELECTED` > `RESERVED` > `baseAvailability`.
     */
    @Test
    fun effectiveAvailabilityDerivesSessionStateWithoutMutatingBaseSeat() {
        val repository = MockHallRepository()
        val seats = repository.getSeats()
        val availableSeat = seats.first { it.baseAvailability == SeatAvailability.AVAILABLE }

        val selectedState = SeatMapUiState(
            showtime = repository.getShowtimeInfo(),
            seats = seats,
            selectedSeatIds = listOf(availableSeat.id),
        )
        val bookedState = SeatMapUiState(
            showtime = repository.getShowtimeInfo(),
            seats = seats,
            bookedSeatIds = setOf(availableSeat.id),
        )

        assertEquals(SeatAvailability.SELECTED, selectedState.effectiveAvailability(availableSeat))
        assertEquals(SeatAvailability.RESERVED, bookedState.effectiveAvailability(availableSeat))
        assertEquals(SeatAvailability.AVAILABLE, availableSeat.baseAvailability)
    }

    /**
     * Kiểm tra [PriceFormatter.formatVnd] định dạng đúng chuẩn tiền tệ Việt Nam.
     *
     * Tác dụng:
     * Xác minh dấu chấm phân cách hàng nghìn và hậu tố `" ₫"` cho các mức giá ghế của TixBox.
     *
     * Đầu vào:
     * Các mốc giá `0L`, `75_000L`, `115_000L`, `210_000L` và `1_250_000L`.
     *
     * Đầu ra:
     * Xác nhận chuỗi kết quả khớp chính xác từng ký tự.
     */
    @Test
    fun priceFormatterFormatsVietnameseCurrencyProperly() {
        assertEquals("0 ₫", PriceFormatter.formatVnd(0L))
        assertEquals("75.000 ₫", PriceFormatter.formatVnd(75_000L))
        assertEquals("115.000 ₫", PriceFormatter.formatVnd(115_000L))
        assertEquals("210.000 ₫", PriceFormatter.formatVnd(210_000L))
        assertEquals("1.250.000 ₫", PriceFormatter.formatVnd(1_250_000L))
    }
}
