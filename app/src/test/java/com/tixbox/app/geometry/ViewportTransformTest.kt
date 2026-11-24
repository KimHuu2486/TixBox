package com.tixbox.app.geometry

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.ui.canvas.ViewportController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ kiểm thử đơn vị cho [ViewportState], [ViewportBounds] và [ViewportController].
 *
 * Tác dụng:
 * Xác minh phép chuyển đổi hai chiều `world ↔ screen`, giữ điểm neo khi pinch thuần và khi
 * vừa kéo vừa phóng, hành vi kẹp biên độc lập trên hai trục (bao gồm trường hợp điểm neo chạm biên),
 * giới hạn tỷ lệ `[0.8x, 5.0x]` và cơ chế chỉ đặt lại camera khi kích thước khung nhìn đổi.
 *
 * Đầu vào:
 * Khởi tạo hình học thực tế 192 ghế từ [MockHallRepository] và [HallLayoutEngine].
 *
 * Đầu ra:
 * Xác nhận tính chính xác toán học cho toàn bộ tầng biến đổi tọa độ Phase 2.
 */
class ViewportTransformTest {
    private val geometry = HallLayoutEngine.buildGeometry(MockHallRepository().getSeats())
    private val portraitBounds = ViewportBounds(
        worldBounds = geometry.worldBounds,
        viewportRect = Rect(left = 24f, top = 24f, right = 1056f, bottom = 1676f),
    )
    private val landscapeBounds = ViewportBounds(
        worldBounds = geometry.worldBounds,
        viewportRect = Rect(left = 24f, top = 24f, right = 2376f, bottom = 576f),
    )

    /**
     * Khẳng định hai điểm [Offset] gần nhau trong sai số [epsilon].
     *
     * Tác dụng:
     * So sánh tọa độ dấu phẩy động an toàn trước sai số làm tròn IEEE-754.
     *
     * Đầu vào:
     * @param expected Tọa độ kỳ vọng.
     * @param actual Tọa độ thực tế.
     * @param epsilon Ngưỡng sai số khoảng cách Euclid tối đa cho phép.
     *
     * Đầu ra:
     * Vượt qua nếu khoảng cách nhỏ hơn [epsilon]; ném lỗi kiểm thử nếu vượt ngưỡng.
     */
    private fun assertOffsetNear(expected: Offset, actual: Offset, epsilon: Float = 1e-3f) {
        val distance = (expected - actual).getDistance()
        assertTrue(
            "Kỳ vọng $expected nhưng nhận $actual (độ lệch $distance >= $epsilon)",
            distance < epsilon,
        )
    }

    /**
     * Kiểm tra `worldToScreen` và `screenToWorld` là phép nghịch đảo chính xác của nhau.
     *
     * Tác dụng:
     * Đảm bảo điểm và hình chữ nhật biến đổi qua lại giữa hai hệ tọa độ không phát sinh sai số tích lũy.
     *
     * Đầu vào:
     * Các trạng thái [ViewportState] có tỷ lệ phóng và độ dịch chuyển âm/dương khác nhau.
     *
     * Đầu ra:
     * Xác nhận sai số hai chiều nhỏ hơn `1e-3f`.
     */
    @Test
    fun worldToScreenAndScreenToWorldAreExactInverses() {
        val states = listOf(
            ViewportState(scale = 1f, offset = Offset.Zero),
            ViewportState(scale = 2.37f, offset = Offset(-412.5f, 88.25f)),
            ViewportState(scale = 0.72f, offset = Offset(145.6f, -310.4f)),
        )
        val worldPoint = Offset(313.4f, 462.8f)
        val worldRect = Rect(left = 50f, top = 122f, right = 576f, bottom = 754f)

        for (state in states) {
            val screenPoint = state.worldToScreen(worldPoint)
            assertOffsetNear(
                Offset(worldPoint.x * state.scale + state.offset.x, worldPoint.y * state.scale + state.offset.y),
                screenPoint,
            )
            assertOffsetNear(worldPoint, state.screenToWorld(screenPoint))

            val roundTripRect = state.screenToWorld(state.worldToScreen(worldRect))
            assertOffsetNear(worldRect.topLeft, roundTripRect.topLeft)
            assertOffsetNear(worldRect.bottomRight, roundTripRect.bottomRight)
        }
    }

