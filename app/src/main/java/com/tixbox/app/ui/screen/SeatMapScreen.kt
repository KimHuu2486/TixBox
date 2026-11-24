package com.tixbox.app.ui.screen

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.tixbox.app.R
import com.tixbox.app.domain.model.ShowtimeInfo
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.ui.canvas.SeatMapCanvas
import com.tixbox.app.ui.canvas.ViewportController
import com.tixbox.app.ui.canvas.rememberViewportController
import com.tixbox.app.ui.components.ActiveFilterBanner
import com.tixbox.app.ui.components.EmptyFilterCard
import com.tixbox.app.ui.components.EmptyFilterInlineBar
import com.tixbox.app.ui.components.FilterBar
import com.tixbox.app.ui.components.LegendPanel
import com.tixbox.app.ui.components.SHEET_DRAG_HANDLE_HEIGHT
import com.tixbox.app.ui.components.SelectionBottomSheetContent
import com.tixbox.app.ui.components.SheetDragHandle
import com.tixbox.app.ui.components.TixBoxIcons
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.theme.TixBoxColors
import com.tixbox.app.ui.viewmodel.SeatMapViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Thẻ kiểm thử cố định cho dòng văn bản phản hồi mã ghế vừa chạm trên Bottom Sheet. */
const val TAP_FEEDBACK_TEST_TAG = "tap_feedback_text"

/** Thẻ kiểm thử cho nút đóng/mở bảng chú thích sơ đồ. */
const val LEGEND_TOGGLE_BUTTON_TEST_TAG = "legend_toggle_button"

/** Thẻ kiểm thử cho nút đặt lại góc nhìn toàn phòng chiếu. */
const val RESET_VIEW_BUTTON_TEST_TAG = "reset_view_button"

