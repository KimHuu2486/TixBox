package com.tixbox.app.ui.screen

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.ui.canvas.SEAT_MAP_CANVAS_TEST_TAG
import com.tixbox.app.ui.canvas.ViewportController
import com.tixbox.app.ui.canvas.rememberViewportController
import com.tixbox.app.ui.components.ACTIVE_FILTER_BANNER_TEST_TAG
import com.tixbox.app.ui.components.CLEAR_FILTER_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.EMPTY_FILTER_CARD_TEST_TAG
import com.tixbox.app.ui.components.EMPTY_FILTER_INLINE_BAR_TEST_TAG
import com.tixbox.app.ui.components.FILTER_BAR_TEST_TAG
import com.tixbox.app.ui.components.LEGEND_CLOSE_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.LEGEND_PANEL_TEST_TAG
import com.tixbox.app.ui.components.SHEET_CLEAR_ALL_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.SHEET_HIDDEN_SELECTED_NOTICE_TEST_TAG
import com.tixbox.app.ui.components.SHEET_SELECTED_LIST_TEST_TAG
import com.tixbox.app.ui.components.SHEET_TOGGLE_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.availabilityFilterChipTestTag
import com.tixbox.app.ui.components.categoryFilterChipTestTag
import com.tixbox.app.ui.components.outOfFilterBadgeTestTag
import com.tixbox.app.ui.components.removeSeatButtonTestTag
import com.tixbox.app.ui.components.selectedSeatRowTestTag
import com.tixbox.app.ui.state.SeatFilter
import com.tixbox.app.ui.state.SeatTapFeedback
import com.tixbox.app.ui.theme.TixBoxTheme
import com.tixbox.app.ui.viewmodel.SeatMapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Bộ kiểm thử tích hợp cho bộ lọc, bảng chú thích (Legend) và đặt lại góc nhìn (Reset View) ở Phase 4.
 *
 * Tác dụng:
 * Kiểm chứng trạng thái không có kết quả lọc vẫn hiển thị đầy đủ và nút `Xóa bộ lọc` vẫn bấm được
 * phía trên mép Bottom Sheet khi sheet đang mở rộng (P4-F2), tương tác với ghế bị làm mờ là chỉ xem
 * trong khi vẫn xóa được từ Bottom Sheet, hoạt ảnh `Đặt lại góc nhìn` giữ nguyên lựa chọn & bộ lọc
 * và hủy ngay khi chạm giữa chừng (P4-F3), cùng cơ chế đóng/mở bảng chú thích [LEGEND_PANEL_TEST_TAG].
 *
 * Đầu vào:
 * Khởi chạy màn hình [SeatMapScreen] thực tế trên emulator/thiết bị Android qua [createComposeRule].
 *
 * Đầu ra:
 * Xác nhận toàn bộ tiêu chí nghiệm thu tương tác của Phase 4 trên thiết bị thực tế.
 */
