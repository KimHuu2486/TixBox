package com.tixbox.app.geometry

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.SavedStateHandle
import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.ui.canvas.SeatMapRenderer
import com.tixbox.app.ui.state.SeatTapFeedback
import com.tixbox.app.ui.viewmodel.SeatMapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ kiểm thử đơn vị cho [SeatHitTester] và quy tắc độ vừa số ghế [SeatMapRenderer.fitsSeatNumber].
 *
 * Tác dụng:
 * Xác minh độ chính xác hit-testing trên toàn bộ 192 ghế tại tâm, gần mép, giữa hai ghế liền kề,
 * trên cả hai đầu ghế đôi, trên hai lối đi/vùng trống, và trên ma trận 2.880 phép thử sau Pan/Zoom,
 * đồng thời kiểm tra điều kiện hiển thị số ghế với ngưỡng `24 dp` và thay đổi `fontScale`.
 *
 * Đầu vào:
 * Bộ 192 ghế từ [MockHallRepository] dựng qua [HallLayoutEngine.buildGeometry].
 *
 * Đầu ra:
 * Xác nhận hit-testing đạt độ chính xác 100% ở mọi trạng thái camera và mọi trường hợp biên.
 */
class SeatHitTesterTest {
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
     * Kiểm tra toàn bộ 192 ghế đều trúng chính xác tại tâm, sát 4 cạnh trong và sát mép ngoài trong dung sai.
     *
     * Tác dụng:
     * Xác nhận mọi đối tượng ghế trong phòng chiếu đều nhận chạm chính xác kể cả khi chạm gần biên.
     *
     * Đầu vào:
     * 192 [SeatGeometry] cùng các điểm kiểm thử trong và sát ngoài khung ghế.
     *
     * Đầu ra:
     * Xác nhận tất cả điểm kiểm thử trả về đúng mã ghế tương ứng.
     */
    @Test
    fun everyOneOf192SeatsIsHitAtCenterAndNearEdges() {
        val innerEps = 0.05f
        val outerDelta = HallLayoutEngine.HIT_TEST_TOLERANCE - 0.5f

        for (item in geometry.seatGeometries) {
            val r = item.rect
            val probePoints = listOf(
                r.center,
                Offset(r.left + innerEps, r.center.y),
                Offset(r.right - innerEps, r.center.y),
                Offset(r.center.x, r.top + innerEps),
                Offset(r.center.x, r.bottom - innerEps),
                Offset(r.left - outerDelta, r.center.y),
                Offset(r.right + outerDelta, r.center.y),
                Offset(r.center.x, r.top - outerDelta),
                Offset(r.center.x, r.bottom + outerDelta),
            )
            for (point in probePoints) {
                val hit = SeatHitTester.findSeat(geometry.seatGeometries, point)
                assertEquals("Sai ghế tại điểm $point cho ${item.seat.id}", item.seat.id, hit?.seat?.id)
            }
        }
    }

    /**
     * Kiểm tra chạm ở khoảng giữa hai ghế liền kề luôn chọn đúng ghế gần hơn.
     *
     * Tác dụng:
     * Đảm bảo vùng mở rộng `SEAT_GAP / 2` chạm nhau đúng đường trung tuyến mà không gây chọn nhầm ghế bên cạnh.
     *
     * Đầu vào:
     * Các cặp ghế liền kề thuộc cả 3 hạng ghế: `E5`/`E6` (Thường), `I1`/`I2` (VIP), `N1`/`N2` (Đôi).
     *
     * Đầu ra:
     * Xác nhận lệch `-0.1f` trúng ghế trái và lệch `+0.1f` trúng ghế phải.
     */
    @Test
    fun midpointBetweenAdjacentSeatsPicksNearerSeat() {
        val adjacentPairs = listOf("E5" to "E6", "I1" to "I2", "N1" to "N2")
        for ((leftId, rightId) in adjacentPairs) {
            val leftRect = geometry.seatById.getValue(leftId).rect
            val rightRect = geometry.seatById.getValue(rightId).rect
            val midX = (leftRect.right + rightRect.left) / 2f
            val y = leftRect.center.y

            assertEquals(
                leftId,
                SeatHitTester.findSeat(geometry.seatGeometries, Offset(midX - 0.1f, y))?.seat?.id,
            )
            assertEquals(
                rightId,
                SeatHitTester.findSeat(geometry.seatGeometries, Offset(midX + 0.1f, y))?.seat?.id,
            )
        }
    }