    /**
     * Kiểm tra [ViewportState] từ chối tỷ lệ phóng không dương hoặc không hữu hạn.
     *
     * Tác dụng:
     * Ngăn ngừa lỗi chia cho 0 hoặc `NaN` trong phép biến đổi `screenToWorld`.
     *
     * Đầu vào:
     * Các giá trị không hợp lệ `0f`, `-1.5f`, `Float.NaN`.
     *
     * Đầu ra:
     * Xác nhận mỗi giá trị đều ném [IllegalArgumentException].
     */
    @Test
    fun rejectsInvalidScales() {
        for (badScale in listOf(0f, -1.5f, Float.NaN, Float.POSITIVE_INFINITY)) {
            var threw = false
            try {
                ViewportState(scale = badScale)
            } catch (_: IllegalArgumentException) {
                threw = true
            }
            assertTrue("Tỷ lệ không hợp lệ $badScale phải bị từ chối", threw)
        }
    }

    /**
     * Kiểm tra pinch thuần giữ nguyên điểm thế giới dưới tâm hai ngón ở nhiều vị trí khác nhau.
     *
     * Tác dụng:
     * Xác minh điểm neo dưới ngón tay đứng yên khi phóng to, thu nhỏ và cả khi chạm trần/sàn tỷ lệ.
     *
     * Đầu vào:
     * Các tâm ngón ở giữa màn hình và gần các góc, cùng nhiều hệ số phóng/thu.
     *
     * Đầu ra:
     * Xác nhận sai lệch điểm thế giới dưới tâm nhỏ hơn `1e-3f`.
     */
    @Test
    fun purePinchKeepsWorldAnchorStationary() {
        var state = portraitBounds.defaultViewport()
        val centroids = listOf(
            portraitBounds.viewportRect.center,
            Offset(180f, 340f),
            Offset(880f, 1320f),
        )
        for (centroid in centroids) {
            val anchorBefore = state.screenToWorld(centroid)
            state = state.zoomAndPan(
                previousCentroid = centroid,
                panDelta = Offset.Zero,
                zoomFactor = 1.6f,
                minScale = portraitBounds.minScale,
                maxScale = portraitBounds.maxScale,
            )
            assertOffsetNear(anchorBefore, state.screenToWorld(centroid))
        }

        val cappedAnchor = state.screenToWorld(centroids[0])
        val capped = state.zoomAndPan(
            previousCentroid = centroids[0],
            panDelta = Offset.Zero,
            zoomFactor = 100f,
            minScale = portraitBounds.minScale,
            maxScale = portraitBounds.maxScale,
        )
        assertEquals(portraitBounds.maxScale, capped.scale, 1e-5f)
        assertOffsetNear(cappedAnchor, capped.screenToWorld(centroids[0]))
    }

    /**
     * Kiểm tra kết hợp pan và pinch đồng thời đưa điểm neo đi đúng theo tâm ngón tay mới.
     *
     * Tác dụng:
     * Xác minh không xảy ra lỗi cộng đôi độ dịch chuyển `panDelta` khi dùng `previousCentroid`.
     *
     * Đầu vào:
     * Trạng thái phóng `2f`, tâm trước `(300, 400)`, dịch chuyển `(-28, 64)` và `zoomFactor = 1.25f`.
     *
     * Đầu ra:
     * Xác nhận tỷ lệ mới bằng `2.5f` và điểm neo nằm đúng tại `previousCentroid + panDelta`.
     */
    @Test
    fun simultaneousPanAndPinchMovesAnchorToNewCentroid() {
        val state = ViewportState(scale = 2f, offset = Offset(10f, 20f))
        val previousCentroid = Offset(300f, 400f)
        val panDelta = Offset(-28f, 64f)
        val anchorWorld = state.screenToWorld(previousCentroid)

        val next = state.zoomAndPan(
            previousCentroid = previousCentroid,
            panDelta = panDelta,
            zoomFactor = 1.25f,
            minScale = 0.5f,
            maxScale = 10f,
        )
        assertEquals(2.5f, next.scale, 1e-5f)
        assertOffsetNear(previousCentroid + panDelta, next.worldToScreen(anchorWorld))
    }

