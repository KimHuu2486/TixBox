package com.tixbox.app.ui.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.geometry.HallGeometry
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.geometry.ViewportState
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.theme.LightTixBoxColors
import com.tixbox.app.ui.theme.SeatTone
import com.tixbox.app.ui.theme.TixBoxColorPalette
import kotlin.math.PI
import kotlin.math.sin

/**
 * Bộ vẽ thuần trên [DrawScope] cho toàn bộ sơ đồ phòng chiếu TixBox.
 *
 * Tác dụng:
 * Tách hoàn toàn logic đồ họa Canvas khỏi tầng dữ liệu, ViewModel và Composable màn hình.
 * Sử dụng chung [ViewportState] và vùng nhìn thực tế `visibleWorld` (cắt theo mép trên Bottom Sheet)
 * với bộ hit-testing cho cả pha hình học (`withTransform`) lẫn pha vẽ chữ ở tọa độ màn hình,
 * đồng thời cung cấp hàm [drawSeatGraphic] tái sử dụng trực tiếp cho biểu tượng ghế trong Bottom Sheet
 * và bảng chú giải.
 *
 * Đầu vào:
 * Không lưu trạng thái nội bộ; nhận hình học, trạng thái UI, tài nguyên cache, [ViewportState],
 * ngưỡng kích thước hiển thị số ghế, chiều cao vùng Canvas hiển thị và tiến độ vòng nhấn qua [renderHall].
 *
 * Đầu ra:
 * Thực hiện các lệnh vẽ trực tiếp lên [DrawScope] của Compose Canvas duy nhất hoặc các Canvas mẫu nhỏ.
 */
object SeatMapRenderer {
    /** Độ mở rộng vòng nhấn `#D84315` ra ngoài mỗi cạnh ghế trong hệ tọa độ thế giới. */
    private const val FOCUS_RING_OUTSET = 3f

    /** Biên độ mở rộng tối đa của vòng nhấn lan định vị ghế trong hệ tọa độ thế giới. */
    private const val FOCUS_PULSE_MAX_EXPANSION = 12f

    /** Số hàng ghế (`A–O`) dùng để dàn thời điểm hiện dần của hiệu ứng vào cảnh. */
    private const val INTRO_ROW_COUNT = 15f

    /** Độ trễ giữa hai hàng liên tiếp của hiệu ứng vào cảnh, tính theo số hàng cùng đang hiện dần. */
    private const val INTRO_ROW_STAGGER = 5f

    /** Biên độ phóng tối đa (tỷ lệ cộng thêm) của ghế vừa được chọn trong hiệu ứng nảy. */
    private const val SELECTION_POP_SCALE = 0.22f

    /** Độ mờ cố định cho các ghế nằm ngoài điều kiện lọc đang kích hoạt. */
    internal const val DIMMED_SEAT_ALPHA = 0.18f

    /** Tỷ lệ chiều cao tối đa của nhãn hàng so với `ROW_PITCH` để giữ khe hở giữa hai hàng kề nhau. */
    private const val ROW_LABEL_MAX_HEIGHT_RATIO = 0.78f

    /** Khoảng lề ngang (world units) chừa ra trong cột nhãn hàng để không chạm vào ghế cột 0 và cột 13. */
    private const val ROW_LABEL_HORIZONTAL_MARGIN = 6f

    /** Chiều cao tối đa (world units) cho nhãn `MÀN CHIẾU` nhằm tránh đè đường cong màn chiếu và tiêu đề khu Thường. */
    internal const val SCREEN_LABEL_MAX_WORLD_HEIGHT = 20f

    /** Chiều cao tối đa (world units) cho tiêu đề phân khu nhằm tránh đè đường kẻ ngang và hàng ghế phía dưới. */
    internal const val SECTION_LABEL_MAX_WORLD_HEIGHT = 22f