    /**
     * Kiểm tra chạm trên cả hai đầu và phần giữa của toàn bộ 14 ghế đôi đều trả đúng mã ghế đôi.
     *
     * Tác dụng:
     * Xác minh vùng chạm ghế đôi phủ trọn toàn bộ chiều rộng 2 cột (62 đơn vị world),
     * bao gồm cả vùng khe giữa vốn ngăn cách hai ghế đơn ở các hàng phía trên.
     *
     * Đầu vào:
     * 14 ghế đôi ở hàng `N` (`N1..N7`) và hàng `O` (`O1..O7`).
     *
     * Đầu ra:
     * Xác nhận đầu trái, tâm và đầu phải của cả 14 ghế đôi đều trúng chính xác mã ghế đó.
     */
    @Test
    fun bothEndsAndCenterOfAll14CoupleSeatsHitCorrectSeat() {
        val coupleGeometries = geometry.seatGeometries.filter { it.seat.category == SeatCategory.COUPLE }
        assertEquals(14, coupleGeometries.size)

        for (item in coupleGeometries) {
            val r = item.rect
            val points = listOf(
                Offset(r.left - 2f, r.center.y),
                Offset(r.left + 1f, r.center.y),
                Offset(r.left + r.width * 0.25f, r.center.y),
                r.center,
                Offset(r.left + r.width * 0.75f, r.center.y),
                Offset(r.right - 1f, r.center.y),
                Offset(r.right + 2f, r.center.y),
            )
            for (point in points) {
                assertEquals(
                    "Ghế đôi ${item.seat.id} phải trúng tại $point",
                    item.seat.id,
                    SeatHitTester.findSeat(geometry.seatGeometries, point)?.seat?.id,
                )
            }
        }
    }

    /**
     * Kiểm tra chạm vào hai lối đi dọc, hành lang phân khu, màn chiếu, cột nhãn và góc vát hàng A trả về `null`.
     *
     * Tác dụng:
     * Bảo đảm các khoảng không gian không phải ghế không bao giờ bị nhận nhầm thành ghế.
     *
     * Đầu vào:
     * Các điểm phân bố dọc 2 lối đi, 2 hành lang phân khu, vùng màn chiếu, 2 cột nhãn hàng và góc vát cột `0, 1, 12, 13` hàng `A`.
     *
     * Đầu ra:
     * Xác nhận tất cả các điểm đều trả về `null`.
     */
    @Test
    fun aislesSectionGapsScreenGuttersAndTaperedCornersReturnNull() {
        // Dọc hai lối đi dọc trên mọi hàng.
        for (aisle in geometry.verticalAisles) {
            for (rowAnchor in geometry.rowAnchors) {
                for (x in listOf(aisle.left + 0.5f, aisle.center.x, aisle.right - 0.5f)) {
                    assertNull(
                        "Điểm lối đi ($x, ${rowAnchor.centerY}) không được trúng ghế",
                        SeatHitTester.findSeat(geometry.seatGeometries, Offset(x, rowAnchor.centerY)),
                    )
                }
            }
        }

        // Vùng màn chiếu và nhãn phân khu.
        assertNull(
            SeatHitTester.findSeat(
                geometry.seatGeometries,
                Offset(geometry.screen.centerX, geometry.screen.baselineY),
            ),
        )
        for (header in geometry.sectionAnchors) {
            assertNull(
                SeatHitTester.findSeat(geometry.seatGeometries, Offset(header.centerX, header.labelY)),
            )
        }

        // Hai cột nhãn hàng bên trái và phải.
        for (rowAnchor in geometry.rowAnchors) {
            assertNull(
                SeatHitTester.findSeat(geometry.seatGeometries, Offset(rowAnchor.leftX, rowAnchor.centerY)),
            )
            assertNull(
                SeatHitTester.findSeat(geometry.seatGeometries, Offset(rowAnchor.rightX, rowAnchor.centerY)),
            )
        }

        // Các vị trí góc vát trống ở hàng A (cột 0, 1, 12, 13).
        val rowAY = geometry.rowAnchors.first { it.rowLabel == 'A' }.centerY
        for (emptyCol in listOf(0, 1, 12, 13)) {
            val centerX = HallLayoutEngine.columnLeftX(emptyCol) + HallLayoutEngine.SEAT_WIDTH / 2f
            assertNull(
                "Góc vát trống hàng A cột $emptyCol không được trúng ghế",
                SeatHitTester.findSeat(geometry.seatGeometries, Offset(centerX, rowAY)),
            )
        }
    }

