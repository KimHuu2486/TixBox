package com.tixbox.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.tixbox.app.R
import com.tixbox.app.domain.model.Seat
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.ui.canvas.SeatMapRenderer.drawSeatGraphic
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.format.SeatLabels
import com.tixbox.app.ui.screen.TAP_FEEDBACK_TEST_TAG
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.state.SeatTapFeedback
import com.tixbox.app.ui.theme.TixBoxTheme
import kotlin.math.roundToLong

/** Thẻ kiểm thử cho nút mở rộng/thu gọn Bottom Sheet. */
const val SHEET_TOGGLE_BUTTON_TEST_TAG = "sheet_toggle_button"

/** Thẻ kiểm thử cho dòng tóm tắt số ghế đang chọn trên Bottom Sheet thu gọn. */
const val SHEET_SELECTED_SUMMARY_TEST_TAG = "sheet_selected_summary"

/** Thẻ kiểm thử cho giá trị tổng tiền trên Bottom Sheet thu gọn. */
const val SHEET_TOTAL_PRICE_TEST_TAG = "sheet_total_price"

/** Thẻ kiểm thử cho nút bỏ chọn toàn bộ ghế. */
const val SHEET_CLEAR_ALL_BUTTON_TEST_TAG = "sheet_clear_all_button"

/** Thẻ kiểm thử cho nút xác nhận đặt vé giả lập. */
const val SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG = "sheet_confirm_booking_button"

/** Thẻ kiểm thử cho danh sách cuộn ghế đang chọn bên trong Bottom Sheet mở rộng. */
const val SHEET_SELECTED_LIST_TEST_TAG = "sheet_selected_list"

/** Thẻ kiểm thử cho dòng thông báo có ghế đang chọn nằm ngoài bộ lọc hiện tại. */
const val SHEET_HIDDEN_SELECTED_NOTICE_TEST_TAG = "sheet_hidden_selected_notice"

/**
 * Tạo thẻ kiểm thử cho huy hiệu `"Ngoài bộ lọc"` gắn trên dòng ghế chọn bị làm mờ.
 *
 * Tác dụng:
 * Hỗ trợ kiểm thử tích hợp xác nhận ghế đang chọn vẫn hiển thị rõ trong Bottom Sheet kèm nhãn ngoài bộ lọc.
 *
 * Đầu vào:
 * @param seatId Mã định danh ghế đang chọn.
 *
 * Đầu ra:
 * @return Chuỗi `testTag` duy nhất cho huy hiệu ngoài bộ lọc của ghế.
 */
fun outOfFilterBadgeTestTag(seatId: String): String = "out_of_filter_badge_$seatId"

/** Chiều cao cố định của thanh tay nắm kéo phía trên Bottom Sheet. */
internal val SHEET_DRAG_HANDLE_HEIGHT = 20.dp

/**
 * Tạo thẻ kiểm thử cho từng dòng ghế đang chọn trong Bottom Sheet mở rộng.
 *
 * Tác dụng:
 * Đồng bộ quy ước đặt thẻ kiểm thử giữa lớp UI và bộ kiểm thử tích hợp.
 *
 * Đầu vào:
 * @param seatId Mã định danh ghế (ví dụ `"E5"`, `"O7"`).
 *
 * Đầu ra:
 * @return Chuỗi `testTag` duy nhất cho hàng tương ứng của ghế.
 */
fun selectedSeatRowTestTag(seatId: String): String = "selected_seat_row_$seatId"

/**
 * Tạo thẻ kiểm thử cho nút định vị của từng ghế trong Bottom Sheet mở rộng.
 *
 * Tác dụng:
 * Cho phép kiểm thử tích hợp kích hoạt chính xác thao tác định vị ghế từ Bottom Sheet.
 *
 * Đầu vào:
 * @param seatId Mã định danh ghế.
 *
 * Đầu ra:
 * @return Chuỗi `testTag` duy nhất cho nút định vị ghế.
 */
fun locateSeatButtonTestTag(seatId: String): String = "locate_seat_$seatId"