    /**
     * Kiểm tra hành vi khi điểm neo bị giới hạn bởi biên trên một trục.
     *
     * Tác dụng:
     * Đảm bảo tỷ lệ phóng vẫn tăng/giảm mượt, trục bị chạm biên dừng đúng tại biên `viewportRect`,
     * trục còn lại giữ nguyên điểm neo chính xác và không có độ trôi ở bước ngược chiều tiếp theo.
     *
     * Đầu vào:
     * Kéo sát mép trái ở mức phóng `2.5x`, sau đó vừa phóng vừa kéo thêm sang phải (vượt biên trái trục X)
     * trong khi giữ trục Y nằm thoải mái ở giữa.
     *
     * Đầu ra:
     * Xác nhận `scale` cập nhật đúng, mép trái sơ đồ dừng tại `viewportRect.left`, trục Y giữ chính xác điểm neo.
     */
    @Test
    fun boundaryClampingOnOneAxisPreservesScaleAndOtherAxisAnchor() {
        val zoomedScale = portraitBounds.fitScale * 2.5f
        val leftAligned = portraitBounds.clamp(
            ViewportState(
                scale = zoomedScale,
                offset = Offset(
                    x = portraitBounds.viewportRect.left - geometry.worldBounds.left * zoomedScale,
                    y = portraitBounds.viewportRect.center.y - geometry.worldBounds.center.y * zoomedScale,
                ),
            ),
        )
        val previousCentroid = Offset(200f, portraitBounds.viewportRect.center.y)
        val anchorBefore = leftAligned.screenToWorld(previousCentroid)
        val panRightBeyondEdge = Offset(180f, 15f)

        val rawNext = leftAligned.zoomAndPan(
            previousCentroid = previousCentroid,
            panDelta = panRightBeyondEdge,
            zoomFactor = 1.2f,
            minScale = portraitBounds.minScale,
            maxScale = portraitBounds.maxScale,
        )
        val clamped = portraitBounds.clamp(rawNext)

        assertEquals(zoomedScale * 1.2f, clamped.scale, 1e-4f)
        val mappedBounds = clamped.worldToScreen(geometry.worldBounds)
        assertEquals(portraitBounds.viewportRect.left, mappedBounds.left, 1e-3f)
        assertEquals(
            previousCentroid.y + panRightBeyondEdge.y,
            clamped.worldToScreen(anchorBefore).y,
            1e-3f,
        )

        // Bước đảo chiều ngay sau đó tính trên trạng thái đã kẹp nên phản hồi tức thì 1:1.
        val reversePan = Offset(-40f, 0f)
        val reversed = portraitBounds.clamp(
            clamped.zoomAndPan(
                previousCentroid = previousCentroid,
                panDelta = reversePan,
                zoomFactor = 1f,
                minScale = portraitBounds.minScale,
                maxScale = portraitBounds.maxScale,
            ),
        )
        assertEquals(clamped.offset.x - 40f, reversed.offset.x, 1e-3f)
    }