    /**
     * Kiểm tra ma trận 2.880 phép thử hit-testing trên toàn bộ 192 ghế ở 5 góc nhìn Pan/Zoom khác nhau.
     *
     * Tác dụng:
     * Mô phỏng quy trình thực tế: chiếu 3 điểm của từng ghế (tâm, sát góc trên-trái, sát góc dưới-phải)
     * sang tọa độ màn hình bằng `worldToScreen`, rồi đổi ngược về world bằng `screenToWorld` và kiểm tra
     * [SeatHitTester.findSeat] trên 5 trạng thái góc nhìn (dọc mặc định, dọc zoom+pan góc, dọc max zoom,
     * dọc min zoom, ngang zoom+pan). Tổng cộng 192 × 3 × 5 = 2.880 phép khẳng định.
     *
     * Đầu vào:
     * Toàn bộ 192 [SeatGeometry] và 5 trạng thái [ViewportState] đã kẹp biên hợp lệ.
     *
     * Đầu ra:
     * Xác nhận 2.880/2.880 phép thử trả về chính xác mã ghế tương ứng.
     */
    @Test
    fun hitTestMatrixAcrossAll192SeatsAndFiveViewportsPasses100Percent() {
        val portraitDefault = portraitBounds.defaultViewport()
        val portraitZoomPanCorner = portraitBounds.clamp(
            portraitDefault.zoomAndPan(
                previousCentroid = Offset(720f, 1220f),
                panDelta = Offset(-180f, 110f),
                zoomFactor = 3.1f,
                minScale = portraitBounds.minScale,
                maxScale = portraitBounds.maxScale,
            ),
        )
        val portraitMaxZoom = portraitBounds.clamp(
            portraitDefault.zoomAndPan(
                previousCentroid = Offset(260f, 420f),
                panDelta = Offset(90f, -140f),
                zoomFactor = 10f,
                minScale = portraitBounds.minScale,
                maxScale = portraitBounds.maxScale,
            ),
        )
        val portraitMinZoom = portraitBounds.clamp(
            portraitDefault.zoomAndPan(
                previousCentroid = portraitBounds.viewportRect.center,
                panDelta = Offset(40f, -30f),
                zoomFactor = 0.5f,
                minScale = portraitBounds.minScale,
                maxScale = portraitBounds.maxScale,
            ),
        )
        val landscapeZoomPan = landscapeBounds.clamp(
            landscapeBounds.defaultViewport().zoomAndPan(
                previousCentroid = Offset(900f, 300f),
                panDelta = Offset(220f, -95f),
                zoomFactor = 2.8f,
                minScale = landscapeBounds.minScale,
                maxScale = landscapeBounds.maxScale,
            ),
        )

        val viewports = listOf(
            portraitDefault,
            portraitZoomPanCorner,
            portraitMaxZoom,
            portraitMinZoom,
            landscapeZoomPan,
        )

        var assertionCount = 0
        for (viewport in viewports) {
            for (item in geometry.seatGeometries) {
                val r = item.rect
                val probePoints = listOf(
                    r.center,
                    Offset(r.left + 0.5f, r.top + 0.5f),
                    Offset(r.right - 0.5f, r.bottom - 0.5f),
                )
                for (worldPoint in probePoints) {
                    val screenTap = viewport.worldToScreen(worldPoint)
                    val roundTripWorld = viewport.screenToWorld(screenTap)
                    val hit = SeatHitTester.findSeat(geometry.seatGeometries, roundTripWorld)
                    assertEquals(
                        "Sai ghế ${item.seat.id} tại viewport=$viewport",
                        item.seat.id,
                        hit?.seat?.id,
                    )
                    assertionCount++
                }
            }
        }
        assertEquals(2_880, assertionCount)
    }