/**
 * Tạo thẻ kiểm thử cho nút xóa bỏ chọn của từng ghế trong Bottom Sheet mở rộng.
 *
 * Tác dụng:
 * Cho phép kiểm thử tích hợp bấm đúng nút xóa ghế trên Bottom Sheet.
 *
 * Đầu vào:
 * @param seatId Mã định danh ghế.
 *
 * Đầu ra:
 * @return Chuỗi `testTag` duy nhất cho nút xóa ghế.
 */
fun removeSeatButtonTestTag(seatId: String): String = "remove_seat_$seatId"

/**
 * Thanh tay nắm kéo tối giản phía trên Bottom Sheet theo phong cách Clean Ticket.
 *
 * Tác dụng:
 * Hiển thị đường phân cách mảnh `#E5E7EB` phía trên cùng và thanh nắm tròn nhẹ ở giữa
 * với chiều cao cố định [SHEET_DRAG_HANDLE_HEIGHT] giúp tính toán phần che đáy chính xác.
 *
 * Đầu vào:
 * @param modifier [Modifier] định vị cho thanh tay nắm.
 *
 * Đầu ra:
 * Kết xuất thanh tay nắm trên nền trắng `#FFFFFF`.
 */
@Composable
fun SheetDragHandle(modifier: Modifier = Modifier) {
    val colors = TixBoxTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(SHEET_DRAG_HANDLE_HEIGHT)
            .background(colors.surfaceElevated),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = colors.neutral,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .background(
                        color = colors.neutral,
                        shape = RoundedCornerShape(2.dp),
                    ),
            )
        }
    }
}

/**
 * Nội dung Bottom Sheet chọn ghế đồng bộ hai chiều với [com.tixbox.app.ui.canvas.SeatMapCanvas].
 *
 * Tác dụng:
 * Phần trên (vùng thu gọn) luôn hiển thị số ghế đang chọn, danh sách mã rút gọn, tổng tiền tạm tính,
 * nút mở rộng/thu gọn và dòng phản hồi chạm cố định 1 dòng có mã ghế đặt đầu dòng. Phần mở rộng bên dưới
 * cung cấp danh sách cuộn `LazyColumn` các ghế đang chọn (hỗ trợ chạm định vị ghế và xóa tức thì),
 * cùng thanh hành động `Bỏ chọn hết` và `Đặt vé` màu nhấn `#D84315`.
 *
 * Đầu vào:
 * @param uiState Trạng thái UI hiện tại đọc trực tiếp từ [com.tixbox.app.ui.viewmodel.SeatMapViewModel].
 * @param isExpanded `true` khi Bottom Sheet đang ở trạng thái mở rộng, `false` khi thu gọn.
 * @param peekContentHeight Chiều cao vùng nội dung thu gọn phía dưới tay nắm kéo (đã cố định theo `fontScale`).
 * @param navBarBottomPadding Phần đệm cạnh dưới cho thanh điều hướng hệ thống để tránh nội dung mở rộng lộ phía sau thanh cử chỉ khi thu gọn.
 * @param maxSheetContentHeight Chiều cao tối đa cho phần nội dung mở rộng nhằm luôn chừa vùng Canvas phía trên.
 * @param onToggleExpand Callback chuyển đổi giữa trạng thái thu gọn và mở rộng của sheet.
 * @param onLocateSeat Callback định vị và làm nổi bật một ghế trên Canvas khi chạm vào mục ghế.
 * @param onRemoveSeat Callback bỏ chọn ngay lập tức một ghế từ danh sách.
 * @param onClearAll Callback bỏ chọn toàn bộ danh sách ghế đang chọn.
 * @param onConfirmBooking Callback xác nhận đặt vé giả lập cho các ghế đang chọn.
 * @param compact `true` khi hiển thị thu gọn mật độ cho chế độ màn hình ngang (landscape).
 * @param modifier [Modifier] định vị cho toàn bộ khung nội dung sheet.
 *
 * Đầu ra:
 * Kết xuất đầy đủ nội dung Bottom Sheet theo hệ màu 4 màu Clean Ticket.
 */
