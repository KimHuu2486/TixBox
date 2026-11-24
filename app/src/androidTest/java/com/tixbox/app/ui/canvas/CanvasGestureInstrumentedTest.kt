package com.tixbox.app.ui.canvas

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.ui.screen.SeatMapScreen
import com.tixbox.app.ui.screen.TAP_FEEDBACK_TEST_TAG
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.state.SeatTapFeedback
import com.tixbox.app.ui.theme.LightTixBoxColors
import com.tixbox.app.ui.theme.TixBoxTheme
import com.tixbox.app.ui.viewmodel.SeatMapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Bộ kiểm thử tích hợp cử chỉ đa chạm và kiểm chứng hình ảnh độc lập trên thiết bị/emulator Android.
 *
 * Tác dụng:
 * Tiêm trực tiếp các sự kiện chạm thật (pinch hai ngón, kéo một ngón, hai ngón dưới ngưỡng `touchSlop`
 * nhấc theo cả hai thứ tự FIFO/LIFO, hai fixture tách biệt cho `down` bị tiêu thụ ở `Initial` và ở
 * `Main` của cha, hồi quy ghế khuất ở biên Canvas, chạm xác định từ pixel ảnh thực tế `captureToImage()`
 * sau Pan/Zoom và chạm hai ghế liên tiếp giữ nguyên góc nhìn).
 *
 * Đầu vào:
 * Khởi chạy cây Compose thật của [SeatMapCanvas] và [SeatMapScreen] thông qua [createComposeRule].
 *
 * Đầu ra:
 * Xác minh toàn bộ tiêu chí nghiệm thu Phase 2 trên emulator thực tế.
 */
class CanvasGestureInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * Ca G1: Hai ngón chạm dưới ngưỡng `touchSlop` rồi nhấc theo thứ tự FIFO (ngón 1 trước, ngón 2 sau)
     * không được phát sinh tap và không làm dịch chuyển góc nhìn.
     *
     * Tác dụng:
     * Ngăn ngừa lỗi tap ảo của bộ nhận dạng xếp chồng khi người dùng đặt hai ngón chuẩn bị pinch rồi hủy.
     *
     * Đầu vào:
     * Tiêm `down(0)` → `down(1)` → dịch chuyển `2 px` (< `touchSlop / 3`) → `up(0)` → `up(1)`.
     *
     * Đầu ra:
     * Xác nhận `tapCount == 0`, `tapFeedback == None` và camera không đổi.
     */
    @Test
    fun twoFingersBelowTouchSlopLiftedFifoDoNotFireTap() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController
        var tapCount = 0

        composeRule.setContent {
            TixBoxTheme {
                controller = rememberViewportController()
                SeatMapCanvas(
                    uiState = viewModel.uiState.value,
                    geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats),
                    controller = controller,
                    onSeatTapped = {
                        tapCount++
                        viewModel.onCanvasTapped(it)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeRule.waitForIdle()
        val before = controller.viewport

        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            val p1 = center - Offset(60f, 0f)
            val p2 = center + Offset(60f, 0f)
            down(0, p1)
            advanceEventTime(20)
            down(1, p2)
            advanceEventTime(20)
            moveTo(0, p1 + Offset(2f, 1f))
            moveTo(1, p2 - Offset(2f, 1f))
            advanceEventTime(20)
            up(0)
            advanceEventTime(20)
            up(1)
        }
        composeRule.waitForIdle()

        assertEquals(0, tapCount)
        assertEquals(SeatTapFeedback.None, viewModel.uiState.value.tapFeedback)
        assertEquals(before.scale, controller.viewport.scale, 1e-4f)
        assertTrue((controller.viewport.offset - before.offset).getDistance() < 1e-3f)
    }

    /**
     * Ca G2: Hai ngón chạm dưới ngưỡng `touchSlop` rồi nhấc theo thứ tự LIFO (ngón 2 trước, ngón 1 sau)
     * không được phát sinh tap và không làm dịch chuyển góc nhìn.
     *
     * Tác dụng:
     * Xác minh tính đối xứng khi người dùng nhấc ngón đặt sau trước trong cử chỉ hai ngón chưa vượt ngưỡng.
     *
     * Đầu vào:
     * Tiêm `down(0)` → `down(1)` → dịch chuyển `2 px` → `up(1)` → `up(0)`.
     *
     * Đầu ra:
     * Xác nhận `tapCount == 0`, `tapFeedback == None` và camera không đổi.
     */
    @Test
    fun twoFingersBelowTouchSlopLiftedLifoDoNotFireTap() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController
        var tapCount = 0

        composeRule.setContent {
            TixBoxTheme {
                controller = rememberViewportController()
                SeatMapCanvas(
                    uiState = viewModel.uiState.value,
                    geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats),
                    controller = controller,
                    onSeatTapped = {
                        tapCount++
                        viewModel.onCanvasTapped(it)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeRule.waitForIdle()
        val before = controller.viewport

        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            val p1 = center - Offset(60f, 0f)
            val p2 = center + Offset(60f, 0f)
            down(0, p1)
            advanceEventTime(20)
            down(1, p2)
            advanceEventTime(20)
            moveTo(0, p1 + Offset(1f, 2f))
            moveTo(1, p2 - Offset(1f, 2f))
            advanceEventTime(20)
            up(1)
            advanceEventTime(20)
            up(0)
        }
        composeRule.waitForIdle()

        assertEquals(0, tapCount)
        assertEquals(SeatTapFeedback.None, viewModel.uiState.value.tapFeedback)
        assertEquals(before.scale, controller.viewport.scale, 1e-4f)
        assertTrue((controller.viewport.offset - before.offset).getDistance() < 1e-3f)
    }

    /**
     * Ca G3a (fixture riêng): `down` bị tiêu thụ ngay ở lượt `PointerEventPass.Initial`
     * phải chặn cả tap lẫn kéo vượt `touchSlop` trong góc nhìn có khoảng pan lớn.
     *
     * Tác dụng:
     * Khởi tạo fixture chỉ lắng nghe cố định `PointerEventPass.Initial`, chỉ tiêu thụ riêng sự kiện `down`
     * để kiểm chứng `detectSeatMapGestures` khóa đồng thời cả nhánh Tap và nhánh Pan/Pinch.
     *
     * Đầu vào:
     * Góc nhìn phóng `2.5x` (có khoảng pan > 150 px cả 4 hướng), sau đó tiêm 1 tap và 1 swipe 180 px.
     *
     * Đầu ra:
     * Xác nhận `consumedDownCount == 2`, `tapCount == 0`, và cả `scale` lẫn `offset` không đổi.
     */
    @Test
    fun downConsumedAtInitialBlocksTapAndDrag() {
        verifyConsumedDownBlocksTapAndDrag(consumePass = PointerEventPass.Initial)
    }

    /**
     * Ca G3b (fixture riêng): `down` bị thành phần cha tiêu thụ ở lượt `PointerEventPass.Main`
     * (Canvas chỉ thấy ở lượt `PointerEventPass.Final`) phải chặn cả tap lẫn kéo vượt `touchSlop`.
     *
     * Tác dụng:
     * Khởi tạo fixture chỉ lắng nghe cố định `PointerEventPass.Main` ở thành phần cha,
     * đảm bảo `SeatMapCanvas` chạy lượt `Main` trước với `firstDown.isConsumed == false`
     * rồi phát hiện tiêu thụ chính xác ở lượt `Final`, chặn cả tap lẫn kéo sau đó.
     *
     * Đầu vào:
     * Góc nhìn phóng `2.5x` (có khoảng pan > 150 px cả 4 hướng), sau đó tiêm 1 tap và 1 swipe 180 px.
     *
     * Đầu ra:
     * Xác nhận `consumedDownCount == 2`, `tapCount == 0`, và cả `scale` lẫn `offset` không đổi.
     */
    @Test
    fun downConsumedByParentAtMainDetectedAtFinalBlocksTapAndDrag() {
        verifyConsumedDownBlocksTapAndDrag(consumePass = PointerEventPass.Main)
    }

    /**
     * Ca G4: Kéo một ngón và pinch hai ngón vượt ngưỡng không sinh tap, giữ điểm neo khi pinch
     * và dừng chính xác tại biên pan cũng như giới hạn `[0.8x, 5.0x]`.
     *
     * Tác dụng:
     * Kiểm chứng toàn bộ tương tác camera trên bề mặt Canvas thực tế.
     *
     * Đầu vào:
     * Chuỗi `swipe`, `pinch` phóng to, nhiều `swipe` kịch biên, pinch tới cực đại và cực tiểu.
     *
     * Đầu ra:
     * Xác nhận `tapCount == 0`, độ trôi điểm neo `< 1.0` world unit, dừng đúng biên `worldBounds` và min/max scale.
     */
    @Test
    fun panAndPinchBeyondTouchSlopDoNotFireTapAndRespectLimits() {
        val repository = MockHallRepository()
        val uiState = SeatMapUiState(repository.getShowtimeInfo(), repository.getSeats())
        val geometry = HallLayoutEngine.buildGeometry(uiState.seats)
        lateinit var controller: ViewportController
        var tapCount = 0

        composeRule.setContent {
            TixBoxTheme {
                controller = rememberViewportController()
                SeatMapCanvas(
                    uiState = uiState,
                    geometry = geometry,
                    controller = controller,
                    onSeatTapped = { tapCount++ },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeRule.waitForIdle()
        val bounds = controller.bounds!!

        // 1. Kéo 1 ngón qua trung tâm không sinh tap.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            swipe(center - Offset(80f, 0f), center + Offset(80f, 0f), durationMillis = 250)
        }
        composeRule.waitForIdle()
        assertEquals(0, tapCount)

        // 2. Pinch quanh tâm khung nhìn: phóng > 2x và điểm neo đứng yên (< 1.0 đơn vị world).
        val beforePinch = controller.viewport
        val pinchCenter = bounds.viewportRect.center
        val worldUnderFingers = beforePinch.screenToWorld(pinchCenter)
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            pinch(
                start0 = pinchCenter - Offset(40f, 0f),
                end0 = pinchCenter - Offset(240f, 0f),
                start1 = pinchCenter + Offset(40f, 0f),
                end1 = pinchCenter + Offset(240f, 0f),
                durationMillis = 450,
            )
        }
        composeRule.waitForIdle()
        assertEquals(0, tapCount)
        val afterPinch = controller.viewport
        assertTrue(
            "Scale phải tăng > 2x: ${afterPinch.scale} vs ${beforePinch.scale}",
            afterPinch.scale > beforePinch.scale * 2f,
        )
        val anchorDrift = (afterPinch.screenToWorld(pinchCenter) - worldUnderFingers).getDistance()
        assertTrue("Độ trôi điểm neo quá lớn: $anchorDrift", anchorDrift < 1.0f)

        // 3. Kéo vượt biên trái/trên nhiều lần: dừng đúng mép viewportRect và giữ nguyên scale.
        repeat(4) {
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                swipe(centerLeft + Offset(40f, 0f), centerRight, durationMillis = 200)
            }
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                swipe(topCenter + Offset(0f, 40f), bottomCenter, durationMillis = 200)
            }
        }
        composeRule.waitForIdle()
        assertEquals(0, tapCount)
        assertEquals(afterPinch.scale, controller.viewport.scale, 1e-3f)
        val mapAfterDrag = controller.viewport.worldToScreen(geometry.worldBounds)
        assertEquals(bounds.viewportRect.left, mapAfterDrag.left, 1.5f)
        assertEquals(bounds.viewportRect.top, mapAfterDrag.top, 1.5f)

        // 4. Phóng tối đa dừng ở 5.0x fitScale, thu tối thiểu dừng ở 0.8x fitScale.
        repeat(4) {
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                pinch(
                    start0 = center - Offset(25f, 0f),
                    end0 = center - Offset(320f, 0f),
                    start1 = center + Offset(25f, 0f),
                    end1 = center + Offset(320f, 0f),
                    durationMillis = 250,
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(bounds.maxScale, controller.viewport.scale, 1e-2f)

        repeat(6) {
            composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
                pinch(
                    start0 = center - Offset(320f, 0f),
                    end0 = center - Offset(25f, 0f),
                    start1 = center + Offset(320f, 0f),
                    end1 = center + Offset(25f, 0f),
                    durationMillis = 250,
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(bounds.minScale, controller.viewport.scale, 1e-2f)
        assertEquals(0, tapCount)
    }

    /**
     * Ca hồi quy biên Canvas trên thiết bị thật: ghế `E6` khuất hoàn toàn ngoài biên trái
     * không được nhận chạm khi tap vào dải dung sai sát mép; khi dịch để `E6` lộ một phần
     * thì chạm vào phần lộ và dải dung sai vẫn trả đúng `E6`.
     *
     * Tác dụng:
     * Kiểm chứng đầu-cuối (end-to-end) quy tắc đồng bộ `visibleWorld` giữa [SeatMapRenderer] và
     * [com.tixbox.app.geometry.SeatHitTester] trên màn hình [SeatMapScreen] thực tế.
     *
     * Đầu vào:
     * Ép giao diện Sáng (`darkTheme = false`) để so khớp màu nhấn `#D84315`; đặt `scale = 5f`,
     * căn `visibleWorld.left = 277f` (khuất `E6.right = 276f`), chạm mép trái;
     * sau đó dịch `15 px` sang phải để `E6` lộ `10 px` rồi chạm lại.
     *
     * Đầu ra:
     * Khi `E6` khuất: footer hiển thị `"Ngoài vùng ghế"` và không có vòng nhấn `#D84315`.
     * Khi `E6` lộ một phần: footer bắt đầu bằng `"E6 ·"` và vòng nhấn `#D84315` xuất hiện ở biên trái.
     */
    @Test
    fun offScreenEdgeSeatReturnsEmptySpaceWhilePartiallyVisibleEdgeSeatHits() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController

        composeRule.setContent {
            TixBoxTheme(darkTheme = false) {
                controller = rememberViewportController()
                SeatMapScreen(
                    viewModel = viewModel,
                    viewportController = controller,
                )
            }
        }
        composeRule.waitForIdle()
        val geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats)
        val e6 = geometry.seatById.getValue("E6").rect
        val bounds = controller.bounds!!
        val targetScale = min(5f, bounds.maxScale)
        assertEquals(5f, targetScale, 1e-3f)

        // Đặt góc nhìn sao cho visibleWorld.left = 277f (E6.right = 276f khuất hẳn ngoài biên trái)
        // và tâm dọc của E6 nằm giữa Canvas.
        composeRule.runOnIdle {
            val factor = targetScale / controller.viewport.scale
            controller.applyTransform(
                previousCentroid = bounds.viewportRect.center,
                panDelta = Offset.Zero,
                zoomFactor = factor,
            )
            val desiredOffsetX = -(e6.right + 1f) * targetScale // visibleWorld.left = 277f
            val desiredOffsetY = bounds.viewportRect.center.y - e6.center.y * targetScale
            val panDelta = Offset(
                x = desiredOffsetX - controller.viewport.offset.x,
                y = desiredOffsetY - controller.viewport.offset.y,
            )
            controller.applyTransform(
                previousCentroid = bounds.viewportRect.center,
                panDelta = panDelta,
                zoomFactor = 1f,
            )
        }
        composeRule.waitForIdle()

        val canvasBounds = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).getUnclippedBoundsInRoot()
        val canvasWidthPx = with(composeRule.density) { (canvasBounds.right - canvasBounds.left).toPx() }
        val canvasHeightPx = with(composeRule.density) { (canvasBounds.bottom - canvasBounds.top).toPx() }
        val visibleWorld = controller.viewport.visibleWorldRect(canvasWidthPx, canvasHeightPx)
        assertEquals(277f, visibleWorld.left, 0.2f)
        assertFalse("E6 phải khuất hoàn toàn ngoài biên trái", e6.overlaps(visibleWorld))

        val beforeOffScreenTap = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).captureToImage()
        val screenY = controller.viewport.worldToScreen(e6.center).y

        // Chạm tại x = 8 px (world x = 278.6f, nằm trong dải dung sai cũ của E6).
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(Offset(8f, screenY))
        }
        composeRule.waitForIdle()

        assertEquals(SeatTapFeedback.EmptySpace, viewModel.uiState.value.tapFeedback)
        assertEquals("Ngoài vùng ghế", readNodeText(TAP_FEEDBACK_TEST_TAG))
        val afterOffScreenTap = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).captureToImage()
        assertNull(
            "Không được vẽ vòng nhấn khi chạm ghế khuất ngoài biên",
            findAccentRingBounds(before = beforeOffScreenTap, after = afterOffScreenTap),
        )

        // Dịch sơ đồ sang phải 15 px để visibleWorld.left = 274f (E6 lộ 10 px ở mép trái).
        composeRule.runOnIdle {
            controller.applyTransform(
                previousCentroid = bounds.viewportRect.center,
                panDelta = Offset(15f, 0f),
                zoomFactor = 1f,
            )
        }
        composeRule.waitForIdle()
        val partialVisibleWorld = controller.viewport.visibleWorldRect(canvasWidthPx, canvasHeightPx)
        assertTrue("E6 phải lộ một phần ở mép trái", e6.overlaps(partialVisibleWorld))

        // Chạm vào phần lộ của E6 (x = 5 px) và vào dải dung sai sát mép phải của E6 (x = 20 px).
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(Offset(5f, screenY))
        }
        composeRule.waitForIdle()
        assertEquals(SeatTapFeedback.SeatHit("E6"), viewModel.uiState.value.tapFeedback)
        assertTrue(readNodeText(TAP_FEEDBACK_TEST_TAG).startsWith("E6 ·"))

        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(Offset(20f, screenY))
        }
        composeRule.waitForIdle()
        assertEquals(SeatTapFeedback.SeatHit("E6"), viewModel.uiState.value.tapFeedback)
        assertTrue(readNodeText(TAP_FEEDBACK_TEST_TAG).startsWith("E6 ·"))
    }

    /**
     * Ca §4.2.2: Xác định vị trí một ghế trực tiếp từ pixel ảnh hiển thị thực tế sau Pan/Zoom
     * (không dùng `ViewportState.worldToScreen`), chạm vào tọa độ ảnh đó rồi đối chiếu đồng thời
     * mã ghế ở đầu dòng footer và vị trí vòng nhấn `#D84315` vẽ trên Canvas.
     *
     * Tác dụng:
     * Cung cấp bằng chứng độc lập giữa ma trận vẽ thực tế của Canvas và phép biến đổi `screenToWorld`
     * của bộ hit-testing.
     *
     * Đầu vào:
     * Màn hình đầy đủ [SeatMapScreen] sau chuỗi `pinch` (> 2.2x) và `swipe`.
     *
     * Đầu ra:
     * Xác nhận footer bắt đầu bằng mã ghế hợp lệ ở trạng thái Còn trống, ảnh sau chạm có cụm pixel
     * vòng nhấn `#D84315` bao quanh đúng điểm chạm ảnh `(px, py)` với độ lệch tâm `<= 4 dp`.
     */
    @Test
    fun pixelGroundedTapAfterPanAndZoomMatchesFooterAndRenderedFocusRing() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController

        composeRule.setContent {
            TixBoxTheme(darkTheme = false) {
                controller = rememberViewportController()
                SeatMapScreen(
                    viewModel = viewModel,
                    viewportController = controller,
                )
            }
        }
        composeRule.waitForIdle()
        val bounds = controller.bounds!!

        // 1. Pinch phóng > 2.2x và pan lệch khỏi vị trí mặc định.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            pinch(
                start0 = center - Offset(40f, 0f),
                end0 = center - Offset(260f, 0f),
                start1 = center + Offset(40f, 0f),
                end1 = center + Offset(260f, 0f),
                durationMillis = 450,
            )
            swipe(center + Offset(80f, 60f), center - Offset(90f, 70f), durationMillis = 250)
        }
        composeRule.waitForIdle()
        assertTrue(controller.viewport.scale > bounds.fitScale * 2.2f)

        // 2. Chụp ảnh Canvas thực tế TRƯỚC khi chạm và tìm tâm một ghế Còn trống trực tiếp từ pixel.
        val visibleCanvasBottomPx = bounds.viewportRect.bottom.toInt()
        val beforeImage = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).captureToImage()
        val minSeatPx = with(composeRule.density) { 24.dp.toPx() }
        val maxSeatPx = with(composeRule.density) { 120.dp.toPx() }
        val visualSeatBox = findRenderedAvailableSeatBox(
            image = beforeImage,
            minSeatPx = minSeatPx,
            maxSeatPx = maxSeatPx,
            maxY = visibleCanvasBottomPx,
        )
        assertNotNull("Phải tìm thấy ít nhất một ghế Còn trống trong ảnh chụp Canvas sau zoom", visualSeatBox)
        val visualTapPoint = visualSeatBox!!.center

        // 3. Tiêm chạm thật vào đúng tọa độ trích từ ảnh pixel.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(visualTapPoint)
        }
        composeRule.waitForIdle()

        // 4. Đối chiếu văn bản ở phản hồi chạm: mã ghế phải nằm ngay đầu dòng và đã chuyển sang Đang chọn.
        val footerText = readNodeText(TAP_FEEDBACK_TEST_TAG)
        assertTrue(
            "Phản hồi chạm phải bắt đầu bằng mã ghế Đang chọn, nhận được: '$footerText'",
            Regex("^[A-O][0-9]{1,2} · .+ · Đang chọn$").matches(footerText),
        )
        assertEquals(1, viewModel.uiState.value.selectedSeatIds.size)

        // 5. Chụp ảnh Canvas SAU chạm và xác nhận cụm pixel màu nhấn #D84315 (ghế chọn + vòng nhấn) bao quanh đúng visualTapPoint.
        val afterImage = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).captureToImage()
        val ringBox = findAccentRingBounds(
            before = beforeImage,
            after = afterImage,
            maxY = visibleCanvasBottomPx,
        )
        assertNotNull("Ảnh sau chạm phải xuất hiện cụm pixel vòng nhấn #D84315", ringBox)

        val ring = ringBox!!
        assertTrue(
            "Điểm chạm ảnh $visualTapPoint phải nằm trong vòng nhấn $ring",
            visualTapPoint.x > ring.left && visualTapPoint.x < ring.right &&
                visualTapPoint.y > ring.top && visualTapPoint.y < ring.bottom,
        )
        val maxCenterErrorPx = with(composeRule.density) { 4.dp.toPx() }
        val centerErrorPx = hypot(ring.center.x - visualTapPoint.x, ring.center.y - visualTapPoint.y)
        assertTrue(
            "Tâm vòng nhấn lệch $centerErrorPx px (> $maxCenterErrorPx px) so với tâm ghế trên ảnh",
            centerErrorPx <= maxCenterErrorPx,
        )
    }

    /**
     * Ca §4.2.3: Chạm hai ghế liên tiếp sau khi phóng to xác nhận phản hồi footer và vòng nhấn cập nhật
     * đúng sang ghế mới trong khi góc nhìn camera và kích thước Canvas giữ nguyên tuyệt đối.
     *
     * Tác dụng:
     * Đảm bảo chiều cao vùng phản hồi cố định 1 dòng không làm đổi kích thước Canvas và không làm bật
     * camera về góc nhìn mặc định khi chạm liên tiếp các ghế có độ dài thông báo khác nhau.
     *
     * Đầu vào:
     * Màn hình [SeatMapScreen] ép giao diện Sáng (`darkTheme = false`) để so khớp màu nhấn `#D84315`,
     * sau khi phóng `> 2.2x`, chọn 2 ghế khác nhau đang nằm trong khung nhìn rồi chạm lần lượt ghế 1 và ghế 2.
     *
     * Đầu ra:
     * Xác nhận footer đổi mã đầu dòng tương ứng, `scale`/`offset`/`canvasSize` không đổi,
     * và vòng nhấn `#D84315` di chuyển sang ghế 2.
     */
    @Test
    fun consecutiveTwoSeatTapsAfterZoomUpdateFeedbackWhilePreservingViewport() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        lateinit var controller: ViewportController

        composeRule.setContent {
            TixBoxTheme(darkTheme = false) {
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

        // Phóng > 2.2x quanh vùng giữa.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            pinch(
                start0 = center - Offset(40f, 0f),
                end0 = center - Offset(260f, 0f),
                start1 = center + Offset(40f, 0f),
                end1 = center + Offset(260f, 0f),
                durationMillis = 450,
            )
        }
        composeRule.waitForIdle()
        assertTrue(controller.viewport.scale > bounds.fitScale * 2.2f)

        val viewport0 = controller.viewport
        val canvasBounds0 = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).getUnclippedBoundsInRoot()
        val baseImage = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).captureToImage()

        // Tìm hai ghế đang hiển thị gọn trong vùng nhìn hiện tại.
        val safeMargin = with(composeRule.density) { 28.dp.toPx() }
        val visibleSeats = geometry.seatGeometries.filter { item ->
            val p = viewport0.worldToScreen(item.rect.center)
            p.x in (bounds.viewportRect.left + safeMargin)..(bounds.viewportRect.right - safeMargin) &&
                p.y in (bounds.viewportRect.top + safeMargin)..(bounds.viewportRect.bottom - safeMargin)
        }
        val firstSeat = visibleSeats.first { it.seat.baseAvailability == SeatAvailability.AVAILABLE }
        val secondSeat = visibleSeats.first { candidate ->
            candidate.seat.id != firstSeat.seat.id &&
                (viewport0.worldToScreen(candidate.rect.center) - viewport0.worldToScreen(firstSeat.rect.center))
                    .getDistance() >= with(composeRule.density) { 24.dp.toPx() }
        }

        // Chạm ghế thứ nhất.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(viewport0.worldToScreen(firstSeat.rect.center))
        }
        composeRule.waitForIdle()
        val text1 = readNodeText(TAP_FEEDBACK_TEST_TAG)
        val viewport1 = controller.viewport
        val canvasBounds1 = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).getUnclippedBoundsInRoot()
        val visibleCanvasBottomPx = bounds.viewportRect.bottom.toInt()
        val imageAfterFirst = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).captureToImage()
        val ring1 = findAccentRingBounds(
            before = baseImage,
            after = imageAfterFirst,
            maxY = visibleCanvasBottomPx,
        )

        assertTrue(
            "Footer lần 1 phải bắt đầu bằng ${firstSeat.seat.id}, nhận: '$text1'",
            text1.startsWith("${firstSeat.seat.id} ·"),
        )
        assertEquals(viewport0.scale, viewport1.scale, 1e-4f)
        assertTrue((viewport1.offset - viewport0.offset).getDistance() < 1e-3f)
        assertEquals(canvasBounds0, canvasBounds1)
        assertNotNull("Phải có vòng nhấn sau chạm lần 1", ring1)

        // Chạm ghế thứ hai.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(viewport0.worldToScreen(secondSeat.rect.center))
        }
        composeRule.waitForIdle()
        val text2 = readNodeText(TAP_FEEDBACK_TEST_TAG)
        val viewport2 = controller.viewport
        val canvasBounds2 = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).getUnclippedBoundsInRoot()
        val imageAfterSecond = composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).captureToImage()
        val ring2 = findAccentRingBounds(
            before = imageAfterFirst,
            after = imageAfterSecond,
            maxY = visibleCanvasBottomPx,
        )

        assertTrue(
            "Footer lần 2 phải bắt đầu bằng ${secondSeat.seat.id}, nhận: '$text2'",
            text2.startsWith("${secondSeat.seat.id} ·"),
        )
        assertNotEquals(text1, text2)
        assertEquals(viewport0.scale, viewport2.scale, 1e-4f)
        assertTrue((viewport2.offset - viewport0.offset).getDistance() < 1e-3f)
        assertEquals(canvasBounds0, canvasBounds2)
        assertNotNull("Phải có vòng nhấn sau chạm lần 2", ring2)

        val minRingShiftPx = with(composeRule.density) { 20.dp.toPx() }
        val ringShift = (ring2!!.center - ring1!!.center).getDistance()
        assertTrue("Vòng nhấn phải dịch chuyển sang ghế 2 (lệch $ringShift px)", ringShift >= minRingShiftPx)
    }

    /**
     * Dựng một fixture độc lập khởi đầu cố định bằng [consumePass] để kiểm chứng việc tiêu thụ
     * riêng sự kiện `down` chặn hoàn toàn cả tap lẫn kéo vượt `touchSlop` trong góc nhìn có khoảng pan.
     *
     * Tác dụng:
     * Tách biệt hoàn toàn vòng đời `pointerInput` giữa ca `Initial` và ca `Main`→`Final`, tránh
     * trạng thái treo lại ở lượt cũ; chỉ tiêu thụ `down` để chứng minh sự kiện `move` không tiêu thụ
     * tiếp theo vẫn không được phép cập nhật camera.
     *
     * Đầu vào:
     * @param consumePass Lượt truyền sự kiện cố định (`Initial` hoặc `Main`) mà thành phần cha tiêu thụ `down`.
     *
     * Đầu ra:
     * Khẳng định `consumedDownCount == 2`, `tapCount == 0`, và `scale`/`offset` giữ nguyên tuyệt đối.
     */
    private fun verifyConsumedDownBlocksTapAndDrag(consumePass: PointerEventPass) {
        val repository = MockHallRepository()
        val uiState = SeatMapUiState(repository.getShowtimeInfo(), repository.getSeats())
        val geometry = HallLayoutEngine.buildGeometry(uiState.seats)
        lateinit var controller: ViewportController
        var tapCount = 0
        var consumedDownCount = 0

        composeRule.setContent {
            TixBoxTheme {
                controller = rememberViewportController()
                ConsumedDownFixture(
                    consumePass = consumePass,
                    uiState = uiState,
                    geometry = geometry,
                    controller = controller,
                    onDownConsumed = { consumedDownCount++ },
                    onSeatTapped = { tapCount++ },
                )
            }
        }
        composeRule.waitForIdle()
        val bounds = controller.bounds!!

        // Đặt góc nhìn phóng 2.5x ở trung tâm để chắc chắn còn dư > 150 px khoảng pan trên cả hai trục.
        composeRule.runOnIdle {
            controller.applyTransform(
                previousCentroid = bounds.viewportRect.center,
                panDelta = Offset.Zero,
                zoomFactor = 2.5f,
            )
        }
        composeRule.waitForIdle()

        val zoomedViewport = controller.viewport
        val zoomedMap = zoomedViewport.worldToScreen(geometry.worldBounds)
        assertTrue("Phải có khoảng pan trái > 150 px", zoomedMap.left < bounds.viewportRect.left - 150f)
        assertTrue("Phải có khoảng pan phải > 150 px", zoomedMap.right > bounds.viewportRect.right + 150f)
        assertTrue("Phải có khoảng pan trên > 150 px", zoomedMap.top < bounds.viewportRect.top - 150f)
        assertTrue("Phải có khoảng pan dưới > 150 px", zoomedMap.bottom > bounds.viewportRect.bottom + 150f)

        // 1. Tap khi down bị consume: không phát tap, không đổi camera.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(center)
        }
        composeRule.waitForIdle()
        assertEquals("Cha phải tiêu thụ đúng down của thao tác tap", 1, consumedDownCount)
        assertEquals(0, tapCount)
        assertEquals(zoomedViewport.scale, controller.viewport.scale, 1e-4f)
        assertTrue((controller.viewport.offset - zoomedViewport.offset).getDistance() < 1e-3f)

        // 2. Kéo vượt xa touchSlop (254 px chéo) khi down bị consume: không phát tap, không dịch camera.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            swipe(
                start = center - Offset(90f, 90f),
                end = center + Offset(90f, 90f),
                durationMillis = 300,
            )
        }
        composeRule.waitForIdle()
        assertEquals("Cha phải tiêu thụ đúng down của thao tác kéo", 2, consumedDownCount)
        assertEquals(0, tapCount)
        assertEquals(zoomedViewport.scale, controller.viewport.scale, 1e-4f)
        assertTrue(
            "Camera không được dịch chuyển khi down đã bị consume (lệch ${(controller.viewport.offset - zoomedViewport.offset).getDistance()} px)",
            (controller.viewport.offset - zoomedViewport.offset).getDistance() < 1e-3f,
        )
    }

    /**
     * Composable khung thử nghiệm bọc [SeatMapCanvas] trong một `Box` cha chỉ tiêu thụ sự kiện `down`
     * ở đúng lượt [consumePass].
     *
     * Tác dụng:
     * Mô phỏng chính xác thành phần cha tiêu thụ `down` ở lượt `Initial` hoặc lượt `Main` (sau Canvas)
     * mà không chạm vào các sự kiện `move`/`up` tiếp theo.
     *
     * Đầu vào:
     * @param consumePass Lượt xử lý cố định (`Initial` hoặc `Main`).
     * @param uiState Trạng thái dữ liệu 192 ghế.
     * @param geometry Hình học phòng chiếu.
     * @param controller Bộ điều khiển camera cần kiểm chứng.
     * @param onDownConsumed Callback đếm số lần cha thực sự tiêu thụ `down`.
     * @param onSeatTapped Callback kiểm tra nhánh tap của [SeatMapCanvas].
     *
     * Đầu ra:
     * Kết xuất [SeatMapCanvas] bên trong `Box` cha chặn `down`.
     */
    @Composable
    private fun ConsumedDownFixture(
        consumePass: PointerEventPass,
        uiState: SeatMapUiState,
        geometry: com.tixbox.app.geometry.HallGeometry,
        controller: ViewportController,
        onDownConsumed: () -> Unit,
        onSeatTapped: (String?) -> Unit,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(consumePass) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(consumePass)
                            var consumedAnyDown = false
                            event.changes.forEach { change ->
                                if (change.changedToDownIgnoreConsumed()) {
                                    change.consume()
                                    consumedAnyDown = true
                                }
                            }
                            if (consumedAnyDown) {
                                onDownConsumed()
                            }
                        }
                    }
                },
        ) {
            SeatMapCanvas(
                uiState = uiState,
                geometry = geometry,
                controller = controller,
                onSeatTapped = onSeatTapped,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    /**
     * Đọc chuỗi văn bản đang hiển thị trên một node Compose theo [tag].
     *
     * Tác dụng:
     * Hỗ trợ đối chiếu nội dung văn bản tiếng Việt thực tế tại dòng phản hồi chân trang.
     *
     * Đầu vào:
     * @param tag Giá trị `testTag` của node cần đọc văn bản.
     *
     * Đầu ra:
     * @return Chuỗi văn bản đã ghép từ `SemanticsProperties.Text`.
     */
    private fun readNodeText(tag: String): String {
        val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.config[SemanticsProperties.Text].joinToString(separator = "") { it.text }
    }

    /**
     * Quét mảng pixel của [image] để tìm khung hình chữ nhật của một ghế Còn trống đang vẽ thực tế.
     *
     * Tác dụng:
     * Xác định vị trí ghế hoàn toàn độc lập từ dữ liệu pixel (viền màu hạng ghế của bảng màu Sáng bao quanh
     * ruột cùng tông), không sử dụng bất kỳ tọa độ nào tính từ `ViewportState` hay `HallGeometry`.
     *
     * Đầu vào:
     * @param image Ảnh chụp bề mặt Canvas trước khi chạm.
     * @param minSeatPx Kích thước cạnh tối thiểu của một ghế ở trạng thái đã phóng (`24 dp`).
     * @param maxSeatPx Chiều cao tối đa hợp lý của một ghế ở trạng thái đã phóng.
     * @param maxY Giới hạn tung độ tối đa thuộc vùng Canvas nhìn thấy phía trên Bottom Sheet.
     *
     * Đầu ra:
     * @return [Rect] khung ghế gần trung tâm Canvas nhất tìm thấy trong ảnh, hoặc `null` nếu không có.
     */
    private fun findRenderedAvailableSeatBox(
        image: ImageBitmap,
        minSeatPx: Float,
        maxSeatPx: Float,
        maxY: Int = Int.MAX_VALUE,
    ): Rect? {
        val pixelMap = image.toPixelMap()
        val width = pixelMap.width
        val height = min(pixelMap.height, maxY)
        val marginX = (width * 0.12f).toInt()
        val marginY = (height * 0.12f).toInt()
        val visited = BooleanArray(width * height)
        val queue = IntArray(width * height)

        var bestBox: Rect? = null
        var bestDistanceSq = Float.MAX_VALUE
        val imgCenterX = width / 2f
        val imgCenterY = height / 2f

        for (y in marginY until (height - marginY)) {
            for (x in marginX until (width - marginX)) {
                val startIdx = y * width + x
                if (visited[startIdx] || !isSeatOutlinePixel(pixelMap, x, y)) continue

                var head = 0
                var tail = 0
                queue[tail++] = startIdx
                visited[startIdx] = true

                var minX = x
                var maxX = x
                var minY = y
                var maxY = y
                var count = 0

                while (head < tail) {
                    val current = queue[head++]
                    val cx = current % width
                    val cy = current / width
                    count++
                    if (cx < minX) minX = cx
                    if (cx > maxX) maxX = cx
                    if (cy < minY) minY = cy
                    if (cy > maxY) maxY = cy

                    if (cx > 0) {
                        val next = current - 1
                        if (!visited[next] && isSeatOutlinePixel(pixelMap, cx - 1, cy)) {
                            visited[next] = true
                            queue[tail++] = next
                        }
                    }
                    if (cx + 1 < width) {
                        val next = current + 1
                        if (!visited[next] && isSeatOutlinePixel(pixelMap, cx + 1, cy)) {
                            visited[next] = true
                            queue[tail++] = next
                        }
                    }
                    if (cy > 0) {
                        val next = current - width
                        if (!visited[next] && isSeatOutlinePixel(pixelMap, cx, cy - 1)) {
                            visited[next] = true
                            queue[tail++] = next
                        }
                    }
                    if (cy + 1 < height) {
                        val next = current + width
                        if (!visited[next] && isSeatOutlinePixel(pixelMap, cx, cy + 1)) {
                            visited[next] = true
                            queue[tail++] = next
                        }
                    }
                }

                val boxW = (maxX - minX + 1).toFloat()
                val boxH = (maxY - minY + 1).toFloat()
                if (boxH < minSeatPx || boxH > maxSeatPx) continue
                if (boxW < minSeatPx || boxW > maxSeatPx * 2.6f) continue
                val ratio = boxW / boxH
                if (ratio < 0.85f || ratio > 2.5f) continue
                if (count < (boxW + boxH).toInt()) continue

                val inset = max(4, (boxH * 0.2f).toInt())
                var interiorTotal = 0
                var interiorFilled = 0
                for (iy in (minY + inset)..(maxY - inset) step 2) {
                    for (ix in (minX + inset)..(maxX - inset) step 2) {
                        interiorTotal++
                        if (isSeatFillPixel(pixelMap, ix, iy)) interiorFilled++
                    }
                }
                if (interiorTotal == 0 || interiorFilled.toFloat() / interiorTotal < 0.55f) continue

                val candidate = Rect(minX.toFloat(), minY.toFloat(), maxX.toFloat(), maxY.toFloat())
                val dx = candidate.center.x - imgCenterX
                val dy = candidate.center.y - imgCenterY
                val distSq = dx * dx + dy * dy
                if (distSq < bestDistanceSq) {
                    bestDistanceSq = distSq
                    bestBox = candidate
                }
            }
        }
        return bestBox
    }

    /**
     * Tìm hộp bao của cụm pixel vòng nhấn `#D84315` mới xuất hiện giữa ảnh trước và sau chạm.
     *
     * Tác dụng:
     * Đo trực tiếp vị trí vòng nhấn đã được kết xuất trên màn hình thật để đối chiếu với tọa độ chạm ảnh.
     *
     * Đầu vào:
     * @param before Ảnh chụp Canvas trước khi chạm.
     * @param after Ảnh chụp Canvas sau khi chạm.
     * @param maxY Giới hạn tung độ tối đa thuộc vùng Canvas nhìn thấy phía trên Bottom Sheet.
     *
     * Đầu ra:
     * @return [Rect] bao quanh cụm pixel màu `#D84315`, hoặc `null` nếu không đủ pixel vòng nhấn.
     */
    private fun findAccentRingBounds(
        before: ImageBitmap,
        after: ImageBitmap,
        maxY: Int = Int.MAX_VALUE,
    ): Rect? {
        val beforeMap = before.toPixelMap()
        val afterMap = after.toPixelMap()
        val width = min(beforeMap.width, afterMap.width)
        val height = min(min(beforeMap.height, afterMap.height), maxY)

        var minX = Int.MAX_VALUE
        var minY = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var maxY = Int.MIN_VALUE
        var accentCount = 0

        for (y in 0 until height) {
            for (x in 0 until width) {
                if (isAccentPixel(afterMap, x, y) && !isAccentPixel(beforeMap, x, y)) {
                    accentCount++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (accentCount < 20) return null
        return Rect(minX.toFloat(), minY.toFloat(), maxX.toFloat(), maxY.toFloat())
    }

    /**
     * Kiểm tra một pixel có thuộc màu viền của ghế còn trống (một trong ba hạng) hay không.
     *
     * Tác dụng:
     * Phân tách đường viền ghế còn trống khỏi nền trắng, nền xám trung tính của ghế đã đặt và nét chữ.
     *
     * Đầu vào:
     * @param pixelMap Bản đồ pixel của ảnh chụp Canvas.
     * @param x Hoành độ pixel.
     * @param y Tung độ pixel.
     *
     * Đầu ra:
     * @return `true` nếu pixel gần màu viền của ghế Thường, VIP hoặc ghế đôi trong bảng màu Sáng.
     */
    private fun isSeatOutlinePixel(pixelMap: PixelMap, x: Int, y: Int): Boolean {
        val c = pixelMap[x, y]
        return isNearColor(c, LightTixBoxColors.standardSeat.outline, 0.10f) ||
            isNearColor(c, LightTixBoxColors.vipSeat.outline, 0.10f) ||
            isNearColor(c, LightTixBoxColors.coupleSeat.outline, 0.10f)
    }

    /**
     * Kiểm tra một pixel có thuộc màu ruột của ghế còn trống (một trong ba hạng) hay không.
     *
     * Tác dụng:
     * Phân biệt ruột ghế `AVAILABLE` có màu hạng ghế với ruột ghế `RESERVED`/`UNAVAILABLE` màu `#E5E7EB`.
     *
     * Đầu vào:
     * @param pixelMap Bản đồ pixel của ảnh chụp Canvas.
     * @param x Hoành độ pixel.
     * @param y Tung độ pixel.
     *
     * Đầu ra:
     * @return `true` nếu pixel gần màu ruột của ghế Thường, VIP hoặc ghế đôi trong bảng màu Sáng.
     */
    private fun isSeatFillPixel(pixelMap: PixelMap, x: Int, y: Int): Boolean {
        val c = pixelMap[x, y]
        return isNearColor(c, LightTixBoxColors.standardSeat.fill, 0.05f) ||
            isNearColor(c, LightTixBoxColors.vipSeat.fill, 0.05f) ||
            isNearColor(c, LightTixBoxColors.coupleSeat.fill, 0.05f)
    }

    /**
     * So sánh một màu với màu mục tiêu theo sai số tối đa trên từng kênh RGB.
     *
     * Tác dụng:
     * Dùng chung cho các hàm nhận diện pixel để chấp nhận sai số khử răng cưa nhỏ.
     *
     * Đầu vào:
     * @param color Màu của pixel cần kiểm tra.
     * @param target Màu mục tiêu.
     * @param tolerance Sai số tối đa cho phép trên mỗi kênh, trong khoảng `0..1`.
     *
     * Đầu ra:
     * @return `true` nếu cả ba kênh RGB lệch không quá [tolerance].
     */
    private fun isNearColor(color: Color, target: Color, tolerance: Float): Boolean =
        abs(color.red - target.red) < tolerance &&
            abs(color.green - target.green) < tolerance &&
            abs(color.blue - target.blue) < tolerance

    /**
     * Kiểm tra một pixel có khớp màu nhấn `TicketAccent` (`#D84315`) hay không.
     *
     * Tác dụng:
     * Nhận diện chính xác các pixel thuộc vòng nhấn ghế vừa chạm (chấp nhận sai số chống răng cưa).
     *
     * Đầu vào:
     * @param pixelMap Bản đồ pixel của ảnh chụp Canvas.
     * @param x Hoành độ pixel.
     * @param y Tung độ pixel.
     *
     * Đầu ra:
     * @return `true` nếu pixel mang sắc cam-đỏ đặc trưng của `#D84315`.
     */
    private fun isAccentPixel(pixelMap: PixelMap, x: Int, y: Int): Boolean {
        val c = pixelMap[x, y]
        val targetR = 0xD8 / 255f
        val targetG = 0x43 / 255f
        val targetB = 0x15 / 255f
        return abs(c.red - targetR) < 0.16f &&
            abs(c.green - targetG) < 0.16f &&
            abs(c.blue - targetB) < 0.16f &&
            c.red > c.green + 0.30f
    }
}
