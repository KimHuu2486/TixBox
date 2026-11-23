package com.tixbox.app.ui.viewmodel

import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.state.SeatMapUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ kiểm thử đơn vị cho [SeatMapViewModel], [SeatMapUiState] và [PriceFormatter].
 *
 * Tác dụng:
 * Xác minh ViewModel cung cấp đúng trạng thái ban đầu gồm 192 ghế và thông tin suất chiếu tiếng Việt,
 * logic suy dẫn trạng thái hiệu lực không biến đổi dữ liệu gốc, và hàm định dạng tiền VND chính xác.
 *
 * Đầu vào:
 * Khởi tạo [SeatMapViewModel] mặc định và các trạng thái [SeatMapUiState] mẫu.
 *
 * Đầu ra:
 * Xác nhận tính đúng đắn của tầng trạng thái và tiện ích định dạng giá vé.
 */
class SeatMapViewModelTest {

    /**
     * Kiểm tra [SeatMapViewModel] khởi tạo `StateFlow` với đầy đủ 192 ghế và thống kê khớp.
     *
     * Tác dụng:
     * Xác minh nguồn dữ liệu duy nhất của màn hình sẵn sàng ngay khi mở ứng dụng
     * và tổng các bộ đếm theo hạng/trạng thái bằng chính xác 192.
     *
     * Đầu vào:
     * Giá trị hiện tại của [SeatMapViewModel.uiState].
     *
     * Đầu ra:
     * Xác nhận 192 ghế, phân khu 108/70/14, danh sách chọn ban đầu rỗng và suất chiếu không rỗng.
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
        assertTrue(state.selectedSeatIds.isEmpty())
        assertTrue(state.bookedSeatIds.isEmpty())
        assertTrue(state.showtime.movieTitle.isNotBlank())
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
