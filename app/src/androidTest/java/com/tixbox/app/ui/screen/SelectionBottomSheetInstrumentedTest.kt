package com.tixbox.app.ui.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.ui.canvas.SEAT_MAP_CANVAS_TEST_TAG
import com.tixbox.app.ui.canvas.SeatMapCanvas
import com.tixbox.app.ui.canvas.ViewportController
import com.tixbox.app.ui.canvas.rememberViewportController
import com.tixbox.app.ui.components.BOOKING_TICKET_CLOSE_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.BOOKING_TICKET_TEST_TAG
import com.tixbox.app.ui.components.SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.SHEET_TOGGLE_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.SHEET_TOTAL_PRICE_TEST_TAG
import com.tixbox.app.ui.components.locateSeatButtonTestTag
import com.tixbox.app.ui.components.removeSeatButtonTestTag
import com.tixbox.app.ui.components.selectedSeatRowTestTag
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.state.SeatTapFeedback
import com.tixbox.app.ui.theme.TixBoxTheme
import com.tixbox.app.ui.viewmodel.SeatMapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Bộ kiểm thử tích hợp cho luồng chọn ghế và Material 3 Bottom Sheet ở Phase 3.
 *
 * Tác dụng:
 * Kiểm chứng đầu-cuối (end-to-end) vùng Canvas hiển thị & hit-testing khi Bottom Sheet thu gọn/mở rộng
 * mà không làm reset camera (P3-S2), chu trình đầy đủ chọn ghế Thường + Đôi hàng cuối `O` → định vị ghế
 * nằm trọn trên sheet thu gọn → xóa ghế trên sheet đồng bộ Canvas → đặt vé giả lập (P3-S3),
 * và hủy tức thì hoạt ảnh định vị khi người dùng chạm giữa chừng kèm hit-testing chính xác (P3-S4).
 *
 * Đầu vào:
 * Dựng màn hình [SeatMapScreen] thực tế thông qua [createComposeRule] trên emulator/thiết bị Android.
 *
 * Đầu ra:
 * Xác minh mọi tiêu chí nghiệm thu tương tác Canvas ↔ Bottom Sheet của Phase 3.
 */