/**
 * Bộ giữ các tọa độ bố cục đo được của `BottomSheetScaffold` và `SeatMapCanvas` không gây recomposition.
 *
 * Tác dụng:
 * Cho phép tính chiều cao vùng Canvas thực sự còn nhìn thấy phía trên mép trên thực tế của Bottom Sheet
 * trực tiếp trong pha vẽ, pha bố cục lớp phủ và pha hit-testing (`DrawScope`, `Layout` và `onTap`),
 * giữ camera hoàn toàn ổn định khi sheet trượt, mở rộng hoặc thu gọn.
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
 * Bảo đảm nếu người dùng chạm `down` lên Canvas (hoặc kích hoạt Reset View / thao tác khác)
 * trong khi yêu cầu `locateSeat` cũ vẫn đang chờ `partialExpand()`, yêu cầu cũ bị vô hiệu hóa ngay
 * và không bao giờ gọi `focusOn()` sau thao tác mới, trong khi vẫn giữ trạng thái trượt sheet gọn gàng.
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
 * Màn hình chính hiển thị sơ đồ phòng chiếu TixBox đầy đủ bộ lọc, chú thích, đặt lại góc nhìn,
 * Bottom Sheet đồng bộ hai chiều và bố cục thích ứng dọc/ngang.
 *
 * Tác dụng:
 * Khởi tạo trạng thái [BottomSheetScaffoldState] mặc định ở trạng thái thu gọn và ủy quyền
 * sang phiên bản đầy đủ của [SeatMapScreen] mà không để lộ API thử nghiệm Material 3 ra ngoài Activity.
 *
 * Đầu vào:
 * @param viewModel [SeatMapViewModel] dùng chung giữa Canvas, bộ lọc và Bottom Sheet.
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
 * Kết nối [SeatMapViewModel] (`SavedStateHandle`) với [FilterBar], [SeatMapCanvas], [LegendPanel],
 * nút đặt lại góc nhìn và [SelectionBottomSheetContent] bên trong [BottomSheetScaffold].
 * Tự thích ứng bố cục gọn khi xoay ngang (`ORIENTATION_LANDSCAPE`) và luôn đặt thẻ thông báo
 * không có kết quả lọc bên trong vùng Canvas nhìn thấy phía trên mép trên thực tế của Bottom Sheet.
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
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val density = LocalDensity.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layoutMetrics = remember { SheetCanvasLayoutMetrics() }
    val pendingLocateToken = remember { PendingLocateToken() }
    var measuredCanvasHeightPx by remember { mutableFloatStateOf(0f) }
    var legendVisible by rememberSaveable { mutableStateOf(false) }

    val navBarBottomDp = with(density) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val peekContentHeight = with(density) {
        if (isLandscape) {
            val titleLine = max(32.dp, 14.sp.toDp() + 6.dp)
            val feedbackLine = max(16.dp, 11.sp.toDp() + 2.dp)
            titleLine + feedbackLine + 6.dp
        } else {
            val titleLine = max(40.dp, 26.sp.toDp())
            val feedbackLine = max(20.dp, 18.sp.toDp())
            titleLine + feedbackLine + 16.dp
        }
    }
    val collapsedSheetHeight = SHEET_DRAG_HANDLE_HEIGHT + peekContentHeight + navBarBottomDp
    val collapsedSheetHeightPx = with(density) { collapsedSheetHeight.toPx() }
    val isSheetExpanded = scaffoldState.bottomSheetState.targetValue == SheetValue.Expanded ||
        scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded

    val visibleCanvasHeightProvider: () -> Float = {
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
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(TixBoxColors.CleanWhite),
    ) {
        val maxSheetFraction = if (isLandscape) 0.54f else 0.56f
        val minExpandedContentHeight = peekContentHeight + 64.dp
        val maxSheetByScreen = max(
            minExpandedContentHeight,
            maxHeight * maxSheetFraction - SHEET_DRAG_HANDLE_HEIGHT,
        )
        val minInteractiveCanvasDp = if (isLandscape) 80.dp else 140.dp
        val measuredCanvasHeightDp = with(density) { measuredCanvasHeightPx.toDp() }
        val maxSheetByCanvas = if (measuredCanvasHeightPx > 0f) {
            (measuredCanvasHeightDp - minInteractiveCanvasDp - SHEET_DRAG_HANDLE_HEIGHT)
                .coerceAtLeast(minExpandedContentHeight)
        } else {
            maxSheetByScreen
        }
        val maxSheetContentHeight = min(maxSheetByScreen, maxSheetByCanvas)

        val floatingEmptyCardMinHeight = with(density) {
            max(148.dp, 88.sp.toDp() + 68.dp)
        }
        val estimatedTopChromeHeight = with(density) {
            if (isLandscape) {
                48.dp + 30.sp.toDp() + 24.dp
            } else {
                88.dp + 44.sp.toDp() + 24.dp
            }
        }
        val estimatedCanvasAboveExpandedSheet = if (measuredCanvasHeightPx > 0f) {
            measuredCanvasHeightDp - (maxSheetContentHeight + SHEET_DRAG_HANDLE_HEIGHT)
        } else {
            maxHeight - estimatedTopChromeHeight - (maxSheetContentHeight + SHEET_DRAG_HANDLE_HEIGHT)
        }
        val useInlineEmptyFilter = estimatedCanvasAboveExpandedSheet < floatingEmptyCardMinHeight
        val isEmptyFilterActive = uiState.filter.isActive && uiState.matchingSeatCount == 0
        val canInlineBesideFilterChips = maxWidth >= 600.dp
        val filterBarSlotHeight = with(density) {
            val baseHeight = if (isLandscape) 48.dp else 52.dp
            max(baseHeight, 16.sp.toDp() + 20.dp)
        }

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
                    navBarBottomPadding = navBarBottomDp,
                    maxSheetContentHeight = maxSheetContentHeight,
                    compact = isLandscape,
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
            // Bỏ qua innerPadding đáy của BottomSheetScaffold để phần che sheet thu gọn
            // chỉ được khấu trừ đúng một lần qua bottomInsetPx của SeatMapCanvas.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TixBoxColors.CleanWhite)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ),
            ) {
                if (isLandscape) {
                    CompactLandscapeHeader(
                        showtime = uiState.showtime,
                        totalSeatCount = uiState.totalSeatCount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                } else {
                    ScreeningHeader(
                        showtime = uiState.showtime,
                        totalSeatCount = uiState.totalSeatCount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = TixBoxColors.CleanNeutral,
                )

                // Khe thanh lọc giữ chiều cao cố định theo cấu hình màn hình/fontScale, không phụ thuộc trạng thái 0 kết quả,
                // nhờ đó chiều cao SeatMapCanvas và góc nhìn đang phóng không bị dịch chuyển hay reset khi bật/xóa bộ lọc.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(filterBarSlotHeight)
                        .background(TixBoxColors.CleanWhite),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (useInlineEmptyFilter && isEmptyFilterActive && canInlineBesideFilterChips) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterBar(
                                filter = uiState.filter,
                                onToggleCategory = viewModel::toggleCategoryFilter,
                                onToggleAvailability = viewModel::toggleAvailabilityFilter,
                                compact = isLandscape,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(TixBoxColors.CleanNeutral),
                            )
                            EmptyFilterInlineBar(
                                onClearFilter = viewModel::clearFilter,
                                inlineBesideChips = true,
                                modifier = Modifier.fillMaxHeight(),
                            )
                        }
                    } else if (useInlineEmptyFilter && isEmptyFilterActive) {
                        EmptyFilterInlineBar(
                            onClearFilter = viewModel::clearFilter,
                            inlineBesideChips = false,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        FilterBar(
                            filter = uiState.filter,
                            onToggleCategory = viewModel::toggleCategoryFilter,
                            onToggleAvailability = viewModel::toggleAvailabilityFilter,
                            compact = isLandscape,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = TixBoxColors.CleanNeutral,
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            layoutMetrics.canvasTopInRoot = coordinates.positionInRoot().y
                            val newHeight = coordinates.size.height.toFloat()
                            layoutMetrics.canvasHeightPx = newHeight
                            if (abs(newHeight - measuredCanvasHeightPx) > 1f) {
                                measuredCanvasHeightPx = newHeight
                            }
                        },
                ) {
                    SeatMapCanvas(
                        uiState = uiState,
                        geometry = geometry,
                        controller = viewportController,
                        onSeatTapped = viewModel::onCanvasTapped,
                        bottomInsetPx = collapsedSheetHeightPx,
                        visibleHeightProvider = visibleCanvasHeightProvider,
                        onInteractionStart = pendingLocateToken::invalidate,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Các lớp phủ nổi (Legend, Reset View, EmptyFilterCard, dải lọc landscape)
                    // luôn nằm gọn trong vùng Canvas còn nhìn thấy phía trên mép trên thực tế của sheet.
                    VisibleCanvasOverlayBox(
                        visibleHeightProvider = visibleCanvasHeightProvider,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        CanvasFloatingControls(
                            legendVisible = legendVisible,
                            onToggleLegend = { legendVisible = !legendVisible },
                            onResetView = {
                                pendingLocateToken.invalidate()
                                viewportController.resetView()
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 12.dp),
                        )

                        if (legendVisible) {
                            LegendPanel(
                                onDismiss = { legendVisible = false },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 56.dp, end = 12.dp, bottom = 8.dp),
                            )
                        }

                        if (isEmptyFilterActive && !useInlineEmptyFilter) {
                            EmptyFilterCard(
                                filter = uiState.filter,
                                onClearFilter = viewModel::clearFilter,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        } else if (uiState.filter.isActive && uiState.matchingSeatCount > 0) {
                            ActiveFilterBanner(
                                filter = uiState.filter,
                                matchingCount = uiState.matchingSeatCount,
                                onClearFilter = viewModel::clearFilter,
                                floating = true,
                                compactWidth = isLandscape,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Khung bố cục giới hạn chiều cao các thành phần phủ nổi đúng bằng phần Canvas nhìn thấy phía trên Bottom Sheet.
 *
 * Tác dụng:
 * Đọc [visibleHeightProvider] trong pha bố cục (`Layout`) để cập nhật vị trí thẻ thông báo lọc rỗng,
 * bảng chú thích và dải lọc nổi đồng bộ tức thì theo mép trên thực tế của sheet mà không gây recomposition
 * hay làm thay đổi `ViewportBounds` của camera.
 *
 * Đầu vào:
 * @param visibleHeightProvider Hàm trả về chiều cao vùng Canvas còn nhìn thấy tính bằng pixel.
 * @param modifier [Modifier] định vị cho khung phủ.
 * @param content Nội dung lớp phủ đặt bên trong [BoxScope] có chiều cao giới hạn đúng bằng vùng nhìn thấy.
 *
 * Đầu ra:
 * Bố trí toàn bộ thành phần phủ nổi an toàn phía trên Bottom Sheet ở cả trạng thái thu gọn và mở rộng.
 */