@Composable
fun SelectionBottomSheetContent(
    uiState: SeatMapUiState,
    isExpanded: Boolean,
    peekContentHeight: Dp,
    navBarBottomPadding: Dp,
    maxSheetContentHeight: Dp,
    onToggleExpand: () -> Unit,
    onLocateSeat: (String) -> Unit,
    onRemoveSeat: (String) -> Unit,
    onClearAll: () -> Unit,
    onConfirmBooking: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = TixBoxTheme.colors
    val density = LocalDensity.current
    val estimatedFooterHeight = with(density) {
        val summaryRowH = max(22.dp, 16.sp.toDp() + 6.dp)
        val buttonRowH = max(44.dp, 14.sp.toDp() + 24.dp)
        summaryRowH + buttonRowH + (if (compact) 26.dp else 38.dp)
    }
    val estimatedNoticeHeight = with(density) {
        if (uiState.hiddenSelectedCount > 0) max(28.dp, 11.sp.toDp() + 14.dp) else 0.dp
    }
    val remainingForStickyList =
        maxSheetContentHeight - peekContentHeight - navBarBottomPadding - estimatedFooterHeight - estimatedNoticeHeight
    val useUnifiedScroll = remainingForStickyList < 44.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxSheetContentHeight)
            .background(colors.surfaceElevated)
            .navigationBarsPadding(),
    ) {
        SelectionSheetPeekHeader(
            uiState = uiState,
            isExpanded = isExpanded,
            onToggleExpand = onToggleExpand,
            compact = compact,
            modifier = Modifier
                .fillMaxWidth()
                .height(peekContentHeight)
                .padding(horizontal = 16.dp),
        )

        if (!isExpanded && navBarBottomPadding > 0.dp) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(navBarBottomPadding)
                    .background(colors.surfaceElevated),
            )
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colors.neutral,
        )

        if (useUnifiedScroll) {
            // Chiều cao khả dụng hẹp (ví dụ ngang với cỡ chữ 200%): gộp thông báo, danh sách ghế
            // và thanh nút hành động vào cùng một LazyColumn cuộn mượt để mọi mục và nhãn nút đều đầy đủ.
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f, fill = false)
                    .testTag(SHEET_SELECTED_LIST_TEST_TAG),
                contentPadding = PaddingValues(bottom = 4.dp),
            ) {
                if (uiState.hiddenSelectedCount > 0) {
                    item(key = "sheet_hidden_notice") {
                        HiddenSelectedNoticeBanner(hiddenCount = uiState.hiddenSelectedCount)
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = colors.neutral,
                        )
                    }
                }
                if (uiState.selectedSeats.isEmpty()) {
                    item(key = "sheet_empty_message") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = stringResource(id = R.string.sheet_empty_list_message),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryInk,
                            )
                        }
                    }
                } else {
                    items(
                        items = uiState.selectedSeats,
                        key = Seat::id,
                    ) { seat ->
                        SelectedSeatRow(
                            seat = seat,
                            isOutOfFilter = uiState.isSeatDimmed(seat),
                            onLocate = { onLocateSeat(seat.id) },
                            onRemove = { onRemoveSeat(seat.id) },
                        )
                    }
                }
                item(key = "sheet_action_footer") {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = colors.neutral,
                    )
                    SelectionSheetActionFooter(
                        uiState = uiState,
                        onClearAll = onClearAll,
                        onConfirmBooking = onConfirmBooking,
                        compact = compact,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        } else {
            if (uiState.hiddenSelectedCount > 0) {
                HiddenSelectedNoticeBanner(hiddenCount = uiState.hiddenSelectedCount)
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.neutral,
                )
            }

            if (uiState.selectedSeats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 20.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = stringResource(id = R.string.sheet_empty_list_message),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryInk,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f, fill = false)
                        .testTag(SHEET_SELECTED_LIST_TEST_TAG),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(
                        items = uiState.selectedSeats,
                        key = Seat::id,
                    ) { seat ->
                        SelectedSeatRow(
                            seat = seat,
                            isOutOfFilter = uiState.isSeatDimmed(seat),
                            onLocate = { onLocateSeat(seat.id) },
                            onRemove = { onRemoveSeat(seat.id) },
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = colors.neutral,
            )

            SelectionSheetActionFooter(
                uiState = uiState,
                onClearAll = onClearAll,
                onConfirmBooking = onConfirmBooking,
                compact = compact,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 12.dp),
            )
        }
    }
}

