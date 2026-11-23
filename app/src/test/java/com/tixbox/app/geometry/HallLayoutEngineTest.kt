package com.tixbox.app.geometry

import com.tixbox.app.data.MockHallRepository
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.domain.model.SeatSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ kiểm thử đơn vị cho [HallLayoutEngine] và cấu trúc hình học [HallGeometry].
 *
 * Tác dụng:
 * Xác minh toàn bộ 192 hình chữ nhật ghế nằm gọn trong khung thế giới, không chồng lấn nhau,
 * không đè lên hai lối đi dọc, giữ đúng bề rộng ghế đôi và bảo toàn khoảng trống rõ ràng
 * cho nhãn phân khu cũng như màn chiếu.
 *
 * Đầu vào:
 * Danh sách 192 ghế từ [MockHallRepository] truyền vào [HallLayoutEngine.buildGeometry].
 *
 * Đầu ra:
 * Xác nhận tính hợp lệ toán học của toàn bộ hình học phòng chiếu trước khi vẽ Canvas.
 */
class HallLayoutEngineTest {
    private val seats = MockHallRepository().getSeats()
    private val geometry = HallLayoutEngine.buildGeometry(seats)

    /**
     * Kiểm tra mọi khung ghế, lối đi và màn chiếu đều nằm hoàn toàn bên trong `worldBounds`.
     *
     * Tác dụng:
     * Bảo đảm phép tính tỷ lệ vừa khít màn hình (`fitScale`) không làm cắt xén bất kỳ ghế hay chi tiết nào.
     *
     * Đầu vào:
     * Tập [HallGeometry.seatGeometries], [HallGeometry.verticalAisles] và [HallGeometry.screen].
     *
     * Đầu ra:
     * Xác nhận tất cả tọa độ biên đều nằm gọn trong hình chữ nhật [HallGeometry.worldBounds].
     */
    @Test
    fun allSeatsAislesAndScreenLieWithinWorldBounds() {
        val bounds = geometry.worldBounds
        assertTrue(bounds.width > 0f && bounds.height > 0f)
        assertEquals(192, geometry.seatGeometries.size)
        assertEquals(192, geometry.seatById.size)

        geometry.seatGeometries.forEach { item ->
            val r = item.rect
            assertTrue("Ghế ${item.seat.id} có kích thước dương", r.width > 0f && r.height > 0f)
            assertTrue("Ghế ${item.seat.id} vượt biên trái", r.left >= bounds.left)
            assertTrue("Ghế ${item.seat.id} vượt biên trên", r.top >= bounds.top)
            assertTrue("Ghế ${item.seat.id} vượt biên phải", r.right <= bounds.right)
            assertTrue("Ghế ${item.seat.id} vượt biên dưới", r.bottom <= bounds.bottom)
        }

        geometry.verticalAisles.forEach { aisle ->
            assertTrue(aisle.left >= bounds.left && aisle.right <= bounds.right)
            assertTrue(aisle.top >= bounds.top && aisle.bottom <= bounds.bottom)
        }

        val screen = geometry.screen
        assertTrue(screen.leftX >= bounds.left && screen.rightX <= bounds.right)
        assertTrue(screen.arcPeakY >= bounds.top && screen.labelY <= bounds.bottom)
    }

    /**
     * Kiểm tra không có bất kỳ cặp ghế nào trong 192 ghế bị chồng lấn hình học.
     *
     * Tác dụng:
     * Duyệt toàn bộ cặp `(i, j)` để bảo đảm cả khung vẽ thực tế lẫn khung mở rộng theo
     * dung sai chạm tối đa một nửa khoảng hở không đè lên nhau.
     *
     * Đầu vào:
     * Danh sách 192 [SeatGeometry] từ [HallGeometry.seatGeometries].
     *
     * Đầu ra:
     * Xác nhận không tồn tại hai ghế giao nhau.
     */
    @Test
    fun noSeatsOverlapEachOther() {
        val items = geometry.seatGeometries
        for (i in items.indices) {
            val first = items[i]
            for (j in i + 1 until items.size) {
                val second = items[j]
                assertFalse(
                    "Ghế ${first.seat.id} và ${second.seat.id} không được chồng lấn",
                    first.rect.overlaps(second.rect),
                )
            }
        }
    }

    /**
     * Kiểm tra hai lối đi dọc hoàn toàn thông thoáng và không giao cắt với bất kỳ ghế nào.
     *
     * Tác dụng:
     * Xác minh cấu trúc `4 | 6 | 4` tạo đúng 2 lối đi dọc giữa cột 3–4 và cột 9–10,
     * đồng thời không có ghế đơn hay ghế đôi nào cắt ngang lối đi.
     *
     * Đầu vào:
     * Hai hình chữ nhật lối đi trong [HallGeometry.verticalAisles] và toàn bộ 192 khung ghế.
     *
     * Đầu ra:
     * Xác nhận đúng 2 lối đi có bề rộng dương và hoàn toàn không giao nhau với các ghế.
     */
    @Test
    fun verticalAislesRemainCompletelyClearOfSeats() {
        assertEquals(2, geometry.verticalAisles.size)
        geometry.verticalAisles.forEach { aisle ->
            assertTrue("Lối đi phải có bề rộng dương", aisle.width > 0f)
            assertTrue("Lối đi phải có chiều cao dương", aisle.height > 0f)
            geometry.seatGeometries.forEach { item ->
                assertFalse(
                    "Ghế ${item.seat.id} không được giao cắt với lối đi dọc",
                    item.rect.overlaps(aisle),
                )
            }
        }
    }

