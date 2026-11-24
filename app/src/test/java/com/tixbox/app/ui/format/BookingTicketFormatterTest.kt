package com.tixbox.app.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ kiểm thử đơn vị cho [BookingTicketFormatter].
 *
 * Tác dụng:
 * Xác minh mã đặt chỗ và dãy vạch của thẻ vé giả lập là xác định, đúng định dạng và nằm trong giới hạn vẽ.
 *
 * Đầu vào:
 * Danh sách mã ghế và tổng tiền cố định trong từng ca kiểm thử.
 *
 * Đầu ra:
 * Kết quả kiểm thử đạt hoặc báo lỗi theo từng khẳng định.
 */
class BookingTicketFormatterTest {
    /**
     * Kiểm tra mã đặt chỗ có tiền tố `TB`, đủ 8 ký tự chữ-số viết hoa và xác định theo đầu vào.
     *
     * Tác dụng:
     * Bảo đảm cùng một lần đặt luôn hiển thị cùng một mã, kể cả sau khi dựng lại giao diện.
     *
     * Đầu vào:
     * Hai ghế `E2`, `E3` với tổng tiền `150000`.
     *
     * Đầu ra:
     * Xác nhận định dạng mã và tính xác định qua hai lần gọi.
     */
    @Test
    fun bookingCodeIsDeterministicAndWellFormed() {
        val first = BookingTicketFormatter.bookingCode(listOf("E2", "E3"), 150_000L)
        val second = BookingTicketFormatter.bookingCode(listOf("E2", "E3"), 150_000L)

        assertEquals(first, second)
        assertEquals(8, first.length)
        assertTrue(first.startsWith("TB"))
        assertTrue(first.all { it.isDigit() || it in 'A'..'Z' })
    }

    /**
     * Kiểm tra các lần đặt khác nhau cho mã khác nhau.
     *
     * Tác dụng:
     * Tránh việc hai lần đặt khác ghế hoặc khác tổng tiền hiển thị cùng một mã.
     *
     * Đầu vào:
     * Các cặp danh sách ghế và tổng tiền khác nhau.
     *
     * Đầu ra:
     * Xác nhận các mã sinh ra không trùng nhau.
     */
    @Test
    fun bookingCodeDiffersWhenSeatsOrTotalDiffer() {
        val base = BookingTicketFormatter.bookingCode(listOf("E2", "E3"), 150_000L)

        assertNotEquals(base, BookingTicketFormatter.bookingCode(listOf("E2", "E4"), 150_000L))
        assertNotEquals(base, BookingTicketFormatter.bookingCode(listOf("E2", "E3"), 225_000L))
        assertNotEquals(
            BookingTicketFormatter.bookingCode(listOf("A1", "B2"), 100_000L),
            BookingTicketFormatter.bookingCode(listOf("A1B2"), 100_000L),
        )
    }

    /**
     * Kiểm tra dãy vạch có đúng số lượng, nằm trong giới hạn độ rộng và xác định theo mã.
     *
     * Tác dụng:
     * Bảo đảm lớp vẽ mã vạch luôn nhận dữ liệu hợp lệ và ổn định giữa các khung hình.
     *
     * Đầu vào:
     * Mã đặt chỗ `TB1A2B3C` với số vạch mặc định và số vạch tùy chỉnh.
     *
     * Đầu ra:
     * Xác nhận kích thước, giới hạn độ rộng và tính xác định của dãy vạch.
     */
    @Test
    fun barcodeBarWidthsAreBoundedAndDeterministic() {
        val bars = BookingTicketFormatter.barcodeBarWidths("TB1A2B3C")

        assertEquals(BookingTicketFormatter.DEFAULT_BARCODE_BAR_COUNT, bars.size)
        assertTrue(
            bars.all { it in BookingTicketFormatter.MIN_BAR_WIDTH..BookingTicketFormatter.MAX_BAR_WIDTH },
        )
        assertEquals(bars, BookingTicketFormatter.barcodeBarWidths("TB1A2B3C"))
        assertNotEquals(bars, BookingTicketFormatter.barcodeBarWidths("TB9Z8Y7X"))
        assertEquals(12, BookingTicketFormatter.barcodeBarWidths("TB1A2B3C", barCount = 12).size)
    }
}
