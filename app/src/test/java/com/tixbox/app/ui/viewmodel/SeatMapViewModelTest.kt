package com.tixbox.app.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.state.SeatFilter
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.state.SeatTapFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ kiểm thử đơn vị cho [SeatMapViewModel], [SeatMapUiState] và [PriceFormatter].
 *
 * Tác dụng:
 * Xác minh ViewModel cung cấp đúng trạng thái ban đầu gồm 192 ghế và thông tin suất chiếu tiếng Việt,
 * xử lý đầy đủ nghiệp vụ chọn/bỏ chọn ghế, ghế đã đặt/khóa chỉ xem thông tin, tính tổng tiền (kể cả ghế đôi),
 * xóa ghế, bỏ chọn hết, xác nhận đặt vé giả lập, lưu/khôi phục qua [SavedStateHandle] và làm sạch dữ liệu bẩn.
 *
 * Đầu vào:
 * Khởi tạo [SeatMapViewModel] với [SavedStateHandle] trống hoặc chứa dữ liệu lưu mẫu/bẩn.
 *
 * Đầu ra:
 * Xác nhận tính đúng đắn của toàn bộ tầng trạng thái và nghiệp vụ Phase 3.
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
     * Xác nhận 192 ghế, phân khu 108/70/14, `tapFeedback == None`, danh sách chọn ban đầu rỗng, tổng tiền `0L`.
     */
    @Test
    fun initialUiStateContains192SeatsAndConsistentCounts() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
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
        assertEquals(0L, state.totalPriceVnd)
        assertEquals(0, state.totalViewerCapacity)
        assertTrue(state.showtime.movieTitle.isNotBlank())
    }

    /**
     * Ca P3-S1a: Chạm ghế còn trống sẽ chọn (`SELECTED`), chạm lại sẽ bỏ chọn về đúng trạng thái gốc `AVAILABLE`;
     * ghế đã đặt hoặc không khả dụng chỉ hiển thị thông tin mà không thêm vào danh sách chọn.
     *
     * Tác dụng:
     * Bảo đảm dữ liệu mock gốc luôn bất biến và tổng tiền chỉ tính từ các ghế hợp lệ đang chọn.
     *
     * Đầu vào:
     * Một ghế Thường còn trống, một ghế VIP còn trống, một ghế Đôi còn trống, một ghế `RESERVED`
     * và một ghế `UNAVAILABLE` lấy trực tiếp từ [MockHallRepository].
     *
     * Đầu ra:
     * Xác nhận chọn/bỏ chọn đúng, tổng tiền cộng đúng `75.000 + 115.000 + 210.000 = 400.000 ₫`,
     * ghế đôi tính 1 đối tượng / 1 đơn giá / 2 chỗ ngồi và dữ liệu gốc `baseAvailability` không đổi.
     */
    @Test
    fun tapSelectionTogglePricingAndReadOnlyNonAvailableSeats() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        val initialSeats = viewModel.uiState.value.seats
        val standardSeat = initialSeats.first {
            it.category == SeatCategory.STANDARD && it.baseAvailability == SeatAvailability.AVAILABLE
        }
        val vipSeat = initialSeats.first {
            it.category == SeatCategory.VIP && it.baseAvailability == SeatAvailability.AVAILABLE
        }
        val coupleSeat = initialSeats.first {
            it.category == SeatCategory.COUPLE && it.baseAvailability == SeatAvailability.AVAILABLE
        }
        val reservedSeat = initialSeats.first { it.baseAvailability == SeatAvailability.RESERVED }
        val unavailableSeat = initialSeats.first { it.baseAvailability == SeatAvailability.UNAVAILABLE }

        // Chọn lần lượt 3 hạng ghế khác nhau.
        viewModel.onCanvasTapped(standardSeat.id)
        viewModel.onCanvasTapped(vipSeat.id)
        viewModel.onCanvasTapped(coupleSeat.id)

        val afterSelect = viewModel.uiState.value
        assertEquals(listOf(standardSeat.id, vipSeat.id, coupleSeat.id), afterSelect.selectedSeatIds)
        assertEquals(3, afterSelect.selectedSeats.size)
        assertEquals(75_000L + 115_000L + 210_000L, afterSelect.totalPriceVnd)
        assertEquals(4, afterSelect.totalViewerCapacity)
        assertEquals(SeatAvailability.SELECTED, afterSelect.effectiveAvailability(standardSeat))
        assertEquals(SeatAvailability.SELECTED, afterSelect.effectiveAvailability(coupleSeat))
        assertEquals(SeatAvailability.AVAILABLE, standardSeat.baseAvailability)
        assertEquals(SeatAvailability.AVAILABLE, coupleSeat.baseAvailability)

        // Chạm lại ghế VIP đang chọn → bỏ chọn và trở về AVAILABLE.
        viewModel.onCanvasTapped(vipSeat.id)
        val afterDeselect = viewModel.uiState.value
        assertEquals(listOf(standardSeat.id, coupleSeat.id), afterDeselect.selectedSeatIds)
        assertEquals(SeatAvailability.AVAILABLE, afterDeselect.effectiveAvailability(vipSeat))
        assertEquals(75_000L + 210_000L, afterDeselect.totalPriceVnd)
        assertEquals(SeatTapFeedback.SeatHit(vipSeat.id), afterDeselect.tapFeedback)

        // Chạm ghế RESERVED và UNAVAILABLE: chỉ đổi tapFeedback để xem thông tin, không thay đổi danh sách chọn.
        viewModel.onCanvasTapped(reservedSeat.id)
        assertEquals(SeatTapFeedback.SeatHit(reservedSeat.id), viewModel.uiState.value.tapFeedback)
        assertEquals(listOf(standardSeat.id, coupleSeat.id), viewModel.uiState.value.selectedSeatIds)

        viewModel.onCanvasTapped(unavailableSeat.id)
        assertEquals(SeatTapFeedback.SeatHit(unavailableSeat.id), viewModel.uiState.value.tapFeedback)
        assertEquals(listOf(standardSeat.id, coupleSeat.id), viewModel.uiState.value.selectedSeatIds)

        // Chạm vùng trống hoặc mã lạ: đặt EmptySpace nhưng giữ nguyên danh sách đang chọn.
        viewModel.onCanvasTapped(null)
        assertEquals(SeatTapFeedback.EmptySpace, viewModel.uiState.value.tapFeedback)
        assertEquals(listOf(standardSeat.id, coupleSeat.id), viewModel.uiState.value.selectedSeatIds)

        viewModel.onCanvasTapped("Z99")
        assertEquals(SeatTapFeedback.EmptySpace, viewModel.uiState.value.tapFeedback)
        assertEquals(listOf(standardSeat.id, coupleSeat.id), viewModel.uiState.value.selectedSeatIds)
    }

    /**
     * Ca P3-S1b: Kiểm tra các thao tác từ Bottom Sheet: [SeatMapViewModel.inspectSeat],
     * [SeatMapViewModel.removeSelectedSeat], [SeatMapViewModel.clearSelection] và [SeatMapViewModel.confirmBooking].
     *
     * Tác dụng:
     * Xác minh đồng bộ hai chiều giữa Bottom Sheet và Canvas, đặt vé giả lập chuyển ghế sang `RESERVED`
     * mà không sửa dữ liệu gốc và sau đó chạm vào ghế vừa đặt chỉ xem thông tin.
     *
     * Đầu vào:
     * Chọn 3 ghế còn trống, thực hiện định vị, xóa 1 ghế, xác nhận đặt vé rồi kiểm tra đặt khi rỗng.
     *
     * Đầu ra:
     * Xác nhận `BookingConfirmation` khớp số ghế/tổng tiền, ghế vừa đặt có `isBookedInSession == true`
     * và không thể chọn lại, còn `clearSelection` xóa sạch danh sách chọn.
     */
    @Test
    fun bottomSheetActionsAndMockBookingUpdateStateConsistently() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        val availables = viewModel.uiState.value.seats
            .filter { it.baseAvailability == SeatAvailability.AVAILABLE }
        val s1 = availables[0]
        val s2 = availables[1]
        val s3 = availables[2]

        viewModel.onCanvasTapped(s1.id)
        viewModel.onCanvasTapped(s2.id)
        viewModel.onCanvasTapped(s3.id)

        // Định vị ghế chỉ cập nhật tapFeedback, không bỏ chọn ghế.
        viewModel.inspectSeat(s1.id)
        assertEquals(SeatTapFeedback.SeatHit(s1.id), viewModel.uiState.value.tapFeedback)
        assertEquals(listOf(s1.id, s2.id, s3.id), viewModel.uiState.value.selectedSeatIds)

        // Xóa 1 ghế từ Bottom Sheet.
        viewModel.removeSelectedSeat(s2.id)
        assertEquals(listOf(s1.id, s3.id), viewModel.uiState.value.selectedSeatIds)
        assertEquals(SeatAvailability.AVAILABLE, viewModel.uiState.value.effectiveAvailability(s2))

        // Xác nhận đặt vé giả lập.
        val expectedTotal = s1.priceVnd + s3.priceVnd
        val confirmation = viewModel.confirmBooking()
        assertNotNull(confirmation)
        assertEquals(2, confirmation!!.seatCount)
        assertEquals(expectedTotal, confirmation.totalPriceVnd)

        val afterBook = viewModel.uiState.value
        assertTrue(afterBook.selectedSeatIds.isEmpty())
        assertEquals(0L, afterBook.totalPriceVnd)
        assertEquals(SeatTapFeedback.None, afterBook.tapFeedback)
        assertTrue(afterBook.isBookedInSession(s1.id))
        assertTrue(afterBook.isBookedInSession(s3.id))
        assertFalse(afterBook.isBookedInSession(s2.id))
        assertEquals(SeatAvailability.RESERVED, afterBook.effectiveAvailability(s1))
        assertEquals(SeatAvailability.AVAILABLE, s1.baseAvailability)

        // Chạm lại ghế vừa đặt không thể chọn lại.
        viewModel.onCanvasTapped(s1.id)
        assertTrue(viewModel.uiState.value.selectedSeatIds.isEmpty())
        assertEquals(SeatTapFeedback.SeatHit(s1.id), viewModel.uiState.value.tapFeedback)

        // Đặt vé khi chưa chọn ghế trả null.
        assertNull(viewModel.confirmBooking())

        // Chọn lại s2 rồi gọi clearSelection.
        viewModel.onCanvasTapped(s2.id)
        assertEquals(listOf(s2.id), viewModel.uiState.value.selectedSeatIds)
        viewModel.clearSelection()
        assertTrue(viewModel.uiState.value.selectedSeatIds.isEmpty())
        assertEquals(0L, viewModel.uiState.value.totalPriceVnd)
    }

    /**
     * Ca P3-S1c: Lưu và khôi phục trạng thái đầy đủ qua [SavedStateHandle] sang một [SeatMapViewModel] mới.
     *
     * Tác dụng:
     * Mô phỏng tái tạo tiến trình/Activity với cùng `SavedStateHandle` và kiểm chứng toàn bộ danh sách chọn,
     * danh sách đã đặt trong phiên và phản hồi chạm được bảo toàn trọn vẹn bằng kiểu tương thích `Bundle`.
     *
     * Đầu vào:
     * `viewModel1` đặt vé 1 ghế, chọn 2 ghế khác và chạm 1 ghế; khởi tạo `viewModel2(handle)` dùng chung `handle`.
     *
     * Đầu ra:
     * Xác nhận `selectedSeatIds`, `bookedSeatIds`, `totalPriceVnd` và `tapFeedback` của `viewModel2` khớp 100%.
     */
    @Test
    fun savedStateHandleRoundTripRestoresSelectedBookedAndFeedback() {
        val handle = SavedStateHandle()
        val viewModel1 = SeatMapViewModel(handle)
        val availables = viewModel1.uiState.value.seats
            .filter { it.baseAvailability == SeatAvailability.AVAILABLE }
        val bookedSeat = availables[0]
        val selected1 = availables[1]
        val selected2 = availables[2]

        viewModel1.onCanvasTapped(bookedSeat.id)
        viewModel1.confirmBooking()
        viewModel1.onCanvasTapped(selected1.id)
        viewModel1.onCanvasTapped(selected2.id)

        // Khởi tạo ViewModel hoàn toàn mới từ cùng SavedStateHandle.
        val viewModel2 = SeatMapViewModel(handle)
        val restored = viewModel2.uiState.value

        assertEquals(setOf(bookedSeat.id), restored.bookedSeatIds)
        assertEquals(listOf(selected1.id, selected2.id), restored.selectedSeatIds)
        assertEquals(selected1.priceVnd + selected2.priceVnd, restored.totalPriceVnd)
        assertEquals(SeatTapFeedback.SeatHit(selected2.id), restored.tapFeedback)
    }

    /**
     * Ca P3-S1d: Làm sạch dữ liệu bẩn/không nhất quán trong [SavedStateHandle] ngay khi khôi phục.
     *
     * Tác dụng:
     * Xác minh quá trình khôi phục loại bỏ mã ghế không tồn tại, mã trùng lặp, ghế vốn `RESERVED`
     * hoặc `UNAVAILABLE` khỏi cả `bookedSeatIds` lẫn `selectedSeatIds`, loại ghế đã đặt khỏi
     * `selectedSeatIds`, và đưa `tapFeedback` có mã lạ về [SeatTapFeedback.None].
     *
     * Đầu vào:
     * [SavedStateHandle] chứa sẵn danh sách chọn/đặt lẫn mã lạ `"Z99"`, mã trùng, ghế gốc `RESERVED`,
     * ghế gốc `UNAVAILABLE`, ghế chồng lấn giữa `booked` và `selected`, cùng `tapFeedback` trỏ mã lạ.
     *
     * Đầu ra:
     * Xác nhận trạng thái khôi phục hoàn toàn sạch, không trùng lặp và các khóa đã ghi đè sạch vào handle.
     */
    @Test
    fun savedStateHandleRestoreSanitizesDirtyAndInconsistentEntries() {
        val repository = MockHallRepository()
        val seats = repository.getSeats()
        val availables = seats.filter { it.baseAvailability == SeatAvailability.AVAILABLE }
        val bookedValid = availables[0]
        val selectedValid = availables[1]
        val baseReserved = seats.first { it.baseAvailability == SeatAvailability.RESERVED }
        val baseUnavailable = seats.first { it.baseAvailability == SeatAvailability.UNAVAILABLE }

        val dirtyHandle = SavedStateHandle(
            mapOf(
                SeatMapViewModel.KEY_BOOKED_IDS to arrayListOf(
                    bookedValid.id,
                    bookedValid.id,
                    baseReserved.id,
                    baseUnavailable.id,
                    "Z99",
                ),
                SeatMapViewModel.KEY_SELECTED_IDS to arrayListOf(
                    selectedValid.id,
                    selectedValid.id,
                    bookedValid.id,
                    baseReserved.id,
                    baseUnavailable.id,
                    "NO_SUCH_SEAT",
                ),
                SeatMapViewModel.KEY_TAP_FEEDBACK_KIND to SeatMapViewModel.FEEDBACK_KIND_SEAT,
                SeatMapViewModel.KEY_TAP_FEEDBACK_SEAT_ID to "Z99",
            ),
        )

        val viewModel = SeatMapViewModel(dirtyHandle)
        val state = viewModel.uiState.value

        assertEquals(setOf(bookedValid.id), state.bookedSeatIds)
        assertEquals(listOf(selectedValid.id), state.selectedSeatIds)
        assertEquals(selectedValid.priceVnd, state.totalPriceVnd)
        assertEquals(SeatTapFeedback.None, state.tapFeedback)
        assertEquals(
            arrayListOf(selectedValid.id),
            dirtyHandle.get<ArrayList<String>>(SeatMapViewModel.KEY_SELECTED_IDS),
        )
        assertEquals(
            arrayListOf(bookedValid.id),
            dirtyHandle.get<ArrayList<String>>(SeatMapViewModel.KEY_BOOKED_IDS),
        )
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
     * Ca P4-F1a: Bộ lọc áp dụng đúng logic `OR` trong cùng nhóm, `AND` giữa hạng ghế và trạng thái,
     * xử lý trạng thái 0 kết quả và giữ nguyên danh sách chọn khi lọc hoặc xóa bộ lọc.
     *
     * Tác dụng:
     * Xác minh số lượng ghế khớp lọc, `hiddenSelectedCount` và hành vi `clearFilter()` trên 192 ghế.
     *
     * Đầu vào:
     * [SeatMapViewModel] với 1 ghế Thường được chọn, sau đó bật/tắt tổ hợp các chip hạng ghế và trạng thái.
     *
     * Đầu ra:
     * Xác nhận `VIP ∪ COUPLE = 84`, `VIP ∩ SELECTED = 0` (`hiddenSelectedCount == 1`),
     * và `clearFilter()` khôi phục `192` ghế mà không xóa ghế đã chọn.
     */
    @Test
    fun filterOrWithinGroupAndAcrossGroupsAndZeroMatchState() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        val standardSeat = viewModel.uiState.value.seats.first {
            it.category == SeatCategory.STANDARD && it.baseAvailability == SeatAvailability.AVAILABLE
        }
        viewModel.onCanvasTapped(standardSeat.id)
        assertEquals(192, viewModel.uiState.value.matchingSeatCount)
        assertFalse(viewModel.uiState.value.filter.isActive)

        // OR trong nhóm hạng ghế: VIP hoặc Đôi = 70 + 14 = 84 ghế.
        viewModel.toggleCategoryFilter(SeatCategory.VIP)
        assertEquals(70, viewModel.uiState.value.matchingSeatCount)
        assertEquals(1, viewModel.uiState.value.hiddenSelectedCount)

        viewModel.toggleCategoryFilter(SeatCategory.COUPLE)
        assertEquals(84, viewModel.uiState.value.matchingSeatCount)

        // AND giữa nhóm hạng ghế và trạng thái: (VIP ∪ COUPLE) ∩ SELECTED = 0 kết quả (vì chỉ chọn Ghế thường).
        viewModel.toggleAvailabilityFilter(SeatAvailability.SELECTED)
        val emptyState = viewModel.uiState.value
        assertEquals(0, emptyState.matchingSeatCount)
        assertEquals(1, emptyState.hiddenSelectedCount)
        assertEquals(listOf(standardSeat.id), emptyState.selectedSeatIds)

        // Xóa bộ lọc khôi phục đủ 192 ghế và giữ nguyên danh sách chọn.
        viewModel.clearFilter()
        val cleared = viewModel.uiState.value
        assertFalse(cleared.filter.isActive)
        assertEquals(192, cleared.matchingSeatCount)
        assertEquals(0, cleared.hiddenSelectedCount)
        assertEquals(listOf(standardSeat.id), cleared.selectedSeatIds)
    }

    /**
     * Ca P4-F1b: Ghế bị làm mờ ngoài bộ lọc chỉ xem thông tin khi chạm trên Canvas,
     * trong khi nút xóa ghế trên Bottom Sheet vẫn bỏ chọn được ghế đang nằm ngoài bộ lọc.
     *
     * Tác dụng:
     * Chống chọn/bỏ chọn nhầm ghế bị làm mờ trên Canvas nhưng vẫn bảo đảm người dùng toàn quyền
     * gỡ ghế đã chọn từ danh sách Bottom Sheet.
     *
     * Đầu vào:
     * Chọn 1 ghế Thường, giữ 1 ghế Thường trống khác, rồi bật bộ lọc chỉ hiển thị `Ghế VIP`.
     *
     * Đầu ra:
     * Chạm cả hai ghế Thường bị làm mờ trên Canvas đều không thay đổi `selectedSeatIds`,
     * nhưng gọi `removeSelectedSeat` vẫn gỡ thành công ghế Thường đang chọn.
     */
    @Test
    fun dimmedSeatTapIsReadOnlyWhileSheetRemoveStillRemovesDimmedSelectedSeat() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        val standardAvailables = viewModel.uiState.value.seats.filter {
            it.category == SeatCategory.STANDARD && it.baseAvailability == SeatAvailability.AVAILABLE
        }
        val selectedStd = standardAvailables[0]
        val otherStd = standardAvailables[1]

        viewModel.onCanvasTapped(selectedStd.id)
        viewModel.toggleCategoryFilter(SeatCategory.VIP)

        assertTrue(viewModel.uiState.value.isSeatDimmed(selectedStd))
        assertTrue(viewModel.uiState.value.isSeatDimmed(otherStd))

        // Chạm ghế Thường trống bị làm mờ → không chọn.
        viewModel.onCanvasTapped(otherStd.id)
        assertEquals(listOf(selectedStd.id), viewModel.uiState.value.selectedSeatIds)
        assertEquals(SeatTapFeedback.SeatHit(otherStd.id), viewModel.uiState.value.tapFeedback)

        // Chạm ghế Thường đang chọn bị làm mờ → không bỏ chọn.
        viewModel.onCanvasTapped(selectedStd.id)
        assertEquals(listOf(selectedStd.id), viewModel.uiState.value.selectedSeatIds)
        assertEquals(SeatTapFeedback.SeatHit(selectedStd.id), viewModel.uiState.value.tapFeedback)

        // Xóa trực tiếp từ Bottom Sheet vẫn gỡ được ghế đang nằm ngoài bộ lọc.
        viewModel.removeSelectedSeat(selectedStd.id)
        assertTrue(viewModel.uiState.value.selectedSeatIds.isEmpty())
        assertEquals(0, viewModel.uiState.value.hiddenSelectedCount)
    }

    /**
     * Ca P4-F1c: Lưu và khôi phục [SeatFilter] qua [SavedStateHandle] kèm lọc bỏ tên enum lạ/trùng.
     *
     * Tác dụng:
     * Đảm bảo điều kiện lọc sống sót qua tái tạo Activity và không gây lỗi khi `Bundle` chứa tên enum cũ/lạ.
     *
     * Đầu vào:
     * Hai `SavedStateHandle`: một cái do `viewModel1` ghi chuẩn và một cái chứa sẵn giá trị bẩn.
     *
     * Đầu ra:
     * Xác nhận `viewModel2` khôi phục đúng tập lọc và handle bẩn được làm sạch về các enum hợp lệ.
     */
    @Test
    fun savedStateHandlePersistsAndSanitizesFilterCategoriesAndAvailabilities() {
        val handle = SavedStateHandle()
        val viewModel1 = SeatMapViewModel(handle)
        viewModel1.toggleCategoryFilter(SeatCategory.VIP)
        viewModel1.toggleCategoryFilter(SeatCategory.COUPLE)
        viewModel1.toggleAvailabilityFilter(SeatAvailability.AVAILABLE)

        val viewModel2 = SeatMapViewModel(handle)
        assertEquals(
            SeatFilter(
                categories = setOf(SeatCategory.VIP, SeatCategory.COUPLE),
                availabilities = setOf(SeatAvailability.AVAILABLE),
            ),
            viewModel2.uiState.value.filter,
        )

        val dirtyHandle = SavedStateHandle(
            mapOf(
                SeatMapViewModel.KEY_FILTER_CATEGORIES to arrayListOf("VIP", "VIP", "UNKNOWN_CATEGORY"),
                SeatMapViewModel.KEY_FILTER_AVAILABILITIES to arrayListOf("SELECTED", "BAD_STATUS"),
            ),
        )
        val sanitizedVm = SeatMapViewModel(dirtyHandle)
        assertEquals(
            SeatFilter(
                categories = setOf(SeatCategory.VIP),
                availabilities = setOf(SeatAvailability.SELECTED),
            ),
            sanitizedVm.uiState.value.filter,
        )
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
