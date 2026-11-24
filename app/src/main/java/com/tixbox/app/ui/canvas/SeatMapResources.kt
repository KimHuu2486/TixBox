package com.tixbox.app.ui.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tixbox.app.domain.model.SeatSection
import com.tixbox.app.geometry.HallGeometry
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.geometry.ScreenGeometry
import com.tixbox.app.ui.format.PriceFormatter

/**
 * Bộ tài nguyên đồ họa và văn bản đã đo sẵn phục vụ lớp vẽ [SeatMapRenderer].
 *
 * Tác dụng:
 * Khởi tạo một lần duy nhất ngoài khối vẽ Canvas (`remember`) toàn bộ [Path], [Stroke],
 * [CornerRadius] và [TextLayoutResult] (bao gồm cả 14 nhãn số ghế `1..14` và bút vẽ vòng nhấn)
 * để tránh cấp phát đối tượng nặng trong vòng lặp `DrawScope`.
 *
 * Đầu vào:
 * @property screenArcPath Đường cong chính của màn chiếu trong hệ tọa độ thế giới.
 * @property screenBackdropPath Dải nền phẳng trung tính ngay dưới đường cong màn chiếu (không gradient).
 * @property screenLightLayers Ba hình thang phẳng chồng nhau, dài ngắn khác nhau, tạo chùm sáng chiếu từ màn chiếu xuống các hàng ghế đầu mờ dần theo bậc (không gradient).
 * @property screenStroke Bút vẽ nét dày đầu bo tròn cho đường cong màn chiếu.
 * @property standardSeatStroke Bút vẽ viền tiêu chuẩn cho ghế thường còn trống.
 * @property vipSeatStroke Bút vẽ viền dày hơn tạo phân cấp trực quan cho ghế VIP còn trống.
 * @property coupleSeatStroke Bút vẽ viền cho ghế đôi liền khối còn trống.
 * @property reservedSeatStroke Bút vẽ viền mảnh nhẹ cho ghế đã đặt.
 * @property unavailableSeatStroke Bút vẽ viền nét đứt cho ghế không khả dụng.
 * @property focusRingStroke Bút vẽ vòng nhấn màu `#D84315` quanh ghế vừa chạm.
 * @property standardCorner Bán kính bo góc cho ghế thường (đơn vị thế giới).
 * @property vipCorner Bán kính bo góc cho ghế VIP (đơn vị thế giới).
 * @property coupleCorner Bán kính bo góc cho ghế đôi (đơn vị thế giới).
 * @property focusRingCorner Bán kính bo góc cho vòng nhấn quanh ghế vừa chạm (đơn vị thế giới).
 * @property aisleCorner Bán kính bo góc cho dải lối đi dọc (đơn vị thế giới).
 * @property detailCorner Bán kính bo góc cho thanh tựa và đệm ghế (đơn vị thế giới).
 * @property screenLabel Văn bản `MÀN CHIẾU` đã đo sẵn bằng [TextMeasurer].
 * @property rowLabels Bản đồ văn bản nhãn hàng `A–O` đã đo sẵn.
 * @property sectionLabels Bản đồ văn bản tiêu đề từng phân khu kèm giá VND đã đo sẵn.
 * @property seatNumberLabels Bản đồ 14 nhãn số ghế `1..14` đã đo sẵn theo cỡ chữ hệ thống hiện tại.
 *
 * Đầu ra:
 * Đối tượng bộ đệm bất biến tái sử dụng xuyên suốt các khung hình vẽ Canvas.
 */