    /**
     * Kiểm tra góc nhìn mặc định đặt vừa khít và căn giữa toàn bộ sơ đồ ở cả dọc và ngang.
     *
     * Tác dụng:
     * Xác minh sơ đồ nằm trọn trong `viewportRect` và tâm sơ đồ trùng tâm khung nhìn.
     *
     * Đầu vào:
     * Cả hai cấu hình [portraitBounds] và [landscapeBounds].
     *
     * Đầu ra:
     * Xác nhận không cạnh nào vượt ngoài `viewportRect` và tâm lệch nhỏ hơn `0.5f` px.
     */
    @Test
    fun defaultViewportFitsAndCentersHallOnPortraitAndLandscape() {
        for (bounds in listOf(portraitBounds, landscapeBounds)) {
            val defaultState = bounds.defaultViewport()
            val screenRect = defaultState.worldToScreen(bounds.worldBounds)
            assertTrue(screenRect.left >= bounds.viewportRect.left - 0.5f)
            assertTrue(screenRect.right <= bounds.viewportRect.right + 0.5f)
            assertTrue(screenRect.top >= bounds.viewportRect.top - 0.5f)
            assertTrue(screenRect.bottom <= bounds.viewportRect.bottom + 0.5f)
            assertOffsetNear(bounds.viewportRect.center, screenRect.center, epsilon = 0.5f)
            assertEquals(defaultState, bounds.clamp(defaultState))
        }
    }

    /**
     * Kiểm tra ràng buộc biên độc lập hai trục trên mọi mức phóng và hướng kéo cực đại.
     *
     * Tác dụng:
     * Đảm bảo sơ đồ không thể bị kéo ra khỏi màn hình trên cả portrait và landscape:
     * trục có kích thước sơ đồ `<=` khung nhìn nằm trọn bên trong; trục `>` khung nhìn phủ kín khung nhìn.
     *
     * Đầu vào:
     * 2 hướng màn hình × 4 mức phóng (`0.8x`, `1.0x`, `2.5x`, `5.0x`) × 4 hướng kéo cực đại `(±1e6f, ±1e6f)`.
     *
     * Đầu ra:
     * Xác nhận tất cả 32 tổ hợp đều thỏa mãn đúng bất đẳng thức biên độc lập theo X và Y.
     */
    @Test
    fun panBoundariesClampIndependentlyOnBothAxesAtAllScales() {
        val extremeOffsets = listOf(
            Offset(1e6f, 1e6f),
            Offset(-1e6f, -1e6f),
            Offset(1e6f, -1e6f),
            Offset(-1e6f, 1e6f),
        )
        for (bounds in listOf(portraitBounds, landscapeBounds)) {
            val scales = listOf(
                bounds.minScale,
                bounds.fitScale,
                bounds.fitScale * 2.5f,
                bounds.maxScale,
            )
            for (scale in scales) {
                for (farOffset in extremeOffsets) {
                    val clamped = bounds.clamp(ViewportState(scale = scale, offset = farOffset))
                    val map = clamped.worldToScreen(bounds.worldBounds)
                    val view = bounds.viewportRect

                    assertTrue("Sơ đồ luôn phải giao với khung nhìn", map.overlaps(view))
                    if (map.width <= view.width + 0.5f) {
                        assertTrue(map.left >= view.left - 0.5f && map.right <= view.right + 0.5f)
                    } else {
                        assertTrue(map.left <= view.left + 0.5f && map.right >= view.right - 0.5f)
                    }
                    if (map.height <= view.height + 0.5f) {
                        assertTrue(map.top >= view.top - 0.5f && map.bottom <= view.bottom + 0.5f)
                    } else {
                        assertTrue(map.top <= view.top + 0.5f && map.bottom >= view.bottom - 0.5f)
                    }
                }
            }
        }
    }

