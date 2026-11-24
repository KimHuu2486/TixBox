package com.tixbox.app.data

import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.domain.model.SeatSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ kiểm thử đơn vị cho [MockHallRepository] và tính toàn vẹn của tập dữ liệu 192 ghế giả lập.
 *
 * Tác dụng:
 * Xác minh số lượng ghế, tính duy nhất của mã định danh, phân bố theo 15 hàng A–O,
 * phân bố hạng ghế/sức chứa, đại diện đầy đủ các trạng thái gốc và tính xác định khi tái sinh.
 *
 * Đầu vào:
 * Khởi tạo [MockHallRepository] với cấu hình hạt giống mặc định.
 *
 * Đầu ra:
 * Xác nhận toàn bộ quy tắc nghiệp vụ của dữ liệu giả lập phòng chiếu TixBox.
 */
class MockHallRepositoryTest {
    private val repository = MockHallRepository()

    /**
     * Kiểm tra bộ sinh dữ liệu tạo đúng chính xác 192 đối tượng ghế.
     *
     * Tác dụng:
     * Đảm bảo quy mô phòng chiếu đáp ứng đúng thiết kế 192 ghế và khung 150–250 đối tượng của đề thi.
     *
     * Đầu vào:
     * Danh sách ghế trả về từ [MockHallRepository.getSeats].
     *
     * Đầu ra:
     * Xác nhận kích thước danh sách bằng đúng 192.
     */
    @Test
    fun generatesExactly192SeatObjects() {
        val seats = repository.getSeats()
        assertEquals(192, seats.size)
    }

    /**
     * Kiểm tra toàn bộ mã định danh của 192 ghế đều duy nhất và không rỗng.
     *
     * Tác dụng:
     * Ngăn ngừa xung đột khóa trong tra cứu, tập lựa chọn và danh sách Bottom Sheet ở các giai đoạn sau.
     *
     * Đầu vào:
     * Tập mã `id` trích xuất từ toàn bộ 192 ghế.
     *
     * Đầu ra:
     * Xác nhận số mã duy nhất bằng đúng 192 và có thể tra cứu từng mã qua [MockHallRepository.findSeatById].
     */
    @Test
    fun allSeatIdentifiersAreUnique() {
        val seats = repository.getSeats()
        val uniqueIds = seats.map { it.id }.toSet()
        assertEquals(seats.size, uniqueIds.size)
        seats.forEach { seat ->
            assertEquals(seat, repository.findSeatById(seat.id))
        }
    }

    /**
     * Kiểm tra phân bố số lượng ghế và vị trí cột trên từng hàng từ A đến O.
     *
     * Tác dụng:
     * Xác minh đúng 15 hàng A–O: hàng A vát hai góc gồm 10 ghế ở cột 2..11,
     * hàng B–M mỗi hàng 14 ghế ở cột 0..13, và hàng N–O mỗi hàng 7 ghế đôi bước 2 cột.
     *
     * Đầu vào:
     * Danh sách ghế nhóm theo `rowLabel` từ [MockHallRepository.getSeats].
     *
     * Đầu ra:
     * Xác nhận đúng danh sách hàng, số lượng ghế từng hàng và tập chỉ số cột từng hàng.
     */
    @Test
    fun rowDistributionMatchesTaperedFourSixFourLayout() {
        val seatsByRow = repository.getSeats().groupBy { it.rowLabel }
        assertEquals(('A'..'O').toList(), seatsByRow.keys.toList())

        val rowA = seatsByRow.getValue('A')
        assertEquals(10, rowA.size)
        assertEquals((2..11).toList(), rowA.map { it.columnIndex })

        for (row in 'B'..'M') {
            val rowSeats = seatsByRow.getValue(row)
            assertEquals("Hàng $row phải có 14 ghế", 14, rowSeats.size)
            assertEquals((0..13).toList(), rowSeats.map { it.columnIndex })
        }

        for (row in 'N'..'O') {
            val rowSeats = seatsByRow.getValue(row)
            assertEquals("Hàng $row phải có 7 ghế đôi", 7, rowSeats.size)
            assertEquals(listOf(0, 2, 4, 6, 8, 10, 12), rowSeats.map { it.columnIndex })
        }
    }

