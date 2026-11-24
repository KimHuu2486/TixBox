package com.tixbox.app.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.tixbox.app.R
import com.tixbox.app.domain.model.ShowtimeInfo
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.ui.canvas.SeatMapCanvas
import com.tixbox.app.ui.canvas.ViewportController
import com.tixbox.app.ui.canvas.rememberViewportController
import com.tixbox.app.ui.components.SHEET_DRAG_HANDLE_HEIGHT
import com.tixbox.app.ui.components.SelectionBottomSheetContent
import com.tixbox.app.ui.components.SheetDragHandle
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.theme.TixBoxColors
import com.tixbox.app.ui.viewmodel.SeatMapViewModel
import kotlinx.coroutines.launch

/** Thẻ kiểm thử cố định cho dòng văn bản phản hồi mã ghế vừa chạm trên Bottom Sheet. */
const val TAP_FEEDBACK_TEST_TAG = "tap_feedback_text"

/**
 * Bộ giữ các tọa độ bố cục đo được của `BottomSheetScaffold` và `SeatMapCanvas` không gây recomposition.
 *
 * Tác dụng:
 * Cho phép tính chiều cao vùng Canvas thực sự còn nhìn thấy phía trên mép trên thực tế của Bottom Sheet
 * trực tiếp trong pha vẽ và pha hit-testing (`DrawScope` và `onTap`), giữ camera hoàn toàn ổn định
 * khi sheet trượt, mở rộng hoặc thu gọn.
 *
 * Đầu vào:
 * @property scaffoldTopInRoot Tung độ cạnh trên của `BottomSheetScaffold` trong hệ tọa độ cửa sổ gốc (px).
 * @property canvasTopInRoot Tung độ cạnh trên của `SeatMapCanvas` trong hệ tọa độ cửa sổ gốc (px).
 * @property canvasHeightPx Tổng chiều cao đo được của bề mặt `SeatMapCanvas` (px).
 *
 * Đầu ra:
 * Lưu trữ tọa độ bố cục thực tế để quy đổi `sheetState.requireOffset()` về hệ tọa độ cục bộ của Canvas.
 */
private class SheetCanvasLayoutMetrics(
    var scaffoldTopInRoot: Float = 0f,
    var canvasTopInRoot: Float = 0f,
    var canvasHeightPx: Float = 0f,
)

/**
 * Bộ đếm thế hệ nhẹ để hủy tức thì mọi yêu cầu định vị ghế đang chờ Bottom Sheet thu gọn (`partialExpand`).
 *
 * Tác dụng:
 * Bảo đảm nếu người dùng chạm `down` lên Canvas (hoặc thực hiện thao tác khác) trong khi yêu cầu
 * `locateSeat` cũ vẫn đang chờ `partialExpand()`, yêu cầu cũ bị vô hiệu hóa ngay và không bao giờ
 * gọi `focusOn()` sau thao tác mới.
 *
 * Đầu vào:
 * @property generation Chỉ số thế hệ hiện hành tăng dần mỗi khi có yêu cầu mới hoặc lệnh hủy.
 *
 * Đầu ra:
 * Cung cấp hàm [startNext] tạo mã phiên mới và [invalidate] vô hiệu hóa mọi yêu cầu định vị đang chờ.
 */
private class PendingLocateToken(
    var generation: Int = 0,
) {
    /**
     * Khởi tạo một mã phiên định vị mới và tự động vô hiệu hóa mọi yêu cầu cũ hơn.
     *
     * Tác dụng:
     * Tăng bộ đếm thế hệ và trả về mã khớp riêng cho coroutine định vị hiện tại.
     *
     * Đầu vào:
     * Không nhận tham số.
     *
     * Đầu ra:
     * @return Mã thế hệ mới vừa cấp phát.
     */
    fun startNext(): Int = ++generation

    /**
     * Vô hiệu hóa ngay mọi yêu cầu định vị đang chờ `partialExpand()`.
     *
     * Tác dụng:
     * Ngăn coroutine định vị cũ gọi `ViewportController.focusOn()` sau khi người dùng đã chạm Canvas
     * hoặc thực hiện thao tác khác.
     *
     * Đầu vào:
     * Không nhận tham số.
     *
     * Đầu ra:
     * Tăng [generation] để làm mất hiệu lực các mã phiên cũ.
     */
    fun invalidate() {
        generation++
    }
}

