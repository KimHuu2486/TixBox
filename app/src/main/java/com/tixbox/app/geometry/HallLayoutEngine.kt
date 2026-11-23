package com.tixbox.app.geometry

import androidx.compose.ui.geometry.Rect
import com.tixbox.app.domain.model.Seat
import com.tixbox.app.domain.model.SeatSection

/**
 * Bộ máy tính toán hình học bố cục phòng chiếu TixBox trong hệ tọa độ thế giới.
 *
 * Tác dụng:
 * Chuyển đổi danh sách ghế miền ([Seat]) thành đối tượng [HallGeometry] hoàn chỉnh gồm
 * tọa độ từng ghế (kể cả ghế đôi rộng 2 cột và hàng A vát hai góc), hai lối đi dọc,
 * hành lang tách phân khu, nhãn hàng hai bên và màn chiếu cong phía trên.
 * Quy ước hệ tọa độ thế giới: gốc (0, 0) ở góc trên-trái, 1 đơn vị tương ứng 1 px khi scale = 1.
 *
 * Đầu vào:
 * Không lưu trạng thái nội bộ; nhận danh sách [Seat] qua hàm [buildGeometry].
 *
 * Đầu ra:
 * Trả về [HallGeometry] bất biến dùng chung cho lớp vẽ Canvas và kiểm thử hình học.
 */
object HallLayoutEngine {
    /** Tổng số cột lưới của phòng chiếu theo cấu trúc `4 | 6 | 4`. */
    const val TOTAL_COLUMNS = 14

    /** Số cột của khối ghế bên trái (cột 0..3). */
    const val LEFT_BLOCK_COLUMNS = 4

    /** Chỉ số cột đầu tiên của khối ghế bên phải (khối giữa là cột 4..9). */
    const val RIGHT_BLOCK_START_COLUMN = 10

    /** Chiều rộng một ghế đơn theo đơn vị thế giới. */
    const val SEAT_WIDTH = 28f

    /** Chiều cao một ghế theo đơn vị thế giới. */
    const val SEAT_HEIGHT = 28f

    /** Khoảng hở ngang giữa hai ghế liền kề trong cùng một khối. */
    const val SEAT_GAP = 6f

    /** Bước ngang từ mép trái cột này sang mép trái cột kế tiếp trong cùng khối. */
    const val COLUMN_PITCH = SEAT_WIDTH + SEAT_GAP

    /** Bước dọc giữa hai hàng ghế liên tiếp trong cùng một phân khu. */
    const val ROW_PITCH = 38f

    /** Bề rộng bổ sung của mỗi lối đi dọc phân tách ba khối ghế. */
    const val AISLE_WIDTH = 28f

    /** Khoảng lùi hai mép cho dải nền lối đi dọc để không chạm sát viền ghế. */
    const val AISLE_VISUAL_INSET = 4f

    /** Khoảng trống dọc giữa mép dưới hàng cuối phân khu trước và mép trên hàng đầu phân khu sau. */
    const val SECTION_GAP = 46f

    /** Bề rộng dải dành cho nhãn ký tự hàng (A–O) ở mỗi bên trái/phải. */
    const val ROW_LABEL_GUTTER = 30f

    /** Lề an toàn bao quanh toàn bộ sơ đồ trong hệ tọa độ thế giới. */
    const val CANVAS_PADDING = 20f

    /** Tọa độ Y của hai đầu đường cong màn chiếu. */
    const val SCREEN_BASELINE_Y = 48f

    /** Độ võng cong hướng lên trên của màn chiếu. */
    const val SCREEN_ARC_DEPTH = 16f

    /** Tọa độ Y trung tâm của dòng chữ `MÀN CHIẾU`. */
    const val SCREEN_LABEL_Y = 72f

    /** Tọa độ Y trung tâm của nhãn phân khu đầu tiên. */
    const val FIRST_SECTION_HEADER_Y = 102f

    /** Tọa độ Y mép trên của hàng ghế đầu tiên (hàng A). */
    const val FIRST_ROW_TOP_Y = 122f

    /** Tọa độ X mép trái của cột ghế đầu tiên (cột 0). */
    const val SEAT_AREA_LEFT = CANVAS_PADDING + ROW_LABEL_GUTTER

    /** Tổng bề rộng vùng ghế gồm 14 cột và 2 lối đi dọc. */
    const val SEAT_AREA_WIDTH =
        TOTAL_COLUMNS * COLUMN_PITCH - SEAT_GAP + 2 * AISLE_WIDTH

