package com.tixbox.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tixbox.app.R
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.ui.format.SeatLabels
import com.tixbox.app.ui.state.SeatFilter
import com.tixbox.app.ui.theme.TixBoxColors

/** Thẻ kiểm thử cho dải cuộn ngang chứa các chip lọc. */
const val FILTER_BAR_TEST_TAG = "filter_bar_row"

/** Thẻ kiểm thử cho dải tóm tắt điều kiện lọc đang kích hoạt. */
const val ACTIVE_FILTER_BANNER_TEST_TAG = "active_filter_banner"

/** Thẻ kiểm thử cho nút xóa toàn bộ bộ lọc. */
const val CLEAR_FILTER_BUTTON_TEST_TAG = "clear_filter_button"

/** Thẻ kiểm thử cho thẻ thông báo không có ghế phù hợp với bộ lọc. */
const val EMPTY_FILTER_CARD_TEST_TAG = "empty_filter_card"

/** Thẻ kiểm thử cho thanh thông báo 0 kết quả gắn trên thanh lọc khi vùng Canvas quá hẹp cho thẻ nổi. */
const val EMPTY_FILTER_INLINE_BAR_TEST_TAG = "empty_filter_inline_bar"

/**
 * Tạo thẻ kiểm thử cố định cho chip lọc hạng ghế.
 *
 * Tác dụng:
 * Đồng bộ mã định danh kiểm thử giữa thành phần [FilterBar] và bộ kiểm thử tích hợp.
 *
 * Đầu vào:
 * @param category Hạng ghế tương ứng với chip.
 *
 * Đầu ra:
 * @return Chuỗi `testTag` duy nhất cho chip hạng ghế.
 */
fun categoryFilterChipTestTag(category: SeatCategory): String =
    "filter_chip_category_${category.name}"

/**
 * Tạo thẻ kiểm thử cố định cho chip lọc trạng thái ghế.
 *
 * Tác dụng:
 * Đồng bộ mã định danh kiểm thử giữa thành phần [FilterBar] và bộ kiểm thử tích hợp.
 *
 * Đầu vào:
 * @param availability Trạng thái ghế tương ứng với chip.
 *
 * Đầu ra:
 * @return Chuỗi `testTag` duy nhất cho chip trạng thái ghế.
 */
fun availabilityFilterChipTestTag(availability: SeatAvailability): String =
    "filter_chip_availability_${availability.name}"

/**
 * Thanh chip lọc cuộn ngang theo 3 hạng ghế và 4 trạng thái theo phong cách TixBox — Clean Ticket.
 *
 * Tác dụng:
 * Cho phép bật/tắt tổ hợp điều kiện lọc (OR trong cùng nhóm, AND giữa hạng ghế và trạng thái)
 * với chip kích hoạt dùng nền mực đậm `#171717` chữ trắng `#FFFFFF` (nhường `#D84315` riêng cho ghế chọn
 * và nút hành động chính).
 *
 * Đầu vào:
 * @param filter Điều kiện lọc hiện hành đọc từ [com.tixbox.app.ui.state.SeatMapUiState.filter].
 * @param onToggleCategory Callback bật/tắt một hạng ghế.
 * @param onToggleAvailability Callback bật/tắt một trạng thái hiển thị.
 * @param compact `true` khi hiển thị gọn ở chế độ ngang (landscape).
 * @param modifier [Modifier] định vị cho thanh lọc.
 *
 * Đầu ra:
 * Kết xuất dải `LazyRow` chứa 3 chip hạng ghế, đường ngăn mảnh và 4 chip trạng thái.
 */
@Composable
fun FilterBar(
    filter: SeatFilter,
    onToggleCategory: (SeatCategory) -> Unit,
    onToggleAvailability: (SeatAvailability) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val chipHeight = if (compact) 30.dp else 34.dp

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .background(TixBoxColors.CleanWhite)
            .testTag(FILTER_BAR_TEST_TAG),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = SeatCategory.entries,
            key = { "cat_${it.name}" },
        ) { category ->
            val selected = category in filter.categories
            CleanTicketFilterChip(
                label = stringResource(id = SeatLabels.categoryLabelRes(category)),
                selected = selected,
                onClick = { onToggleCategory(category) },
                modifier = Modifier
                    .heightIn(min = chipHeight)
                    .testTag(categoryFilterChipTestTag(category)),
            )
        }

        item(key = "filter_group_divider") {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(TixBoxColors.CleanNeutral),
            )
        }

        items(
            items = SeatAvailability.entries,
            key = { "avail_${it.name}" },
        ) { availability ->
            val selected = availability in filter.availabilities
            CleanTicketFilterChip(
                label = stringResource(id = SeatLabels.availabilityLabelRes(availability)),
                selected = selected,
                onClick = { onToggleAvailability(availability) },
                modifier = Modifier
                    .heightIn(min = chipHeight)
                    .testTag(availabilityFilterChipTestTag(availability)),
            )
        }
    }
}