    /**
     * Kiểm tra phân bố hạng ghế, phân khu và sức chứa người ngồi của toàn bộ phòng chiếu.
     *
     * Tác dụng:
     * Xác minh đúng tỷ lệ 108 Ghế thường (A–H), 70 Ghế VIP (I–M), 14 Ghế đôi (N–O)
     * và sức chứa 2 người cho mỗi đối tượng ghế đôi.
     *
     * Đầu vào:
     * Danh sách 192 ghế từ [MockHallRepository.getSeats].
     *
     * Đầu ra:
     * Xác nhận số lượng từng [SeatCategory], khớp [SeatSection] và đúng `viewerCapacity`.
     */
    @Test
    fun seatCategoryDistributionAndCapacityAreCorrect() {
        val seats = repository.getSeats()
        val standardSeats = seats.filter { it.category == SeatCategory.STANDARD }
        val vipSeats = seats.filter { it.category == SeatCategory.VIP }
        val coupleSeats = seats.filter { it.category == SeatCategory.COUPLE }

        assertEquals(108, standardSeats.size)
        assertEquals(70, vipSeats.size)
        assertEquals(14, coupleSeats.size)

        assertTrue(standardSeats.all { it.section == SeatSection.STANDARD_ZONE && it.viewerCapacity == 1 && it.columnSpan == 1 })
        assertTrue(vipSeats.all { it.section == SeatSection.VIP_ZONE && it.viewerCapacity == 1 && it.columnSpan == 1 })
        assertTrue(coupleSeats.all { it.section == SeatSection.COUPLE_ZONE && it.viewerCapacity == 2 && it.columnSpan == 2 })
    }

    /**
     * Kiểm tra sự hiện diện đầy đủ của các trạng thái gốc hợp lệ và không có trạng thái SELECTED trong dữ liệu gốc.
     *
     * Tác dụng:
     * Bảo đảm cả 3 trạng thái nền (`AVAILABLE`, `RESERVED`, `UNAVAILABLE`) đều xuất hiện trên sơ đồ,
     * mọi hạng ghế đều còn ghế trống, mọi ghế không khả dụng đều có lý do tiếng Việt,
     * và dữ liệu gốc không bao giờ chứa `SELECTED`.
     *
     * Đầu vào:
     * Danh sách 192 ghế từ [MockHallRepository.getSeats].
     *
     * Đầu ra:
     * Xác nhận phân bố trạng thái hợp lệ và ràng buộc tách biệt `SELECTED`.
     */
    @Test
    fun availabilityStatesAreProperlyRepresentedAndBaseDataExcludesSelected() {
        val seats = repository.getSeats()
        assertTrue(seats.any { it.baseAvailability == SeatAvailability.AVAILABLE })
        assertTrue(seats.any { it.baseAvailability == SeatAvailability.RESERVED })
        assertTrue(seats.any { it.baseAvailability == SeatAvailability.UNAVAILABLE })
        assertFalse(seats.any { it.baseAvailability == SeatAvailability.SELECTED })

        for (category in SeatCategory.entries) {
            assertTrue(
                "Hạng ghế $category phải có ít nhất một ghế còn trống",
                seats.any { it.category == category && it.baseAvailability == SeatAvailability.AVAILABLE },
            )
        }

        val unavailableSeats = seats.filter { it.baseAvailability == SeatAvailability.UNAVAILABLE }
        unavailableSeats.forEach { seat ->
            assertNotNull("Ghế không khả dụng ${seat.id} phải có lý do", seat.unavailableReason)
            assertTrue(seat.unavailableReason!!.isNotBlank())
        }
    }

    /**
     * Kiểm tra tính xác định (deterministic) của bộ sinh dữ liệu giả lập.
     *
     * Tác dụng:
     * Bảo đảm hai lần sinh độc lập hoặc hai thể hiện [MockHallRepository] cùng hạt giống
     * luôn trả về danh sách 192 ghế giống hệt nhau về mã, vị trí, hạng ghế và trạng thái.
     *
     * Đầu vào:
     * Kết quả từ hai lần gọi [MockHallRepository.generateSeats] trên hai thể hiện kho khác nhau.
     *
     * Đầu ra:
     * Xác nhận hai danh sách ghế bằng nhau tuyệt đối.
     */
    @Test
    fun mockDataGenerationIsDeterministic() {
        val firstRun = MockHallRepository().generateSeats()
        val secondRun = MockHallRepository().generateSeats()
        assertEquals(firstRun, secondRun)
    }

    /**
     * Kiểm tra thông tin suất chiếu mẫu khớp đúng phim, rạp, phòng chiếu, định dạng và khung giờ đã chốt.
     *
     * Tác dụng:
     * Bảo đảm tiêu đề giao diện luôn nhận đúng `Running Man 2026`, `TixBox Gigamall`,
     * `Phòng chiếu 08 · 2D Phụ đề` và giờ chiếu `20:15 · Thứ Bảy, 29/11`.
     *
     * Đầu vào:
     * Đối tượng [com.tixbox.app.domain.model.ShowtimeInfo] từ [MockHallRepository.getShowtimeInfo].
     *
     * Đầu ra:
     * Xác nhận khớp đầy đủ cả 4 trường thông tin suất chiếu.
     */
    @Test
    fun showtimeInfoMatchesUpdatedGigamallScreening() {
        val info = repository.getShowtimeInfo()
        assertEquals("Running Man 2026", info.movieTitle)
        assertEquals("TixBox Gigamall", info.cinemaName)
        assertEquals("Phòng chiếu 08 · 2D Phụ đề", info.hallName)
        assertEquals("20:15 · Thứ Bảy, 29/11", info.showtimeText)
    }
}