    /**
     * Kiểm tra giới hạn tỷ lệ phóng luôn bị kẹp trong `[0.8 * fitScale, 5.0 * fitScale]`.
     *
     * Tác dụng:
     * Xác minh hệ số phóng tối thiểu và tối đa khớp đúng đặc tả Phase 2.
     *
     * Đầu vào:
     * [portraitBounds] và các giá trị `scale` vượt ngoài khoảng cho phép.
     *
     * Đầu ra:
     * Xác nhận `clamp` trả đúng `minScale = 0.8 * fitScale` và `maxScale = 5.0 * fitScale`.
     */
    @Test
    fun zoomLimitsStayBetweenPointEightAndFiveTimesFitScale() {
        assertEquals(portraitBounds.fitScale * 0.8f, portraitBounds.minScale, 1e-5f)
        assertEquals(portraitBounds.fitScale * 5.0f, portraitBounds.maxScale, 1e-5f)

        val tooSmall = portraitBounds.clamp(ViewportState(scale = portraitBounds.fitScale * 0.1f))
        val tooLarge = portraitBounds.clamp(ViewportState(scale = portraitBounds.fitScale * 12f))
        assertEquals(portraitBounds.minScale, tooSmall.scale, 1e-5f)
        assertEquals(portraitBounds.maxScale, tooLarge.scale, 1e-5f)
    }

    /**
     * Kiểm tra [ViewportController] chỉ đặt lại góc nhìn khi kích thước khung nhìn thực sự đổi.
     *
     * Tác dụng:
     * Xác minh việc gọi lại `updateBounds` với cùng kích thước sau khi đã phóng/kéo sẽ giữ nguyên camera,
     * trong khi đổi kích thước khung nhìn (như xoay màn hình) sẽ đặt lại về `defaultViewport()`.
     *
     * Đầu vào:
     * Thể hiện [ViewportController] nhận [portraitBounds], biến đổi pan/zoom, nhận lại [portraitBounds]
     * rồi nhận [landscapeBounds].
     *
     * Đầu ra:
     * Xác nhận camera giữ nguyên khi bounds không đổi và cập nhật về góc nhìn mặc định mới khi bounds đổi.
     */
    @Test
    fun viewportControllerOnlyResetsCameraWhenBoundsChange() {
        val controller = ViewportController()
        controller.updateBounds(portraitBounds)
        assertEquals(portraitBounds.defaultViewport(), controller.viewport)

        controller.applyTransform(
            previousCentroid = portraitBounds.viewportRect.center,
            panDelta = Offset(-60f, 45f),
            zoomFactor = 2.4f,
        )
        val zoomedState = controller.viewport
        assertTrue(zoomedState.scale > portraitBounds.fitScale * 2f)

        // Gọi lại với cùng ViewportBounds: góc nhìn phải được bảo toàn tuyệt đối.
        controller.updateBounds(portraitBounds.copy())
        assertEquals(zoomedState, controller.viewport)

        // Khi khung nhìn đổi kích thước (ví dụ xoay ngang): đặt lại góc nhìn mặc định mới.
        controller.updateBounds(landscapeBounds)
        assertEquals(landscapeBounds.defaultViewport(), controller.viewport)
    }

    /**
     * Kiểm tra [ViewportState.lerp] nội suy tuyến tính chính xác ở các mốc `0f`, `0.5f` và `1f`.
     *
     * Tác dụng:
     * Bảo đảm nền tảng toán học cho hoạt ảnh mượt định vị ghế và đặt lại góc nhìn không sai lệch.
     *
     * Đầu vào:
     * Hai trạng thái [ViewportState] khác nhau về cả tỷ lệ phóng lẫn độ dịch chuyển.
     *
     * Đầu ra:
     * Xác nhận `fraction = 0f` trả `start`, `1f` trả `target`, `0.5f` trả đúng trung điểm.
     */
    @Test
    fun viewportStateLerpInterpolatesScaleAndOffsetAccurately() {
        val start = ViewportState(scale = 1.0f, offset = Offset(10f, -20f))
        val target = ViewportState(scale = 3.0f, offset = Offset(-90f, 80f))

        assertEquals(start, ViewportState.lerp(start, target, 0f))
        assertEquals(target, ViewportState.lerp(start, target, 1f))
        val mid = ViewportState.lerp(start, target, 0.5f)
        assertEquals(2.0f, mid.scale, 1e-5f)
        assertOffsetNear(Offset(-40f, 30f), mid.offset)
    }