/**
 * Một chip lọc đơn lẻ theo đúng bảng màu 4 màu Clean Ticket.
 *
 * Tác dụng:
 * Chuẩn hóa hình dáng bo góc `8 dp`, viền `#E5E7EB` khi tắt và nền `#171717` chữ `#FFFFFF` kèm dấu tích
 * khi bật cho cả chip hạng ghế lẫn chip trạng thái.
 *
 * Đầu vào:
 * @param label Nhãn tiếng Việt hiển thị trên chip.
 * @param selected `true` nếu điều kiện lọc đang được kích hoạt.
 * @param onClick Callback khi người dùng chạm chip.
 * @param modifier [Modifier] định vị và gắn `testTag`.
 *
 * Đầu ra:
 * Kết xuất một Material 3 [FilterChip] gọn gàng, tương phản cao.
 */
@Composable
private fun CleanTicketFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = TixBoxIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
        } else {
            null
        },
        shape = RoundedCornerShape(8.dp),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = TixBoxColors.CleanNeutral,
            selectedBorderColor = TixBoxColors.CleanInk,
            borderWidth = 1.dp,
            selectedBorderWidth = 1.dp,
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = TixBoxColors.CleanWhite,
            labelColor = TixBoxColors.CleanInk,
            selectedContainerColor = TixBoxColors.CleanInk,
            selectedLabelColor = TixBoxColors.CleanWhite,
            selectedLeadingIconColor = TixBoxColors.CleanWhite,
        ),
        modifier = modifier,
    )
}

/**
 * Dải hiển thị điều kiện đang lọc, số ghế phù hợp và nút `Xóa bộ lọc` màu nhấn `#D84315`.
 *
 * Tác dụng:
 * Cho người dùng biết chính xác bộ lọc nào đang hoạt động và có bao nhiêu ghế khớp trên sơ đồ,
 * hỗ trợ dạng thanh phẳng toàn chiều rộng ở chế độ dọc hoặc dạng viên thuốc nổi (`floating = true`)
 * trên Canvas ở chế độ ngang nhằm tiết kiệm tối đa chiều cao sơ đồ.
 *
 * Đầu vào:
 * @param filter Điều kiện lọc hiện hành đang kích hoạt.
 * @param matchingCount Số ghế khớp bộ lọc hiện tại.
 * @param onClearFilter Callback xóa toàn bộ bộ lọc.
 * @param floating `true` để hiển thị dạng thẻ nổi bo góc viền `#E5E7EB`; `false` cho dải phẳng toàn hàng.
 * @param compactWidth `true` để thu gọn bề rộng tối đa cho chế độ ngang nhằm tránh đè lên vùng ghế trung tâm kể cả ở `fontScale = 2.0`.
 * @param modifier [Modifier] định vị cho khối thông báo lọc.
 *
 * Đầu ra:
 * Kết xuất dòng trạng thái bộ lọc kèm nút `Xóa bộ lọc`.
 */
@Composable
fun ActiveFilterBanner(
    filter: SeatFilter,
    matchingCount: Int,
    onClearFilter: () -> Unit,
    floating: Boolean = false,
    compactWidth: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val summary = buildFilterConditionSummary(filter)
    val bannerText = stringResource(id = R.string.filter_active_banner, summary, matchingCount)

    if (floating) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = TixBoxColors.CleanWhite,
            border = BorderStroke(width = 1.dp, color = TixBoxColors.CleanNeutral),
            modifier = modifier
                .widthIn(max = if (compactWidth) 260.dp else 360.dp)
                .testTag(ACTIVE_FILTER_BANNER_TEST_TAG),
        ) {
            if (compactWidth) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = TixBoxColors.CleanInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(
                        onClick = onClearFilter,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag(CLEAR_FILTER_BUTTON_TEST_TAG),
                    ) {
                        Text(
                            text = stringResource(id = R.string.filter_clear_button),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TixBoxColors.TicketAccent,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelMedium,
                        color = TixBoxColors.CleanInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    TextButton(
                        onClick = onClearFilter,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag(CLEAR_FILTER_BUTTON_TEST_TAG),
                    ) {
                        Text(
                            text = stringResource(id = R.string.filter_clear_button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TixBoxColors.TicketAccent,
                        )
                    }
                }
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(TixBoxColors.CleanWhite)
                .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp)
                .testTag(ACTIVE_FILTER_BANNER_TEST_TAG),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = bannerText,
                style = MaterialTheme.typography.labelMedium,
                color = TixBoxColors.CleanInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            TextButton(
                onClick = onClearFilter,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag(CLEAR_FILTER_BUTTON_TEST_TAG),
            ) {
                Text(
                    text = stringResource(id = R.string.filter_clear_button),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TixBoxColors.TicketAccent,
                )
            }
        }
    }
}