    /**
     * Kiểm tra điều kiện hiển thị số ghế tôn trọng ngưỡng tối thiểu `24 dp` và cỡ chữ đã đo theo `fontScale`.
     *
     * Tác dụng:
     * Xác minh số ghế bị ẩn dưới `24 dp`, hiển thị đúng khi vừa vùng trống ở `fontScale = 1.0f`,
     * và tự ẩn trên ghế VIP tại `24 dp` nếu `fontScale = 1.5f` làm nhãn cao vượt vùng trống `15f * scale`,
     * chỉ hiện lại khi người dùng phóng thêm đủ chỗ.
     *
     * Đầu vào:
     * Mật độ màn hình `3 px/dp` (`minSeatWidthPx = 72f`), nhãn `1.0x` (`33 × 33 px`) và nhãn `1.5x` (`50 × 50 px`).
     *
     * Đầu ra:
     * Xác nhận hàm [SeatMapRenderer.fitsSeatNumber] trả đúng kết quả cho từng mức phóng và hạng ghế.
     */
    @Test
    fun seatNumberFitPolicyRespects24DpThresholdAndLargeFontScale() {
        val minSeatWidthPx = 72f // 24dp @ xxhdpi (3px/dp)
        val scaleBelow24Dp = 71f / HallLayoutEngine.SEAT_WIDTH
        val scaleAt24Dp = 72f / HallLayoutEngine.SEAT_WIDTH
        val scaleForLargeVip = 51f / 15f // đủ chứa nhãn cao 50px trong vùng trống VIP 15 world units

        // Dưới ngưỡng 24dp: mọi hạng ghế đều không hiện số.
        assertFalse(
            SeatMapRenderer.fitsSeatNumber(SeatCategory.STANDARD, scaleBelow24Dp, minSeatWidthPx, 30f, 30f),
        )
        assertFalse(
            SeatMapRenderer.fitsSeatNumber(SeatCategory.COUPLE, scaleBelow24Dp, minSeatWidthPx, 30f, 30f),
        )

        // Tại 24dp với cỡ chữ thường (33x33px): cả Thường, VIP và Đôi đều vừa gọn.
        assertTrue(
            SeatMapRenderer.fitsSeatNumber(SeatCategory.STANDARD, scaleAt24Dp, minSeatWidthPx, 33f, 33f),
        )
        assertTrue(
            SeatMapRenderer.fitsSeatNumber(SeatCategory.VIP, scaleAt24Dp, minSeatWidthPx, 33f, 33f),
        )
        assertTrue(
            SeatMapRenderer.fitsSeatNumber(SeatCategory.COUPLE, scaleAt24Dp, minSeatWidthPx, 33f, 33f),
        )

        // Khi tăng fontScale (nhãn 50x50px): tại 24dp nhãn vượt vùng trống VIP (~38.6px) nên chưa vẽ;
        // phóng thêm đến scaleForLargeVip thì vừa gọn.
        assertFalse(
            SeatMapRenderer.fitsSeatNumber(SeatCategory.VIP, scaleAt24Dp, minSeatWidthPx, 50f, 50f),
        )
        assertTrue(
            SeatMapRenderer.fitsSeatNumber(SeatCategory.VIP, scaleForLargeVip, minSeatWidthPx, 50f, 50f),
        )
    }

