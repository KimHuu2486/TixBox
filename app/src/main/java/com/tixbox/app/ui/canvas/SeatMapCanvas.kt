package com.tixbox.app.ui.canvas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tixbox.app.R
import com.tixbox.app.domain.model.SeatSection
import com.tixbox.app.geometry.HallGeometry
import com.tixbox.app.geometry.SeatHitTester
import com.tixbox.app.geometry.ViewportBounds
import com.tixbox.app.ui.canvas.SeatMapRenderer.renderHall
import com.tixbox.app.ui.format.SeatLabels
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.theme.TixBoxTheme

/** Thẻ kiểm thử cố định cho thành phần Canvas chính của sơ đồ phòng chiếu. */
const val SEAT_MAP_CANVAS_TEST_TAG = "seat_map_canvas"

/**
 * Bộ giữ kích thước thực tế gần nhất của Canvas không gây recomposition khi cập nhật.
 *
 * Tác dụng:
 * Cho phép đồng bộ lại [ViewportBounds] khi `geometry` hoặc `bottomInsetPx` thay đổi
 * mà không tạo thêm trạng thái kích hoạt recomposition không cần thiết.
 *
 * Đầu vào:
 * @property value Kích thước pixel gần nhất nhận từ `onSizeChanged`.
 *
 * Đầu ra:
 * Lưu trữ kích thước [IntSize] hiện hành của Canvas.
 */
private class CanvasSizeHolder(
    var value: IntSize = IntSize.Zero,
)

/**
 * Bộ giữ thông tin ghế đang chạy hiệu ứng nảy khi vừa được chọn.
 *
 * Tác dụng:
 * Lưu mã ghế và tập ghế đã chọn ở lần cập nhật trước mà không gây recomposition; tiến độ hiệu ứng
 * nằm ở [Animatable] riêng và chỉ được đọc trong pha vẽ.
 *
 * Đầu vào:
 * @property seatId Mã ghế vừa được thêm vào danh sách chọn, hoặc `null` nếu chưa có.
 * @property previousSelectedIds Tập mã ghế đã chọn ở lần cập nhật gần nhất.
 *
 * Đầu ra:
 * Cho phép xác định ghế mới được chọn bằng cách so sánh với [previousSelectedIds].
 */
private class SelectionPopHolder(
    var seatId: String? = null,
    var previousSelectedIds: Set<String> = emptySet(),
)

/** Thời lượng hiệu ứng ghế hiện dần theo hàng khi mở màn hình lần đầu (mili giây). */
private const val INTRO_DURATION_MS = 900

/** Thời lượng hiệu ứng nảy của ghế vừa được chọn (mili giây). */
private const val SELECTION_POP_DURATION_MS = 260

/**
 * Thành phần Compose `Canvas` duy nhất hiển thị toàn bộ 192 ghế cùng tương tác Pan, Pinch-to-Zoom và Hit-Testing.
 *
 * Tác dụng:
 * Lưu đệm [SeatMapResources] ngoài vòng vẽ, cập nhật [ViewportBounds] cho [controller] chỉ khi
 * kích thước khung nhìn thực sự đổi, gắn bộ nhận dạng cử chỉ hợp nhất [detectSeatMapGestures]
 * tách bạch nhánh Pan/Pinch (chỉ cập nhật camera) với nhánh Tap (chỉ đổi tọa độ và gọi [SeatHitTester]
 * khi tap hợp lệ). Thuộc tính `controller.viewport` chỉ được đọc trong pha vẽ và callback chạm
 * để không gây recomposition trong suốt quá trình kéo/phóng.
 *
 * Đầu vào:
 * @param uiState Trạng thái hiện tại chứa danh sách 192 ghế và nguồn phản hồi chạm [SeatMapUiState.tapFeedback].
 * @param geometry Hình học tọa độ thế giới đã tính sẵn bởi [com.tixbox.app.geometry.HallLayoutEngine].
 * @param controller [ViewportController] quản lý góc nhìn camera của sơ đồ.
 * @param onSeatTapped Callback nhận mã ghế trúng chạm (hoặc `null` nếu chạm lối đi/vùng trống trong phần Canvas nhìn thấy).
 * @param modifier [Modifier] bố cục từ màn hình cha.
 * @param bottomInsetPx Chiều cao vùng che ở cạnh dưới của Bottom Sheet thu gọn (pixel), tính một lần duy nhất cho [ViewportBounds].
 * @param visibleHeightProvider Hàm cung cấp chiều cao vùng Canvas thực tế phía trên mép trên của Bottom Sheet (pixel); chỉ đọc trong pha vẽ và callback tap để không gây recomposition khi trượt sheet.
 * @param onInteractionStart Callback gọi ngay tại thời điểm `down` hợp lệ trên Canvas (trước khi `up`) để hủy cả animation camera lẫn yêu cầu định vị đang chờ thu gọn sheet.
 *
 * Đầu ra:
 * Hiển thị một bề mặt vẽ `Canvas` duy nhất có hỗ trợ kéo, phóng thu quanh tâm hai ngón và chạm chọn ghế chính xác.
 */
