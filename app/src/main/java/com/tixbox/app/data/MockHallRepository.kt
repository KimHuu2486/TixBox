package com.tixbox.app.data

import com.tixbox.app.domain.model.Seat
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.domain.model.SeatSection
import com.tixbox.app.domain.model.ShowtimeInfo
import kotlin.random.Random

/**
 * Kho dữ liệu giả lập cục bộ cho phòng chiếu TixBox gồm đúng 192 đối tượng ghế.
 *
 * Tác dụng:
 * Sinh bộ ghế xác định (deterministic) dựa trên hạt giống cố định cho bố cục 15 hàng A–O
 * theo cấu trúc `4 | 6 | 4` (hàng A vát hai góc còn 10 ghế, hàng B–H có 14 ghế/hàng,
 * hàng I–M là VIP 14 ghế/hàng, hàng N–O là 7 ghế đôi/hàng) cùng thông tin suất chiếu mẫu.
 *
 * Đầu vào:
 * @property seed Hạt giống sinh số ngẫu nhiên giả lập cố định để bảo đảm dữ liệu đồng nhất
 * giữa mọi lần khởi chạy và xoay màn hình.
 *
 * Đầu ra:
 * Cung cấp danh sách 192 [Seat] bất biến, bảng tra cứu theo mã ghế và [ShowtimeInfo].
 */