    /**
     * Kiểm tra [ViewportBounds.centeredOn] và [ViewportController.focusOn] định vị chính xác cả ghế trung tâm
     * lẫn ghế góc cuối hàng `O7` luôn nằm trọn phía trên phần che đáy của Bottom Sheet thu gọn.
     *
     * Tác dụng:
     * Xác minh ghế giữa sơ đồ được căn đúng vào tâm `viewportRect`, còn ghế góc dưới-phải `O7`
     * sau khi kẹp biên vẫn có toàn bộ khung ghế nằm trọn bên trên cạnh dưới `viewportRect.bottom`
     * (chừa chỗ cho Bottom Sheet thu gọn).
     *
     * Đầu vào:
     * Khung nhìn dọc có phần che đáy Bottom Sheet (`bottom = 1400f`), ghế trung tâm `I7` và ghế đôi góc `O7`.
     *
     * Đầu ra:
     * Xác nhận `focusOn` đạt tỷ lệ `>= 2.5 * fitScale`, tâm `I7` trùng tâm `viewportRect`,
     * và toàn bộ hình chữ nhật màn hình của `O7` nằm trong `viewportRect`.
     */
    @Test
    fun focusOnCentersInteriorSeatAndKeepsBottomCornerO7FullyAboveCollapsedSheet() {
        val boundsWithSheet = ViewportBounds(
            worldBounds = geometry.worldBounds,
            viewportRect = Rect(left = 24f, top = 24f, right = 1056f, bottom = 1400f),
        )
        val controller = ViewportController()
        controller.updateBounds(boundsWithSheet)

        // 1. Ghế trung tâm I7 được căn đúng tâm khung nhìn ở mức >= 2.5x fitScale.
        val centerSeat = geometry.seatById.getValue("I7")
        controller.focusOn(centerSeat.rect)
        assertEquals(
            boundsWithSheet.fitScale * ViewportController.FOCUS_SCALE_MULTIPLIER,
            controller.viewport.scale,
            1e-4f,
        )
        assertOffsetNear(
            boundsWithSheet.viewportRect.center,
            controller.viewport.worldToScreen(centerSeat.rect.center),
            epsilon = 1.0f,
        )

        // 2. Ghế đôi góc dưới-phải O7 sau kẹp biên vẫn nằm hoàn toàn trong viewportRect (phía trên sheet).
        val o7 = geometry.seatById.getValue("O7")
        controller.focusOn(o7.rect)
        val o7Screen = controller.viewport.worldToScreen(o7.rect)
        assertTrue(
            "O7.left=${o7Screen.left} phải >= ${boundsWithSheet.viewportRect.left}",
            o7Screen.left >= boundsWithSheet.viewportRect.left - 0.5f,
        )
        assertTrue(
            "O7.right=${o7Screen.right} phải <= ${boundsWithSheet.viewportRect.right}",
            o7Screen.right <= boundsWithSheet.viewportRect.right + 0.5f,
        )
        assertTrue(
            "O7.top=${o7Screen.top} phải >= ${boundsWithSheet.viewportRect.top}",
            o7Screen.top >= boundsWithSheet.viewportRect.top - 0.5f,
        )
        assertTrue(
            "O7.bottom=${o7Screen.bottom} phải <= ${boundsWithSheet.viewportRect.bottom} (trên mép sheet)",
            o7Screen.bottom <= boundsWithSheet.viewportRect.bottom + 0.5f,
        )

        // 3. Đặt lại góc nhìn đưa camera về đúng trạng thái defaultViewport() vừa khít.
        controller.resetView()
        assertEquals(boundsWithSheet.defaultViewport(), controller.viewport)
    }
}