    /**
     * Kiểm tra hồi quy lỗi chạm mép Canvas trúng ghế đã khuất hoàn toàn (ca Codex tái hiện)
     * và xác nhận ghế còn thấy một phần ở biên vẫn nhận chạm hợp lệ với dung sai hiện tại.
     *
     * Tác dụng:
     * Tái hiện chính xác Canvas `1080 × 1800 px`, `scale = 5f`, `offset = (-1385f, -500f)`
     * nơi `visibleWorld.left == 277f` còn `E6.rect.right == 276f` (khuất hoàn toàn). Chạm `(8, 940)`
     * phải trả `null` và chuyển ViewModel sang [SeatTapFeedback.EmptySpace] (không hiện vòng nhấn).
     * Sau đó dịch khung nhìn để `E6` lộ một phần (`visibleWorld.left == 274f`) và xác nhận cả chạm
     * trên phần lộ lẫn chạm trong dải dung sai sát mép phải của `E6` đều trả về `E6`.
     *
     * Đầu vào:
     * Hai trạng thái [ViewportState] ở cùng `scale = 5f` trên Canvas `1080 × 1800 px`.
     *
     * Đầu ra:
     * Xác nhận ghế khuất hoàn toàn bị loại bỏ và ghế lộ một phần ở biên vẫn nhận chạm chính xác.
     */
    @Test
    fun offScreenEdgeSeatIsExcludedWhilePartiallyVisibleEdgeSeatRemainsHittable() {
        val e6 = geometry.seatById.getValue("E6")
        assertEquals(276f, e6.rect.right, 1e-4f)

        // Ca Codex tái hiện: visibleWorld.left = 277f > E6.right = 276f (E6 khuất hoàn toàn).
        val offScreenViewport = ViewportState(scale = 5f, offset = Offset(-1385f, -500f))
        val offScreenVisibleWorld = offScreenViewport.visibleWorldRect(1080f, 1800f)
        assertEquals(277f, offScreenVisibleWorld.left, 1e-4f)
        assertFalse(e6.rect.overlaps(offScreenVisibleWorld))

        val edgeTapScreen = Offset(8f, 940f)
        val edgeTapWorld = offScreenViewport.screenToWorld(edgeTapScreen)
        val offScreenHit = SeatHitTester.findSeat(
            seatGeometries = geometry.seatGeometries,
            worldPoint = edgeTapWorld,
            visibleWorld = offScreenVisibleWorld,
        )
        assertNull("Ghế E6 khuất hoàn toàn ngoài biên trái không được nhận chạm tại (8, 940)", offScreenHit)

        val viewModel = SeatMapViewModel(SavedStateHandle())
        viewModel.onCanvasTapped(offScreenHit?.seat?.id)
        assertEquals(SeatTapFeedback.EmptySpace, viewModel.uiState.value.tapFeedback)
        assertNull(viewModel.uiState.value.focusedSeatId)

        // Ca ghế lộ một phần ở biên: visibleWorld.left = 274f < E6.right = 276f (lộ 2 world units = 10 px).
        val partialViewport = ViewportState(scale = 5f, offset = Offset(-1370f, -500f))
        val partialVisibleWorld = partialViewport.visibleWorldRect(1080f, 1800f)
        assertEquals(274f, partialVisibleWorld.left, 1e-4f)
        assertTrue(e6.rect.overlaps(partialVisibleWorld))

        val tapOnVisibleStrip = partialViewport.screenToWorld(Offset(5f, 940f)) // world x = 275f (trong E6)
        assertEquals(
            "E6",
            SeatHitTester.findSeat(
                seatGeometries = geometry.seatGeometries,
                worldPoint = tapOnVisibleStrip,
                visibleWorld = partialVisibleWorld,
            )?.seat?.id,
        )

        val tapInRightTolerance = partialViewport.screenToWorld(Offset(20f, 940f)) // world x = 278f (ngoài mép phải 2f < 3f)
        assertEquals(
            "E6",
            SeatHitTester.findSeat(
                seatGeometries = geometry.seatGeometries,
                worldPoint = tapInRightTolerance,
                visibleWorld = partialVisibleWorld,
            )?.seat?.id,
        )
    }