@OptIn(ExperimentalMaterial3Api::class)
class FilterLegendLandscapeInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * Ca P4-F2: Khi Bottom Sheet đang ở trạng thái mở rộng (`Expanded`) và bộ lọc trả về 0 kết quả,
     * thẻ `"Không có ghế phù hợp"` và nút `"Xóa bộ lọc"` vẫn nằm trọn phía trên mép sheet và bấm được,
     * đồng thời xác nhận ghế bị làm mờ là chỉ xem trên Canvas nhưng vẫn xóa được từ sheet.
     *
     * Tác dụng:
     * Xác minh bố cục [VisibleCanvasOverlayBox] căn chỉnh thẻ lọc rỗng theo mép thực tế của sheet
     * và xác minh nhất quán hai chiều giữa bộ lọc, Canvas và Bottom Sheet.
     *
     * Đầu vào:
     * Chọn 1 Ghế thường, mở rộng sheet, bật chip `Ghế VIP` + `Đang chọn` để tạo trạng thái 0 kết quả.
     *
     * Đầu ra:
     * Xác nhận `EMPTY_FILTER_CARD_TEST_TAG` và `CLEAR_FILTER_BUTTON_TEST_TAG` nằm trên mép trên sheet,
     * bấm `Xóa bộ lọc` khôi phục 192 ghế & giữ ghế chọn, chạm ghế bị làm mờ chỉ xem và xóa trên sheet thành công.
     */
    @Test
    fun emptyFilterCardRemainsVisibleAndClickableAboveExpandedSheet() {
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
        val standardAvailables = geometry.seatGeometries.filter {
            it.seat.category == SeatCategory.STANDARD && it.seat.baseAvailability == SeatAvailability.AVAILABLE
        }
        val selectedStd = standardAvailables[0]
        val otherStd = standardAvailables[1]

        // 1. Chọn 1 ghế Thường rồi mở rộng Bottom Sheet.
        val defaultViewport = controller.viewport
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(defaultViewport.worldToScreen(selectedStd.rect.center))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        assertEquals(SheetValue.Expanded, scaffoldState.bottomSheetState.currentValue)

        // 2. Bật lọc Ghế VIP + Đang chọn → 0 kết quả khớp lọc, 1 ghế chọn nằm ngoài bộ lọc.
        composeRule.onNodeWithTag(categoryFilterChipTestTag(SeatCategory.VIP)).performClick()
        composeRule.waitForIdle()
        val selectedChipTag = availabilityFilterChipTestTag(SeatAvailability.SELECTED)
        composeRule.onNodeWithTag(FILTER_BAR_TEST_TAG).performScrollToNode(hasTestTag(selectedChipTag))
        composeRule.onNodeWithTag(selectedChipTag).performClick()
        composeRule.waitForIdle()

        assertEquals(0, viewModel.uiState.value.matchingSeatCount)
        assertEquals(1, viewModel.uiState.value.hiddenSelectedCount)

        // 3. Huy hiệu Ngoài bộ lọc và dòng nhắc trong sheet hiển thị đầy đủ.
        composeRule.onNodeWithTag(SHEET_HIDDEN_SELECTED_NOTICE_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(
            testTag = outOfFilterBadgeTestTag(selectedStd.seat.id),
            useUnmergedTree = true,
        ).assertIsDisplayed()

        // 4. Thẻ không có kết quả và nút Xóa bộ lọc phải hiển thị và nằm hoàn toàn phía trên mép sheet mở rộng.
        composeRule.onNodeWithTag(EMPTY_FILTER_CARD_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(CLEAR_FILTER_BUTTON_TEST_TAG).assertIsDisplayed()

        val expandedSheetTopPx = scaffoldState.bottomSheetState.requireOffset()
        val cardBounds = composeRule.onNodeWithTag(EMPTY_FILTER_CARD_TEST_TAG).getUnclippedBoundsInRoot()
        val clearBtnBounds = composeRule.onNodeWithTag(CLEAR_FILTER_BUTTON_TEST_TAG).getUnclippedBoundsInRoot()
        val cardBottomPx = with(composeRule.density) { cardBounds.bottom.toPx() }
        val clearBtnBottomPx = with(composeRule.density) { clearBtnBounds.bottom.toPx() }

        assertTrue(
            "Thẻ lọc rỗng ($cardBottomPx px) phải nằm trên mép sheet mở rộng ($expandedSheetTopPx px)",
            cardBottomPx <= expandedSheetTopPx + 1f,
        )
        assertTrue(
            "Nút Xóa bộ lọc ($clearBtnBottomPx px) phải nằm trên mép sheet mở rộng ($expandedSheetTopPx px)",
            clearBtnBottomPx <= expandedSheetTopPx + 1f,
        )

        // 5. Bấm Xóa bộ lọc khôi phục đủ 192 ghế và giữ nguyên ghế đã chọn.
        composeRule.onNodeWithTag(CLEAR_FILTER_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        assertFalse(viewModel.uiState.value.filter.isActive)
        assertEquals(192, viewModel.uiState.value.matchingSeatCount)
        assertEquals(listOf(selectedStd.seat.id), viewModel.uiState.value.selectedSeatIds)

        // 6. Thu gọn sheet, bật lọc Ghế VIP, chạm ghế Thường bị làm mờ → chỉ xem (không chọn).
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        // Thanh lọc đang cuộn tới chip `Đang chọn` ở bước 2; cuộn ngược lại tới chip VIP trước khi bấm.
        composeRule.onNodeWithTag(FILTER_BAR_TEST_TAG)
            .performScrollToNode(hasTestTag(categoryFilterChipTestTag(SeatCategory.VIP)))
        composeRule.onNodeWithTag(categoryFilterChipTestTag(SeatCategory.VIP)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(ACTIVE_FILTER_BANNER_TEST_TAG).assertIsDisplayed()

        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(controller.viewport.worldToScreen(otherStd.rect.center))
        }
        composeRule.waitForIdle()
        assertEquals(listOf(selectedStd.seat.id), viewModel.uiState.value.selectedSeatIds)
        assertTrue(
            "Phản hồi chạm ghế bị làm mờ phải giải thích lý do bộ lọc",
            readNodeText(TAP_FEEDBACK_TEST_TAG).contains("Ngoài bộ lọc"),
        )

        // 7. Mở sheet và bấm xóa ghế Thường đang chọn dù nó nằm ngoài bộ lọc → xóa thành công ngay.
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(removeSeatButtonTestTag(selectedStd.seat.id)).performClick()
        composeRule.waitForIdle()
        assertTrue(viewModel.uiState.value.selectedSeatIds.isEmpty())
    }

    /**
     * Ca P4-F3: Nút `Đặt lại góc nhìn` đưa camera về `defaultViewport()` mượt mà không xóa ghế chọn
     * hay bộ lọc; chạm Canvas giữa chừng hủy hoạt ảnh ngay tại `midViewport` và hit-test đúng ghế hiển thị.
     *
     * Tác dụng:
     * Kiểm chứng tính tách bạch giữa camera (View State) với dữ liệu nghiệp vụ (selection/filter)
     * và cơ chế hủy hoạt ảnh an toàn khi người dùng tương tác trong lúc camera đang quay về mặc định.
     *
     * Đầu vào:
     * Màn hình [SeatMapScreen] có 1 ghế đã chọn và bộ lọc `Ghế thường` đang bật, sau khi phóng > 2.2x và kéo lệch.
     *
     * Đầu ra:
     * Xác nhận lần 1 về đúng `defaultViewport()` mà không mất lựa chọn/bộ lọc;
     * lần 2 dừng tại `midViewport` khi chạm ở mốc `160 ms` và chọn đúng ghế hiển thị tại đó.
     */
    @Test
    fun resetViewPreservesSelectionAndFilterAndCancelsOnMidAnimationTap() {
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
        val defaultViewport = bounds.defaultViewport()
        val stdSeat = geometry.seatGeometries.first {
            it.seat.category == SeatCategory.STANDARD && it.seat.baseAvailability == SeatAvailability.AVAILABLE
        }

        // Chọn 1 ghế Thường và bật lọc Ghế thường.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(defaultViewport.worldToScreen(stdSeat.rect.center))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(categoryFilterChipTestTag(SeatCategory.STANDARD)).performClick()
        composeRule.waitForIdle()

        // Phóng to > 2.2x và kéo lệch camera.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            pinch(
                start0 = center - Offset(40f, 0f),
                end0 = center - Offset(260f, 0f),
                start1 = center + Offset(40f, 0f),
                end1 = center + Offset(260f, 0f),
                durationMillis = 400,
            )
            swipe(center + Offset(80f, 60f), center - Offset(90f, 70f), durationMillis = 200)
        }
        composeRule.waitForIdle()
        assertTrue(controller.viewport.scale > defaultViewport.scale * 2.0f)

        // 1. Bấm Đặt lại góc nhìn → camera quay về defaultViewport(), giữ nguyên ghế chọn và bộ lọc.
        composeRule.onNodeWithTag(RESET_VIEW_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()

        assertEquals(defaultViewport.scale, controller.viewport.scale, 1e-2f)
        assertTrue((controller.viewport.offset - defaultViewport.offset).getDistance() < 2f)
        assertEquals(listOf(stdSeat.seat.id), viewModel.uiState.value.selectedSeatIds)
        assertEquals(SeatFilter(categories = setOf(SeatCategory.STANDARD)), viewModel.uiState.value.filter)

        // 2. Phóng lớn lại (3.2x) rồi kích hoạt Reset View và chạm hủy ở mốc 160 ms.
        composeRule.runOnIdle {
            controller.applyTransform(
                previousCentroid = bounds.viewportRect.center,
                panDelta = Offset(-120f, 90f),
                zoomFactor = 3.2f,
            )
        }
        composeRule.waitForIdle()
        val zoomedScale = controller.viewport.scale

        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.onNodeWithTag(RESET_VIEW_BUTTON_TEST_TAG).performClick()
            composeRule.mainClock.advanceTimeBy(160L)
            composeRule.waitForIdle()

            val midViewport = controller.viewport
            assertTrue(
                "Scale giữa Reset View (${midViewport.scale}) phải nhỏ hơn $zoomedScale và lớn hơn ${defaultViewport.scale}",
                midViewport.scale < zoomedScale - 0.1f && midViewport.scale > defaultViewport.scale + 0.1f,
            )

            val marginPx = with(composeRule.density) { 28.dp.toPx() }
            val visibleMatchingSeat = geometry.seatGeometries.first { item ->
                val p = midViewport.worldToScreen(item.rect.center)
                item.seat.category == SeatCategory.STANDARD &&
                    item.seat.baseAvailability == SeatAvailability.AVAILABLE &&
                    item.seat.id != stdSeat.seat.id &&
                    p.x in (bounds.viewportRect.left + marginPx)..(bounds.viewportRect.right - marginPx) &&
                    p.y in (bounds.viewportRect.top + marginPx)..(bounds.viewportRect.bottom - marginPx)
            }

            val tapPoint = midViewport.worldToScreen(visibleMatchingSeat.rect.center)

            // Gửi down và giữ ngón, tiến đồng hồ 300 ms TRƯỚC up để xác nhận scale và offset đã dừng tại down.
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                down(0, tapPoint)
            }
            composeRule.waitForIdle()
            val frozenAtDown = controller.viewport

            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.waitForIdle()
            assertEquals(frozenAtDown.scale, controller.viewport.scale, 1e-4f)
            assertTrue(
                "Reset View phải dừng hẳn trước up (lệch ${(controller.viewport.offset - frozenAtDown.offset).getDistance()} px)",
                (controller.viewport.offset - frozenAtDown.offset).getDistance() < 1e-3f,
            )

            // Nhấc ngón (up) và tua tiếp 400 ms: camera vẫn đứng yên và hit-test đúng ghế hiển thị.
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                up(0)
            }
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()

            assertEquals(frozenAtDown.scale, controller.viewport.scale, 1e-4f)
            assertTrue((controller.viewport.offset - frozenAtDown.offset).getDistance() < 1e-3f)
            assertEquals(
                SeatTapFeedback.SeatHit(visibleMatchingSeat.seat.id),
                viewModel.uiState.value.tapFeedback,
            )
            assertTrue(visibleMatchingSeat.seat.id in viewModel.uiState.value.selectedSeatIds)
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    /**
     * Ca tái hiện chế độ ngang + cỡ chữ 200% (`fontScale = 2.0`) với ghế `E2` đang chọn,
     * bộ lọc `Ghế VIP` + `Đang chọn` (0 kết quả) và Bottom Sheet mở rộng.
     *
     * Tác dụng:
     * Xác minh khi thẻ nổi 0 kết quả không vừa chiều cao Canvas, thông báo `"Không có ghế phù hợp"`
     * cùng nút `"Xóa bộ lọc"` chuyển lên thanh lọc để luôn nhìn thấy và bấm được; nội dung Bottom Sheet
     * cuộn được tới dòng `E2` và hai nút `"Bỏ chọn hết"` / `"Đặt vé"` đủ chiều cao hiển thị rõ nhãn;
     * vẫn chừa vùng Canvas tương tác phía trên sheet; và các thao tác xóa lọc + bỏ chọn `E2` hoạt động thực sự.
     *
     * Đầu vào:
     * Khung chiều cao ngang `411 dp` với `Configuration.ORIENTATION_LANDSCAPE` và `fontScale = 2.0f`,
     * chọn ghế `E2`, bật `Ghế VIP` + `Đang chọn`, mở rộng Bottom Sheet.
     *
     * Đầu ra:
     * Xác nhận `EMPTY_FILTER_INLINE_BAR_TEST_TAG` và `CLEAR_FILTER_BUTTON_TEST_TAG` hiển thị trên mép sheet,
     * sheet cuộn được tới `E2` và các nút hành động, còn vùng Canvas > `48 dp`, và cả xóa lọc lẫn xóa `E2` đều có hiệu lực.
     */
    @Test
    fun landscape200PercentFontScaleZeroFilterExpandedSheetScrollsAndRemainsUsable() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController
        lateinit var scaffoldState: BottomSheetScaffoldState

        composeRule.setContent {
            val baseConfig = LocalConfiguration.current
            val baseDensity = LocalDensity.current
            val landscapeConfig = Configuration(baseConfig).apply {
                orientation = Configuration.ORIENTATION_LANDSCAPE
            }
            CompositionLocalProvider(
                LocalConfiguration provides landscapeConfig,
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f),
            ) {
                TixBoxTheme {
                    controller = rememberViewportController()
                    scaffoldState = rememberBottomSheetScaffoldState(
                        bottomSheetState = rememberStandardBottomSheetState(
                            initialValue = SheetValue.PartiallyExpanded,
                            skipHiddenState = true,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(411.dp),
                    ) {
                        SeatMapScreen(
                            viewModel = viewModel,
                            viewportController = controller,
                            scaffoldState = scaffoldState,
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Chọn E2, bật Ghế VIP + Đang chọn (0 kết quả) rồi mở rộng Bottom Sheet.
        composeRule.runOnIdle {
            viewModel.onCanvasTapped("E2")
            viewModel.toggleCategoryFilter(SeatCategory.VIP)
            viewModel.toggleAvailabilityFilter(SeatAvailability.SELECTED)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        assertEquals(SheetValue.Expanded, scaffoldState.bottomSheetState.currentValue)
        assertEquals(0, viewModel.uiState.value.matchingSeatCount)

        // 0. Kiểm tra tiêu đề ngang ở cỡ chữ 200% vẫn hiển thị đủ tên rạp, số phòng và định dạng chiếu.
        val venueLine = readNodeText(SCREENING_VENUE_LINE_TEST_TAG)
        assertTrue(
            "Tiêu đề ngang phải chứa đủ 'TixBox Gigamall · Phòng chiếu 08 · 2D Phụ đề' (nhận: $venueLine)",
            venueLine.contains("TixBox Gigamall · Phòng chiếu 08 · 2D Phụ đề"),
        )
        composeRule.onNodeWithTag(SCREENING_VENUE_LINE_TEST_TAG).assertIsDisplayed()

        // 1. Thẻ nổi không còn bị kẹt/cắt trên Canvas; thay vào đó thông báo 0 kết quả và nút Xóa bộ lọc hiển thị ở thanh lọc.
        composeRule.onNodeWithTag(EMPTY_FILTER_CARD_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(EMPTY_FILTER_INLINE_BAR_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(CLEAR_FILTER_BUTTON_TEST_TAG).assertIsDisplayed()

        // 2. Vẫn còn vùng Canvas khả dụng phía trên mép Bottom Sheet mở rộng.
        val canvasBounds = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).getUnclippedBoundsInRoot()
        val canvasTopPx = with(composeRule.density) { canvasBounds.top.toPx() }
        val expandedSheetTopPx = scaffoldState.bottomSheetState.requireOffset()
        val visibleCanvasHeightDp = with(composeRule.density) { (expandedSheetTopPx - canvasTopPx).toDp() }
        assertTrue(
            "Vẫn phải còn vùng Canvas tương tác phía trên sheet mở rộng (hiện có $visibleCanvasHeightDp)",
            visibleCanvasHeightDp >= 48.dp,
        )

        // 3. Nội dung Bottom Sheet cuộn được tới dòng E2 và hai nút hành động có đủ chiều cao hiển thị nhãn.
        composeRule.onNodeWithTag(SHEET_SELECTED_LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(selectedSeatRowTestTag("E2")))
        composeRule.onNodeWithTag(selectedSeatRowTestTag("E2")).assertIsDisplayed()
        composeRule.onNodeWithTag(removeSeatButtonTestTag("E2")).assertIsDisplayed()

        composeRule.onNodeWithTag(SHEET_SELECTED_LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG))
        composeRule.onNodeWithTag(SHEET_CLEAR_ALL_BUTTON_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Bỏ chọn hết").assertIsDisplayed()
        composeRule.onNodeWithText("Đặt vé").assertIsDisplayed()
        val clearBtnBounds = composeRule.onNodeWithTag(SHEET_CLEAR_ALL_BUTTON_TEST_TAG).getUnclippedBoundsInRoot()
        val confirmBtnBounds = composeRule.onNodeWithTag(SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG).getUnclippedBoundsInRoot()
        assertTrue("Nút Bỏ chọn hết phải đủ cao >= 40 dp", (clearBtnBounds.bottom - clearBtnBounds.top) >= 40.dp)
        assertTrue("Nút Đặt vé phải đủ cao >= 40 dp", (confirmBtnBounds.bottom - confirmBtnBounds.top) >= 40.dp)

        // 4. Bấm Xóa bộ lọc trên thanh lọc có hiệu lực ngay và giữ nguyên E2.
        composeRule.onNodeWithTag(CLEAR_FILTER_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        assertFalse(viewModel.uiState.value.filter.isActive)
        assertEquals(192, viewModel.uiState.value.matchingSeatCount)
        assertEquals(listOf("E2"), viewModel.uiState.value.selectedSeatIds)

        // 5. Cuộn tới dòng E2 và bấm nút bỏ chọn E2 trên sheet có hiệu lực ngay.
        composeRule.onNodeWithTag(SHEET_SELECTED_LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(selectedSeatRowTestTag("E2")))
        composeRule.onNodeWithTag(removeSeatButtonTestTag("E2")).performClick()
        composeRule.waitForIdle()
        assertTrue(viewModel.uiState.value.selectedSeatIds.isEmpty())
    }

    /**
     * Ca hồi quy màn hình dọc hẹp (`1080 × 1500` tương đương `411 × 571 dp`) với cỡ chữ 200% (`fontScale = 2.0`):
     * bắt đầu từ góc nhìn đang phóng vào ghế `E2`, bật `Ghế VIP` + `Đang chọn` để tạo 0 kết quả rồi bấm `Xóa bộ lọc`;
     * cả `scale`, `offset`, kích thước vùng nhìn Canvas lẫn lựa chọn `E2` phải giữ nguyên ở cả hai bước.
     *
     * Tác dụng:
     * Chặn triệt để lỗi thanh thông báo 0 kết quả thêm hàng mới làm co `SeatMapCanvas` và kích hoạt
     * `ViewportController.updateBounds()` đặt lại camera về góc nhìn mặc định trên màn hình hẹp.
     *
     * Đầu vào:
     * Khung dọc `411 × 571 dp` với `Configuration.ORIENTATION_PORTRAIT` và `fontScale = 2.0f`,
     * chọn ghế `E2`, mở sheet và bấm định vị `E2` để phóng lớn camera trước khi lọc về 0 kết quả.
     *
     * Đầu ra:
     * Xác nhận tại mốc 0 kết quả và sau khi bấm `Xóa bộ lọc`, `controller.bounds`, `controller.viewport.scale`,
     * `controller.viewport.offset` đều bất biến và ghế `E2` vẫn nằm trong `selectedSeatIds`.
     */
    @Test
    fun narrowScreen200PercentFontScaleZeroFilterPreservesZoomedCameraAndSelection() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController
        lateinit var scaffoldState: BottomSheetScaffoldState

        composeRule.setContent {
            val baseConfig = LocalConfiguration.current
            val baseDensity = LocalDensity.current
            val portraitConfig = Configuration(baseConfig).apply {
                orientation = Configuration.ORIENTATION_PORTRAIT
            }
            CompositionLocalProvider(
                LocalConfiguration provides portraitConfig,
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f),
            ) {
                TixBoxTheme {
                    controller = rememberViewportController()
                    scaffoldState = rememberBottomSheetScaffoldState(
                        bottomSheetState = rememberStandardBottomSheetState(
                            initialValue = SheetValue.PartiallyExpanded,
                            skipHiddenState = true,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .width(411.dp)
                            .height(571.dp),
                    ) {
                        SeatMapScreen(
                            viewModel = viewModel,
                            viewportController = controller,
                            scaffoldState = scaffoldState,
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats)
        val e2 = geometry.seatById.getValue("E2")
        val defaultViewport = controller.bounds!!.defaultViewport()

        // 0. Kiểm tra dòng rạp/phòng ở tiêu đề dọc 200% hiển thị đầy đủ tên rạp, phòng 08 và 2D Phụ đề.
        val venueLine = readNodeText(SCREENING_VENUE_LINE_TEST_TAG)
        assertEquals("TixBox Gigamall · Phòng chiếu 08 · 2D Phụ đề", venueLine)
        composeRule.onNodeWithTag(SCREENING_VENUE_LINE_TEST_TAG).assertIsDisplayed()

        // 1. Chọn ghế E2 trên Canvas, mở sheet và bấm định vị E2 để đưa camera vào trạng thái đang phóng lớn.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(defaultViewport.worldToScreen(e2.rect.center))
        }
        composeRule.waitForIdle()
        assertEquals(listOf("E2"), viewModel.uiState.value.selectedSeatIds)

        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SHEET_SELECTED_LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(selectedSeatRowTestTag("E2")))
        composeRule.onNodeWithTag(selectedSeatRowTestTag("E2")).performClick()
        composeRule.waitForIdle()

        val boundsBefore = controller.bounds!!
        val zoomedViewport = controller.viewport
        assertTrue(
            "Camera phải đang phóng lớn sau khi định vị E2 (scale=${zoomedViewport.scale}, fit=${defaultViewport.scale})",
            zoomedViewport.scale >= defaultViewport.scale * 2.0f,
        )

        // 2. Bật Ghế VIP rồi bật Đang chọn để tạo trạng thái 0 kết quả trên màn hình dọc hẹp 200%.
        composeRule.onNodeWithTag(categoryFilterChipTestTag(SeatCategory.VIP)).performClick()
        composeRule.waitForIdle()
        val selectedChipTag = availabilityFilterChipTestTag(SeatAvailability.SELECTED)
        composeRule.onNodeWithTag(FILTER_BAR_TEST_TAG).performScrollToNode(hasTestTag(selectedChipTag))
        composeRule.onNodeWithTag(selectedChipTag).performClick()
        composeRule.waitForIdle()

        assertEquals(0, viewModel.uiState.value.matchingSeatCount)
        assertEquals(listOf("E2"), viewModel.uiState.value.selectedSeatIds)
        composeRule.onNodeWithTag(EMPTY_FILTER_INLINE_BAR_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(CLEAR_FILTER_BUTTON_TEST_TAG).assertIsDisplayed()
        assertEquals("Vùng giới hạn Canvas phải giữ nguyên khi hiện thông báo 0 kết quả", boundsBefore, controller.bounds)
        assertEquals(zoomedViewport.scale, controller.viewport.scale, 1e-4f)
        assertTrue(
            "Offset camera không được dịch chuyển khi lọc về 0 kết quả (lệch ${(controller.viewport.offset - zoomedViewport.offset).getDistance()} px)",
            (controller.viewport.offset - zoomedViewport.offset).getDistance() < 1e-3f,
        )

        // 3. Bấm Xóa bộ lọc: khôi phục 192 ghế, vẫn giữ E2 đang chọn và giữ nguyên cả scale lẫn offset đang phóng.
        composeRule.onNodeWithTag(CLEAR_FILTER_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()

        assertFalse(viewModel.uiState.value.filter.isActive)
        assertEquals(192, viewModel.uiState.value.matchingSeatCount)
        assertEquals(listOf("E2"), viewModel.uiState.value.selectedSeatIds)
        composeRule.onNodeWithTag(FILTER_BAR_TEST_TAG).assertIsDisplayed()
        assertEquals("Vùng giới hạn Canvas phải giữ nguyên sau khi xóa bộ lọc", boundsBefore, controller.bounds)
        assertEquals(zoomedViewport.scale, controller.viewport.scale, 1e-4f)
        assertTrue(
            "Offset camera không được dịch chuyển sau khi xóa bộ lọc (lệch ${(controller.viewport.offset - zoomedViewport.offset).getDistance()} px)",
            (controller.viewport.offset - zoomedViewport.offset).getDistance() < 1e-3f,
        )
    }

    /**
     * Kiểm tra nút chú thích đóng/mở bảng [LEGEND_PANEL_TEST_TAG] hiển thị đầy đủ 3 hạng ghế và 4 trạng thái.
     *
     * Tác dụng:
     * Xác minh bảng chú thích truy cập dễ dàng một chạm, không bật sẵn che bản đồ và đóng sạch khi bấm nút `×`.
     *
     * Đầu vào:
     * Màn hình [SeatMapScreen] ở trạng thái khởi tạo mặc định.
     *
     * Đầu ra:
     * Xác nhận bảng chú thích ban đầu ẩn, mở lên hiển thị đủ nội dung tiếng Việt và đóng lại khi bấm nút đóng.
     */
    @Test
    fun legendPanelTogglesOpenAndClosedCleanly() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        composeRule.setContent {
            TixBoxTheme {
                SeatMapScreen(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(LEGEND_PANEL_TEST_TAG).assertDoesNotExist()

        composeRule.onNodeWithTag(LEGEND_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LEGEND_PANEL_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Chú thích sơ đồ").assertIsDisplayed()
        composeRule.onNodeWithText("Ghế đôi · 2 chỗ").assertIsDisplayed()

        composeRule.onNodeWithTag(LEGEND_CLOSE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LEGEND_PANEL_TEST_TAG).assertDoesNotExist()
    }

    /**
     * Đọc chuỗi văn bản đang hiển thị trên một node Compose theo [tag].
     *
     * Tác dụng:
     * Hỗ trợ đối chiếu nội dung văn bản tiếng Việt thực tế tại dòng phản hồi chạm.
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