/**
 * Dải thông báo số lượng ghế đang chọn hiện nằm ngoài bộ lọc trên Bottom Sheet.
 *
 * Tác dụng:
 * Dùng chung cho cả bố cục cố định lẫn bố cục cuộn hợp nhất của Bottom Sheet khi chiều cao hẹp.
 *
 * Đầu vào:
 * @param hiddenCount Số ghế đang chọn hiện bị làm mờ ngoài điều kiện lọc.
 *
 * Đầu ra:
 * Kết xuất một dòng nhắc trung tính trên nền nhạt theo theme hiện hành.
 */
@Composable
private fun HiddenSelectedNoticeBanner(hiddenCount: Int) {
    val colors = TixBoxTheme.colors
    Text(
        text = stringResource(
            id = R.string.sheet_hidden_selected_notice,
            hiddenCount,
        ),
        style = MaterialTheme.typography.labelSmall,
        color = colors.secondaryInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.neutral.copy(alpha = 0.45f))
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag(SHEET_HIDDEN_SELECTED_NOTICE_TEST_TAG),
    )
}

/**
 * Vùng tóm tắt thu gọn cố định chiều cao nằm ngay dưới tay nắm kéo của Bottom Sheet.
 *
 * Tác dụng:
 * Hiển thị tóm tắt số ghế + danh sách mã đang chọn, tổng tiền và nút mở rộng/thu gọn ở hàng 1,
 * cùng dòng phản hồi chạm cố định 1 dòng có mã ghế đặt đầu dòng ở hàng 2.
 *
 * Đầu vào:
 * @param uiState Trạng thái UI hiện tại cung cấp danh sách chọn, tổng tiền và `tapFeedback`.
 * @param isExpanded Trạng thái mở/thu hiện tại của sheet để đổi biểu tượng mũi tên.
 * @param onToggleExpand Callback khi bấm nút mở rộng/thu gọn.
 * @param compact `true` khi hiển thị thu gọn mật độ ở chế độ ngang.
 * @param modifier [Modifier] định vị khối tóm tắt.
 *
 * Đầu ra:
 * Kết xuất vùng tóm tắt thu gọn hai dòng gọn gàng bằng tiếng Việt.
 */
@Composable
private fun SelectionSheetPeekHeader(
    uiState: SeatMapUiState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = TixBoxTheme.colors
    val summaryText = if (uiState.selectedSeats.isEmpty()) {
        stringResource(id = R.string.sheet_no_selection_title)
    } else {
        stringResource(
            id = R.string.sheet_selected_summary,
            uiState.selectedSeats.size,
            uiState.selectedSeatIds.joinToString(separator = ", "),
        )
    }
    val totalPriceText = rememberAnimatedPriceText(totalPriceVnd = uiState.totalPriceVnd)
    val totalColor = if (uiState.totalPriceVnd > 0L) {
        colors.accent
    } else {
        colors.secondaryInk
    }
    val feedbackText = resolveTapFeedbackText(uiState = uiState)
    val feedbackColor = when (uiState.tapFeedback) {
        is SeatTapFeedback.SeatHit -> colors.ink
        SeatTapFeedback.None, SeatTapFeedback.EmptySpace -> colors.secondaryInk
    }
    val toggleSize = if (compact) 32.dp else 40.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = summaryText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .testTag(SHEET_SELECTED_SUMMARY_TEST_TAG),
            )
            Text(
                text = totalPriceText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = totalColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag(SHEET_TOTAL_PRICE_TEST_TAG),
            )
            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier
                    .size(toggleSize)
                    .testTag(SHEET_TOGGLE_BUTTON_TEST_TAG),
            ) {
                Icon(
                    imageVector = if (isExpanded) TixBoxIcons.ChevronDown else TixBoxIcons.ChevronUp,
                    contentDescription = stringResource(
                        id = if (isExpanded) {
                            R.string.sheet_collapse_description
                        } else {
                            R.string.sheet_expand_description
                        },
                    ),
                    tint = colors.ink,
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp),
                )
            }
        }

        Text(
            text = feedbackText,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = feedbackColor,
            minLines = 1,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TAP_FEEDBACK_TEST_TAG),
        )
    }
}

