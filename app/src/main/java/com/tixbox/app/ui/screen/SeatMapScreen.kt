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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tixbox.app.R
import com.tixbox.app.domain.model.ShowtimeInfo
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.ui.canvas.SeatMapCanvas
import com.tixbox.app.ui.state.SeatMapUiState
import com.tixbox.app.ui.theme.TixBoxColors
import com.tixbox.app.ui.viewmodel.SeatMapViewModel

/**
 * Màn hình chính hiển thị sơ đồ phòng chiếu TixBox ở Phase 1B.
 *
 * Tác dụng:
 * Thu thập [SeatMapUiState] từ [SeatMapViewModel], tính trước [com.tixbox.app.geometry.HallGeometry]
 * một lần từ danh sách 192 ghế, rồi kết hợp phần tiêu đề suất chiếu tối giản, vùng [SeatMapCanvas]
 * chiếm trọng tâm màn hình và dải tóm tắt tổng quan ở cạnh dưới theo ngôn ngữ Clean Ticket.
 *
 * Đầu vào:
 * @param viewModel [SeatMapViewModel] cung cấp `StateFlow<SeatMapUiState>` làm nguồn dữ liệu duy nhất.
 * @param modifier [Modifier] áp dụng cho khung gốc của màn hình.
 *
 * Đầu ra:
 * Kết xuất toàn bộ giao diện Phase 1B bằng tiếng Việt trên nền sáng `#FFFFFF`.
 */
@Composable
fun SeatMapScreen(
    viewModel: SeatMapViewModel,
    modifier: Modifier = Modifier,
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
 * Kết xuất khối tiêu đề suất chiếu hai dòng bằng tiếng Việt.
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
 * Dải tóm tắt tình trạng phòng chiếu ở cạnh dưới màn hình Phase 1B.
 *
 * Tác dụng:
 * Hiển thị tổng quan số ghế theo trạng thái và phân khu dưới dạng văn bản tĩnh gọn nhẹ
 * (chưa mở rộng thành Bottom Sheet hay bộ lọc tương tác ở Phase 1).
 *
 * Đầu vào:
 * @param uiState Trạng thái cung cấp các chỉ số đếm ghế của phòng chiếu.
 * @param modifier [Modifier] định vị cho khối chân trang.
 *
 * Đầu ra:
 * Kết xuất hai dòng thống kê phòng chiếu gọn gàng bằng tiếng Việt.
 */
@Composable
private fun HallSummaryFooter(
    uiState: SeatMapUiState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(
                id = R.string.seat_map_summary_line,
                uiState.totalSeatCount,
                uiState.availableCount,
                uiState.reservedCount,
                uiState.unavailableCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = TixBoxColors.CleanInk,
            maxLines = 1,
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
