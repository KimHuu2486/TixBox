package com.tixbox.app.ui.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.geometry.HallGeometry
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.geometry.ViewportState
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.theme.TixBoxColors

/**
 * Bộ vẽ thuần trên [DrawScope] cho toàn bộ sơ đồ phòng chiếu TixBox.
 *
 * Tác dụng:
 * Tách hoàn toàn logic đồ họa Canvas khỏi tầng dữ liệu, ViewModel và Composable màn hình.
 * Sử dụng chung [ViewportState] với bộ hit-testing cho cả pha hình học (`withTransform`)
 * lẫn pha vẽ chữ ở tọa độ màn hình (nhãn màn chiếu, phân khu, hàng và số ghế khi phóng lớn).
 *
 * Đầu vào:
 * Không lưu trạng thái nội bộ; nhận hình học, trạng thái UI, tài nguyên cache,
 * [ViewportState] và ngưỡng kích thước hiển thị số ghế qua hàm [renderHall].
 *
 * Đầu ra:
 * Thực hiện các lệnh vẽ trực tiếp lên [DrawScope] của Compose Canvas duy nhất.
 */
object SeatMapRenderer {
    /** Độ mở rộng vòng nhấn `#D84315` ra ngoài mỗi cạnh ghế trong hệ tọa độ thế giới. */
    private const val FOCUS_RING_OUTSET = 3f

    /**
     * Vẽ toàn bộ phòng chiếu gồm màn chiếu, lối đi, đường phân khu, 192 ghế, vòng nhấn và các nhãn chữ.
     *
     * Tác dụng:
     * Phối hợp pha vẽ hình học trong tọa độ thế giới (có cắt lọc theo `visibleWorld` tính từ
     * [ViewportState.screenToWorld]) và pha vẽ nhãn chữ trong tọa độ màn hình (tính từ [ViewportState.worldToScreen]).
     *
     * Đầu vào:
     * @param geometry Hình học đã tính sẵn của 192 ghế, lối đi, nhãn và màn chiếu.
     * @param uiState Trạng thái UI hiện tại cung cấp trạng thái hiệu lực ghế và [SeatMapUiState.focusedSeatId].
     * @param resources Bộ tài nguyên đồ họa và văn bản đã đo sẵn từ [SeatMapResources].
     * @param viewport Phép biến đổi `world ↔ screen` dùng chung với hit-testing.
     * @param minSeatNumberWidthPx Ngưỡng bề rộng ghế tối thiểu (pixel màn hình, tương ứng `24.dp`) để bắt đầu xét vẽ số ghế.
     *
     * Đầu ra:
     * Vẽ hoàn chỉnh một khung hình sơ đồ phòng chiếu lên [DrawScope] hiện hành.
     */
    fun DrawScope.renderHall(
        geometry: HallGeometry,
        uiState: SeatMapUiState,
        resources: SeatMapResources,
        viewport: ViewportState,
        minSeatNumberWidthPx: Float,
    ) {
        val visibleWorld = viewport.visibleWorldRect(canvasWidth = size.width, canvasHeight = size.height)
        val focusedSeatId = uiState.focusedSeatId

        withTransform({
            translate(left = viewport.offset.x, top = viewport.offset.y)
            scale(scaleX = viewport.scale, scaleY = viewport.scale, pivot = Offset.Zero)
        }) {
            drawScreen(resources = resources)
            drawAisles(aisles = geometry.verticalAisles, aisleCorner = resources.aisleCorner)
            drawSectionDividers(geometry = geometry)

            val seatGeometries = geometry.seatGeometries
            for (index in seatGeometries.indices) {
                val item = seatGeometries[index]
                if (!item.rect.overlaps(visibleWorld)) continue
                val availability = uiState.effectiveAvailability(item.seat)
                drawSeat(
                    rect = item.rect,
                    category = item.seat.category,
                    availability = availability,
                    resources = resources,
                )
                if (item.seat.id == focusedSeatId) {
                    drawFocusRing(rect = item.rect, resources = resources)
                }
            }
        }

        drawLabelsInScreenSpace(
            geometry = geometry,
            resources = resources,
            viewport = viewport,
        )

        drawSeatNumbersInScreenSpace(
            geometry = geometry,
            uiState = uiState,
            resources = resources,
            viewport = viewport,
            visibleWorld = visibleWorld,
            minSeatNumberWidthPx = minSeatNumberWidthPx,
        )
    }