@Composable
fun SeatMapCanvas(
    uiState: SeatMapUiState,
    geometry: HallGeometry,
    controller: ViewportController,
    onSeatTapped: (String?) -> Unit,
    modifier: Modifier = Modifier,
    bottomInsetPx: Float = 0f,
    visibleHeightProvider: () -> Float = { Float.POSITIVE_INFINITY },
    onInteractionStart: () -> Unit = {},
) {
    val currentOnSeatTapped by rememberUpdatedState(onSeatTapped)
    val currentVisibleHeightProvider by rememberUpdatedState(visibleHeightProvider)
    val currentOnInteractionStart by rememberUpdatedState(onInteractionStart)
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val screenLabelText = stringResource(id = R.string.screen_label)
    val standardSectionName = stringResource(id = SeatLabels.sectionLabelRes(SeatSection.STANDARD_ZONE))
    val vipSectionName = stringResource(id = SeatLabels.sectionLabelRes(SeatSection.VIP_ZONE))
    val coupleSectionName = stringResource(id = SeatLabels.sectionLabelRes(SeatSection.COUPLE_ZONE))
    val canvasDescription = stringResource(
        id = R.string.seat_map_canvas_description,
        uiState.totalSeatCount,
    )

    val sectionNames = remember(standardSectionName, vipSectionName, coupleSectionName) {
        mapOf(
            SeatSection.STANDARD_ZONE to standardSectionName,
            SeatSection.VIP_ZONE to vipSectionName,
            SeatSection.COUPLE_ZONE to coupleSectionName,
        )
    }

    // Đưa fontScale vào khóa remember để đo lại số ghế và nhãn khi người dùng đổi cỡ chữ hệ thống.
    val resources = remember(
        geometry,
        textMeasurer,
        density.fontScale,
        screenLabelText,
        sectionNames,
    ) {
        SeatMapResources.create(
            geometry = geometry,
            textMeasurer = textMeasurer,
            screenLabelText = screenLabelText,
            sectionNames = sectionNames,
        )
    }

    // Hiệu ứng vào cảnh chỉ chạy một lần: trạng thái "đã chạy" được lưu để xoay màn hình không phát lại.
    var introPlayed by rememberSaveable { mutableStateOf(false) }
    val introProgress = remember { Animatable(if (introPlayed) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!introPlayed) {
            introProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = INTRO_DURATION_MS, easing = LinearOutSlowInEasing),
            )
            introPlayed = true
        }
    }

    // Ghế vừa được thêm vào danh sách chọn nảy nhẹ một lần; lần đầu hoặc khi khôi phục trạng thái thì không nảy.
    val popHolder = remember { SelectionPopHolder(previousSelectedIds = uiState.selectedSeatIds.toSet()) }
    val popProgress = remember { Animatable(1f) }
    LaunchedEffect(uiState.selectedSeatIds) {
        val currentIds = uiState.selectedSeatIds
        val addedSeatId = currentIds.lastOrNull { it !in popHolder.previousSelectedIds }
        popHolder.previousSelectedIds = currentIds.toSet()
        if (addedSeatId != null) {
            popHolder.seatId = addedSeatId
            popProgress.snapTo(0f)
            popProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = SELECTION_POP_DURATION_MS),
            )
        }
    }

    val viewportPaddingPx = with(density) { 8.dp.toPx() }
    val minSeatNumberWidthPx = with(density) { 24.dp.toPx() }
    val colors = TixBoxTheme.colors
    val sizeHolder = remember { CanvasSizeHolder() }

    SideEffect {
        val currentSize = sizeHolder.value
        if (currentSize.width > 0 && currentSize.height > 0) {
            buildViewportBounds(
                canvasSize = currentSize,
                worldBounds = geometry.worldBounds,
                paddingPx = viewportPaddingPx,
                bottomInsetPx = bottomInsetPx,
            )?.let(controller::updateBounds)
        }
    }

    Canvas(
        modifier = modifier
            .testTag(SEAT_MAP_CANVAS_TEST_TAG)
            .clipToBounds()
            .onSizeChanged { newSize ->
                sizeHolder.value = newSize
                buildViewportBounds(
                    canvasSize = newSize,
                    worldBounds = geometry.worldBounds,
                    paddingPx = viewportPaddingPx,
                    bottomInsetPx = bottomInsetPx,
                )?.let(controller::updateBounds)
            }
            .semantics { contentDescription = canvasDescription }
            .pointerInput(geometry, controller) {
                detectSeatMapGestures(
                    onInteractionStart = {
                        controller.cancelAnimation()
                        currentOnInteractionStart()
                    },
                    onTransform = { previousCentroid, panDelta, zoomFactor ->
                        controller.applyTransform(
                            previousCentroid = previousCentroid,
                            panDelta = panDelta,
                            zoomFactor = zoomFactor,
                        )
                    },
                    onTap = { tapPosition ->
                        if (controller.bounds == null || size.width <= 0 || size.height <= 0) {
                            return@detectSeatMapGestures
                        }
                        val effectiveVisibleHeight = currentVisibleHeightProvider()
                            .coerceIn(0f, size.height.toFloat())
                        val insideVisibleCanvas = effectiveVisibleHeight > 0f &&
                            tapPosition.x in 0f..size.width.toFloat() &&
                            tapPosition.y in 0f..effectiveVisibleHeight
                        if (!insideVisibleCanvas) {
                            // Tap ngoài vùng Canvas còn nhìn thấy giữ nguyên tapFeedback và danh sách chọn.
                            return@detectSeatMapGestures
                        }
                        val currentViewport = controller.viewport
                        val visibleWorld = currentViewport.visibleWorldRect(
                            canvasWidth = size.width.toFloat(),
                            canvasHeight = effectiveVisibleHeight,
                        )
                        val worldPoint = currentViewport.screenToWorld(tapPosition)
                        val hitSeat = SeatHitTester.findSeat(
                            seatGeometries = geometry.seatGeometries,
                            worldPoint = worldPoint,
                            visibleWorld = visibleWorld,
                        )
                        currentOnSeatTapped(hitSeat?.seat?.id)
                    },
                )
            },
    ) {
        if (controller.bounds == null) return@Canvas
        val effectiveVisibleHeight = currentVisibleHeightProvider().coerceIn(0f, size.height)
        renderHall(
            geometry = geometry,
            uiState = uiState,
            resources = resources,
            viewport = controller.viewport,
            minSeatNumberWidthPx = minSeatNumberWidthPx,
            visibleCanvasHeightPx = effectiveVisibleHeight,
            focusPulseProgress = controller.focusPulse.value,
            introProgress = introProgress.value,
            popSeatId = popHolder.seatId,
            popProgress = popProgress.value,
            colors = colors,
        )
    }
}