@Composable
private fun VisibleCanvasOverlayBox(
    visibleHeightProvider: () -> Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier.fillMaxSize(),
                content = content,
            )
        },
    ) { measurables, constraints ->
        val rawVisible = visibleHeightProvider()
        val visibleHeightPx = if (rawVisible.isFinite()) {
            rawVisible.roundToInt().coerceIn(0, constraints.maxHeight)
        } else {
            constraints.maxHeight
        }
        val childConstraints = constraints.copy(
            minHeight = visibleHeightPx,
            maxHeight = visibleHeightPx,
        )
        val placeable = measurables.first().measure(childConstraints)
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeRelative(0, 0)
        }
    }
}

/**
 * Cặp nút nổi góc trên-phải trên bề mặt Canvas gồm mở/đóng bảng chú thích và đặt lại góc nhìn.
 *
 * Tác dụng:
 * Cung cấp truy cập một chạm tới [LegendPanel] và [ViewportController.resetView] mà không chiếm
 * chiều cao thanh tiêu đề hay che mất vùng ghế trung tâm.
 *
 * Đầu vào:
 * @param legendVisible `true` nếu bảng chú thích đang mở (đảo nền nút sang `#171717`).
 * @param onToggleLegend Callback bật/tắt bảng chú thích.
 * @param onResetView Callback chạy hoạt ảnh đặt lại góc nhìn camera (không xóa ghế chọn hay bộ lọc).
 * @param modifier [Modifier] định vị cho cụm nút nổi.
 *
 * Đầu ra:
 * Kết xuất hàng hai nút vuông bo góc gọn gàng theo thiết kế Clean Ticket.
 */