    /** Tọa độ X chính giữa vùng ghế và màn chiếu. */
    const val SEAT_AREA_CENTER_X = SEAT_AREA_LEFT + SEAT_AREA_WIDTH / 2f

    /** Bề rộng kỳ vọng của một đối tượng ghế đôi (bằng 2 ghế đơn cộng 1 khoảng hở). */
    const val COUPLE_SEAT_WIDTH = SEAT_WIDTH * 2f + SEAT_GAP

    /** Dung sai mở rộng vùng chạm dự phòng cho Phase 2 (bằng nửa khoảng hở để không chồng lấn). */
    const val HIT_TEST_TOLERANCE = SEAT_GAP / 2f

    /**
     * Tính toán toàn bộ hình học phòng chiếu từ danh sách ghế miền.
     *
     * Tác dụng:
     * Duyệt danh sách hàng theo thứ tự xuất hiện, phân bổ tọa độ Y theo phân khu,
     * tính [Rect] cho từng ghế (đơn hoặc đôi), dựng hai lối đi dọc, các điểm neo nhãn
     * và khung bao tổng thể [HallGeometry.worldBounds].
     *
     * Đầu vào:
     * @param seats Danh sách các đối tượng [Seat] không rỗng thuộc phòng chiếu.
     *
     * Đầu ra:
     * @return Đối tượng [HallGeometry] chứa đầy đủ tọa độ thế giới đã tính sẵn.
     */
    fun buildGeometry(seats: List<Seat>): HallGeometry {
        require(seats.isNotEmpty()) { "Danh sách ghế không được rỗng khi dựng hình học phòng chiếu." }

        val orderedRows = seats.map(Seat::rowLabel).distinct()
        val sectionByRow = orderedRows.associateWith { row ->
            seats.first { it.rowLabel == row }.section
        }

        val rowTopByLabel = LinkedHashMap<Char, Float>(orderedRows.size)
        val sectionAnchors = ArrayList<SectionHeaderAnchor>(SeatSection.entries.size)
        var currentRowTop = FIRST_ROW_TOP_Y
        var previousSection: SeatSection? = null
        var lastRowBottom = FIRST_ROW_TOP_Y

        for (rowLabel in orderedRows) {
            val section = sectionByRow.getValue(rowLabel)
            if (section != previousSection) {
                if (previousSection == null) {
                    sectionAnchors += SectionHeaderAnchor(
                        section = section,
                        centerX = SEAT_AREA_CENTER_X,
                        labelY = FIRST_SECTION_HEADER_Y,
                        dividerY = null,
                    )
                } else {
                    val dividerY = lastRowBottom + 12f
                    val labelY = lastRowBottom + 28f
                    currentRowTop = lastRowBottom + SECTION_GAP
                    sectionAnchors += SectionHeaderAnchor(
                        section = section,
                        centerX = SEAT_AREA_CENTER_X,
                        labelY = labelY,
                        dividerY = dividerY,
                    )
                }
                previousSection = section
            }
            rowTopByLabel[rowLabel] = currentRowTop
            lastRowBottom = currentRowTop + SEAT_HEIGHT
            currentRowTop += ROW_PITCH
        }

        val seatGeometries = seats.map { seat ->
            val top = rowTopByLabel.getValue(seat.rowLabel)
            val rect = buildSeatRect(
                columnIndex = seat.columnIndex,
                columnSpan = seat.columnSpan,
                top = top,
            )
            SeatGeometry(seat = seat, rect = rect)
        }

        val leftLabelX = CANVAS_PADDING + ROW_LABEL_GUTTER / 2f
        val rightLabelX = SEAT_AREA_LEFT + SEAT_AREA_WIDTH + ROW_LABEL_GUTTER / 2f
        val rowAnchors = orderedRows.map { rowLabel ->
            val top = rowTopByLabel.getValue(rowLabel)
            RowLabelAnchor(
                rowLabel = rowLabel,
                centerY = top + SEAT_HEIGHT / 2f,
                leftX = leftLabelX,
                rightX = rightLabelX,
            )
        }

        val verticalAisles = buildVerticalAisles(
            top = FIRST_ROW_TOP_Y - 6f,
            bottom = lastRowBottom + 6f,
        )

        val screen = ScreenGeometry(
            leftX = SEAT_AREA_LEFT + 22f,
            rightX = SEAT_AREA_LEFT + SEAT_AREA_WIDTH - 22f,
            centerX = SEAT_AREA_CENTER_X,
            baselineY = SCREEN_BASELINE_Y,
            arcPeakY = SCREEN_BASELINE_Y - SCREEN_ARC_DEPTH,
            labelY = SCREEN_LABEL_Y,
        )

        val worldWidth = SEAT_AREA_LEFT + SEAT_AREA_WIDTH + ROW_LABEL_GUTTER + CANVAS_PADDING
        val worldHeight = lastRowBottom + CANVAS_PADDING + 6f
        val worldBounds = Rect(0f, 0f, worldWidth, worldHeight)

        return HallGeometry(
            seatGeometries = seatGeometries,
            seatById = seatGeometries.associateBy { it.seat.id },
            rowAnchors = rowAnchors,
            sectionAnchors = sectionAnchors,
            verticalAisles = verticalAisles,
            screen = screen,
            worldBounds = worldBounds,
        )
    }