    /**
     * Kiểm tra một nhãn số ghế đã đo có vừa gọn trong vùng trống an toàn của ô ghế hay không.
     *
     * Tác dụng:
     * Bảo đảm số ghế chỉ xuất hiện khi ghế đạt ít nhất [minSeatNumberWidthPx] (`24.dp`)
     * đồng thời kích thước pixel thực tế của `TextLayoutResult` (có xét `fontScale` hệ thống)
     * nằm gọn bên trong vùng trống nội bộ của từng hạng ghế mà không đè lên viền hay thanh tựa VIP.
     *
     * Đầu vào:
     * @param category Hạng ghế quyết định vùng trống khả dụng bên trong khung ghế.
     * @param scale Tỷ lệ phóng hiện tại từ tọa độ thế giới sang pixel màn hình.
     * @param minSeatNumberWidthPx Ngưỡng bề rộng tối thiểu của một ghế đơn trên màn hình (pixel).
     * @param labelWidthPx Chiều rộng đã đo của nhãn số ghế (pixel).
     * @param labelHeightPx Chiều cao đã đo của nhãn số ghế (pixel).
     *
     * Đầu ra:
     * @return `true` nếu số ghế vừa gọn bên trong vùng trống của ô ghế; `false` nếu cần phóng thêm.
     */
    internal fun fitsSeatNumber(
        category: SeatCategory,
        scale: Float,
        minSeatNumberWidthPx: Float,
        labelWidthPx: Float,
        labelHeightPx: Float,
    ): Boolean {
        if (HallLayoutEngine.SEAT_WIDTH * scale < minSeatNumberWidthPx) return false
        val innerWorldWidth = when (category) {
            SeatCategory.STANDARD -> 20f
            SeatCategory.VIP -> 19f
            SeatCategory.COUPLE -> 54f
        }
        val innerWorldHeight = when (category) {
            SeatCategory.STANDARD -> 19f
            SeatCategory.VIP -> 15f
            SeatCategory.COUPLE -> 19f
        }
        return labelWidthPx <= innerWorldWidth * scale &&
            labelHeightPx <= innerWorldHeight * scale
    }

    /**
     * Vẽ màn chiếu cong tối giản theo phong cách Clean Ticket (không dùng gradient).
     *
     * Tác dụng:
     * Hiển thị dải nền trung tính phẳng kèm đường cong chính màu mực đậm ở phía trên sơ đồ.
     *
     * Đầu vào:
     * @param resources Tài nguyên chứa sẵn [SeatMapResources.screenBackdropPath], [SeatMapResources.screenArcPath] và [SeatMapResources.screenStroke].
     *
     * Đầu ra:
     * Vẽ màn chiếu trong hệ tọa độ thế giới lên [DrawScope].
     */
    private fun DrawScope.drawScreen(resources: SeatMapResources) {
        drawPath(
            path = resources.screenBackdropPath,
            color = TixBoxColors.CleanNeutral,
        )
        drawPath(
            path = resources.screenArcPath,
            color = TixBoxColors.CleanInk,
            style = resources.screenStroke,
        )
    }

    /**
     * Vẽ hai dải lối đi dọc phân tách ba khối ghế `4 | 6 | 4`.
     *
     * Tác dụng:
     * Tạo ranh giới không gian rõ ràng giữa khối trái, khối giữa và khối phải phòng chiếu.
     *
     * Đầu vào:
     * @param aisles Danh sách khung hình chữ nhật các lối đi dọc trong tọa độ thế giới.
     * @param aisleCorner Bán kính bo góc đã tạo sẵn cho lối đi.
     *
     * Đầu ra:
     * Vẽ các dải lối đi trung tính lên [DrawScope].
     */
    private fun DrawScope.drawAisles(
        aisles: List<Rect>,
        aisleCorner: CornerRadius,
    ) {
        for (index in aisles.indices) {
            val aisle = aisles[index]
            drawRoundRect(
                color = TixBoxColors.AisleFill,
                topLeft = aisle.topLeft,
                size = aisle.size,
                cornerRadius = aisleCorner,
            )
        }
    }

