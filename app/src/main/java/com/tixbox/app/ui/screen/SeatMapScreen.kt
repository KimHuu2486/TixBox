package com.tixbox.app.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tixbox.app.R
import com.tixbox.app.domain.model.ShowtimeInfo
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.ui.canvas.SeatMapCanvas
import com.tixbox.app.ui.canvas.ViewportController
import com.tixbox.app.ui.canvas.rememberViewportController
import com.tixbox.app.ui.format.SeatLabels
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.state.SeatTapFeedback
import com.tixbox.app.ui.theme.TixBoxColors
import com.tixbox.app.ui.viewmodel.SeatMapViewModel

/** Thẻ kiểm thử cố định cho dòng văn bản phản hồi mã ghế vừa chạm ở chân trang. */
const val TAP_FEEDBACK_TEST_TAG = "tap_feedback_text"

/**
 * Màn hình chính hiển thị sơ đồ phòng chiếu TixBox ở Phase 2.
 *
 * Tác dụng:
 * Thu thập [SeatMapUiState] từ [SeatMapViewModel], tính trước [com.tixbox.app.geometry.HallGeometry]
 * một lần từ danh sách 192 ghế, kết nối [ViewportController] cho thao tác kéo/phóng trên [SeatMapCanvas]
 * và hiển thị phản hồi chạm tiếng Việt đồng bộ từ nguồn [SeatMapUiState.tapFeedback] tại chân trang.
 *
 * Đầu vào:
 * @param viewModel [SeatMapViewModel] cung cấp `StateFlow<SeatMapUiState>` và hàm [SeatMapViewModel.onCanvasTapped].
 * @param modifier [Modifier] áp dụng cho khung gốc của màn hình.
 * @param viewportController Bộ điều khiển góc nhìn camera (mặc định tự tạo qua [rememberViewportController], cho phép truyền từ test để kiểm chứng).
 *
 * Đầu ra:
 * Kết xuất toàn bộ giao diện Phase 2 bằng tiếng Việt trên nền sáng `#FFFFFF`.
 */
@Composable
fun SeatMapScreen(
    viewModel: SeatMapViewModel,
    modifier: Modifier = Modifier,
    viewportController: ViewportController = rememberViewportController(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val geometry = remember(uiState.seats) {
        HallLayoutEngine.buildGeometry(uiState.seats)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TixBoxColors.CleanWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing),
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
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )

        HorizontalDivider(
            thickness = 1.dp,
            color = TixBoxColors.CleanNeutral,
        )

        HallSummaryFooter(
            uiState = uiState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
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

/**
 * Dải chân trang hiển thị phản hồi mã ghế vừa chạm và tóm tắt phòng chiếu ở Phase 2.
 *
 * Tác dụng:
 * Đọc trực tiếp từ [SeatMapUiState.tapFeedback] để hiển thị dòng phản hồi tiếng Việt có mã ghế
 * đặt ngay đầu dòng với chiều cao cố định 1 dòng (`minLines = 1, maxLines = 1`), bảo đảm
 * chiều cao vùng chân trang không bao giờ thay đổi khi chạm ghế và không làm bật lại góc nhìn Canvas.
 *
 * Đầu vào:
 * @param uiState Trạng thái cung cấp [SeatMapUiState.tapFeedback] và các chỉ số đếm ghế.
 * @param modifier [Modifier] định vị cho khối chân trang.
 *
 * Đầu ra:
 * Kết xuất ba dòng thông tin cố định chiều cao bằng tiếng Việt.
 */
@Composable
private fun HallSummaryFooter(
    uiState: SeatMapUiState,
    modifier: Modifier = Modifier,
) {
    val feedbackText = resolveTapFeedbackText(uiState = uiState)
    val feedbackColor = when (uiState.tapFeedback) {
        is SeatTapFeedback.SeatHit -> TixBoxColors.CleanInk
        SeatTapFeedback.None, SeatTapFeedback.EmptySpace -> TixBoxColors.SecondaryInk
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = feedbackText,
            style = MaterialTheme.typography.bodySmall,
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
        Text(
            text = stringResource(
                id = R.string.seat_map_summary_line,
                uiState.totalSeatCount,
                uiState.availableCount,
                uiState.reservedCount,
                uiState.unavailableCount,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = TixBoxColors.SecondaryInk,
            minLines = 1,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(
                id = R.string.seat_map_section_breakdown,
                uiState.standardSeatCount,
                uiState.vipSeatCount,
                uiState.coupleSeatCount,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = TixBoxColors.SecondaryInk,
            minLines = 1,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Tạo chuỗi phản hồi tiếng Việt tương ứng với [SeatMapUiState.tapFeedback] hiện tại.
 *
 * Tác dụng:
 * Đặt mã ghế ở ngay đầu dòng đối với trạng thái [SeatTapFeedback.SeatHit] để không bao giờ bị cắt
 * khi màn hình hẹp hoặc cỡ chữ lớn, đồng thời giữ thông tin loại ghế, trạng thái và lý do (nếu có).
 *
 * Đầu vào:
 * @param uiState Trạng thái hiện tại chứa [SeatMapUiState.tapFeedback] và bảng tra cứu ghế.
 *
 * Đầu ra:
 * @return Chuỗi tiếng Việt hoàn chỉnh hiển thị trên dòng phản hồi chân trang.
 */
@Composable
private fun resolveTapFeedbackText(uiState: SeatMapUiState): String = when (val feedback = uiState.tapFeedback) {
    SeatTapFeedback.None -> stringResource(id = R.string.tap_feedback_idle)
    SeatTapFeedback.EmptySpace -> stringResource(id = R.string.tap_feedback_empty)
    is SeatTapFeedback.SeatHit -> {
        val seat = uiState.findSeatById(feedback.seatId)
        if (seat == null) {
            stringResource(id = R.string.tap_feedback_empty)
        } else {
            val categoryLabel = stringResource(id = SeatLabels.categoryLabelRes(seat.category))
            val availabilityLabel = stringResource(
                id = SeatLabels.availabilityLabelRes(uiState.effectiveAvailability(seat)),
            )
            val reason = seat.unavailableReason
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