class SeatMapResources private constructor(
    val screenArcPath: Path,
    val screenBackdropPath: Path,
    val screenLightLayers: List<Path>,
    val screenStroke: Stroke,
    val standardSeatStroke: Stroke,
    val vipSeatStroke: Stroke,
    val coupleSeatStroke: Stroke,
    val reservedSeatStroke: Stroke,
    val unavailableSeatStroke: Stroke,
    val focusRingStroke: Stroke,
    val standardCorner: CornerRadius,
    val vipCorner: CornerRadius,
    val coupleCorner: CornerRadius,
    val focusRingCorner: CornerRadius,
    val aisleCorner: CornerRadius,
    val detailCorner: CornerRadius,
    val screenLabel: TextLayoutResult,
    val rowLabels: Map<Char, TextLayoutResult>,
    val sectionLabels: Map<SeatSection, TextLayoutResult>,
    val seatNumberLabels: Map<Int, TextLayoutResult>,
) {
    /**
     * Nhà máy khởi tạo [SeatMapResources] từ hình học phòng chiếu và chuỗi tiếng Việt.
     *
     * Tác dụng:
     * Xây dựng đường cong màn chiếu và đo sẵn toàn bộ nhãn chữ một lần trước khi vào pha vẽ.
     *
     * Đầu vào:
     * Không lưu trạng thái nội bộ; nhận tham số qua hàm [create].
     *
     * Đầu ra:
     * Trả về thể hiện [SeatMapResources] hoàn chỉnh.
     */
    companion object {
        /**
         * Tạo bộ tài nguyên đồ họa và văn bản đã đo sẵn cho một [HallGeometry].
         *
         * Tác dụng:
         * Đo sẵn chữ màn chiếu, nhãn hàng A–O, tiêu đề ba phân khu kèm giá vé và 14 nhãn số ghế `1..14`,
         * đồng thời tạo trước các [Path] màn chiếu và [Stroke] ghế cùng vòng nhấn.
         *
         * Đầu vào:
         * @param geometry Hình học phòng chiếu chứa tọa độ màn chiếu và danh sách hàng/phân khu.
         * @param textMeasurer Công cụ đo văn bản Compose (`rememberTextMeasurer`).
         * @param screenLabelText Chuỗi tiếng Việt hiển thị dưới màn chiếu (ví dụ: `"MÀN CHIẾU"`).
         * @param sectionNames Bản đồ tên tiếng Việt cho từng [SeatSection] đọc từ `strings.xml`.
         *
         * Đầu ra:
         * @return Thể hiện [SeatMapResources] đã khởi tạo đầy đủ để truyền vào [SeatMapRenderer].
         */
        fun create(
            geometry: HallGeometry,
            textMeasurer: TextMeasurer,
            screenLabelText: String,
            sectionNames: Map<SeatSection, String>,
        ): SeatMapResources {
            val screenStyle = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.6.sp,
            )
            val sectionStyle = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.4.sp,
            )
            val rowStyle = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.sp,
            )
            val seatNumberStyle = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.sp,
                letterSpacing = 0.sp,
            )

            val measuredScreen = textMeasurer.measure(
                text = screenLabelText,
                style = screenStyle,
                softWrap = false,
                maxLines = 1,
            )
            val measuredRows = geometry.rowAnchors.associate { anchor ->
                anchor.rowLabel to textMeasurer.measure(
                    text = anchor.rowLabel.toString(),
                    style = rowStyle,
                    softWrap = false,
                    maxLines = 1,
                )
            }
            val measuredSections = SeatSection.entries.associateWith { section ->
                val title = sectionNames.getValue(section)
                val price = PriceFormatter.formatVnd(section.category.defaultPriceVnd)
                textMeasurer.measure(
                    text = "$title · $price",
                    style = sectionStyle,
                    softWrap = false,
                    maxLines = 1,
                )
            }
            val measuredSeatNumbers = (1..HallLayoutEngine.TOTAL_COLUMNS).associateWith { number ->
                textMeasurer.measure(
                    text = number.toString(),
                    style = seatNumberStyle,
                    softWrap = false,
                    maxLines = 1,
                )
            }

            return SeatMapResources(
                screenArcPath = buildScreenArcPath(geometry.screen),
                screenBackdropPath = buildScreenBackdropPath(geometry.screen),
                screenLightLayers = buildScreenLightLayers(geometry.screen, geometry.worldBounds),
                screenStroke = Stroke(width = 4.5f, cap = StrokeCap.Round),
                standardSeatStroke = Stroke(width = 1.5f),
                vipSeatStroke = Stroke(width = 2.2f),
                coupleSeatStroke = Stroke(width = 1.8f),
                reservedSeatStroke = Stroke(width = 1.0f),
                unavailableSeatStroke = Stroke(
                    width = 1.3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.5f, 2.5f)),
                ),
                focusRingStroke = Stroke(width = 2.2f),
                standardCorner = CornerRadius(5f, 5f),
                vipCorner = CornerRadius(6f, 6f),
                coupleCorner = CornerRadius(7f, 7f),
                focusRingCorner = CornerRadius(8f, 8f),
                aisleCorner = CornerRadius(4f, 4f),
                detailCorner = CornerRadius(1.5f, 1.5f),
                screenLabel = measuredScreen,
                rowLabels = measuredRows,
                sectionLabels = measuredSections,
                seatNumberLabels = measuredSeatNumbers,
            )
        }

        /**
         * Dựng đường cong bậc hai đại diện cho bề mặt màn chiếu.
         *
         * Tác dụng:
         * Tạo [Path] uốn nhẹ hướng về phía khán giả trong hệ tọa độ thế giới.
         *
         * Đầu vào:
         * @param screen Thông số hình học màn chiếu từ [HallGeometry].
         *
         * Đầu ra:
         * @return Đối tượng [Path] hở vẽ đường cong màn chiếu.
         */
        private fun buildScreenArcPath(screen: ScreenGeometry): Path = Path().apply {
            moveTo(screen.leftX, screen.baselineY)
            quadraticTo(
                x1 = screen.centerX,
                y1 = screen.arcPeakY,
                x2 = screen.rightX,
                y2 = screen.baselineY,
            )
        }

        /**
         * Dựng dải hình học phẳng nhẹ phía dưới đường cong màn chiếu (không sử dụng gradient).
         *
         * Tác dụng:
         * Tạo chiều sâu kiến trúc tối giản cho khu vực màn chiếu bằng một mảng màu trung tính phẳng
         * tuân thủ tuyệt đối quy tắc không gradient của Clean Ticket.
         *
         * Đầu vào:
         * @param screen Thông số hình học màn chiếu từ [HallGeometry].
         *
         * Đầu ra:
         * @return Đối tượng [Path] khép kín cho dải nền màn chiếu.
         */
        private fun buildScreenBackdropPath(screen: ScreenGeometry): Path = Path().apply {
            val bandThickness = 9f
            moveTo(screen.leftX + 4f, screen.baselineY + 1f)
            quadraticTo(
                x1 = screen.centerX,
                y1 = screen.arcPeakY + 1f,
                x2 = screen.rightX - 4f,
                y2 = screen.baselineY + 1f,
            )
            lineTo(screen.rightX - 14f, screen.baselineY + bandThickness)
            quadraticTo(
                x1 = screen.centerX,
                y1 = screen.arcPeakY + bandThickness,
                x2 = screen.leftX + 14f,
                y2 = screen.baselineY + bandThickness,
            )
            close()
        }

        /**
         * Dựng ba hình thang phẳng chồng nhau mô phỏng chùm sáng chiếu từ màn chiếu xuống các hàng ghế phía trước.
         *
         * Tác dụng:
         * Tạo cảm giác không gian rạp phim bằng các mảng màu trong suốt phẳng (không gradient). Cả ba lớp có
         * cạnh trên bám theo bề rộng màn chiếu và cùng độ nghiêng cạnh bên nhưng dài ngắn khác nhau, nên khi vẽ
         * chồng lên nhau chùm sáng đậm gần màn chiếu và nhạt dần theo bậc về phía khán giả; luôn nằm trong khung thế giới.
         *
         * Đầu vào:
         * @param screen Thông số hình học màn chiếu từ [HallGeometry].
         * @param worldBounds Khung bao toàn bộ phòng chiếu để giới hạn bề rộng cạnh dưới.
         *
         * Đầu ra:
         * @return Danh sách ba [Path] khép kín từ dài nhất đến ngắn nhất, tạo một lần duy nhất ngoài vòng vẽ.
         */
        private fun buildScreenLightLayers(screen: ScreenGeometry, worldBounds: Rect): List<Path> {
            val topY = screen.baselineY + 9f
            val maxBottomY = HallLayoutEngine.FIRST_ROW_TOP_Y + LIGHT_BEAM_ROWS * HallLayoutEngine.ROW_PITCH
            val maxDepth = maxBottomY - topY
            return LIGHT_BEAM_LAYER_FRACTIONS.map { fraction ->
                val bottomY = topY + maxDepth * fraction
                val spread = LIGHT_BEAM_MAX_SPREAD * fraction
                Path().apply {
                    moveTo(screen.leftX + 14f, topY)
                    lineTo(screen.rightX - 14f, topY)
                    lineTo((screen.rightX - 14f + spread).coerceAtMost(worldBounds.right), bottomY)
                    lineTo((screen.leftX + 14f - spread).coerceAtLeast(worldBounds.left), bottomY)
                    close()
                }
            }
        }

        /** Tỷ lệ độ dài của ba lớp chùm sáng so với lớp dài nhất. */
        private val LIGHT_BEAM_LAYER_FRACTIONS = listOf(1f, 0.62f, 0.3f)

        /** Độ loe ngang tối đa (đơn vị thế giới) ở cạnh dưới của lớp dài nhất. */
        private const val LIGHT_BEAM_MAX_SPREAD = 44f

        /** Số hàng ghế phía trước mà chùm sáng màn chiếu chiếu tới. */
        private const val LIGHT_BEAM_ROWS = 5f
    }
}