/**
 * Xây dựng [ViewportBounds] từ kích thước pixel hiện tại của Canvas và các phần lề.
 *
 * Tác dụng:
 * Trừ lề ngoài [paddingPx] bốn phía và phần che đáy [bottomInsetPx] để xác định vùng nhìn
 * hợp lệ `viewportRect` của sơ đồ. Trả về `null` nếu kích thước chưa hợp lệ.
 *
 * Đầu vào:
 * @param canvasSize Kích thước đo được của bề mặt Canvas (pixel).
 * @param worldBounds Khung thế giới của phòng chiếu.
 * @param paddingPx Lề an toàn bốn phía quanh sơ đồ (pixel).
 * @param bottomInsetPx Phần chiều cao đáy bị che bởi thành phần khác (pixel).
 *
 * Đầu ra:
 * @return Thể hiện [ViewportBounds] hợp lệ hoặc `null` nếu chiều rộng/cao hữu ích không dương.
 */
private fun buildViewportBounds(
    canvasSize: IntSize,
    worldBounds: Rect,
    paddingPx: Float,
    bottomInsetPx: Float,
): ViewportBounds? {
    if (canvasSize.width <= 0 || canvasSize.height <= 0) return null
    val left = paddingPx
    val top = paddingPx
    val right = (canvasSize.width.toFloat() - paddingPx).coerceAtLeast(left + 1f)
    val bottom = (canvasSize.height.toFloat() - bottomInsetPx - paddingPx).coerceAtLeast(top + 1f)
    return ViewportBounds(
        worldBounds = worldBounds,
        viewportRect = Rect(left = left, top = top, right = right, bottom = bottom),
    )
}