    /**
     * Tính tọa độ X mép trái của một cột lưới trong hệ tọa độ thế giới.
     *
     * Tác dụng:
     * Cộng dồn bước cột và độ rộng lối đi dọc cho ba khối `4 | 6 | 4`
     * (khối 0: cột 0..3, khối 1: cột 4..9, khối 2: cột 10..13).
     *
     * Đầu vào:
     * @param columnIndex Chỉ số cột trong phạm vi 0 đến 13.
     *
     * Đầu ra:
     * @return Tọa độ X mép trái của cột theo đơn vị thế giới.
     */
    fun columnLeftX(columnIndex: Int): Float {
        require(columnIndex in 0 until TOTAL_COLUMNS) {
            "Chỉ số cột phải nằm trong 0..${TOTAL_COLUMNS - 1}, nhận được $columnIndex."
        }
        val blockIndex = when {
            columnIndex < LEFT_BLOCK_COLUMNS -> 0
            columnIndex < RIGHT_BLOCK_START_COLUMN -> 1
            else -> 2
        }
        return SEAT_AREA_LEFT + columnIndex * COLUMN_PITCH + blockIndex * AISLE_WIDTH
    }

    /**
     * Tạo khung hình chữ nhật [Rect] cho một ghế dựa trên cột bắt đầu, độ rộng cột và tọa độ Y.
     *
     * Tác dụng:
     * Tính chính xác biên trái-phải của cả ghế đơn (1 cột) và ghế đôi (2 cột liền kề trong cùng khối).
     *
     * Đầu vào:
     * @param columnIndex Chỉ số cột bắt đầu của ghế (0..13).
     * @param columnSpan Số cột ghế chiếm dụng (1 hoặc 2).
     * @param top Tọa độ Y mép trên của hàng chứa ghế.
     *
     * Đầu ra:
     * @return Khung hình chữ nhật [Rect] của ghế trong tọa độ thế giới.
     */
    private fun buildSeatRect(columnIndex: Int, columnSpan: Int, top: Float): Rect {
        val endColumn = columnIndex + columnSpan - 1
        require(endColumn < TOTAL_COLUMNS) {
            "Ghế vượt quá số cột phòng chiếu: start=$columnIndex, span=$columnSpan."
        }
        val left = columnLeftX(columnIndex)
        val right = columnLeftX(endColumn) + SEAT_WIDTH
        return Rect(
            left = left,
            top = top,
            right = right,
            bottom = top + SEAT_HEIGHT,
        )
    }

    /**
     * Tạo danh sách hình chữ nhật cho hai lối đi dọc phân tách ba khối `4 | 6 | 4`.
     *
     * Tác dụng:
     * Đặt mỗi lối đi chính giữa khe hở giữa cột 3–4 và cột 9–10 với khoảng lùi [AISLE_VISUAL_INSET]
     * để lối đi thông thoáng và không giao cắt với bất kỳ ghế nào.
     *
     * Đầu vào:
     * @param top Tọa độ Y mép trên của hai lối đi dọc.
     * @param bottom Tọa độ Y mép dưới của hai lối đi dọc.
     *
     * Đầu ra:
     * @return Danh sách gồm 2 đối tượng [Rect] biểu diễn lối đi trái và lối đi phải.
     */
    private fun buildVerticalAisles(top: Float, bottom: Float): List<Rect> {
        val aisleBeforeColumns = listOf(LEFT_BLOCK_COLUMNS, RIGHT_BLOCK_START_COLUMN)
        return aisleBeforeColumns.map { rightSideColumn ->
            val leftEdge = columnLeftX(rightSideColumn - 1) + SEAT_WIDTH + AISLE_VISUAL_INSET
            val rightEdge = columnLeftX(rightSideColumn) - AISLE_VISUAL_INSET
            Rect(
                left = leftEdge,
                top = top,
                right = rightEdge,
                bottom = bottom,
            )
        }
    }
}
