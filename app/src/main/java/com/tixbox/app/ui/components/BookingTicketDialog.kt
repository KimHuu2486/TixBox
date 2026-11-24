package com.tixbox.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tixbox.app.R
import com.tixbox.app.domain.model.Seat
import com.tixbox.app.domain.model.ShowtimeInfo
import com.tixbox.app.ui.canvas.SeatMapRenderer
import com.tixbox.app.ui.format.BookingTicketFormatter
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.theme.TixBoxTheme

/** Thẻ kiểm thử cố định cho toàn bộ thẻ vé hiển thị sau khi đặt vé thành công. */
const val BOOKING_TICKET_TEST_TAG = "booking_ticket"

/** Thẻ kiểm thử cho nút đóng thẻ vé. */
const val BOOKING_TICKET_CLOSE_BUTTON_TEST_TAG = "booking_ticket_close_button"

/** Thời lượng hiệu ứng thẻ vé hiện lên (mili giây). */
private const val TICKET_APPEAR_DURATION_MS = 360

/** Bán kính bo góc ngoài của thẻ vé. */
private val TicketCornerRadius = 20.dp

/** Bán kính nửa vòng tròn khuyết hai bên mép đường đục lỗ. */
private val TicketNotchRadius = 12.dp

/**
 * Hình dạng một nửa thẻ vé có hai nửa vòng tròn khuyết ở mép tiếp giáp với nửa còn lại.
 *
 * Tác dụng:
 * Tạo đường viền của phần thân (bo góc phía trên, khuyết ở hai góc dưới) hoặc phần cuống vé (khuyết ở hai
 * góc trên, bo góc phía dưới) để ghép hai phần thành một tấm vé có đường đục lỗ ở giữa.
 *
 * Đầu vào:
 * @property cornerRadiusPx Bán kính bo góc ngoài (pixel).
 * @property notchRadiusPx Bán kính nửa vòng tròn khuyết (pixel).
 * @property notchAtBottom `true` cho phần thân (khuyết ở cạnh dưới); `false` cho phần cuống (khuyết ở cạnh trên).
 *
 * Đầu ra:
 * Cung cấp [Outline] tương ứng với kích thước phần vé cần cắt.
 */
private class TicketPartShape(
    private val cornerRadiusPx: Float,
    private val notchRadiusPx: Float,
    private val notchAtBottom: Boolean,
) : Shape {
    /**
     * Tạo đường viền của phần vé theo kích thước thực tế.
     *
     * Tác dụng:
     * Lấy hình chữ nhật bo góc hai góc ngoài rồi trừ đi hai hình tròn đặt tại hai góc tiếp giáp.
     *
     * Đầu vào:
     * @param size Kích thước phần vé (pixel).
     * @param layoutDirection Hướng bố cục (không ảnh hưởng hình dạng đối xứng này).
     * @param density Mật độ màn hình (không dùng vì bán kính đã đổi sang pixel).
     *
     * Đầu ra:
     * @return [Outline.Generic] mô tả hình dạng đã khuyết hai nửa vòng tròn.
     */
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val outerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadiusPx, cornerRadiusPx)
        val square = androidx.compose.ui.geometry.CornerRadius.Zero
        val body = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(Offset.Zero, size),
                    topLeft = if (notchAtBottom) outerRadius else square,
                    topRight = if (notchAtBottom) outerRadius else square,
                    bottomRight = if (notchAtBottom) square else outerRadius,
                    bottomLeft = if (notchAtBottom) square else outerRadius,
                ),
            )
        }
        val notchY = if (notchAtBottom) size.height else 0f
        val notches = Path().apply {
            addOval(Rect(Offset(-notchRadiusPx, notchY - notchRadiusPx), Size(notchRadiusPx * 2f, notchRadiusPx * 2f)))
            addOval(
                Rect(Offset(size.width - notchRadiusPx, notchY - notchRadiusPx), Size(notchRadiusPx * 2f, notchRadiusPx * 2f)),
            )
        }
        val result = Path.combine(PathOperation.Difference, body, notches)
        return Outline.Generic(result)
    }
}