/**
 * Màn hình chính hiển thị sơ đồ phòng chiếu TixBox kèm luồng chọn ghế và Material 3 Bottom Sheet.
 *
 * Tác dụng:
 * Khởi tạo trạng thái [BottomSheetScaffoldState] mặc định ở trạng thái thu gọn và ủy quyền
 * sang phiên bản đầy đủ của [SeatMapScreen] mà không để lộ API thử nghiệm Material 3 ra ngoài Activity.
 *
 * Đầu vào:
 * @param viewModel [SeatMapViewModel] dùng chung giữa Canvas và Bottom Sheet.
 * @param modifier [Modifier] áp dụng cho khung gốc của màn hình.
 * @param viewportController Bộ điều khiển camera của sơ đồ (cho phép truyền từ test để kiểm chứng).
 *
 * Đầu ra:
 * Kết xuất màn hình chọn ghế TixBox hoàn chỉnh theo thiết kế Clean Ticket bằng tiếng Việt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeatMapScreen(
    viewModel: SeatMapViewModel,
    modifier: Modifier = Modifier,
    viewportController: ViewportController = rememberViewportController(),
) {
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded,
            skipHiddenState = true,
        ),
    )
    SeatMapScreen(
        viewModel = viewModel,
        scaffoldState = scaffoldState,
        modifier = modifier,
        viewportController = viewportController,
    )
}

/**
 * Phiên bản nội bộ của [SeatMapScreen] cho phép truyền trực tiếp [BottomSheetScaffoldState] trong kiểm thử.
 *
 * Tác dụng:
 * Kết nối [SeatMapViewModel] (nguồn dữ liệu duy nhất hỗ trợ `SavedStateHandle`) với [SeatMapCanvas]
 * và [SelectionBottomSheetContent] bên trong [BottomSheetScaffold]. Phần che của Bottom Sheet thu gọn
 * chỉ được tính đúng một lần qua `bottomInsetPx` (nội dung `BottomSheetScaffold` bỏ qua `innerPadding` đáy),
 * còn phần che động khi sheet đang trượt hoặc mở rộng được quy đổi chính xác về tọa độ Canvas qua
 * `visibleHeightProvider` cho cả lớp vẽ lẫn hit-testing mà không làm reset góc nhìn camera.
 *
 * Đầu vào:
 * @param viewModel [SeatMapViewModel] dùng chung giữa Canvas và Bottom Sheet.
 * @param scaffoldState Trạng thái Material 3 [BottomSheetScaffoldState] lưu trạng thái thu gọn/mở rộng.
 * @param modifier [Modifier] áp dụng cho khung gốc của màn hình.
 * @param viewportController Bộ điều khiển camera của sơ đồ.
 *
 * Đầu ra:
 * Kết xuất màn hình chọn ghế TixBox hoàn chỉnh theo thiết kế Clean Ticket bằng tiếng Việt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeatMapScreen(
    viewModel: SeatMapViewModel,
    scaffoldState: BottomSheetScaffoldState,
    modifier: Modifier = Modifier,
    viewportController: ViewportController = rememberViewportController(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val geometry = remember(uiState.seats) {
        HallLayoutEngine.buildGeometry(uiState.seats)
    }
    val density = LocalDensity.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layoutMetrics = remember { SheetCanvasLayoutMetrics() }
    val pendingLocateToken = remember { PendingLocateToken() }

    val navBarBottomDp = with(density) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val peekContentHeight = with(density) {
        val titleLine = max(40.dp, 26.sp.toDp())
        val feedbackLine = max(20.dp, 18.sp.toDp())
        titleLine + feedbackLine + 16.dp
    }
    val collapsedSheetHeight = SHEET_DRAG_HANDLE_HEIGHT + peekContentHeight + navBarBottomDp
    val collapsedSheetHeightPx = with(density) { collapsedSheetHeight.toPx() }
    val isSheetExpanded = scaffoldState.bottomSheetState.targetValue == SheetValue.Expanded ||
        scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(TixBoxColors.CleanWhite),
    ) {
        val maxSheetContentHeight = max(
            peekContentHeight + 80.dp,
            maxHeight * 0.56f - SHEET_DRAG_HANDLE_HEIGHT,
        )

        BottomSheetScaffold(
            scaffoldState = scaffoldState,
            sheetPeekHeight = collapsedSheetHeight,
            sheetContainerColor = TixBoxColors.CleanWhite,
            sheetContentColor = TixBoxColors.CleanInk,
            sheetShadowElevation = 0.dp,
            sheetTonalElevation = 0.dp,
            sheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            sheetDragHandle = { SheetDragHandle() },
            containerColor = TixBoxColors.CleanWhite,
            snackbarHost = { hostState ->
                SnackbarHost(
                    hostState = hostState,
                    modifier = Modifier.padding(bottom = collapsedSheetHeight),
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates ->
                    layoutMetrics.scaffoldTopInRoot = coordinates.positionInRoot().y
                },
            sheetContent = {
                SelectionBottomSheetContent(
                    uiState = uiState,
                    isExpanded = isSheetExpanded,
                    peekContentHeight = peekContentHeight,
                    maxSheetContentHeight = maxSheetContentHeight,
                    onToggleExpand = {
                        pendingLocateToken.invalidate()
                        scope.launch {
                            if (scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded) {
                                scaffoldState.bottomSheetState.partialExpand()
                            } else {
                                scaffoldState.bottomSheetState.expand()
                            }
                        }
                    },
                    onLocateSeat = { seatId ->
                        val locateRequestToken = pendingLocateToken.startNext()
                        viewportController.cancelAnimation()
                        viewModel.inspectSeat(seatId)
                        scope.launch {
                            scaffoldState.bottomSheetState.partialExpand()
                            if (pendingLocateToken.generation == locateRequestToken) {
                                geometry.seatById[seatId]?.rect?.let(viewportController::focusOn)
                            }
                        }
                    },
                    onRemoveSeat = viewModel::removeSelectedSeat,
                    onClearAll = viewModel::clearSelection,
                    onConfirmBooking = {
                        pendingLocateToken.invalidate()
                        val confirmation = viewModel.confirmBooking()
                        if (confirmation != null) {
                            val message = context.getString(
                                R.string.booking_confirmed_message,
                                confirmation.seatCount,
                                PriceFormatter.formatVnd(confirmation.totalPriceVnd),
                            )
                            scope.launch {
                                scaffoldState.bottomSheetState.partialExpand()
                                scaffoldState.snackbarHostState.currentSnackbarData?.dismiss()
                                scaffoldState.snackbarHostState.showSnackbar(message)
                            }
                        }
                    },
                )
            },
        ) { _ ->
            // Cố ý không áp dụng innerPadding đáy của BottomSheetScaffold để phần che sheet thu gọn
            // chỉ được khấu trừ đúng một lần qua bottomInsetPx của SeatMapCanvas.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TixBoxColors.CleanWhite)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ),
            ) {
                ScreeningHeader(
                    showtime = uiState.showtime,
                    totalSeatCount = uiState.totalSeatCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = TixBoxColors.CleanNeutral,
                )

                SeatMapCanvas(
                    uiState = uiState,
                    geometry = geometry,
                    controller = viewportController,
                    onSeatTapped = viewModel::onCanvasTapped,
                    bottomInsetPx = collapsedSheetHeightPx,
                    visibleHeightProvider = {
                        val offsetInScaffold = runCatching {
                            scaffoldState.bottomSheetState.requireOffset()
                        }.getOrNull()
                        val canvasHeight = layoutMetrics.canvasHeightPx
                        if (offsetInScaffold != null && offsetInScaffold.isFinite() && canvasHeight > 0f) {
                            val sheetTopInRoot = layoutMetrics.scaffoldTopInRoot + offsetInScaffold
                            (sheetTopInRoot - layoutMetrics.canvasTopInRoot).coerceIn(0f, canvasHeight)
                        } else if (canvasHeight > 0f) {
                            (canvasHeight - collapsedSheetHeightPx).coerceAtLeast(0f)
                        } else {
                            Float.POSITIVE_INFINITY
                        }
                    },
                    onInteractionStart = pendingLocateToken::invalidate,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            layoutMetrics.canvasTopInRoot = coordinates.positionInRoot().y
                            layoutMetrics.canvasHeightPx = coordinates.size.height.toFloat()
                        },
                )
            }
        }
    }
}

/**
 * Phần tiêu đề suất chiếu tối giản phía trên sơ đồ phòng chiếu.
 *
 * Tác dụng:
 * Trình bày tên phim, nhãn tổng số ghế và thông tin rạp/phòng/suất chiếu gọn gàng,
 * ưu tiên khoảng trắng và độ tương phản chữ theo nguyên tắc Clean Ticket.
 *
 * Đầu vào:
 * @param showtime Thông tin phim, rạp, phòng chiếu và giờ chiếu.
 * @param totalSeatCount Tổng số đối tượng ghế trong phòng chiếu (192).
 * @param modifier [Modifier] định vị cho khối tiêu đề.
 *
 * Đầu ra:
 * Kết xuất khối tiêu đề suất chiếu bằng tiếng Việt.
 */
@Composable
private fun ScreeningHeader(
    showtime: ShowtimeInfo,
    totalSeatCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = showtime.movieTitle,
                style = MaterialTheme.typography.titleLarge,
                color = TixBoxColors.CleanInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = TixBoxColors.CleanWhite,
                border = BorderStroke(width = 1.dp, color = TixBoxColors.CleanNeutral),
            ) {
                Text(
                    text = stringResource(id = R.string.seat_count_badge, totalSeatCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = TixBoxColors.CleanInk,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${showtime.cinemaName} · ${showtime.hallName}",
            style = MaterialTheme.typography.bodySmall,
            color = TixBoxColors.SecondaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = showtime.showtimeText,
            style = MaterialTheme.typography.bodySmall,
            color = TixBoxColors.SecondaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
