package com.tixbox.app.ui.format

/**
 * Bộ sinh dữ liệu trình bày cho thẻ vé giả lập sau khi đặt vé thành công.
 *
 * Tác dụng:
 * Tạo mã đặt chỗ và dãy độ rộng vạch của mã vạch trang trí một cách xác định từ danh sách ghế và tổng tiền,
 * để cùng một lần đặt luôn hiển thị cùng một thẻ vé (kể cả sau khi xoay màn hình) mà không cần lưu trạng thái riêng.
 *
 * Đầu vào:
 * Không lưu trạng thái; nhận dữ liệu qua [bookingCode] và [barcodeBarWidths].
 *
 * Đầu ra:
 * Cung cấp chuỗi mã đặt chỗ và danh sách độ rộng vạch để lớp giao diện vẽ.
 */
object BookingTicketFormatter {
    /** Tiền tố cố định của mã đặt chỗ. */
    private const val CODE_PREFIX = "TB"

    /** Số ký tự phần thân của mã đặt chỗ sau tiền tố. */
    private const val CODE_BODY_LENGTH = 6

    /** Số vạch mặc định của mã vạch trang trí. */
    const val DEFAULT_BARCODE_BAR_COUNT = 40

    /** Độ rộng vạch nhỏ nhất theo đơn vị tương đối. */
    const val MIN_BAR_WIDTH = 1

    /** Độ rộng vạch lớn nhất theo đơn vị tương đối. */
    const val MAX_BAR_WIDTH = 3

    /**
     * Sinh mã đặt chỗ giả lập có dạng `TB` kèm 6 ký tự chữ-số viết hoa.
     *
     * Tác dụng:
     * Băm danh sách mã ghế và tổng tiền thành một chuỗi ngắn, xác định và dễ đọc để in trên thẻ vé.
     *
     * Đầu vào:
     * @param seatIds Danh sách mã ghế vừa đặt theo thứ tự chọn.
     * @param totalPriceVnd Tổng tiền của lần đặt (đồng).
     *
     * Đầu ra:
     * @return Mã đặt chỗ gồm tiền tố `TB` và đúng [CODE_BODY_LENGTH] ký tự; cùng đầu vào luôn cho cùng kết quả.
     */
    fun bookingCode(seatIds: List<String>, totalPriceVnd: Long): String {
        var hash = 1125899906842597L
        for (seatId in seatIds) {
            for (character in seatId) {
                hash = hash * 31L + character.code
            }
            hash = hash * 31L + SEAT_SEPARATOR
        }
        hash = hash * 31L + totalPriceVnd
        val body = java.lang.Long.toString(hash ushr 1, 36)
            .uppercase()
            .padStart(CODE_BODY_LENGTH, '0')
            .takeLast(CODE_BODY_LENGTH)
        return CODE_PREFIX + body
    }

    /**
     * Sinh dãy độ rộng vạch cho mã vạch trang trí từ mã đặt chỗ.
     *
     * Tác dụng:
     * Dùng bộ sinh số giả ngẫu nhiên tuyến tính khởi tạo từ [code] để chọn độ rộng mỗi vạch trong khoảng
     * [MIN_BAR_WIDTH]..[MAX_BAR_WIDTH]; không dùng nguồn ngẫu nhiên hệ thống nên kết quả ổn định giữa các lần vẽ.
     *
     * Đầu vào:
     * @param code Mã đặt chỗ làm hạt giống.
     * @param barCount Số vạch cần sinh (mặc định [DEFAULT_BARCODE_BAR_COUNT]).
     *
     * Đầu ra:
     * @return Danh sách [barCount] số nguyên trong khoảng độ rộng cho phép.
     */
    fun barcodeBarWidths(code: String, barCount: Int = DEFAULT_BARCODE_BAR_COUNT): List<Int> {
        var seed = 7L
        for (character in code) {
            seed = seed * 131L + character.code
        }
        val widthRange = MAX_BAR_WIDTH - MIN_BAR_WIDTH + 1
        return List(barCount) {
            seed = (seed * LCG_MULTIPLIER + LCG_INCREMENT) and LCG_MASK
            MIN_BAR_WIDTH + ((seed ushr 16) % widthRange).toInt()
        }
    }

    /** Giá trị phân cách giữa hai mã ghế khi băm để `A1B2` và `A1`,`B2` cho kết quả khác nhau. */
    private const val SEAT_SEPARATOR = 44

    /** Hệ số nhân của bộ sinh số giả ngẫu nhiên tuyến tính. */
    private const val LCG_MULTIPLIER = 1103515245L

    /** Hằng cộng của bộ sinh số giả ngẫu nhiên tuyến tính. */
    private const val LCG_INCREMENT = 12345L

    /** Mặt nạ giữ giá trị trong 31 bit. */
    private const val LCG_MASK = 0x7FFFFFFFL
}