/** Thời lượng hiệu ứng đếm số của tổng tiền (mili giây). */
private const val PRICE_COUNT_DURATION_MS = 320

/**
 * Tạo chuỗi tổng tiền đếm số mượt từ giá trị cũ sang giá trị mới.
 *
 * Tác dụng:
 * Khi tổng tiền thay đổi do chọn hoặc bỏ ghế, chuỗi hiển thị chạy qua các giá trị trung gian làm tròn
 * đến nghìn đồng trong [PRICE_COUNT_DURATION_MS] mili giây; lần hiển thị đầu tiên không chạy hiệu ứng.
 *
 * Đầu vào:
 * @param totalPriceVnd Tổng tiền đích tính bằng đồng.
 *
 * Đầu ra:
 * @return Chuỗi tiền tệ đã định dạng của giá trị đang hiển thị (bằng giá trị đích khi hiệu ứng kết thúc).
 */
@Composable
private fun rememberAnimatedPriceText(totalPriceVnd: Long): String {
    val animatedPrice by animateFloatAsState(
        targetValue = totalPriceVnd.toFloat(),
        animationSpec = tween(durationMillis = PRICE_COUNT_DURATION_MS),
        label = "sheetTotalPrice",
    )
    val displayed = if (animatedPrice.roundToLong() == totalPriceVnd) {
        totalPriceVnd
    } else {
        (animatedPrice / 1000f).roundToLong() * 1000L
    }
    return PriceFormatter.formatVnd(displayed)
}

/**
 * Một hàng ghế đang chọn trong danh sách cuộn của Bottom Sheet mở rộng.
 *
 * Tác dụng:
 * Vẽ mẫu ghế thu nhỏ bằng đúng hàm [drawSeatGraphic] của lớp Canvas, hiển thị mã ghế, hạng ghế,
 * huy hiệu `"Ngoài bộ lọc"` (nếu ghế đang bị làm mờ bởi bộ lọc), đơn giá và hai nút thao tác:
 * định vị trên sơ đồ và xóa bỏ chọn ngay lập tức.
 *
 * Đầu vào:
 * @param seat Đối tượng ghế đang nằm trong danh sách chọn.
 * @param isOutOfFilter `true` nếu ghế đang bị làm mờ ngoài điều kiện lọc hiện hành.
 * @param onLocate Callback định vị và phóng tới ghế trên Canvas (kích hoạt khi chạm cả hàng hoặc nút tâm ngắm).
 * @param onRemove Callback xóa ghế khỏi danh sách chọn.
 *
 * Đầu ra:
 * Kết xuất một dòng ghế gọn gàng theo bảng màu theme hiện hành.
 */