    /**
     * Vẽ đường kẻ phân cách ngang mảnh giữa các phân khu ghế.
     *
     * Tác dụng:
     * Nhấn mạnh ranh giới giữa phân khu Ghế thường, Ghế VIP và Ghế đôi trong hành lang ngang.
     *
     * Đầu vào:
     * @param geometry Hình học phòng chiếu chứa danh sách [HallGeometry.sectionAnchors].
     *
     * Đầu ra:
     * Vẽ đường phân cách ngang màu [TixBoxColors.CleanNeutral] trong hệ tọa độ thế giới.
     */
    private fun DrawScope.drawSectionDividers(geometry: HallGeometry) {
        val startX = HallLayoutEngine.SEAT_AREA_LEFT
        val endX = HallLayoutEngine.SEAT_AREA_LEFT + HallLayoutEngine.SEAT_AREA_WIDTH
        val anchors = geometry.sectionAnchors
        for (index in anchors.indices) {
            val dividerY = anchors[index].dividerY ?: continue
            drawLine(
                color = TixBoxColors.CleanNeutral,
                start = Offset(startX, dividerY),
                end = Offset(endX, dividerY),
                strokeWidth = 1.4f,
            )
        }
    }

    /**
     * Vẽ vòng nhấn màu nhấn `#D84315` bao quanh ghế vừa được chạm để kiểm chứng vị trí.
     *
     * Tác dụng:
     * Làm nổi bật ghế đang được phản hồi bởi [com.tixbox.app.ui.state.SeatTapFeedback.SeatHit]
     * mà không thay đổi trạng thái khả dụng của ghế sang `SELECTED`.
     *
     * Đầu vào:
     * @param rect Khung hình chữ nhật của ghế vừa chạm trong hệ tọa độ thế giới.
     * @param resources Bộ tài nguyên cung cấp [SeatMapResources.focusRingStroke] và [SeatMapResources.focusRingCorner].
     *
     * Đầu ra:
     * Vẽ viền chữ nhật bo góc mở rộng [FOCUS_RING_OUTSET] quanh ghế trên [DrawScope].
     */
    private fun DrawScope.drawFocusRing(
        rect: Rect,
        resources: SeatMapResources,
    ) {
        drawRoundRect(
            color = TixBoxColors.TicketAccent,
            topLeft = Offset(rect.left - FOCUS_RING_OUTSET, rect.top - FOCUS_RING_OUTSET),
            size = Size(rect.width + FOCUS_RING_OUTSET * 2f, rect.height + FOCUS_RING_OUTSET * 2f),
            cornerRadius = resources.focusRingCorner,
            style = resources.focusRingStroke,
        )
    }