/**
 * Thẻ thông báo trạng thái không có ghế phù hợp với bộ lọc kèm nút `Xóa bộ lọc`.
 *
 * Tác dụng:
 * Hiển thị nổi gọn gàng chính giữa phần Canvas còn nhìn thấy phía trên Bottom Sheet
 * (kể cả khi Bottom Sheet đang ở trạng thái mở rộng) để người dùng luôn nhìn thấy thông báo
 * và bấm `Xóa bộ lọc` được ngay lập tức.
 *
 * Đầu vào:
 * @param filter Điều kiện lọc hiện hành trả về 0 kết quả.
 * @param onClearFilter Callback xóa bộ lọc để khôi phục 192 ghế trên Canvas.
 * @param modifier [Modifier] định vị cho thẻ thông báo.
 *
 * Đầu ra:
 * Kết xuất thẻ Clean Ticket có tiêu đề, mô tả điều kiện và nút `Xóa bộ lọc`.
 */
@Composable
fun EmptyFilterCard(
    filter: SeatFilter,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = buildFilterConditionSummary(filter)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TixBoxColors.CleanWhite,
        border = BorderStroke(width = 1.dp, color = TixBoxColors.CleanNeutral),
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .widthIn(max = 300.dp)
            .testTag(EMPTY_FILTER_CARD_TEST_TAG),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(id = R.string.filter_empty_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TixBoxColors.CleanInk,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.filter_empty_subtitle, summary),
                style = MaterialTheme.typography.bodySmall,
                color = TixBoxColors.SecondaryInk,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onClearFilter,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TixBoxColors.CleanInk,
                    contentColor = TixBoxColors.CleanWhite,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.testTag(CLEAR_FILTER_BUTTON_TEST_TAG),
            ) {
                Text(
                    text = stringResource(id = R.string.filter_clear_button),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/**
 * Thanh thông báo 0 kết quả kèm nút `Xóa bộ lọc` đặt trực tiếp trong khe chiều cao cố định của thanh lọc
 * khi thẻ nổi [EmptyFilterCard] không vừa khoảng Canvas phía trên Bottom Sheet (ví dụ chế độ ngang hoặc
 * màn hình dọc hẹp ở cỡ chữ 200%).
 *
 * Tác dụng:
 * Bảo đảm thông báo `"Không có ghế phù hợp"` và nút `"Xóa bộ lọc"` luôn hiển thị đầy đủ, không bị cắt
 * và bấm được mà không làm thay đổi chiều cao `SeatMapCanvas`, qua đó giữ nguyên hoàn toàn góc nhìn zoom
 * hiện tại khi chuyển đổi sang trạng thái 0 kết quả và khi bấm `Xóa bộ lọc`.
 *
 * Đầu vào:
 * @param onClearFilter Callback xóa toàn bộ bộ lọc để khôi phục đủ 192 ghế trên sơ đồ.
 * @param inlineBesideChips `true` khi đặt cùng hàng ngang ở bên phải dải chip lọc (màn hình rộng/ngang),
 * `false` khi thay thế tại chỗ dải chip trong cùng khe chiều cao cố định trên màn hình hẹp.
 * @param modifier [Modifier] định vị cho thanh thông báo.
 *
 * Đầu ra:
 * Kết xuất dải thông báo 0 kết quả gọn gàng kèm nút `Xóa bộ lọc` màu nhấn `#D84315`.
 */
@Composable
fun EmptyFilterInlineBar(
    onClearFilter: () -> Unit,
    inlineBesideChips: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .then(if (inlineBesideChips) Modifier else Modifier.fillMaxWidth())
            .background(TixBoxColors.CleanWhite)
            .padding(
                start = if (inlineBesideChips) 10.dp else 16.dp,
                end = 8.dp,
            )
            .testTag(EMPTY_FILTER_INLINE_BAR_TEST_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(id = R.string.filter_empty_title),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = TixBoxColors.CleanInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (inlineBesideChips) Modifier else Modifier.weight(1f),
        )
        TextButton(
            onClick = onClearFilter,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier.testTag(CLEAR_FILTER_BUTTON_TEST_TAG),
        ) {
            Text(
                text = stringResource(id = R.string.filter_clear_button),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = TixBoxColors.TicketAccent,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Ghép chuỗi mô tả tiếng Việt ngắn gọn cho toàn bộ điều kiện lọc đang bật trong [filter].
 *
 * Tác dụng:
 * Giữ thứ tự ổn định theo khai báo enum (nhóm hạng ghế trước, nhóm trạng thái sau) để văn bản
 * hiển thị trên [ActiveFilterBanner] và [EmptyFilterCard] rõ ràng, nhất quán.
 *
 * Đầu vào:
 * @param filter Điều kiện lọc hiện hành.
 *
 * Đầu ra:
 * @return Chuỗi tiếng Việt liệt kê các tiêu chí đang bật, ngăn cách bằng dấu `", "`.
 */
@Composable
internal fun buildFilterConditionSummary(filter: SeatFilter): String {
    val parts = ArrayList<String>(filter.categories.size + filter.availabilities.size)
    for (category in SeatCategory.entries) {
        if (category in filter.categories) {
            parts += stringResource(id = SeatLabels.categoryLabelRes(category))
        }
    }
    for (availability in SeatAvailability.entries) {
        if (availability in filter.availabilities) {
            parts += stringResource(id = SeatLabels.availabilityLabelRes(availability))
        }
    }
    return parts.joinToString(separator = ", ")
}
