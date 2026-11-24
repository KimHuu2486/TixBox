package com.tixbox.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tixbox.app.R
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.format.SeatLabels
import com.tixbox.app.ui.theme.TixBoxTheme

/** Thẻ kiểm thử cho bảng chú thích sơ đồ ghế. */
const val LEGEND_PANEL_TEST_TAG = "legend_panel"

/** Thẻ kiểm thử cho nút đóng bảng chú thích. */
const val LEGEND_CLOSE_BUTTON_TEST_TAG = "legend_close_button"

/**
 * Bảng chú thích (Legend) nổi gọn gàng giải thích đầy đủ 3 hạng ghế và 4 trạng thái hiển thị.
 *
 * Tác dụng:
 * Tái sử dụng trực tiếp [SeatSwatchCanvas] (gọi [com.tixbox.app.ui.canvas.SeatMapRenderer.drawSeatGraphic])
 * để mọi biểu tượng trong chú thích khớp tuyệt đối 100% với ghế vẽ trên Canvas chính. Có hỗ trợ
 * cuộn dọc để luôn đọc và đóng được cả ở chế độ ngang hoặc khi bật `fontScale = 2.0`.
 *
 * Đầu vào:
 * @param onDismiss Callback đóng bảng chú thích khi bấm nút `×`.
 * @param modifier [Modifier] định vị cho khung bảng chú thích.
 *
 * Đầu ra:
 * Kết xuất thẻ nổi Clean Ticket nền trắng `#FFFFFF`, viền `#E5E7EB` không che khuất toàn sơ đồ.
 */
@Composable
fun LegendPanel(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TixBoxTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(width = 1.dp, color = colors.neutral),
        modifier = modifier
            .widthIn(min = 220.dp, max = 276.dp)
            .testTag(LEGEND_PANEL_TEST_TAG),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.legend_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag(LEGEND_CLOSE_BUTTON_TEST_TAG),
                ) {
                    Icon(
                        imageVector = TixBoxIcons.Close,
                        contentDescription = stringResource(id = R.string.legend_close_description),
                        tint = colors.ink,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = colors.neutral,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.legend_group_categories),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.secondaryInk,
                )

                LegendCategoryRow(
                    category = SeatCategory.STANDARD,
                    label = stringResource(id = R.string.seat_category_standard),
                    priceText = PriceFormatter.formatVnd(SeatCategory.STANDARD.defaultPriceVnd),
                )
                LegendCategoryRow(
                    category = SeatCategory.VIP,
                    label = stringResource(id = R.string.seat_category_vip),
                    priceText = PriceFormatter.formatVnd(SeatCategory.VIP.defaultPriceVnd),
                )
                LegendCategoryRow(
                    category = SeatCategory.COUPLE,
                    label = stringResource(id = R.string.legend_couple_capacity_label),
                    priceText = PriceFormatter.formatVnd(SeatCategory.COUPLE.defaultPriceVnd),
                )

                Spacer(modifier = Modifier.height(2.dp))
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.neutral,
                )
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stringResource(id = R.string.legend_group_statuses),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.secondaryInk,
                )

                for (availability in SeatAvailability.entries) {
                    LegendAvailabilityRow(
                        availability = availability,
                        label = stringResource(id = SeatLabels.availabilityLabelRes(availability)),
                    )
                }
            }
        }
    }
}

/**
 * Một dòng chú thích hạng ghế gồm mẫu ghế vẽ bằng Canvas, tên hạng và đơn giá VND.
 *
 * Tác dụng:
 * Giúp người dùng phân biệt nhanh hình học và mức giá giữa Ghế thường, Ghế VIP và Ghế đôi.
 *
 * Đầu vào:
 * @param category Hạng ghế cần vẽ mẫu minh họa.
 * @param label Nhãn tiếng Việt của hạng ghế.
 * @param priceText Chuỗi đơn giá VND đã định dạng.
 *
 * Đầu ra:
 * Kết xuất một dòng chú thích căn thẳng hàng với cột mẫu cố định `44 dp`.
 */
@Composable
private fun LegendCategoryRow(
    category: SeatCategory,
    label: String,
    priceText: String,
) {
    val colors = TixBoxTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.width(44.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SeatSwatchCanvas(
                category = category,
                availability = SeatAvailability.AVAILABLE,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 6.dp),
        )
        Text(
            text = priceText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Một dòng chú thích trạng thái khả dụng của ghế gồm mẫu vẽ bằng Canvas và nhãn tiếng Việt.
 *
 * Tác dụng:
 * Giải thích đồng thời màu sắc, kiểu viền (liền/đứt) và ký hiệu bên trong (`✓`, `—`, `×`)
 * của 4 trạng thái ghế trên sơ đồ.
 *
 * Đầu vào:
 * @param availability Trạng thái ghế cần vẽ mẫu minh họa.
 * @param label Tên tiếng Việt của trạng thái.
 *
 * Đầu ra:
 * Kết xuất một dòng chú thích trạng thái gọn gàng theo bảng màu theme hiện hành.
 */
@Composable
private fun LegendAvailabilityRow(
    availability: SeatAvailability,
    label: String,
) {
    val colors = TixBoxTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.width(44.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SeatSwatchCanvas(
                category = SeatCategory.STANDARD,
                availability = availability,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