@Composable
private fun CanvasFloatingControls(
    legendVisible: Boolean,
    onToggleLegend: () -> Unit,
    onResetView: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (legendVisible) TixBoxColors.CleanInk else TixBoxColors.CleanWhite,
            border = BorderStroke(
                width = 1.dp,
                color = if (legendVisible) TixBoxColors.CleanInk else TixBoxColors.CleanNeutral,
            ),
        ) {
            IconButton(
                onClick = onToggleLegend,
                modifier = Modifier
                    .size(38.dp)
                    .testTag(LEGEND_TOGGLE_BUTTON_TEST_TAG),
            ) {
                Icon(
                    imageVector = TixBoxIcons.Info,
                    contentDescription = stringResource(id = R.string.legend_toggle_description),
                    tint = if (legendVisible) TixBoxColors.CleanWhite else TixBoxColors.CleanInk,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = TixBoxColors.CleanWhite,
            border = BorderStroke(width = 1.dp, color = TixBoxColors.CleanNeutral),
        ) {
            IconButton(
                onClick = onResetView,
                modifier = Modifier
                    .size(38.dp)
                    .testTag(RESET_VIEW_BUTTON_TEST_TAG),
            ) {
                Icon(
                    imageVector = TixBoxIcons.ResetView,
                    contentDescription = stringResource(id = R.string.reset_view_description),
                    tint = TixBoxColors.CleanInk,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

/**
 * Phần tiêu đề suất chiếu tối giản phía trên sơ đồ phòng chiếu ở chế độ màn hình dọc (portrait).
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

/**
 * Thanh tiêu đề một dòng thu gọn cho chế độ màn hình ngang (landscape) nhằm tối đa diện tích Canvas.
 *
 * Tác dụng:
 * Gộp tên phim, thông tin rạp/giờ chiếu và huy hiệu tổng số ghế vào đúng một hàng duy nhất,
 * giữ đầy đủ thông tin suất chiếu mà không lấy mất không gian dọc quý giá của sơ đồ 15 hàng ghế.
 *
 * Đầu vào:
 * @param showtime Thông tin phim, rạp, phòng chiếu và giờ chiếu.
 * @param totalSeatCount Tổng số đối tượng ghế trong phòng chiếu (192).
 * @param modifier [Modifier] định vị cho hàng tiêu đề.
 *
 * Đầu ra:
 * Kết xuất thanh tiêu đề một dòng gọn gàng bằng tiếng Việt.
 */
@Composable
private fun CompactLandscapeHeader(
    showtime: ShowtimeInfo,
    totalSeatCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = showtime.movieTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = TixBoxColors.CleanInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            text = "· ${showtime.cinemaName} · ${showtime.showtimeText}",
            style = MaterialTheme.typography.bodySmall,
            color = TixBoxColors.SecondaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = TixBoxColors.CleanWhite,
            border = BorderStroke(width = 1.dp, color = TixBoxColors.CleanNeutral),
        ) {
            Text(
                text = stringResource(id = R.string.seat_count_badge, totalSeatCount),
                style = MaterialTheme.typography.labelSmall,
                color = TixBoxColors.CleanInk,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}