/**
 * Hộp thoại thẻ vé hiển thị sau khi đặt vé giả lập thành công.
 *
 * Tác dụng:
 * Thay cho thông báo ngắn: hiện một tấm vé điện tử gồm tên phim, rạp, phòng, giờ chiếu, danh sách ghế đã đặt
 * (màu theo hạng ghế), dòng tóm tắt số ghế và tổng tiền, mã đặt chỗ cùng mã vạch trang trí và nút `Đóng`.
 * Thẻ có hiệu ứng phóng nhẹ và hiện dần khi xuất hiện, cuộn được khi cỡ chữ lớn.
 *
 * Đầu vào:
 * @param showtime Thông tin phim, rạp, phòng chiếu và giờ chiếu in trên vé.
 * @param seats Danh sách ghế vừa đặt theo thứ tự chọn.
 * @param totalPriceVnd Tổng tiền của lần đặt (đồng).
 * @param onDismiss Callback khi người dùng đóng thẻ vé (nút `Đóng`, chạm ra ngoài hoặc nút quay lại).
 *
 * Đầu ra:
 * Kết xuất thẻ vé trong một cửa sổ hộp thoại theo bảng màu theme hiện hành.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookingTicketDialog(
    showtime: ShowtimeInfo,
    seats: List<Seat>,
    totalPriceVnd: Long,
    onDismiss: () -> Unit,
) {
    val colors = TixBoxTheme.colors
    val density = LocalDensity.current
    val bodyShape = remember(density) {
        TicketPartShape(
            cornerRadiusPx = with(density) { TicketCornerRadius.toPx() },
            notchRadiusPx = with(density) { TicketNotchRadius.toPx() },
            notchAtBottom = true,
        )
    }
    val stubShape = remember(density) {
        TicketPartShape(
            cornerRadiusPx = with(density) { TicketCornerRadius.toPx() },
            notchRadiusPx = with(density) { TicketNotchRadius.toPx() },
            notchAtBottom = false,
        )
    }
    val bookingCode = remember(seats, totalPriceVnd) {
        BookingTicketFormatter.bookingCode(seats.map(Seat::id), totalPriceVnd)
    }
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = TICKET_APPEAR_DURATION_MS, easing = FastOutSlowInEasing),
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .graphicsLayer {
                    val progress = appear.value
                    alpha = progress
                    val ticketScale = 0.92f + 0.08f * progress
                    scaleX = ticketScale
                    scaleY = ticketScale
                }
                .testTag(BOOKING_TICKET_TEST_TAG),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bodyShape)
                    .background(colors.surfaceElevated)
                    .drawWithCache {
                        val stripeHeight = 5.dp.toPx()
                        onDrawBehind {
                            drawRect(
                                color = colors.accent,
                                size = Size(size.width, stripeHeight),
                            )
                        }
                    }
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = TixBoxIcons.Check,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(id = R.string.ticket_success_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = showtime.movieTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${showtime.cinemaName} · ${showtime.hallName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryInk,
                )
                Text(
                    text = showtime.showtimeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryInk,
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(id = R.string.ticket_seats_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryInk,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (seat in seats) {
                        val tone = SeatMapRenderer.seatTone(colors = colors, category = seat.category)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tone.fill,
                            border = BorderStroke(width = 1.5.dp, color = tone.outline),
                        ) {
                            Text(
                                text = seat.id,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(
                        id = R.string.booking_confirmed_message,
                        seats.size,
                        PriceFormatter.formatVnd(totalPriceVnd),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(stubShape)
                    .background(colors.surfaceElevated)
                    .drawWithCache {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        val inset = TicketNotchRadius.toPx() + 8.dp.toPx()
                        onDrawBehind {
                            drawLine(
                                color = colors.neutral,
                                start = Offset(inset, 0f),
                                end = Offset(size.width - inset, 0f),
                                strokeWidth = 2f,
                                pathEffect = dash,
                            )
                        }
                    }
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TicketBarcode(
                    code = bookingCode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.ticket_booking_code, bookingCode),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = colors.secondaryInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(BOOKING_TICKET_CLOSE_BUTTON_TEST_TAG),
                ) {
                    Text(
                        text = stringResource(id = R.string.ticket_close_button),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * Mã vạch trang trí vẽ bằng Canvas trên cuống vé.
 *
 * Tác dụng:
 * Vẽ dãy vạch đen có độ rộng khác nhau, sinh xác định từ [code] bởi [BookingTicketFormatter.barcodeBarWidths],
 * trải đều theo bề rộng khả dụng. Đây chỉ là hình trang trí cho vé giả lập, không mã hóa dữ liệu thật.
 *
 * Đầu vào:
 * @param code Mã đặt chỗ làm hạt giống cho dãy vạch và nội dung mô tả hỗ trợ đọc màn hình.
 * @param modifier [Modifier] định kích thước vùng vẽ mã vạch.
 *
 * Đầu ra:
 * Kết xuất mã vạch màu `ink` của theme hiện hành.
 */
@Composable
private fun TicketBarcode(
    code: String,
    modifier: Modifier = Modifier,
) {
    val colors = TixBoxTheme.colors
    val widths = remember(code) { BookingTicketFormatter.barcodeBarWidths(code) }
    val totalUnits = remember(widths) { widths.sum() + widths.size }
    val description = stringResource(id = R.string.ticket_barcode_description, code)
    Canvas(
        modifier = modifier.semantics { contentDescription = description },
    ) {
        val unit = size.width / totalUnits
        var x = 0f
        for (index in widths.indices) {
            val barWidth = widths[index] * unit
            drawRect(
                color = colors.ink,
                topLeft = Offset(x, 0f),
                size = Size(barWidth, size.height),
            )
            x += barWidth + unit
        }
    }
}