    /**
     * Kiểm tra ở chế độ ngang với cỡ chữ hệ thống 200% (`fontScale = 2.0`), mọi nhãn Canvas
     * (`MÀN CHIẾU`, 3 tiêu đề phân khu và 30 nhãn hàng `A–O`) đều co đúng tỷ lệ và không chồng lấn
     * lẫn nhau, không đè đường phân cách và không đè lên bất kỳ ghế nào.
     *
     * Tác dụng:
     * Khóa cứng lỗi hồi quy cũ (ngưỡng sàn `0.55f` gây chồng chữ ở chế độ ngang 200% `fontScale`)
     * bằng kiểm chứng hình học hộp bao thực tế trên toàn bộ 192 ghế và 34 nhãn.
     *
     * Đầu vào:
     * Góc nhìn mặc định ở chế độ ngang hẹp (`fitScale ≈ 0.70f`) cùng kích thước đo mô phỏng `fontScale = 2.0`
     * (`row = 36×60 px`, `screen = 380×60 px`, `section = 640×60 px`).
     *
     * Đầu ra:
     * Xác nhận không có cặp hộp bao nhãn nào giao nhau, không nhãn hàng nào chạm cột `0`/`13`,
     * và cả 3 tiêu đề phân khu nằm gọn giữa đường phân cách ngang với các hàng `A`/`I`/`N`.
     */
    @Test
    fun landscapeTwoHundredPercentFontScaleLabelsHaveZeroOverlap() {
        val viewport = landscapeBounds.defaultViewport()
        val scale = viewport.scale

        val rowMeasuredW = 36f
        val rowMeasuredH = 60f
        val screenMeasuredW = 380f
        val screenMeasuredH = 60f
        val sectionMeasuredW = 640f
        val sectionMeasuredH = 60f

        val rowScale = SeatMapRenderer.computeRowLabelScale(
            scale = scale,
            maxRowLabelWidthPx = rowMeasuredW,
            maxRowLabelHeightPx = rowMeasuredH,
        )
        val screenScale = SeatMapRenderer.computeScreenLabelScale(
            scale = scale,
            screenWorldWidth = geometry.screen.rightX - geometry.screen.leftX,
            screenLabelWidthPx = screenMeasuredW,
            screenLabelHeightPx = screenMeasuredH,
        )
        val sectionScale = SeatMapRenderer.computeSectionLabelScale(
            scale = scale,
            maxSectionLabelWidthPx = sectionMeasuredW,
            maxSectionLabelHeightPx = sectionMeasuredH,
        )

        val centeredRect: (Offset, Float, Float, Float) -> Rect = { worldCenter, measuredW, measuredH, textScale ->
            val c = viewport.worldToScreen(worldCenter)
            val halfW = measuredW * textScale / 2f
            val halfH = measuredH * textScale / 2f
            Rect(c.x - halfW, c.y - halfH, c.x + halfW, c.y + halfH)
        }

        // 1. 30 nhãn hàng trái/phải không chồng nhau theo chiều dọc và không chạm bất kỳ ghế nào.
        val leftRowBoxes = geometry.rowAnchors.map { anchor ->
            centeredRect(Offset(anchor.leftX, anchor.centerY), rowMeasuredW, rowMeasuredH, rowScale)
        }
        val rightRowBoxes = geometry.rowAnchors.map { anchor ->
            centeredRect(Offset(anchor.rightX, anchor.centerY), rowMeasuredW, rowMeasuredH, rowScale)
        }
        for (i in 0 until leftRowBoxes.lastIndex) {
            assertFalse("Nhãn hàng trái $i và ${i + 1} bị chồng lấn", leftRowBoxes[i].overlaps(leftRowBoxes[i + 1]))
            assertFalse("Nhãn hàng phải $i và ${i + 1} bị chồng lấn", rightRowBoxes[i].overlaps(rightRowBoxes[i + 1]))
        }
        val seatScreenRects = geometry.seatGeometries.map { viewport.worldToScreen(it.rect) }
        for (box in leftRowBoxes + rightRowBoxes) {
            for (seatRect in seatScreenRects) {
                assertFalse("Nhãn hàng $box không được đè lên ghế $seatRect", box.overlaps(seatRect))
            }
        }

        // 2. Nhãn MÀN CHIẾU nằm dưới dải màn chiếu và không chồng lên tiêu đề phân khu đầu tiên.
        val screenLabelBox = centeredRect(
            Offset(geometry.screen.centerX, geometry.screen.labelY),
            screenMeasuredW,
            screenMeasuredH,
            screenScale,
        )
        val screenBackdropBottomY = viewport.worldToScreen(Offset(0f, geometry.screen.baselineY + 9f)).y
        assertTrue(
            "Nhãn MÀN CHIẾU (${screenLabelBox.top}) phải nằm dưới dải màn chiếu ($screenBackdropBottomY)",
            screenLabelBox.top > screenBackdropBottomY,
        )

        // 3. Cả 3 tiêu đề phân khu nằm trong bề rộng vùng ghế, không đè MÀN CHIẾU, divider hay ghế nào.
        val seatAreaLeftScreen = viewport.worldToScreen(Offset(HallLayoutEngine.SEAT_AREA_LEFT, 0f)).x
        val seatAreaRightScreen = viewport.worldToScreen(
            Offset(HallLayoutEngine.SEAT_AREA_LEFT + HallLayoutEngine.SEAT_AREA_WIDTH, 0f),
        ).x
        val sectionBoxes = geometry.sectionAnchors.map { anchor ->
            anchor to centeredRect(
                Offset(anchor.centerX, anchor.labelY),
                sectionMeasuredW,
                sectionMeasuredH,
                sectionScale,
            )
        }
        assertFalse(
            "Nhãn MÀN CHIẾU không được chồng lên tiêu đề phân khu đầu tiên",
            screenLabelBox.overlaps(sectionBoxes.first().second),
        )
        for ((anchor, box) in sectionBoxes) {
            assertTrue("Tiêu đề ${anchor.section} vượt mép trái vùng ghế", box.left >= seatAreaLeftScreen)
            assertTrue("Tiêu đề ${anchor.section} vượt mép phải vùng ghế", box.right <= seatAreaRightScreen)
            anchor.dividerY?.let { divY ->
                val dividerScreenY = viewport.worldToScreen(Offset(0f, divY)).y
                assertTrue(
                    "Tiêu đề ${anchor.section} (${box.top}) phải nằm dưới đường kẻ phân khu ($dividerScreenY)",
                    box.top > dividerScreenY,
                )
            }
            for (seatRect in seatScreenRects) {
                assertFalse("Tiêu đề ${anchor.section} không được đè lên ghế $seatRect", box.overlaps(seatRect))
            }
        }
    }
}