    /** Bộ bút vẽ và bo góc dùng chung cho [drawSeatGraphic] khi vẽ cả trên sơ đồ lẫn mẫu chú giải. */
    private val sharedStandardStroke = Stroke(width = 1.5f)
    private val sharedVipStroke = Stroke(width = 2.2f)
    private val sharedCoupleStroke = Stroke(width = 1.8f)
    private val sharedReservedStroke = Stroke(width = 1.0f)
    private val sharedUnavailableStroke = Stroke(
        width = 1.3f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.5f, 2.5f)),
    )
    private val sharedStandardCorner = CornerRadius(5f, 5f)
    private val sharedVipCorner = CornerRadius(6f, 6f)
    private val sharedCoupleCorner = CornerRadius(7f, 7f)
    private val sharedDetailCorner = CornerRadius(1.5f, 1.5f)

    /**
     * Vẽ toàn bộ phòng chiếu gồm màn chiếu, lối đi, đường phân khu, 192 ghế, vòng nhấn và các nhãn chữ.
     *
     * Tác dụng:
     * Cắt khung vẽ theo [visibleCanvasHeightPx] (phần Canvas phía trên mép thực tế của Bottom Sheet),
     * tính `visibleWorld` thống nhất với bộ hit-testing rồi thực hiện pha vẽ hình học trong tọa độ thế giới
     * và pha vẽ nhãn chữ trong tọa độ màn hình.
     *
     * Đầu vào:
     * @param geometry Hình học đã tính sẵn của 192 ghế, lối đi, nhãn và màn chiếu.
     * @param uiState Trạng thái UI hiện tại cung cấp trạng thái hiệu lực ghế và [SeatMapUiState.focusedSeatId].
     * @param resources Bộ tài nguyên đồ họa và văn bản đã đo sẵn từ [SeatMapResources].
     * @param viewport Phép biến đổi `world ↔ screen` dùng chung với hit-testing.
     * @param minSeatNumberWidthPx Ngưỡng bề rộng ghế tối thiểu (pixel màn hình, tương ứng `24.dp`) để bắt đầu xét vẽ số ghế.
     * @param visibleCanvasHeightPx Chiều cao vùng Canvas còn nhìn thấy phía trên Bottom Sheet (pixel).
     * @param focusPulseProgress Tiến độ vòng nhấn định vị ghế (`0f..1f`; `1f` là tắt vòng lan).
     * @param introProgress Tiến độ hiệu ứng vào cảnh (`0f..1f`): các hàng ghế hiện dần từ hàng `A`; `1f` là đã hiện đủ.
     * @param popSeatId Mã ghế vừa được chọn để phóng nhẹ, hoặc `null` nếu không có ghế nào đang nảy.
     * @param popProgress Tiến độ hiệu ứng nảy của [popSeatId] (`0f..1f`; `1f` là kết thúc).
     * @param colors Bảng màu [TixBoxColorPalette] theo chế độ Sáng/Tối hiện hành của ứng dụng.
     *
     * Đầu ra:
     * Vẽ hoàn chỉnh một khung hình sơ đồ phòng chiếu lên [DrawScope] hiện hành trong đúng vùng hiển thị.
     */
    fun DrawScope.renderHall(
        geometry: HallGeometry,
        uiState: SeatMapUiState,
        resources: SeatMapResources,
        viewport: ViewportState,
        minSeatNumberWidthPx: Float,
        visibleCanvasHeightPx: Float = size.height,
        focusPulseProgress: Float = 1f,
        introProgress: Float = 1f,
        popSeatId: String? = null,
        popProgress: Float = 1f,
        colors: TixBoxColorPalette = LightTixBoxColors,
    ) {
        val effectiveVisibleHeight = visibleCanvasHeightPx.coerceIn(0f, size.height)
        if (effectiveVisibleHeight <= 0f) return

        val visibleWorld = viewport.visibleWorldRect(
            canvasWidth = size.width,
            canvasHeight = effectiveVisibleHeight,
        )
        val focusedSeatId = uiState.focusedSeatId

        clipRect(
            left = 0f,
            top = 0f,
            right = size.width,
            bottom = effectiveVisibleHeight,
        ) {
            withTransform({
                translate(left = viewport.offset.x, top = viewport.offset.y)
                scale(scaleX = viewport.scale, scaleY = viewport.scale, pivot = Offset.Zero)
            }) {
                drawScreen(resources = resources, colors = colors)
                drawAisles(aisles = geometry.verticalAisles, aisleCorner = resources.aisleCorner, colors = colors)
                drawSectionDividers(geometry = geometry, colors = colors)

                val seatGeometries = geometry.seatGeometries
                for (index in seatGeometries.indices) {
                    val item = seatGeometries[index]
                    if (!item.rect.overlaps(visibleWorld)) continue
                    val availability = uiState.effectiveAvailability(item.seat)
                    val filterAlpha = if (uiState.isSeatDimmed(item.seat)) DIMMED_SEAT_ALPHA else 1f
                    val seatAlpha = if (introProgress >= 1f) {
                        filterAlpha
                    } else {
                        filterAlpha * introRowAlpha(
                            rowIndex = item.seat.rowLabel - 'A',
                            progress = introProgress,
                        )
                    }
                    if (popProgress < 1f && item.seat.id == popSeatId) {
                        val popScale = 1f + SELECTION_POP_SCALE * sin(PI.toFloat() * popProgress)
                        withTransform({ scale(scaleX = popScale, scaleY = popScale, pivot = item.rect.center) }) {
                            drawSeatGraphic(
                                rect = item.rect,
                                category = item.seat.category,
                                availability = availability,
                                alpha = seatAlpha,
                                colors = colors,
                            )
                        }
                    } else {
                        drawSeatGraphic(
                            rect = item.rect,
                            category = item.seat.category,
                            availability = availability,
                            alpha = seatAlpha,
                            colors = colors,
                        )
                    }
                    if (item.seat.id == focusedSeatId) {
                        drawFocusRing(
                            rect = item.rect,
                            resources = resources,
                            colors = colors,
                            pulseProgress = focusPulseProgress,
                        )
                    }
                }
            }

            drawLabelsInScreenSpace(
                geometry = geometry,
                resources = resources,
                viewport = viewport,
                colors = colors,
            )

            drawSeatNumbersInScreenSpace(
                geometry = geometry,
                uiState = uiState,
                resources = resources,
                viewport = viewport,
                visibleWorld = visibleWorld,
                minSeatNumberWidthPx = minSeatNumberWidthPx,
                colors = colors,
            )
        }
    }

    /**
     * Tính độ mờ của một hàng ghế trong hiệu ứng vào cảnh: hàng `A` hiện trước, các hàng sau hiện dần theo.
     *
     * Tác dụng:
     * Dàn thời điểm xuất hiện của 15 hàng ghế theo [progress] chung để sơ đồ hiện ra từ màn chiếu xuống phía sau,
     * không cấp phát đối tượng và chỉ dùng phép tính số học trên mỗi hàng.
     *
     * Đầu vào:
     * @param rowIndex Chỉ số hàng bắt đầu từ `0` cho hàng `A`.
     * @param progress Tiến độ hiệu ứng chung trong khoảng `0f..1f`.
     *
     * Đầu ra:
     * @return Độ mờ của hàng trong khoảng `0f..1f` (`1f` khi [progress] bằng `1f`).
     */
    internal fun introRowAlpha(rowIndex: Int, progress: Float): Float =
        ((progress * (INTRO_ROW_COUNT + INTRO_ROW_STAGGER) - rowIndex) / INTRO_ROW_STAGGER).coerceIn(0f, 1f)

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
     * Hiển thị chùm sáng phẳng trong suốt chiếu xuống các hàng đầu, dải nền trung tính phẳng và đường cong chính màu mực đậm ở phía trên sơ đồ.
     *
     * Đầu vào:
     * @param resources Tài nguyên chứa sẵn [SeatMapResources.screenBackdropPath], [SeatMapResources.screenArcPath] và [SeatMapResources.screenStroke].
     *
     * Đầu ra:
     * Vẽ màn chiếu trong hệ tọa độ thế giới lên [DrawScope].
     */
    private fun DrawScope.drawScreen(
        resources: SeatMapResources,
        colors: TixBoxColorPalette,
    ) {
        val lightLayers = resources.screenLightLayers
        for (index in lightLayers.indices) {
            drawPath(
                path = lightLayers[index],
                color = colors.screenLight,
            )
        }
        drawPath(
            path = resources.screenBackdropPath,
            color = colors.neutral,
        )
        drawPath(
            path = resources.screenArcPath,
            color = colors.ink,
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
     * @param colors Bảng màu [TixBoxColorPalette] hiện hành.
     *
     * Đầu ra:
     * Vẽ các dải lối đi trung tính lên [DrawScope].
     */
    private fun DrawScope.drawAisles(
        aisles: List<Rect>,
        aisleCorner: CornerRadius,
        colors: TixBoxColorPalette,
    ) {
        for (index in aisles.indices) {
            val aisle = aisles[index]
            drawRoundRect(
                color = colors.aisleFill,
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
     * @param colors Bảng màu [TixBoxColorPalette] hiện hành.
     *
     * Đầu ra:
     * Vẽ đường phân cách ngang màu [TixBoxColorPalette.neutral] trong hệ tọa độ thế giới.
     */
    private fun DrawScope.drawSectionDividers(
        geometry: HallGeometry,
        colors: TixBoxColorPalette,
    ) {
        val startX = HallLayoutEngine.SEAT_AREA_LEFT
        val endX = HallLayoutEngine.SEAT_AREA_LEFT + HallLayoutEngine.SEAT_AREA_WIDTH
        val anchors = geometry.sectionAnchors
        for (index in anchors.indices) {
            val dividerY = anchors[index].dividerY ?: continue
            drawLine(
                color = colors.neutral,
                start = Offset(startX, dividerY),
                end = Offset(endX, dividerY),
                strokeWidth = 1.4f,
            )
        }
    }

    /**
     * Vẽ vòng nhấn màu nhấn theo theme (và vòng lan định vị nếu đang chạy) bao quanh ghế vừa được chạm.
     *
     * Tác dụng:
     * Làm nổi bật ghế đang được phản hồi bởi [com.tixbox.app.ui.state.SeatTapFeedback.SeatHit],
     * đồng thời vẽ thêm vòng lan mờ dần khi người dùng định vị ghế từ Bottom Sheet.
     *
     * Đầu vào:
     * @param rect Khung hình chữ nhật của ghế vừa chạm trong hệ tọa độ thế giới.
     * @param resources Bộ tài nguyên cung cấp [SeatMapResources.focusRingStroke] và [SeatMapResources.focusRingCorner].
     * @param colors Bảng màu [TixBoxColorPalette] hiện hành.
     * @param pulseProgress Tiến độ vòng lan định vị trong khoảng `[0f, 1f]` (`1f` là không vẽ vòng lan).
     *
     * Đầu ra:
     * Vẽ viền chữ nhật bo góc mở rộng [FOCUS_RING_OUTSET] quanh ghế trên [DrawScope].
     */
    private fun DrawScope.drawFocusRing(
        rect: Rect,
        resources: SeatMapResources,
        colors: TixBoxColorPalette,
        pulseProgress: Float = 1f,
    ) {
        drawRoundRect(
            color = colors.accent,
            topLeft = Offset(rect.left - FOCUS_RING_OUTSET, rect.top - FOCUS_RING_OUTSET),
            size = Size(rect.width + FOCUS_RING_OUTSET * 2f, rect.height + FOCUS_RING_OUTSET * 2f),
            cornerRadius = resources.focusRingCorner,
            style = resources.focusRingStroke,
        )
        if (pulseProgress in 0f..0.999f) {
            val pulseOutset = FOCUS_RING_OUTSET + FOCUS_PULSE_MAX_EXPANSION * pulseProgress
            val pulseAlpha = (1f - pulseProgress) * 0.75f
            drawRoundRect(
                color = colors.accent.copy(alpha = pulseAlpha),
                topLeft = Offset(rect.left - pulseOutset, rect.top - pulseOutset),
                size = Size(rect.width + pulseOutset * 2f, rect.height + pulseOutset * 2f),
                cornerRadius = resources.focusRingCorner,
                style = resources.focusRingStroke,
            )
        }
    }

    /**
     * Vẽ một đối tượng ghế trong hệ tọa độ thế giới, phân biệt độc lập cả loại ghế lẫn trạng thái.
     *
     * Tác dụng:
     * Dùng chung làm hàm đồ họa duy nhất cho cả sơ đồ 192 ghế trên Canvas chính lẫn các ô mẫu thu nhỏ
     * trong Bottom Sheet và bảng chú giải, đảm bảo đồng nhất 100% về hình dáng, nét viền, ký hiệu
     * và bảng màu theo chế độ Sáng/Tối hiện hành. Hỗ trợ [alpha] để làm mờ mượt các ghế ngoài bộ lọc.
     *
     * Đầu vào:
     * @param rect Khung hình chữ nhật của ghế trong hệ tọa độ thế giới.
     * @param category Hạng ghế quyết định hình học khung và chi tiết tựa.
     * @param availability Trạng thái khả dụng quyết định màu nền, kiểu viền và ký hiệu bên trong.
     * @param alpha Hệ số độ mờ áp dụng đồng đều cho toàn bộ thành phần của ghế (mặc định `1f`).
     * @param colors Bảng màu [TixBoxColorPalette] theo theme đang áp dụng.
     *
     * Đầu ra:
     * Vẽ đầy đủ hình dáng và trạng thái một ghế lên [DrawScope].
     */
    internal fun DrawScope.drawSeatGraphic(
        rect: Rect,
        category: SeatCategory,
        availability: SeatAvailability,
        alpha: Float = 1f,
        colors: TixBoxColorPalette = LightTixBoxColors,
    ) {
        val corner = when (category) {
            SeatCategory.STANDARD -> sharedStandardCorner
            SeatCategory.VIP -> sharedVipCorner
            SeatCategory.COUPLE -> sharedCoupleCorner
        }
        val clampedAlpha = alpha.coerceIn(0f, 1f)

        when (availability) {
            SeatAvailability.AVAILABLE -> {
                val tone = seatTone(colors = colors, category = category)
                drawRoundRect(
                    color = tone.fill.copy(alpha = clampedAlpha),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
                val outlineStroke = when (category) {
                    SeatCategory.STANDARD -> sharedStandardStroke
                    SeatCategory.VIP -> sharedVipStroke
                    SeatCategory.COUPLE -> sharedCoupleStroke
                }
                drawRoundRect(
                    color = tone.outline.copy(alpha = clampedAlpha),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                    style = outlineStroke,
                )
            }

            SeatAvailability.SELECTED -> {
                drawRoundRect(
                    color = colors.accent.copy(alpha = clampedAlpha),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
                drawSelectedCheckmark(rect = rect, alpha = clampedAlpha, colors = colors)
            }

            SeatAvailability.RESERVED -> {
                drawRoundRect(
                    color = colors.neutral.copy(alpha = clampedAlpha),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
                drawRoundRect(
                    color = colors.reservedSeatBorder.copy(
                        alpha = colors.reservedSeatBorder.alpha * clampedAlpha,
                    ),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                    style = sharedReservedStroke,
                )
                drawReservedDash(rect = rect, alpha = clampedAlpha, colors = colors)
            }

            SeatAvailability.UNAVAILABLE -> {
                drawRoundRect(
                    color = colors.neutral.copy(alpha = clampedAlpha),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
                drawRoundRect(
                    color = colors.unavailableSeatBorder.copy(
                        alpha = colors.unavailableSeatBorder.alpha * clampedAlpha,
                    ),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                    style = sharedUnavailableStroke,
                )
                drawUnavailableCross(rect = rect, alpha = clampedAlpha, colors = colors)
            }
        }

        drawCategoryStructuralDetails(
            rect = rect,
            category = category,
            availability = availability,
            detailCorner = sharedDetailCorner,
            alpha = clampedAlpha,
            colors = colors,
        )
    }

    /**
     * Chọn cặp màu nền và viền của ghế còn trống theo hạng ghế.
     *
     * Tác dụng:
     * Tập trung việc ánh xạ [SeatCategory] sang [SeatTone] của bảng màu hiện hành để sơ đồ, bảng chú thích
     * và Bottom Sheet luôn dùng cùng một màu cho cùng một hạng ghế.
     *
     * Đầu vào:
     * @param colors Bảng màu [TixBoxColorPalette] theo theme đang áp dụng.
     * @param category Hạng ghế cần lấy màu.
     *
     * Đầu ra:
     * @return [SeatTone] gồm màu nền và màu viền của ghế còn trống thuộc hạng [category].
     */
    internal fun seatTone(colors: TixBoxColorPalette, category: SeatCategory): SeatTone = when (category) {
        SeatCategory.STANDARD -> colors.standardSeat
        SeatCategory.VIP -> colors.vipSeat
        SeatCategory.COUPLE -> colors.coupleSeat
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
     * @param alpha Hệ số độ mờ nhân vào kênh alpha của màu chi tiết.
     * @param colors Bảng màu [TixBoxColorPalette] hiện hành.
     *
     * Đầu ra:
     * Vẽ chi tiết kiến trúc ghế lên [DrawScope].
     */
    private fun DrawScope.drawCategoryStructuralDetails(
        rect: Rect,
        category: SeatCategory,
        availability: SeatAvailability,
        detailCorner: CornerRadius,
        alpha: Float,
        colors: TixBoxColorPalette,
    ) {
        val baseColor = when (availability) {
            SeatAvailability.AVAILABLE -> seatTone(colors = colors, category = category).outline
            SeatAvailability.SELECTED -> colors.onAccent
            SeatAvailability.RESERVED -> colors.reservedSeatMark
            SeatAvailability.UNAVAILABLE -> colors.unavailableSeatBorder
        }
        val detailColor = baseColor.copy(alpha = baseColor.alpha * alpha)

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
     * Vẽ dấu tích tương phản cao ở trung tâm ghế đang chọn.
     *
     * Tác dụng:
     * Tăng khả năng tiếp cận cho trạng thái [SeatAvailability.SELECTED] bên cạnh nền màu nhấn,
     * dùng `#FFFFFF` ở chế độ sáng và `#121212` trên nền cam `#F26430` ở chế độ tối.
     *
     * Đầu vào:
     * @param rect Khung ghế trong hệ tọa độ thế giới.
     * @param alpha Hệ số độ mờ áp dụng cho dấu tích.
     * @param colors Bảng màu [TixBoxColorPalette] hiện hành.
     *
     * Đầu ra:
     * Vẽ hai đoạn nét tạo thành dấu tích màu [TixBoxColorPalette.onAccent].
     */
    private fun DrawScope.drawSelectedCheckmark(
        rect: Rect,
        alpha: Float,
        colors: TixBoxColorPalette,
    ) {
        val center = rect.center
        val start = Offset(center.x - 4.5f, center.y)
        val pivot = Offset(center.x - 1.2f, center.y + 3.4f)
        val end = Offset(center.x + 5.2f, center.y - 3.6f)
        val strokeColor = colors.onAccent.copy(alpha = alpha)
        drawLine(
            color = strokeColor,
            start = start,
            end = pivot,
            strokeWidth = 2.2f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = strokeColor,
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
     * Cung cấp dấu hiệu hình học bổ sung bên cạnh nền trung tính để phân biệt ghế đã đặt
     * với ghế còn trống và ghế không khả dụng (dấu X).
     *
     * Đầu vào:
     * @param rect Khung ghế trong hệ tọa độ thế giới.
     * @param alpha Hệ số độ mờ nhân vào màu dấu gạch ngang.
     * @param colors Bảng màu [TixBoxColorPalette] hiện hành.
     *
     * Đầu ra:
     * Vẽ một đoạn thẳng ngang gọn tại tâm ghế.
     */
    private fun DrawScope.drawReservedDash(
        rect: Rect,
        alpha: Float,
        colors: TixBoxColorPalette,
    ) {
        val center = rect.center
        val halfLength = if (rect.width > HallLayoutEngine.SEAT_WIDTH * 1.5f) 8f else 4.5f
        drawLine(
            color = colors.reservedSeatMark.copy(
                alpha = colors.reservedSeatMark.alpha * alpha,
            ),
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
     * @param alpha Hệ số độ mờ nhân vào màu dấu X.
     * @param colors Bảng màu [TixBoxColorPalette] hiện hành.
     *
     * Đầu ra:
     * Vẽ hai đường chéo cắt nhau tại tâm ghế bằng màu [TixBoxColorPalette.unavailableSeatMark].
     */
    private fun DrawScope.drawUnavailableCross(
        rect: Rect,
        alpha: Float,
        colors: TixBoxColorPalette,
    ) {
        val center = rect.center
        val radius = 4.6f
        val crossColor = colors.unavailableSeatMark.copy(
            alpha = colors.unavailableSeatMark.alpha * alpha,
        )
        drawLine(
            color = crossColor,
            start = Offset(center.x - radius, center.y - radius - 0.5f),
            end = Offset(center.x + radius, center.y + radius - 0.5f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = crossColor,
            start = Offset(center.x + radius, center.y - radius - 0.5f),
            end = Offset(center.x - radius, center.y + radius - 0.5f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round,
        )
    }

    /**
     * Tính hệ số thu cho nhóm nhãn ký tự hàng (`A–O`) theo bề rộng cột lề và bước dọc giữa hai hàng.
     *
     * Tác dụng:
     * Không áp ngưỡng sàn cứng `0.55f` để ngay cả ở chế độ ngang với `fontScale = 2.0` (200%),
     * nhãn hàng vẫn co vừa khít vào dải `ROW_LABEL_GUTTER` và bước hàng `ROW_PITCH` mà không chồng lên
     * nhãn hàng kề cận hay khung ghế cột `0`/`13`.
     *
     * Đầu vào:
     * @param scale Tỷ lệ phóng hiện tại từ tọa độ thế giới sang pixel màn hình.
     * @param maxRowLabelWidthPx Chiều rộng đo được lớn nhất trong các nhãn hàng `A–O` (pixel).
     * @param maxRowLabelHeightPx Chiều cao đo được lớn nhất trong các nhãn hàng `A–O` (pixel).
     *
     * Đầu ra:
     * @return Hệ số thu trong khoảng `(0f, 1f]` áp dụng đồng nhất cho toàn bộ nhãn hàng.
     */
    internal fun computeRowLabelScale(
        scale: Float,
        maxRowLabelWidthPx: Float,
        maxRowLabelHeightPx: Float,
    ): Float {
        val availHeightPx = HallLayoutEngine.ROW_PITCH * scale * ROW_LABEL_MAX_HEIGHT_RATIO
        val availWidthPx = (HallLayoutEngine.ROW_LABEL_GUTTER - ROW_LABEL_HORIZONTAL_MARGIN) * scale
        val byHeight = availHeightPx / maxRowLabelHeightPx.coerceAtLeast(1f)
        val byWidth = availWidthPx / maxRowLabelWidthPx.coerceAtLeast(1f)
        return minOf(1f, byHeight, byWidth).coerceAtLeast(0.05f)
    }

    /**
     * Tính hệ số thu cho nhãn `MÀN CHIẾU` dựa trên khoảng không phía dưới đường cong màn chiếu.
     *
     * Tác dụng:
     * Bảo đảm chữ `MÀN CHIẾU` luôn nằm trọn trong khoảng giữa dải màn chiếu và tiêu đề phân khu đầu tiên
     * ở mọi tỷ lệ phóng và mọi mức `fontScale` hệ thống (kể cả `200%` ở chế độ ngang).
     *
     * Đầu vào:
     * @param scale Tỷ lệ phóng hiện tại từ tọa độ thế giới sang pixel màn hình.
     * @param screenWorldWidth Chiều rộng màn chiếu trong hệ tọa độ thế giới (`screen.rightX - screen.leftX`).
     * @param screenLabelWidthPx Chiều rộng đã đo của nhãn `MÀN CHIẾU` (pixel).
     * @param screenLabelHeightPx Chiều cao đã đo của nhãn `MÀN CHIẾU` (pixel).
     *
     * Đầu ra:
     * @return Hệ số thu trong khoảng `(0f, 1f]` cho nhãn `MÀN CHIẾU`.
     */
    internal fun computeScreenLabelScale(
        scale: Float,
        screenWorldWidth: Float,
        screenLabelWidthPx: Float,
        screenLabelHeightPx: Float,
    ): Float {
        val availHeightPx = SCREEN_LABEL_MAX_WORLD_HEIGHT * scale
        val availWidthPx = screenWorldWidth * scale * 0.90f
        val byHeight = availHeightPx / screenLabelHeightPx.coerceAtLeast(1f)
        val byWidth = availWidthPx / screenLabelWidthPx.coerceAtLeast(1f)
        return minOf(1f, byHeight, byWidth).coerceAtLeast(0.05f)
    }

    /**
     * Tính hệ số thu cho nhóm tiêu đề 3 phân khu (kèm giá vé) theo hành lang phân cách ngang.
     *
     * Tác dụng:
     * Ràng buộc đồng thời chiều cao (không chạm đường kẻ ngang `dividerY` phía trên hay hàng ghế
     * `A`/`I`/`N` phía dưới) và chiều rộng (nằm gọn trong `SEAT_AREA_WIDTH * 0.94f`) ở mọi `fontScale`.
     *
     * Đầu vào:
     * @param scale Tỷ lệ phóng hiện tại từ tọa độ thế giới sang pixel màn hình.
     * @param maxSectionLabelWidthPx Chiều rộng đo được lớn nhất trong 3 tiêu đề phân khu (pixel).
     * @param maxSectionLabelHeightPx Chiều cao đo được lớn nhất trong 3 tiêu đề phân khu (pixel).
     *
     * Đầu ra:
     * @return Hệ số thu trong khoảng `(0f, 1f]` áp dụng đồng nhất cho cả 3 tiêu đề phân khu.
     */
    internal fun computeSectionLabelScale(
        scale: Float,
        maxSectionLabelWidthPx: Float,
        maxSectionLabelHeightPx: Float,
    ): Float {
        val availHeightPx = SECTION_LABEL_MAX_WORLD_HEIGHT * scale
        val availWidthPx = HallLayoutEngine.SEAT_AREA_WIDTH * scale * 0.94f
        val byHeight = availHeightPx / maxSectionLabelHeightPx.coerceAtLeast(1f)
        val byWidth = availWidthPx / maxSectionLabelWidthPx.coerceAtLeast(1f)
        return minOf(1f, byHeight, byWidth).coerceAtLeast(0.05f)
    }

    /**
     * Vẽ toàn bộ văn bản nhãn (màn chiếu, phân khu, chữ cái hàng A–O) theo tọa độ màn hình.
     *
     * Tác dụng:
     * Ánh xạ các điểm neo bằng [ViewportState.worldToScreen] rồi vẽ từ [TextLayoutResult] đã đo sẵn
     * với hệ số thu độc lập cho từng nhóm nhãn ([computeScreenLabelScale], [computeSectionLabelScale],
     * [computeRowLabelScale]) để tuyệt đối không chồng chéo kể cả khi xoay ngang với `fontScale = 2.0`.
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
        colors: TixBoxColorPalette,
    ) {
        var maxRowW = 1f
        var maxRowH = 1f
        for (layout in resources.rowLabels.values) {
            if (layout.size.width > maxRowW) maxRowW = layout.size.width.toFloat()
            if (layout.size.height > maxRowH) maxRowH = layout.size.height.toFloat()
        }
        val rowScale = computeRowLabelScale(
            scale = viewport.scale,
            maxRowLabelWidthPx = maxRowW,
            maxRowLabelHeightPx = maxRowH,
        )

        val screenScale = computeScreenLabelScale(
            scale = viewport.scale,
            screenWorldWidth = geometry.screen.rightX - geometry.screen.leftX,
            screenLabelWidthPx = resources.screenLabel.size.width.toFloat(),
            screenLabelHeightPx = resources.screenLabel.size.height.toFloat(),
        )

        var maxSectionW = 1f
        var maxSectionH = 1f
        for (layout in resources.sectionLabels.values) {
            if (layout.size.width > maxSectionW) maxSectionW = layout.size.width.toFloat()
            if (layout.size.height > maxSectionH) maxSectionH = layout.size.height.toFloat()
        }
        val sectionScale = computeSectionLabelScale(
            scale = viewport.scale,
            maxSectionLabelWidthPx = maxSectionW,
            maxSectionLabelHeightPx = maxSectionH,
        )

        val screenLabelCenter = viewport.worldToScreen(
            Offset(geometry.screen.centerX, geometry.screen.labelY),
        )
        drawCenteredText(
            layoutResult = resources.screenLabel,
            center = screenLabelCenter,
            color = colors.secondaryInk,
            scale = screenScale,
        )

        val sectionAnchors = geometry.sectionAnchors
        for (index in sectionAnchors.indices) {
            val anchor = sectionAnchors[index]
            val sectionText = resources.sectionLabels.getValue(anchor.section)
            val center = viewport.worldToScreen(Offset(anchor.centerX, anchor.labelY))
            drawCenteredText(
                layoutResult = sectionText,
                center = center,
                color = colors.ink,
                scale = sectionScale,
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
                color = colors.secondaryInk,
                scale = rowScale,
            )
            drawCenteredText(
                layoutResult = rowText,
                center = rightCenter,
                color = colors.secondaryInk,
                scale = rowScale,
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
     * @param colors Bảng màu [TixBoxColorPalette] hiện hành.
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
        colors: TixBoxColorPalette,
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
            val seatAlpha = if (uiState.isSeatDimmed(seat)) DIMMED_SEAT_ALPHA else 1f
            drawCenteredText(
                layoutResult = numberLayout,
                center = center,
                color = colors.ink.copy(alpha = seatAlpha),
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