@OptIn(ExperimentalMaterial3Api::class)
class SelectionBottomSheetInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * Ca P3-S2: Vùng Canvas hiển thị và hit-testing khớp chính xác mép trên Bottom Sheet ở cả
     * trạng thái thu gọn lẫn mở rộng, đồng thời mở rộng/thu gọn sheet không làm reset camera.
     *
     * Tác dụng:
     * Xác minh ghế bị che hoàn toàn dưới mép sheet trả về [SeatTapFeedback.EmptySpace],
     * ghế còn lộ một phần phía trên mép sheet vẫn nhận chạm chọn hợp lệ, và `ViewportBounds`
     * cùng `controller.viewport` không bị đặt lại trong suốt quá trình mở/đóng sheet.
     *
     * Đầu vào:
     * Màn hình [SeatMapScreen] phóng `2.6x` để có ghế nằm vắt qua mép trên sheet thu gọn
     * và ghế nằm bên dưới mép trên sheet mở rộng.
     *
     * Đầu ra:
     * Xác nhận hành vi hit-testing đúng ở cả hai trạng thái sheet và camera giữ nguyên 100%.
     */
    @Test
    fun canvasClippingAndHitTestingRespectSheetEdgeWithoutResettingCamera() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController
        lateinit var scaffoldState: BottomSheetScaffoldState

        composeRule.setContent {
            TixBoxTheme {
                controller = rememberViewportController()
                scaffoldState = rememberBottomSheetScaffoldState(
                    bottomSheetState = rememberStandardBottomSheetState(
                        initialValue = SheetValue.PartiallyExpanded,
                        skipHiddenState = true,
                    ),
                )
                SeatMapScreen(
                    viewModel = viewModel,
                    viewportController = controller,
                    scaffoldState = scaffoldState,
                )
            }
        }
        composeRule.waitForIdle()

        val geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats)
        val bounds = controller.bounds!!
        val canvasRect = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).getUnclippedBoundsInRoot()
        val canvasTopPx = with(composeRule.density) { canvasRect.top.toPx() }
        val collapsedSheetTopInCanvas = scaffoldState.bottomSheetState.requireOffset() - canvasTopPx

        // Phóng 3.0x và căn sao cho một ghế AVAILABLE ở hàng L nằm vắt ngang qua mép trên sheet thu gọn.
        val splitSeat = geometry.seatGeometries.first {
            it.seat.rowLabel == 'L' && it.seat.baseAvailability == SeatAvailability.AVAILABLE
        }
        composeRule.runOnIdle {
            val targetScale = (bounds.fitScale * 3.0f).coerceIn(bounds.minScale, bounds.maxScale)
            controller.applyTransform(
                previousCentroid = bounds.viewportRect.center,
                panDelta = Offset.Zero,
                zoomFactor = targetScale / controller.viewport.scale,
            )
            val currentScreenCenter = controller.viewport.worldToScreen(splitSeat.rect.center)
            val desiredScreen = Offset(
                x = bounds.viewportRect.center.x,
                y = collapsedSheetTopInCanvas,
            )
            controller.applyTransform(
                previousCentroid = bounds.viewportRect.center,
                panDelta = desiredScreen - currentScreenCenter,
                zoomFactor = 1f,
            )
        }
        composeRule.waitForIdle()

        val viewportAtZoom = controller.viewport
        val splitScreen = viewportAtZoom.worldToScreen(splitSeat.rect)
        assertTrue(
            "Ghế ${splitSeat.seat.id} phải vắt ngang mép trên sheet thu gọn ($collapsedSheetTopInCanvas)",
            splitScreen.top < collapsedSheetTopInCanvas - 4f && splitScreen.bottom > collapsedSheetTopInCanvas + 4f,
        )

        // 1. Chạm vào phần lộ phía trên mép sheet thu gọn của ghế vắt biên → trúng và chọn được ghế.
        val visibleStripY = (splitScreen.top + collapsedSheetTopInCanvas) / 2f
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(Offset(splitScreen.center.x, visibleStripY))
        }
        composeRule.waitForIdle()
        assertEquals(SeatTapFeedback.SeatHit(splitSeat.seat.id), viewModel.uiState.value.tapFeedback)
        assertTrue(splitSeat.seat.id in viewModel.uiState.value.selectedSeatIds)

        // 2. Đặt một ghế AVAILABLE (hàng M) khuất hoàn toàn ngay sát dưới mép sheet thu gọn (0.8 world units ~ 4 px)
        // và chạm vào dải dung sai phía trên mép sheet (trên phần Canvas không bị che): phải trả về EmptySpace.
        val hiddenBelowCollapsed = geometry.seatGeometries.first {
            it.seat.rowLabel == 'M' &&
                it.seat.baseAvailability == SeatAvailability.AVAILABLE &&
                it.seat.id != splitSeat.seat.id
        }
        composeRule.runOnIdle {
            val currentScale = controller.viewport.scale
            val currentTopY = controller.viewport.worldToScreen(hiddenBelowCollapsed.rect).top
            val desiredTopY = collapsedSheetTopInCanvas + 0.8f * currentScale
            val currentCenterX = controller.viewport.worldToScreen(hiddenBelowCollapsed.rect.center).x
            controller.applyTransform(
                previousCentroid = bounds.viewportRect.center,
                panDelta = Offset(bounds.viewportRect.center.x - currentCenterX, desiredTopY - currentTopY),
                zoomFactor = 1f,
            )
        }
        composeRule.waitForIdle()

        val hiddenCollapsedScreen = controller.viewport.worldToScreen(hiddenBelowCollapsed.rect)
        assertTrue(
            "Ghế ${hiddenBelowCollapsed.seat.id} phải khuất hoàn toàn dưới mép sheet thu gọn",
            hiddenCollapsedScreen.top > collapsedSheetTopInCanvas + 1f,
        )
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(Offset(hiddenCollapsedScreen.center.x, collapsedSheetTopInCanvas - 3f))
        }
        composeRule.waitForIdle()
        assertEquals(SeatTapFeedback.EmptySpace, viewModel.uiState.value.tapFeedback)
        assertFalse(hiddenBelowCollapsed.seat.id in viewModel.uiState.value.selectedSeatIds)

        // 3. Mở rộng Bottom Sheet: bounds và viewport camera phải giữ nguyên tuyệt đối (không reset).
        val boundsBeforeExpand = controller.bounds
        val viewportBeforeExpand = controller.viewport
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        assertEquals(SheetValue.Expanded, scaffoldState.bottomSheetState.currentValue)
        assertEquals(boundsBeforeExpand, controller.bounds)
        assertEquals(viewportBeforeExpand, controller.viewport)

        // 4. Khi sheet mở rộng: chạm một ghế nằm phía trên mép sheet để xác nhận vùng Canvas phía trên
        // vẫn chọn được bình thường, sau đó đọc lại mép trên thực tế của sheet mở rộng (vì thêm ghế mới
        // làm sheet cao thêm), đặt một ghế AVAILABLE khuất ngay dưới mép đó và chạm vào dải dung sai
        // phía trên mép sheet → phải trả về EmptySpace.
        val initialExpandedSheetTop = scaffoldState.bottomSheetState.requireOffset() - canvasTopPx
        assertTrue(
            "Mép trên sheet mở rộng ($initialExpandedSheetTop) phải cao hơn sheet thu gọn ($collapsedSheetTopInCanvas)",
            initialExpandedSheetTop < collapsedSheetTopInCanvas - 40f,
        )

        val visibleAboveExpanded = geometry.seatGeometries.firstOrNull { item ->
            val r = viewportBeforeExpand.worldToScreen(item.rect)
            item.seat.baseAvailability == SeatAvailability.AVAILABLE &&
                item.seat.id != splitSeat.seat.id &&
                item.seat.id != hiddenBelowCollapsed.seat.id &&
                r.top > bounds.viewportRect.top + 8f &&
                r.bottom < initialExpandedSheetTop - 12f &&
                r.left > bounds.viewportRect.left + 8f &&
                r.right < bounds.viewportRect.right - 8f
        }
        assertNotNull("Phải còn ít nhất một ghế khả dụng nằm trên mép sheet mở rộng", visibleAboveExpanded)
        val topSeat = visibleAboveExpanded!!
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(viewportBeforeExpand.worldToScreen(topSeat.rect.center))
        }
        composeRule.waitForIdle()
        assertTrue(topSeat.seat.id in viewModel.uiState.value.selectedSeatIds)
        assertEquals(SeatTapFeedback.SeatHit(topSeat.seat.id), viewModel.uiState.value.tapFeedback)

        // Đọc mép trên thực tế của sheet mở rộng sau khi thêm topSeat, rồi đặt ghế khuất ngay sát mép đó.
        val expandedSheetTopInCanvas = scaffoldState.bottomSheetState.requireOffset() - canvasTopPx
        val hiddenBelowExpanded = geometry.seatGeometries.first {
            it.seat.rowLabel == 'I' &&
                it.seat.baseAvailability == SeatAvailability.AVAILABLE &&
                it.seat.id != splitSeat.seat.id &&
                it.seat.id != hiddenBelowCollapsed.seat.id &&
                it.seat.id != topSeat.seat.id
        }
        composeRule.runOnIdle {
            val currentScale = controller.viewport.scale
            val currentTopY = controller.viewport.worldToScreen(hiddenBelowExpanded.rect).top
            val desiredTopY = expandedSheetTopInCanvas + 0.8f * currentScale
            val currentCenterX = controller.viewport.worldToScreen(hiddenBelowExpanded.rect.center).x
            controller.applyTransform(
                previousCentroid = bounds.viewportRect.center,
                panDelta = Offset(bounds.viewportRect.center.x - currentCenterX, desiredTopY - currentTopY),
                zoomFactor = 1f,
            )
        }
        composeRule.waitForIdle()

        val hiddenExpandedScreen = controller.viewport.worldToScreen(hiddenBelowExpanded.rect)
        assertTrue(
            "Ghế ${hiddenBelowExpanded.seat.id} phải khuất hoàn toàn dưới mép sheet mở rộng",
            hiddenExpandedScreen.top > expandedSheetTopInCanvas + 1f,
        )

        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(Offset(hiddenExpandedScreen.center.x, expandedSheetTopInCanvas - 3f))
        }
        composeRule.waitForIdle()
        assertEquals(SeatTapFeedback.EmptySpace, viewModel.uiState.value.tapFeedback)
        assertFalse(hiddenBelowExpanded.seat.id in viewModel.uiState.value.selectedSeatIds)

        // 5. Thu gọn sheet trở lại: camera vẫn giữ nguyên tuyệt đối (không reset).
        val viewportBeforeCollapse = controller.viewport
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        assertEquals(SheetValue.PartiallyExpanded, scaffoldState.bottomSheetState.currentValue)
        assertEquals(viewportBeforeCollapse, controller.viewport)
    }

    /**
     * Ca P3-S3: Chu trình chọn ghế Thường + ghế Đôi hàng cuối `O`, mở rộng sheet, định vị ghế cuối
     * (thu gọn sheet trước rồi phóng đưa 100% ghế lên trên mép sheet thu gọn), xóa ghế trên sheet
     * cập nhật ngay Canvas & tổng tiền, rồi xác nhận đặt vé giả lập.
     *
     * Tác dụng:
     * Kiểm chứng trọn vẹn luồng nghiệp vụ Phase 3 hai chiều giữa Canvas và Bottom Sheet.
     *
     * Đầu vào:
     * Màn hình [SeatMapScreen] đầy đủ, một ghế Thường còn trống và ghế Đôi phải nhất còn trống ở hàng `O`.
     *
     * Đầu ra:
     * Xác nhận tổng tiền `285.000 ₫`, định vị đưa ghế hàng `O` nằm trọn trên mép sheet thu gọn,
     * xóa 1 ghế giảm tổng tiền ngay, và `Đặt vé` chuyển ghế còn lại sang `RESERVED` kèm thẻ vé xác nhận.
     */
    @Test
    fun selectLocateBottomRowCoupleRemoveAndConfirmMockBooking() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController
        lateinit var scaffoldState: BottomSheetScaffoldState

        composeRule.setContent {
            TixBoxTheme {
                controller = rememberViewportController()
                scaffoldState = rememberBottomSheetScaffoldState(
                    bottomSheetState = rememberStandardBottomSheetState(
                        initialValue = SheetValue.PartiallyExpanded,
                        skipHiddenState = true,
                    ),
                )
                SeatMapScreen(
                    viewModel = viewModel,
                    viewportController = controller,
                    scaffoldState = scaffoldState,
                )
            }
        }
        composeRule.waitForIdle()

        val geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats)
        val standardSeat = geometry.seatGeometries.first {
            it.seat.category == SeatCategory.STANDARD && it.seat.baseAvailability == SeatAvailability.AVAILABLE
        }
        val bottomRowCouple = geometry.seatGeometries.last {
            it.seat.rowLabel == 'O' && it.seat.baseAvailability == SeatAvailability.AVAILABLE
        }

        // 1. Chạm chọn trực tiếp trên Canvas ở góc nhìn mặc định.
        val defaultViewport = controller.viewport
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(defaultViewport.worldToScreen(standardSeat.rect.center))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(defaultViewport.worldToScreen(bottomRowCouple.rect.center))
        }
        composeRule.waitForIdle()

        assertEquals(listOf(standardSeat.seat.id, bottomRowCouple.seat.id), viewModel.uiState.value.selectedSeatIds)
        assertEquals(285_000L, viewModel.uiState.value.totalPriceVnd)
        assertEquals(PriceFormatter.formatVnd(285_000L), readNodeText(SHEET_TOTAL_PRICE_TEST_TAG))

        // 2. Mở rộng Bottom Sheet và kiểm tra cả hai dòng ghế hiển thị.
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        assertEquals(SheetValue.Expanded, scaffoldState.bottomSheetState.currentValue)
        composeRule.onNodeWithTag(selectedSeatRowTestTag(standardSeat.seat.id)).assertIsDisplayed()
        composeRule.onNodeWithTag(selectedSeatRowTestTag(bottomRowCouple.seat.id)).assertIsDisplayed()

        // 3. Bấm định vị ghế đôi hàng cuối O: sheet phải thu gọn trước, camera phóng >= 2.5x fitScale
        // và 100% khung ghế đôi nằm trên mép trên sheet thu gọn.
        composeRule.onNodeWithTag(locateSeatButtonTestTag(bottomRowCouple.seat.id)).performClick()
        composeRule.waitForIdle()

        assertEquals(SheetValue.PartiallyExpanded, scaffoldState.bottomSheetState.currentValue)
        assertEquals(SeatTapFeedback.SeatHit(bottomRowCouple.seat.id), viewModel.uiState.value.tapFeedback)
        val bounds = controller.bounds!!
        assertTrue(
            "Scale sau định vị phải >= 2.5x fitScale",
            controller.viewport.scale >= bounds.fitScale * ViewportController.FOCUS_SCALE_MULTIPLIER - 0.05f,
        )
        val canvasRect = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).getUnclippedBoundsInRoot()
        val canvasTopPx = with(composeRule.density) { canvasRect.top.toPx() }
        val collapsedSheetTopInCanvas = scaffoldState.bottomSheetState.requireOffset() - canvasTopPx
        val coupleScreenRect = controller.viewport.worldToScreen(bottomRowCouple.rect)
        assertTrue(
            "Ghế hàng cuối ${bottomRowCouple.seat.id} phải nằm trọn trên mép sheet thu gọn: " +
                "bottom=${coupleScreenRect.bottom} vs sheetTop=$collapsedSheetTopInCanvas",
            coupleScreenRect.top >= 0f && coupleScreenRect.bottom <= collapsedSheetTopInCanvas + 1f,
        )

        // 4. Mở lại sheet và xóa ghế Thường: tổng tiền cập nhật tức thì về 210.000 ₫ và ghế về AVAILABLE.
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(removeSeatButtonTestTag(standardSeat.seat.id)).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(bottomRowCouple.seat.id), viewModel.uiState.value.selectedSeatIds)
        assertEquals(SeatAvailability.AVAILABLE, viewModel.uiState.value.effectiveAvailability(standardSeat.seat))
        assertEquals(PriceFormatter.formatVnd(210_000L), readNodeText(SHEET_TOTAL_PRICE_TEST_TAG))

        // 5. Xác nhận đặt vé giả lập: sheet thu gọn, ghế đôi thành RESERVED, danh sách chọn rỗng, hiện thẻ vé.
        composeRule.onNodeWithTag(SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()

        assertEquals(SheetValue.PartiallyExpanded, scaffoldState.bottomSheetState.currentValue)
        assertTrue(viewModel.uiState.value.selectedSeatIds.isEmpty())
        assertEquals(SeatAvailability.RESERVED, viewModel.uiState.value.effectiveAvailability(bottomRowCouple.seat))
        assertTrue(viewModel.uiState.value.isBookedInSession(bottomRowCouple.seat.id))
        composeRule.onNodeWithTag(BOOKING_TICKET_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Đã đặt 1 ghế · 210.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText(bottomRowCouple.seat.id).assertIsDisplayed()

        // 6. Đóng thẻ vé: thẻ biến mất, ghế vẫn ở trạng thái đã đặt.
        composeRule.onNodeWithTag(BOOKING_TICKET_CLOSE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(BOOKING_TICKET_TEST_TAG).assertDoesNotExist()
        assertEquals(SeatAvailability.RESERVED, viewModel.uiState.value.effectiveAvailability(bottomRowCouple.seat))
    }

    /**
     * Ca P3-S4: Gửi `down` lên Canvas giữa lúc hoạt ảnh [ViewportController.focusOn] đang chạy,
     * giữ nguyên ngón tay và tiến đồng hồ kiểm thử để xác nhận cả `scale` lẫn `offset` đã dừng
     * ngay tại `down` (trước `up`); sau khi `up`, xác nhận hit-test trúng chính xác ghế đang hiển thị.
     *
     * Tác dụng:
     * Chứng minh hủy animation xảy ra ngay tại sự kiện `down` chứ không chờ đến `up`, và tọa độ
     * chạm sau khi nhấc ngón khớp tuyệt đối với vị trí hiển thị đã dừng.
     *
     * Đầu vào:
     * Tắt `mainClock.autoAdvance`, chạy `focusOn` tới `O7`, tua `160 ms`, gửi `down` tại một ghế
     * `AVAILABLE` đang hiển thị, giữ ngón và tua thêm `300 ms` trước khi gửi `up` rồi tua tiếp `400 ms`.
     *
     * Đầu ra:
     * Xác nhận `scale` và `offset` không đổi trong suốt `300 ms` giữ ngón trước `up`, vẫn đứng yên sau `up`
     * và ghế tại điểm chạm được chọn đúng mã.
     */
    @Test
    fun midAnimationTapCancelsFocusAnimationAndHitsVisibleSeatAtMidViewport() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController

        composeRule.setContent {
            TixBoxTheme {
                controller = rememberViewportController()
                SeatMapScreen(
                    viewModel = viewModel,
                    viewportController = controller,
                )
            }
        }
        composeRule.waitForIdle()

        val geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats)
        val bounds = controller.bounds!!
        val startViewport = controller.viewport
        val targetSeat = geometry.seatById.getValue("O7")
        val targetScale = (bounds.fitScale * ViewportController.FOCUS_SCALE_MULTIPLIER)
            .coerceIn(bounds.minScale, bounds.maxScale)

        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.runOnIdle {
                controller.focusOn(targetSeat.rect)
            }
            composeRule.mainClock.advanceTimeBy(160L)
            composeRule.waitForIdle()

            val midViewport = controller.viewport
            assertTrue(
                "Scale giữa hoạt ảnh (${midViewport.scale}) phải lớn hơn ban đầu (${startViewport.scale})",
                midViewport.scale > startViewport.scale + 0.1f,
            )
            assertTrue(
                "Scale giữa hoạt ảnh (${midViewport.scale}) phải nhỏ hơn đích ($targetScale)",
                midViewport.scale < targetScale - 0.1f,
            )

            val marginPx = with(composeRule.density) { 28.dp.toPx() }
            val visibleMidSeat = geometry.seatGeometries.first { item ->
                val p = midViewport.worldToScreen(item.rect.center)
                item.seat.baseAvailability == SeatAvailability.AVAILABLE &&
                    item.seat.id != targetSeat.seat.id &&
                    p.x in (bounds.viewportRect.left + marginPx)..(bounds.viewportRect.right - marginPx) &&
                    p.y in (bounds.viewportRect.top + marginPx)..(bounds.viewportRect.bottom - marginPx)
            }
            val tapPoint = midViewport.worldToScreen(visibleMidSeat.rect.center)

            // 1. Gửi down và GIỮ ngón (chưa up), ghi lại góc nhìn đóng băng ngay tại down.
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                down(0, tapPoint)
            }
            composeRule.waitForIdle()
            val frozenAtDown = controller.viewport

            // 2. Tiến đồng hồ 300 ms trong khi vẫn đang giữ ngón (TRƯỚC up): camera phải đã dừng hẳn.
            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.waitForIdle()
            assertEquals(frozenAtDown.scale, controller.viewport.scale, 1e-4f)
            assertTrue(
                "Offset phải dừng hoàn toàn trước up (lệch ${(controller.viewport.offset - frozenAtDown.offset).getDistance()} px)",
                (controller.viewport.offset - frozenAtDown.offset).getDistance() < 1e-3f,
            )

            // 3. Nhấc ngón (up) và tua tiếp 400 ms: camera vẫn đứng yên và hit-test đúng ghế hiển thị.
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                up(0)
            }
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()

            assertEquals(frozenAtDown.scale, controller.viewport.scale, 1e-4f)
            assertTrue(
                "Camera không được tiếp tục chạy sau up",
                (controller.viewport.offset - frozenAtDown.offset).getDistance() < 1e-3f,
            )
            assertEquals(
                SeatTapFeedback.SeatHit(visibleMidSeat.seat.id),
                viewModel.uiState.value.tapFeedback,
            )
            assertTrue(visibleMidSeat.seat.id in viewModel.uiState.value.selectedSeatIds)
            assertFalse(targetSeat.seat.id in viewModel.uiState.value.selectedSeatIds)
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    /**
     * Kiểm tra yêu cầu định vị đang chờ Bottom Sheet thu gọn (`partialExpand()`) bị hủy ngay khi
     * Canvas nhận `down` hợp lệ: yêu cầu định vị cũ tuyệt đối không được gọi `focusOn()` sau đó.
     *
     * Tác dụng:
     * Ngăn tình trạng camera bị giật về ghế cũ sau khi người dùng đã chạm thao tác mới lên Canvas
     * trong khoảng thời gian Bottom Sheet đang thu gọn.
     *
     * Đầu vào:
     * Bottom Sheet đang `Expanded` chứa ghế `O7`; tắt `mainClock.autoAdvance`, bấm nút định vị `O7`,
     * tua `48 ms` (đang giữa quá trình `partialExpand()`), gửi `down` → giữ `200 ms` → `up` lên một ghế
     * `AVAILABLE` phía trên mép sheet rồi tua thêm `1000 ms`.
     *
     * Đầu ra:
     * Xác nhận `controller.viewport` giữ nguyên góc nhìn ban đầu (không phóng `2.5x` về `O7`)
     * và ghế mới chạm trên Canvas đã được chọn chính xác.
     */
    @Test
    fun pendingLocateAwaitingSheetCollapseIsCancelledByCanvasDown() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController
        lateinit var scaffoldState: BottomSheetScaffoldState

        composeRule.setContent {
            TixBoxTheme {
                controller = rememberViewportController()
                scaffoldState = rememberBottomSheetScaffoldState(
                    bottomSheetState = rememberStandardBottomSheetState(
                        initialValue = SheetValue.PartiallyExpanded,
                        skipHiddenState = true,
                    ),
                )
                SeatMapScreen(
                    viewModel = viewModel,
                    viewportController = controller,
                    scaffoldState = scaffoldState,
                )
            }
        }
        composeRule.waitForIdle()

        val geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats)
        val bottomRowCouple = geometry.seatGeometries.last {
            it.seat.rowLabel == 'O' && it.seat.baseAvailability == SeatAvailability.AVAILABLE
        }
        composeRule.runOnIdle {
            viewModel.onCanvasTapped(bottomRowCouple.seat.id)
        }
        composeRule.waitForIdle()

        // Mở rộng Bottom Sheet trước khi kích hoạt yêu cầu định vị.
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        assertEquals(SheetValue.Expanded, scaffoldState.bottomSheetState.currentValue)

        val canvasRect = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).getUnclippedBoundsInRoot()
        val canvasTopPx = with(composeRule.density) { canvasRect.top.toPx() }
        val expandedSheetTopInCanvas = scaffoldState.bottomSheetState.requireOffset() - canvasTopPx
        val preLocateViewport = controller.viewport
        val upperSeat = geometry.seatGeometries.first { item ->
            val r = preLocateViewport.worldToScreen(item.rect)
            item.seat.rowLabel == 'B' &&
                item.seat.baseAvailability == SeatAvailability.AVAILABLE &&
                item.seat.id != bottomRowCouple.seat.id &&
                r.bottom < expandedSheetTopInCanvas - 20f
        }
        val upperTapPoint = preLocateViewport.worldToScreen(upperSeat.rect.center)

        composeRule.mainClock.autoAdvance = false
        try {
            // Bấm định vị ghế cuối hàng O: bắt đầu chạy partialExpand(), chưa tới focusOn().
            composeRule.onNodeWithTag(locateSeatButtonTestTag(bottomRowCouple.seat.id)).performClick()
            composeRule.mainClock.advanceTimeBy(48L)
            composeRule.waitForIdle()
            assertEquals(preLocateViewport.scale, controller.viewport.scale, 1e-4f)

            // Gửi down hợp lệ lên Canvas trong khi sheet vẫn đang thu gọn → hủy yêu cầu định vị đang chờ.
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                down(0, upperTapPoint)
            }
            composeRule.mainClock.advanceTimeBy(200L)
            composeRule.waitForIdle()
            assertEquals(preLocateViewport.scale, controller.viewport.scale, 1e-4f)
            assertTrue((controller.viewport.offset - preLocateViewport.offset).getDistance() < 1e-3f)

            // Nhấc ngón và cho đồng hồ chạy qua toàn bộ thời gian thu gọn sheet + thời lượng animation.
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                up(0)
            }
            composeRule.mainClock.advanceTimeBy(1_000L)
            composeRule.waitForIdle()

            // Yêu cầu định vị cũ tuyệt đối không được gọi focusOn().
            assertEquals(preLocateViewport.scale, controller.viewport.scale, 1e-4f)
            assertTrue(
                "Camera không được nhảy tới ghế O7 sau khi yêu cầu định vị bị hủy bởi down mới",
                (controller.viewport.offset - preLocateViewport.offset).getDistance() < 1e-3f,
            )
            assertEquals(SeatTapFeedback.SeatHit(upperSeat.seat.id), viewModel.uiState.value.tapFeedback)
            assertTrue(upperSeat.seat.id in viewModel.uiState.value.selectedSeatIds)
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    /**
     * Kiểm tra phân biệt giữa tap ngoài vùng Canvas còn nhìn thấy (phải giữ nguyên `tapFeedback`
     * và danh sách chọn) với tap vào vùng trống bên trong phần còn nhìn thấy (cập nhật `EmptySpace`).
     *
     * Tác dụng:
     * Xác minh [SeatMapCanvas] không ghi đè phản hồi ghế đang có sang [SeatTapFeedback.EmptySpace]
     * khi tọa độ chạm rơi ra ngoài `visibleHeightProvider`, đồng thời vẫn cập nhật `EmptySpace`
     * khi chạm lối đi/vùng trống nằm bên trong phần Canvas còn nhìn thấy.
     *
     * Đầu vào:
     * [SeatMapCanvas] với vùng nhìn thấy giới hạn nửa trên (`visibleHeight = canvasHeight * 0.5f`),
     * chạm trước 1 ghế `AVAILABLE` trong vùng nhìn thấy, sau đó chạm xuống dưới `visibleHeight`,
     * cuối cùng chạm vào lối đi trống trong vùng nhìn thấy.
     *
     * Đầu ra:
     * Tap ngoài vùng nhìn thấy giữ nguyên `SeatHit` và `selectedSeatIds`; tap vùng trống trong vùng
     * nhìn thấy mới chuyển sang `EmptySpace` và giữ nguyên `selectedSeatIds`.
     */
    @Test
    fun tapOutsideVisibleCanvasPreservesExistingSeatFeedbackAndSelection() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController
        var visibleLimitPx = Float.POSITIVE_INFINITY

        composeRule.setContent {
            TixBoxTheme {
                val uiState by viewModel.uiState.collectAsState()
                controller = rememberViewportController()
                SeatMapCanvas(
                    uiState = uiState,
                    geometry = HallLayoutEngine.buildGeometry(uiState.seats),
                    controller = controller,
                    onSeatTapped = viewModel::onCanvasTapped,
                    visibleHeightProvider = { visibleLimitPx },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeRule.waitForIdle()

        val geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats)
        val canvasRect = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).getUnclippedBoundsInRoot()
        val canvasHeightPx = with(composeRule.density) { (canvasRect.bottom - canvasRect.top).toPx() }
        visibleLimitPx = canvasHeightPx * 0.5f

        val viewport = controller.viewport
        val visibleSeat = geometry.seatGeometries.first { item ->
            val r = viewport.worldToScreen(item.rect)
            item.seat.baseAvailability == SeatAvailability.AVAILABLE && r.bottom < visibleLimitPx - 12f
        }

        // 1. Chạm ghế nằm trong vùng nhìn thấy → đặt SeatHit và chọn ghế.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(viewport.worldToScreen(visibleSeat.rect.center))
        }
        composeRule.waitForIdle()
        assertEquals(SeatTapFeedback.SeatHit(visibleSeat.seat.id), viewModel.uiState.value.tapFeedback)
        assertEquals(listOf(visibleSeat.seat.id), viewModel.uiState.value.selectedSeatIds)

        // 2. Chạm một điểm nằm NGOÀI vùng Canvas còn nhìn thấy (y > visibleLimitPx) → giữ nguyên SeatHit và lựa chọn.
        val outsideSeat = geometry.seatGeometries.last { item ->
            val r = viewport.worldToScreen(item.rect)
            r.top > visibleLimitPx + 24f && item.seat.baseAvailability == SeatAvailability.AVAILABLE
        }
        val outsidePoint = viewport.worldToScreen(outsideSeat.rect.center)
        assertTrue("Điểm chạm phải nằm ngoài visibleLimitPx", outsidePoint.y > visibleLimitPx + 10f)
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(outsidePoint)
        }
        composeRule.waitForIdle()
        assertEquals(SeatTapFeedback.SeatHit(visibleSeat.seat.id), viewModel.uiState.value.tapFeedback)
        assertEquals(listOf(visibleSeat.seat.id), viewModel.uiState.value.selectedSeatIds)

        // 3. Chạm lối đi trống BÊN TRONG vùng Canvas còn nhìn thấy → chuyển sang EmptySpace, giữ nguyên lựa chọn.
        val aisleCenterX = geometry.verticalAisles.first().center.x
        val rowAY = geometry.rowAnchors.first { it.rowLabel == 'A' }.centerY
        val emptyInsidePoint = viewport.worldToScreen(Offset(aisleCenterX, rowAY))
        assertTrue("Điểm lối đi phải nằm trong visibleLimitPx", emptyInsidePoint.y < visibleLimitPx - 4f)
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(emptyInsidePoint)
        }
        composeRule.waitForIdle()
        assertEquals(SeatTapFeedback.EmptySpace, viewModel.uiState.value.tapFeedback)
        assertEquals(listOf(visibleSeat.seat.id), viewModel.uiState.value.selectedSeatIds)
    }

    /**
     * Đọc chuỗi văn bản đang hiển thị trên một node Compose theo [tag].
     *
     * Tác dụng:
     * Hỗ trợ đối chiếu nội dung văn bản tiếng Việt thực tế trên Bottom Sheet trong kiểm thử tích hợp.
     *
     * Đầu vào:
     * @param tag Giá trị `testTag` của node cần đọc văn bản.
     *
     * Đầu ra:
     * @return Chuỗi văn bản ghép từ `SemanticsProperties.Text`.
     */
    private fun readNodeText(tag: String): String {
        val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.config[SemanticsProperties.Text].joinToString(separator = "") { it.text }
    }
}