    /**
     * Vẽ một đối tượng ghế trong hệ tọa độ thế giới, phân biệt độc lập cả loại ghế lẫn trạng thái.
     *
     * Tác dụng:
     * Kết hợp hình dáng theo [SeatCategory] với mã hóa trạng thái theo [SeatAvailability]
     * bằng đúng 4 màu cốt lõi của Clean Ticket.
     *
     * Đầu vào:
     * @param rect Khung hình chữ nhật của ghế trong hệ tọa độ thế giới.
     * @param category Hạng ghế quyết định hình học khung và chi tiết tựa.
     * @param availability Trạng thái khả dụng quyết định màu nền, kiểu viền và ký hiệu bên trong.
     * @param resources Bộ bút vẽ và bán kính góc đã tạo sẵn.
     *
     * Đầu ra:
     * Vẽ đầy đủ hình dáng và trạng thái một ghế lên [DrawScope].
     */
    private fun DrawScope.drawSeat(
        rect: Rect,
        category: SeatCategory,
        availability: SeatAvailability,
        resources: SeatMapResources,
    ) {
        val corner = when (category) {
            SeatCategory.STANDARD -> resources.standardCorner
            SeatCategory.VIP -> resources.vipCorner
            SeatCategory.COUPLE -> resources.coupleCorner
        }

        when (availability) {
            SeatAvailability.AVAILABLE -> {
                drawRoundRect(
                    color = TixBoxColors.CleanWhite,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
                val outlineStroke = when (category) {
                    SeatCategory.STANDARD -> resources.standardSeatStroke
                    SeatCategory.VIP -> resources.vipSeatStroke
                    SeatCategory.COUPLE -> resources.coupleSeatStroke
                }
                drawRoundRect(
                    color = TixBoxColors.CleanInk,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                    style = outlineStroke,
                )
            }

            SeatAvailability.SELECTED -> {
                drawRoundRect(
                    color = TixBoxColors.TicketAccent,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
                drawSelectedCheckmark(rect = rect)
            }

            SeatAvailability.RESERVED -> {
                drawRoundRect(
                    color = TixBoxColors.CleanNeutral,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
                drawRoundRect(
                    color = TixBoxColors.ReservedSeatBorder,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                    style = resources.reservedSeatStroke,
                )
                drawReservedDash(rect = rect)
            }

            SeatAvailability.UNAVAILABLE -> {
                drawRoundRect(
                    color = TixBoxColors.CleanNeutral,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
                drawRoundRect(
                    color = TixBoxColors.UnavailableSeatBorder,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                    style = resources.unavailableSeatStroke,
                )
                drawUnavailableCross(rect = rect)
            }
        }

        drawCategoryStructuralDetails(
            rect = rect,
            category = category,
            availability = availability,
            detailCorner = resources.detailCorner,
        )
    }

    /**
     * Vẽ các chi tiết cấu trúc phân biệt hạng ghế (đệm đáy, thanh tựa đầu VIP, cặp đệm ghế đôi).
     *
     * Tác dụng:
     * Giúp người dùng nhận diện rõ Ghế thường, Ghế VIP và Ghế đôi bằng hình học ở mọi tỷ lệ phóng
     * mà không cần gán thêm màu phụ.
     *
     * Đầu vào:
     * @param rect Khung hình chữ nhật của ghế trong hệ tọa độ thế giới.
     * @param category Hạng ghế cần vẽ chi tiết cấu trúc.
     * @param availability Trạng thái hiện tại để chọn màu chi tiết hài hòa với nền ghế.
     * @param detailCorner Bán kính bo góc cho thanh tựa/đệm ghế.
     *
     * Đầu ra:
     * Vẽ chi tiết kiến trúc ghế lên [DrawScope].
     */
    private fun DrawScope.drawCategoryStructuralDetails(
        rect: Rect,
        category: SeatCategory,
        availability: SeatAvailability,
        detailCorner: CornerRadius,
    ) {
        val detailColor = when (availability) {
            SeatAvailability.AVAILABLE -> TixBoxColors.CleanInk
            SeatAvailability.SELECTED -> TixBoxColors.CleanWhite
            SeatAvailability.RESERVED -> TixBoxColors.ReservedSeatMark
            SeatAvailability.UNAVAILABLE -> TixBoxColors.UnavailableSeatBorder
        }

        when (category) {
            SeatCategory.STANDARD -> {
                val barInset = 5.5f
                drawRoundRect(
                    color = detailColor,
                    topLeft = Offset(rect.left + barInset, rect.bottom - 4.5f),
                    size = Size(rect.width - barInset * 2f, 2f),
                    cornerRadius = detailCorner,
                )
            }

            SeatCategory.VIP -> {
                val crownInset = 6f
                drawRoundRect(
                    color = detailColor,
                    topLeft = Offset(rect.left + crownInset, rect.top + 2.5f),
                    size = Size(rect.width - crownInset * 2f, 2.8f),
                    cornerRadius = detailCorner,
                )
                val baseInset = 4.5f
                drawRoundRect(
                    color = detailColor,
                    topLeft = Offset(rect.left + baseInset, rect.bottom - 4.8f),
                    size = Size(rect.width - baseInset * 2f, 2.4f),
                    cornerRadius = detailCorner,
                )
            }

            SeatCategory.COUPLE -> {
                val sideInset = 6f
                val middleGap = 6f
                val cushionWidth = (rect.width - sideInset * 2f - middleGap) / 2f
                val cushionY = rect.bottom - 4.8f
                drawRoundRect(
                    color = detailColor,
                    topLeft = Offset(rect.left + sideInset, cushionY),
                    size = Size(cushionWidth, 2.4f),
                    cornerRadius = detailCorner,
                )
                drawRoundRect(
                    color = detailColor,
                    topLeft = Offset(rect.left + sideInset + cushionWidth + middleGap, cushionY),
                    size = Size(cushionWidth, 2.4f),
                    cornerRadius = detailCorner,
                )
                drawLine(
                    color = detailColor,
                    start = Offset(rect.center.x, rect.bottom - 6f),
                    end = Offset(rect.center.x, rect.bottom - 1.5f),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    /**
     * Vẽ dấu tích màu trắng ở trung tâm ghế đang chọn.
     *
     * Tác dụng:
     * Tăng khả năng tiếp cận cho trạng thái [SeatAvailability.SELECTED] bên cạnh nền màu nhấn `#D84315`.
     *
     * Đầu vào:
     * @param rect Khung ghế trong hệ tọa độ thế giới.
     *
     * Đầu ra:
     * Vẽ hai đoạn nét tạo thành dấu tích màu [TixBoxColors.CleanWhite].
     */
    private fun DrawScope.drawSelectedCheckmark(rect: Rect) {
        val center = rect.center
        val start = Offset(center.x - 4.5f, center.y)
        val pivot = Offset(center.x - 1.2f, center.y + 3.4f)
        val end = Offset(center.x + 5.2f, center.y - 3.6f)
        drawLine(
            color = TixBoxColors.CleanWhite,
            start = start,
            end = pivot,
            strokeWidth = 2.2f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = TixBoxColors.CleanWhite,
            start = pivot,
            end = end,
            strokeWidth = 2.2f,
            cap = StrokeCap.Round,
        )
    }

    /**
     * Vẽ gạch ngang nhẹ ở trung tâm ghế đã đặt.
     *
     * Tác dụng:
     * Cung cấp dấu hiệu hình học bổ sung bên cạnh nền xám `#E5E7EB` để phân biệt ghế đã đặt
     * với ghế còn trống và ghế không khả dụng (dấu X).
     *
     * Đầu vào:
     * @param rect Khung ghế trong hệ tọa độ thế giới.
     *
     * Đầu ra:
     * Vẽ một đoạn thẳng ngang gọn tại tâm ghế.
     */
    private fun DrawScope.drawReservedDash(rect: Rect) {
        val center = rect.center
        val halfLength = if (rect.width > HallLayoutEngine.SEAT_WIDTH * 1.5f) 8f else 4.5f
        drawLine(
            color = TixBoxColors.ReservedSeatMark,
            start = Offset(center.x - halfLength, center.y - 0.5f),
            end = Offset(center.x + halfLength, center.y - 0.5f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round,
        )
    }

    /**
     * Vẽ ký hiệu dấu X rõ ràng bên trong ghế không khả dụng.
     *
     * Tác dụng:
     * Thể hiện trực quan ghế bị khóa hoặc bảo trì để người dùng dễ nhận biết ở mọi tỷ lệ phóng.
     *
     * Đầu vào:
     * @param rect Khung ghế trong hệ tọa độ thế giới.
     *
     * Đầu ra:
     * Vẽ hai đường chéo cắt nhau tại tâm ghế bằng màu [TixBoxColors.UnavailableSeatMark].
     */
    private fun DrawScope.drawUnavailableCross(rect: Rect) {
        val center = rect.center
        val radius = 4.6f
        drawLine(
            color = TixBoxColors.UnavailableSeatMark,
            start = Offset(center.x - radius, center.y - radius - 0.5f),
            end = Offset(center.x + radius, center.y + radius - 0.5f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = TixBoxColors.UnavailableSeatMark,
            start = Offset(center.x + radius, center.y - radius - 0.5f),
            end = Offset(center.x - radius, center.y + radius - 0.5f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round,
        )
    }

    /**
     * Vẽ toàn bộ văn bản nhãn (màn chiếu, phân khu, chữ cái hàng A–O) theo tọa độ màn hình.
     *
     * Tác dụng:
     * Ánh xạ các điểm neo bằng [ViewportState.worldToScreen] rồi vẽ từ [TextLayoutResult] đã đo sẵn.
     * Tự co nhẹ chữ khi khung nhìn nhỏ để nhãn không chồng lên hàng ghế.
     *
     * Đầu vào:
     * @param geometry Hình học chứa các điểm neo nhãn.
     * @param resources Bộ nhãn văn bản đã đo sẵn.
     * @param viewport Phép biến đổi `world ↔ screen` hiện tại.
     *
     * Đầu ra:
     * Vẽ nhãn `MÀN CHIẾU`, 3 nhãn phân khu và 30 nhãn hàng (15 trái, 15 phải) lên [DrawScope].
     */
    private fun DrawScope.drawLabelsInScreenSpace(
        geometry: HallGeometry,
        resources: SeatMapResources,
        viewport: ViewportState,
    ) {
        val sampleRowHeight = resources.rowLabels.values.firstOrNull()?.size?.height ?: 1
        val textScale = (HallLayoutEngine.ROW_PITCH * viewport.scale / (sampleRowHeight * 1.55f))
            .coerceIn(0.55f, 1f)

        val screenLabelCenter = viewport.worldToScreen(
            Offset(geometry.screen.centerX, geometry.screen.labelY),
        )
        drawCenteredText(
            layoutResult = resources.screenLabel,
            center = screenLabelCenter,
            color = TixBoxColors.SecondaryInk,
            scale = textScale,
        )

        val sectionAnchors = geometry.sectionAnchors
        for (index in sectionAnchors.indices) {
            val anchor = sectionAnchors[index]
            val sectionText = resources.sectionLabels.getValue(anchor.section)
            val center = viewport.worldToScreen(Offset(anchor.centerX, anchor.labelY))
            drawCenteredText(
                layoutResult = sectionText,
                center = center,
                color = TixBoxColors.CleanInk,
                scale = textScale,
            )
        }

        val rowAnchors = geometry.rowAnchors
        for (index in rowAnchors.indices) {
            val anchor = rowAnchors[index]
            val rowText = resources.rowLabels.getValue(anchor.rowLabel)
            val leftCenter = viewport.worldToScreen(Offset(anchor.leftX, anchor.centerY))
            val rightCenter = viewport.worldToScreen(Offset(anchor.rightX, anchor.centerY))
            drawCenteredText(
                layoutResult = rowText,
                center = leftCenter,
                color = TixBoxColors.SecondaryInk,
                scale = textScale,
            )
            drawCenteredText(
                layoutResult = rowText,
                center = rightCenter,
                color = TixBoxColors.SecondaryInk,
                scale = textScale,
            )
        }
    }

    /**
     * Vẽ số ghế (`1..14`) bên trong các ghế còn trống khi mức phóng đạt ngưỡng và nhãn vừa vùng trống.
     *
     * Tác dụng:
     * Giữ nguyên ký hiệu `—` trên ghế `RESERVED` và `×` trên ghế `UNAVAILABLE`; chỉ vẽ số ghế
     * trên các ô `AVAILABLE` đang nằm trong `visibleWorld` khi [fitsSeatNumber] xác nhận nhãn đã đo
     * vừa gọn bên trong khung ghế (an toàn cả khi tăng `fontScale` hệ thống).
     *
     * Đầu vào:
     * @param geometry Hình học 192 ghế.
     * @param uiState Trạng thái hiện tại để kiểm tra trạng thái hiệu lực từng ghế.
     * @param resources Bộ 14 nhãn số ghế đã đo sẵn.
     * @param viewport Phép biến đổi `world ↔ screen` hiện tại.
     * @param visibleWorld Khung nhìn thế giới hiện tại dùng để cắt lọc ghế ngoài màn hình.
     * @param minSeatNumberWidthPx Ngưỡng bề rộng ghế tối thiểu (`24.dp`) tính bằng pixel.
     *
     * Đầu ra:
     * Vẽ các số ghế sắc nét căn giữa đúng vùng trống của từng ghế còn trống lên [DrawScope].
     */
    private fun DrawScope.drawSeatNumbersInScreenSpace(
        geometry: HallGeometry,
        uiState: SeatMapUiState,
        resources: SeatMapResources,
        viewport: ViewportState,
        visibleWorld: Rect,
        minSeatNumberWidthPx: Float,
    ) {
        if (HallLayoutEngine.SEAT_WIDTH * viewport.scale < minSeatNumberWidthPx) return

        val seatGeometries = geometry.seatGeometries
        for (index in seatGeometries.indices) {
            val item = seatGeometries[index]
            if (!item.rect.overlaps(visibleWorld)) continue
            val seat = item.seat
            if (uiState.effectiveAvailability(seat) != SeatAvailability.AVAILABLE) continue

            val numberLayout = resources.seatNumberLabels[seat.seatNumber] ?: continue
            if (
                !fitsSeatNumber(
                    category = seat.category,
                    scale = viewport.scale,
                    minSeatNumberWidthPx = minSeatNumberWidthPx,
                    labelWidthPx = numberLayout.size.width.toFloat(),
                    labelHeightPx = numberLayout.size.height.toFloat(),
                )
            ) {
                continue
            }

            val verticalWorldShift = when (seat.category) {
                SeatCategory.VIP -> 0.25f
                SeatCategory.STANDARD, SeatCategory.COUPLE -> -1.2f
            }
            val center = viewport.worldToScreen(
                Offset(item.rect.center.x, item.rect.center.y + verticalWorldShift),
            )
            drawCenteredText(
                layoutResult = numberLayout,
                center = center,
                color = TixBoxColors.CleanInk,
                scale = 1f,
            )
        }
    }

    /**
     * Vẽ một [TextLayoutResult] căn giữa chính xác quanh điểm [center] trên màn hình.
     *
     * Tác dụng:
     * Hỗ trợ thu nhỏ tỷ lệ chữ quanh chính tâm chữ khi không gian hiển thị hẹp mà không cần đo lại văn bản.
     *
     * Đầu vào:
     * @param layoutResult Kết quả đo văn bản đã được tạo sẵn.
     * @param center Điểm tâm căn giữa tính bằng pixel màn hình.
     * @param color Màu chữ áp dụng khi vẽ.
     * @param scale Tỷ lệ thu chữ trong khoảng (0f, 1f].
     *
     * Đầu ra:
     * Vẽ văn bản đã căn giữa lên [DrawScope].
     */
    private fun DrawScope.drawCenteredText(
        layoutResult: TextLayoutResult,
        center: Offset,
        color: Color,
        scale: Float,
    ) {
        val topLeft = Offset(
            x = center.x - layoutResult.size.width / 2f,
            y = center.y - layoutResult.size.height / 2f,
        )
        if (scale >= 0.999f) {
            drawText(
                textLayoutResult = layoutResult,
                color = color,
                topLeft = topLeft,
            )
        } else {
            withTransform({
                scale(scaleX = scale, scaleY = scale, pivot = center)
            }) {
                drawText(
                    textLayoutResult = layoutResult,
                    color = color,
                    topLeft = topLeft,
                )
            }
        }
    }
}