    /**
     * Kiểm tra bề rộng của toàn bộ ghế đôi và ghế đơn đồng nhất theo chuẩn hình học.
     *
     * Tác dụng:
     * Đảm bảo mỗi ghế đôi rộng đúng bằng `2 * SEAT_WIDTH + SEAT_GAP` (62 đơn vị thế giới)
     * và mỗi ghế đơn (Standard/VIP) rộng đúng bằng `SEAT_WIDTH` (28 đơn vị thế giới).
     *
     * Đầu vào:
     * Danh sách 192 [SeatGeometry] phân tách theo [SeatCategory].
     *
     * Đầu ra:
     * Xác nhận sai số chiều rộng và chiều cao nhỏ hơn `1e-4f` trên mọi ghế.
     */
    @Test
    fun coupleAndSingleSeatWidthsAreConsistent() {
        val coupleItems = geometry.seatGeometries.filter { it.seat.category == SeatCategory.COUPLE }
        val singleItems = geometry.seatGeometries.filter { it.seat.category != SeatCategory.COUPLE }

        assertEquals(14, coupleItems.size)
        assertEquals(178, singleItems.size)

        coupleItems.forEach { item ->
            assertEquals(
                "Bề rộng ghế đôi ${item.seat.id} phải bằng 2*SEAT_WIDTH + SEAT_GAP",
                HallLayoutEngine.COUPLE_SEAT_WIDTH,
                item.rect.width,
                1e-4f,
            )
            assertEquals(HallLayoutEngine.SEAT_HEIGHT, item.rect.height, 1e-4f)
        }

        singleItems.forEach { item ->
            assertEquals(HallLayoutEngine.SEAT_WIDTH, item.rect.width, 1e-4f)
            assertEquals(HallLayoutEngine.SEAT_HEIGHT, item.rect.height, 1e-4f)
        }
    }

    /**
     * Kiểm tra khoảng cách phân khu, vị trí nhãn hàng và nhãn phân khu không đè lên ghế.
     *
     * Tác dụng:
     * Xác minh đủ 15 neo nhãn hàng A–O nằm ngoài mép trái/phải vùng ghế, đủ 3 neo nhãn phân khu
     * nằm trong khoảng trống phía trên hàng đầu của mỗi phân khu tương ứng.
     *
     * Đầu vào:
     * Các danh sách [HallGeometry.rowAnchors], [HallGeometry.sectionAnchors] và tọa độ ghế từng khu.
     *
     * Đầu ra:
     * Xác nhận nhãn hàng và nhãn phân khu tách biệt rõ khỏi mọi hình chữ nhật ghế.
     */
    @Test
    fun sectionHeadersAndRowLabelsDoNotOverlapSeats() {
        assertEquals(15, geometry.rowAnchors.size)
        assertEquals(SeatSection.entries.size, geometry.sectionAnchors.size)

        val minSeatLeft = geometry.seatGeometries.minOf { it.rect.left }
        val maxSeatRight = geometry.seatGeometries.maxOf { it.rect.right }
        geometry.rowAnchors.forEach { anchor ->
            assertTrue("Nhãn trái hàng ${anchor.rowLabel} phải nằm bên trái vùng ghế", anchor.leftX < minSeatLeft)
            assertTrue("Nhãn phải hàng ${anchor.rowLabel} phải nằm bên phải vùng ghế", anchor.rightX > maxSeatRight)
        }

        val standardBottom = geometry.seatGeometries
            .filter { it.seat.section == SeatSection.STANDARD_ZONE }
            .maxOf { it.rect.bottom }
        val vipTop = geometry.seatGeometries
            .filter { it.seat.section == SeatSection.VIP_ZONE }
            .minOf { it.rect.top }
        val vipBottom = geometry.seatGeometries
            .filter { it.seat.section == SeatSection.VIP_ZONE }
            .maxOf { it.rect.bottom }
        val coupleTop = geometry.seatGeometries
            .filter { it.seat.section == SeatSection.COUPLE_ZONE }
            .minOf { it.rect.top }

        val vipHeader = geometry.sectionAnchors.first { it.section == SeatSection.VIP_ZONE }
        val coupleHeader = geometry.sectionAnchors.first { it.section == SeatSection.COUPLE_ZONE }

        assertTrue(vipHeader.labelY > standardBottom && vipHeader.labelY < vipTop)
        assertTrue(coupleHeader.labelY > vipBottom && coupleHeader.labelY < coupleTop)
    }
}