class MockHallRepository(
    private val seed: Long = DEFAULT_RANDOM_SEED,
) {
    /** Danh sách 192 đối tượng ghế được sinh một lần và lưu bộ đệm để tái sử dụng. */
    private val cachedSeats: List<Seat> by lazy { generateSeats() }

    /** Bảng ánh xạ mã ghế sang đối tượng [Seat] phục vụ tra cứu O(1). */
    private val seatLookup: Map<String, Seat> by lazy { cachedSeats.associateBy(Seat::id) }

    /**
     * Lấy danh sách đầy đủ 192 đối tượng ghế của phòng chiếu.
     *
     * Tác dụng:
     * Trả về danh sách ghế đã sinh sẵn với mã định danh và trạng thái gốc ổn định.
     *
     * Đầu vào:
     * Không nhận tham số.
     *
     * Đầu ra:
     * @return Danh sách bất biến gồm chính xác 192 đối tượng [Seat].
     */
    fun getSeats(): List<Seat> = cachedSeats

    /**
     * Tìm kiếm nhanh một ghế theo mã định danh.
     *
     * Tác dụng:
     * Hỗ trợ truy vấn O(1) khi cần lấy thông tin chi tiết của một ghế theo mã.
     *
     * Đầu vào:
     * @param seatId Mã định danh ghế cần tra cứu (ví dụ: "A1", "J6", "O7").
     *
     * Đầu ra:
     * @return Đối tượng [Seat] tương ứng hoặc `null` nếu mã không tồn tại.
     */
    fun findSeatById(seatId: String): Seat? = seatLookup[seatId]

    /**
     * Cung cấp thông tin suất chiếu mẫu cho màn hình sơ đồ ghế.
     *
     * Tác dụng:
     * Trả về dữ liệu giả lập bằng tiếng Việt cho tiêu đề phim, rạp, phòng và khung giờ.
     *
     * Đầu vào:
     * Không nhận tham số.
     *
     * Đầu ra:
     * @return Đối tượng [ShowtimeInfo] cố định cho suất chiếu hiện tại.
     */
    fun getShowtimeInfo(): ShowtimeInfo = ShowtimeInfo(
        movieTitle = "Chuyến Tàu Hoàng Hôn",
        cinemaName = "TixBox Nguyễn Trãi",
        hallName = "Phòng chiếu 03 · 2D Phụ đề",
        showtimeText = "20:15 · Thứ Bảy, 29/11",
    )

    /**
     * Sinh mới toàn bộ danh sách 192 ghế giả lập theo quy tắc xác định.
     *
     * Tác dụng:
     * Khởi tạo tuần tự các hàng A–O theo đúng phân khu, chỉ số cột và phân bố trạng thái
     * sát thực tế (khối trung tâm có tỷ lệ đã đặt cao hơn hai cánh bên, một số vị trí khóa bảo trì).
     *
     * Đầu vào:
     * Sử dụng hạt giống [seed] và các hằng số cấu hình phòng chiếu của lớp.
     *
     * Đầu ra:
     * @return Danh sách mới gồm chính xác 192 đối tượng [Seat] có kết quả giống nhau ở mọi lần gọi.
     */
    fun generateSeats(): List<Seat> {
        val random = Random(seed)
        val seats = ArrayList<Seat>(EXPECTED_SEAT_COUNT)
        for (rowLabel in HALL_ROWS) {
            val section = sectionForRow(rowLabel)
            val category = section.category
            val columns = columnsForRow(rowLabel, category)
            for (index in columns.indices) {
                val seatNumber = index + 1
                val columnIndex = columns[index]
                val (availability, reason) = resolveBaseAvailability(
                    rowLabel = rowLabel,
                    seatNumber = seatNumber,
                    columnIndex = columnIndex,
                    category = category,
                    roll = random.nextFloat(),
                )
                seats += Seat(
                    id = "$rowLabel$seatNumber",
                    rowLabel = rowLabel,
                    seatNumber = seatNumber,
                    columnIndex = columnIndex,
                    category = category,
                    section = section,
                    baseAvailability = availability,
                    priceVnd = category.defaultPriceVnd,
                    unavailableReason = reason,
                )
            }
        }
        return seats
    }

    /**
     * Xác định phân khu phòng chiếu tương ứng với ký tự hàng ghế.
     *
     * Tác dụng:
     * Ánh xạ hàng A–H vào khu Ghế thường, I–M vào khu Ghế VIP và N–O vào khu Ghế đôi.
     *
     * Đầu vào:
     * @param rowLabel Ký tự nhãn hàng ('A'..'O').
     *
     * Đầu ra:
     * @return Giá trị [SeatSection] tương ứng với hàng được truyền vào.
     */
    private fun sectionForRow(rowLabel: Char): SeatSection = when (rowLabel) {
        in 'A'..'H' -> SeatSection.STANDARD_ZONE
        in 'I'..'M' -> SeatSection.VIP_ZONE
        else -> SeatSection.COUPLE_ZONE
    }

    /**
     * Xác định danh sách chỉ số cột bắt đầu cho từng ghế trong một hàng.
     *
     * Tác dụng:
     * Áp dụng bố cục vát hai góc ở hàng A (`2 | 6 | 2`, cột 2..11), bố cục đầy đủ `4 | 6 | 4`
     * (cột 0..13) ở hàng B–M và 7 ghế đôi bước nhảy 2 cột ở hàng N–O để không ghế đôi nào cắt ngang lối đi.
     *
     * Đầu vào:
     * @param rowLabel Ký tự nhãn hàng ('A'..'O').
     * @param category Hạng ghế của hàng đó.
     *
     * Đầu ra:
     * @return Danh sách chỉ số cột bắt đầu theo thứ tự từ trái sang phải.
     */
    private fun columnsForRow(rowLabel: Char, category: SeatCategory): List<Int> = when {
        rowLabel == 'A' -> FRONT_TAPERED_COLUMNS
        category == SeatCategory.COUPLE -> COUPLE_START_COLUMNS
        else -> FULL_ROW_COLUMNS
    }

    /**
     * Quyết định trạng thái khả dụng gốc và lý do không khả dụng (nếu có) cho một ghế.
     *
     * Tác dụng:
     * Tạo phân bố ghế hợp lý cho rạp chiếu: khóa kỹ thuật hai vị trí ngoài cùng hàng A,
     * tỷ lệ bảo trì nhỏ (~4,5%), và tỷ lệ đã đặt cao hơn ở khối trung tâm (cột 4..9).
     *
     * Đầu vào:
     * @param rowLabel Ký tự hàng ghế.
     * @param seatNumber Số thứ tự ghế trong hàng.
     * @param columnIndex Chỉ số cột bắt đầu trên lưới 14 cột.
     * @param category Hạng ghế.
     * @param roll Giá trị ngẫu nhiên xác định trong khoảng [0f, 1f).
     *
     * Đầu ra:
     * @return Cặp gồm [SeatAvailability] gốc và chuỗi lý do tiếng Việt (hoặc `null`).
     */
    private fun resolveBaseAvailability(
        rowLabel: Char,
        seatNumber: Int,
        columnIndex: Int,
        category: SeatCategory,
        roll: Float,
    ): Pair<SeatAvailability, String?> {
        if (rowLabel == 'A' && (seatNumber == 1 || seatNumber == FRONT_TAPERED_COLUMNS.size)) {
            return SeatAvailability.UNAVAILABLE to "Vị trí sát góc chiếu, tạm khóa kỹ thuật"
        }
        if (roll < MAINTENANCE_THRESHOLD) {
            return SeatAvailability.UNAVAILABLE to "Ghế đang bảo trì kỹ thuật"
        }
        val inCenterBlock = columnIndex in CENTER_BLOCK_COLUMN_RANGE
        val reservedCutoff = when {
            inCenterBlock && category == SeatCategory.VIP -> CENTER_VIP_RESERVED_THRESHOLD
            inCenterBlock && category == SeatCategory.COUPLE -> CENTER_COUPLE_RESERVED_THRESHOLD
            inCenterBlock -> CENTER_STANDARD_RESERVED_THRESHOLD
            else -> WING_RESERVED_THRESHOLD
        }
        return if (roll < reservedCutoff) {
            SeatAvailability.RESERVED to null
        } else {
            SeatAvailability.AVAILABLE to null
        }
    }

    /**
     * Các hằng số cấu hình cố định cho bộ dữ liệu phòng chiếu TixBox.
     *
     * Tác dụng:
     * Tập trung toàn bộ quy tắc số lượng ghế, danh sách hàng, phân bổ cột và ngưỡng phân bố
     * trạng thái để đồng nhất giữa bộ sinh dữ liệu và bộ kiểm thử đơn vị.
     *
     * Đầu vào:
     * Không nhận tham số khởi tạo.
     *
     * Đầu ra:
     * Các hằng số công khai và nội bộ phục vụ [MockHallRepository].
     */
    companion object {
        /** Tổng số đối tượng ghế chuẩn của phòng chiếu TixBox. */
        const val EXPECTED_SEAT_COUNT = 192

        /** Hạt giống ngẫu nhiên cố định giúp dữ liệu giả lập luôn tái lập giống hệt nhau. */
        const val DEFAULT_RANDOM_SEED = 202604L

        /** Danh sách đầy đủ 15 hàng ghế từ A đến O. */
        val HALL_ROWS: List<Char> = ('A'..'O').toList()

        /** Các chỉ số cột cho hàng A vát hai đầu (10 ghế theo khối 2 | 6 | 2). */
        private val FRONT_TAPERED_COLUMNS: List<Int> = (2..11).toList()

        /** Các chỉ số cột cho hàng đầy đủ 14 ghế (khối 4 | 6 | 4). */
        private val FULL_ROW_COLUMNS: List<Int> = (0..13).toList()

        /** Các chỉ số cột bắt đầu cho 7 ghế đôi (khối 2 | 3 | 2, không giao lối đi). */
        private val COUPLE_START_COLUMNS: List<Int> = listOf(0, 2, 4, 6, 8, 10, 12)

        /** Phạm vi chỉ số cột thuộc khối trung tâm 6 cột. */
        private val CENTER_BLOCK_COLUMN_RANGE: IntRange = 4..9

        private const val MAINTENANCE_THRESHOLD = 0.045f
        private const val CENTER_VIP_RESERVED_THRESHOLD = 0.50f
        private const val CENTER_STANDARD_RESERVED_THRESHOLD = 0.38f
        private const val CENTER_COUPLE_RESERVED_THRESHOLD = 0.36f
        private const val WING_RESERVED_THRESHOLD = 0.22f
    }
}