@Composable
private fun SelectedSeatRow(
    seat: Seat,
    isOutOfFilter: Boolean,
    onLocate: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = TixBoxTheme.colors
    val categoryLabel = stringResource(id = SeatLabels.categoryLabelRes(seat.category))
    val titleText = stringResource(id = R.string.sheet_seat_title_single, seat.id)
    val subtitleText = if (seat.category == SeatCategory.COUPLE) {
        stringResource(id = R.string.sheet_couple_subtitle, categoryLabel)
    } else {
        categoryLabel
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onLocate)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            .testTag(selectedSeatRowTestTag(seat.id)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SeatSwatchCanvas(
            category = seat.category,
            availability = SeatAvailability.SELECTED,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isOutOfFilter) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = colors.surface,
                        border = BorderStroke(width = 1.dp, color = colors.neutral),
                        modifier = Modifier.testTag(outOfFilterBadgeTestTag(seat.id)),
                    ) {
                        Text(
                            text = stringResource(id = R.string.sheet_out_of_filter_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryInk,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = PriceFormatter.formatVnd(seat.priceVnd),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            maxLines = 1,
            softWrap = false,
        )
        IconButton(
            onClick = onLocate,
            modifier = Modifier
                .size(40.dp)
                .testTag(locateSeatButtonTestTag(seat.id)),
        ) {
            Icon(
                imageVector = TixBoxIcons.Locate,
                contentDescription = stringResource(id = R.string.sheet_locate_seat_description, seat.id),
                tint = colors.ink,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .size(40.dp)
                .testTag(removeSeatButtonTestTag(seat.id)),
        ) {
            Icon(
                imageVector = TixBoxIcons.Close,
                contentDescription = stringResource(id = R.string.sheet_remove_seat_description, seat.id),
                tint = colors.secondaryInk,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Thanh chân hành động cố định dưới cùng của Bottom Sheet mở rộng gồm tổng tiền, `Bỏ chọn hết` và `Đặt vé`.
 *
 * Tác dụng:
 * Cho phép người dùng xem tổng số ghế/chỗ ngồi, xóa nhanh toàn bộ lựa chọn hoặc xác nhận đặt vé giả lập.
 *
 * Đầu vào:
 * @param uiState Trạng thái cung cấp số ghế chọn, tổng sức chứa và tổng tiền.
 * @param onClearAll Callback bỏ chọn toàn bộ ghế.
 * @param onConfirmBooking Callback xác nhận đặt vé giả lập.
 * @param compact `true` để thu gọn khoảng cách dọc ở chế độ ngang.
 * @param modifier [Modifier] định vị khối chân hành động.
 *
 * Đầu ra:
 * Kết xuất dòng tổng tiền và cặp nút hành động tuân thủ bảng màu theme hiện hành.
 */
@Composable
private fun SelectionSheetActionFooter(
    uiState: SeatMapUiState,
    onClearAll: () -> Unit,
    onConfirmBooking: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = TixBoxTheme.colors
    val hasSelection = uiState.selectedSeats.isNotEmpty()
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (hasSelection) {
                    stringResource(
                        id = R.string.sheet_total_summary_caption,
                        uiState.selectedSeats.size,
                        uiState.totalViewerCapacity,
                    )
                } else {
                    stringResource(id = R.string.sheet_total_label)
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryInk,
            )
            Text(
                text = rememberAnimatedPriceText(totalPriceVnd = uiState.totalPriceVnd),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (hasSelection) colors.accent else colors.secondaryInk,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onClearAll,
                enabled = hasSelection,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = colors.neutral,
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.surfaceElevated,
                    contentColor = colors.ink,
                    disabledContainerColor = colors.surfaceElevated,
                    disabledContentColor = colors.secondaryInk,
                ),
                modifier = Modifier
                    .weight(1.15f)
                    .heightIn(min = 44.dp)
                    .testTag(SHEET_CLEAR_ALL_BUTTON_TEST_TAG),
            ) {
                Text(
                    text = stringResource(id = R.string.sheet_clear_all_button),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            Button(
                onClick = onConfirmBooking,
                enabled = hasSelection,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    disabledContainerColor = colors.neutral,
                    disabledContentColor = colors.secondaryInk,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag(SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG),
            ) {
                Text(
                    text = stringResource(id = R.string.sheet_confirm_booking_button),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * Ô mẫu hình học ghế thu nhỏ dùng trực tiếp hàm vẽ [drawSeatGraphic] của [com.tixbox.app.ui.canvas.SeatMapRenderer].
 *
 * Tác dụng:
 * Bảo đảm biểu tượng ghế trong Bottom Sheet và bảng chú giải giống hệt 100% về hình dáng, bo góc,
 * chi tiết tựa, ký hiệu trạng thái và bảng màu theo theme so với ghế được kết xuất trên Canvas chính.
 *
 * Đầu vào:
 * @param category Hạng ghế quyết định tỉ lệ khung và cấu trúc đệm tựa.
 * @param availability Trạng thái ghế quyết định màu nền, kiểu viền và ký hiệu bên trong.
 * @param modifier [Modifier] định vị cho ô mẫu.
 *
 * Đầu ra:
 * Kết xuất một Compose `Canvas` kích thước gọn vẽ đúng đối tượng ghế theo tỷ lệ thế giới.
 */
@Composable
fun SeatSwatchCanvas(
    category: SeatCategory,
    availability: SeatAvailability,
    modifier: Modifier = Modifier,
) {
    val colors = TixBoxTheme.colors
    val worldWidth = if (category == SeatCategory.COUPLE) {
        HallLayoutEngine.COUPLE_SEAT_WIDTH
    } else {
        HallLayoutEngine.SEAT_WIDTH
    }
    val worldHeight = HallLayoutEngine.SEAT_HEIGHT
    val canvasWidth = if (category == SeatCategory.COUPLE) 42.dp else 26.dp
    val canvasHeight = 24.dp

    Canvas(
        modifier = modifier.size(width = canvasWidth, height = canvasHeight),
    ) {
        val padding = 2f
        val availW = (size.width - padding * 2f).coerceAtLeast(1f)
        val availH = (size.height - padding * 2f).coerceAtLeast(1f)
        val scale = minOf(availW / worldWidth, availH / worldHeight)
        val dx = (size.width - worldWidth * scale) / 2f
        val dy = (size.height - worldHeight * scale) / 2f
        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            drawSeatGraphic(
                rect = Rect(left = 0f, top = 0f, right = worldWidth, bottom = worldHeight),
                category = category,
                availability = availability,
                colors = colors,
            )
        }
    }
}

/**
 * Tạo chuỗi phản hồi tiếng Việt thống nhất từ [SeatMapUiState.tapFeedback] đặt mã ghế ở ngay đầu dòng.
 *
 * Tác dụng:
 * Giữ nguyên quy tắc chống cắt mã ghế ở Phase 2, đồng thời bổ sung lý do ngắn gọn không ngoặc đơn thừa
 * cho ghế ngoài bộ lọc, ghế bạn vừa đặt trong phiên và ghế không khả dụng.
 *
 * Đầu vào:
 * @param uiState Trạng thái UI hiện tại chứa `tapFeedback`, bảng tra cứu ghế và tập `bookedSeatIds`.
 *
 * Đầu ra:
 * @return Chuỗi phản hồi tiếng Việt một dòng hiển thị trên Bottom Sheet.
 */
@Composable
internal fun resolveTapFeedbackText(uiState: SeatMapUiState): String = when (val feedback = uiState.tapFeedback) {
    SeatTapFeedback.None -> stringResource(id = R.string.tap_feedback_idle)
    SeatTapFeedback.EmptySpace -> stringResource(id = R.string.tap_feedback_empty)
    is SeatTapFeedback.SeatHit -> {
        val seat = uiState.findSeatById(feedback.seatId)
        if (seat == null) {
            stringResource(id = R.string.tap_feedback_empty)
        } else {
            val availability = uiState.effectiveAvailability(seat)
            val categoryLabel = stringResource(id = SeatLabels.categoryLabelRes(seat.category))
            val availabilityLabel = stringResource(id = SeatLabels.availabilityLabelRes(availability))
            val reason = when {
                uiState.isSeatDimmed(seat) -> stringResource(id = R.string.seat_dimmed_by_filter_reason)
                availability == SeatAvailability.UNAVAILABLE -> seat.unavailableReason
                availability == SeatAvailability.RESERVED && uiState.isBookedInSession(seat.id) ->
                    stringResource(id = R.string.seat_booked_in_session_reason)
                else -> null
            }
            if (reason.isNullOrBlank()) {
                stringResource(
                    id = R.string.tap_feedback_seat,
                    seat.id,
                    categoryLabel,
                    availabilityLabel,
                )
            } else {
                stringResource(
                    id = R.string.tap_feedback_seat_with_reason,
                    seat.id,
                    categoryLabel,
                    availabilityLabel,
                    reason,
                )
            }
        }
    }
}
