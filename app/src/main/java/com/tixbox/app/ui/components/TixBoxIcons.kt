package com.tixbox.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Bộ biểu tượng vector tối giản đồng bộ với hệ thống thiết kế TixBox — Clean Ticket.
 *
 * Tác dụng:
 * Cung cấp các biểu tượng nét mảnh chuẩn 24 dp dựng trực tiếp bằng [ImageVector.Builder]
 * để không cần bổ sung thư viện ngoài `material-icons-extended` vào cấu hình Gradle.
 *
 * Đầu vào:
 * Không nhận tham số khởi tạo; truy xuất các biểu tượng qua thuộc tính tĩnh khởi tạo lười.
 *
 * Đầu ra:
 * Các đối tượng [ImageVector] dùng cho [SelectionBottomSheet] và các thanh công cụ UI.
 */
object TixBoxIcons {
    /** Biểu tượng mũi tên hướng lên để mở rộng Bottom Sheet. */
    val ChevronUp: ImageVector by lazy {
        buildStrokeIcon(name = "ChevronUp") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 15f)
                lineTo(12f, 9f)
                lineTo(18f, 15f)
            }
        }
    }

    /** Biểu tượng mũi tên hướng xuống để thu gọn Bottom Sheet. */
    val ChevronDown: ImageVector by lazy {
        buildStrokeIcon(name = "ChevronDown") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    /** Biểu tượng dấu nhân để bỏ chọn từng ghế hoặc đóng bảng nổi. */
    val Close: ImageVector by lazy {
        buildStrokeIcon(name = "Close") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    /** Biểu tượng tâm ngắm để định vị nhanh một ghế trên sơ đồ Canvas. */
    val Locate: ImageVector by lazy {
        buildStrokeIcon(name = "Locate") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                // Vòng tròn trung tâm.
                moveTo(12f, 6.5f)
                arcTo(5.5f, 5.5f, 0f, true, true, 11.99f, 6.5f)
                // Bốn vạch tâm ngắm.
                moveTo(12f, 3f)
                lineTo(12f, 5.5f)
                moveTo(12f, 18.5f)
                lineTo(12f, 21f)
                moveTo(3f, 12f)
                lineTo(5.5f, 12f)
                moveTo(18.5f, 12f)
                lineTo(21f, 12f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 10.3f)
                arcTo(1.7f, 1.7f, 0f, true, true, 11.99f, 10.3f)
                close()
            }
        }
    }

    /** Biểu tượng dấu tích gọn cho trạng thái đã chọn. */
    val Check: ImageVector by lazy {
        buildStrokeIcon(name = "Check") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 12.5f)
                lineTo(10f, 17f)
                lineTo(18.5f, 7.5f)
            }
        }
    }

    /** Biểu tượng thông tin hình tròn có chữ i để đóng/mở bảng chú thích sơ đồ. */
    val Info: ImageVector by lazy {
        buildStrokeIcon(name = "Info") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                moveTo(12f, 11f)
                lineTo(12f, 16.5f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7.1f)
                arcTo(1.1f, 1.1f, 0f, true, true, 11.99f, 7.1f)
                close()
            }
        }
    }

    /** Biểu tượng căn khung bốn góc để đặt lại góc nhìn vừa khít toàn phòng chiếu. */
    val ResetView: ImageVector by lazy {
        buildStrokeIcon(name = "ResetView") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Bốn góc khung căn vừa màn hình.
                moveTo(4f, 8.5f)
                lineTo(4f, 5f)
                lineTo(7.5f, 5f)
                moveTo(16.5f, 5f)
                lineTo(20f, 5f)
                lineTo(20f, 8.5f)
                moveTo(20f, 15.5f)
                lineTo(20f, 19f)
                lineTo(16.5f, 19f)
                moveTo(7.5f, 19f)
                lineTo(4f, 19f)
                lineTo(4f, 15.5f)
                // Điểm trung tâm.
                moveTo(9.5f, 12f)
                lineTo(14.5f, 12f)
                moveTo(12f, 9.5f)
                lineTo(12f, 14.5f)
            }
        }
    }

    /** Biểu tượng hình tròn nửa sáng nửa tối biểu thị chế độ giao diện theo hệ thống. */
    val ThemeAuto: ImageVector by lazy {
        buildStrokeIcon(name = "ThemeAuto") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 4.5f)
                arcTo(7.5f, 7.5f, 0f, false, true, 12f, 19.5f)
                close()
            }
        }
    }

    /** Biểu tượng mặt trời nét mảnh biểu thị chế độ giao diện sáng. */
    val Sun: ImageVector by lazy {
        buildStrokeIcon(name = "Sun") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 7.5f)
                arcTo(4.5f, 4.5f, 0f, true, true, 11.99f, 7.5f)
                moveTo(12f, 2.5f)
                lineTo(12f, 4.5f)
                moveTo(12f, 19.5f)
                lineTo(12f, 21.5f)
                moveTo(2.5f, 12f)
                lineTo(4.5f, 12f)
                moveTo(19.5f, 12f)
                lineTo(21.5f, 12f)
                moveTo(5.3f, 5.3f)
                lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f)
                lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f)
                lineTo(17.3f, 6.7f)
                moveTo(6.7f, 17.3f)
                lineTo(5.3f, 18.7f)
            }
        }
    }

    /** Biểu tượng trăng lưỡi liềm nét mảnh biểu thị chế độ giao diện tối. */
    val Moon: ImageVector by lazy {
        buildStrokeIcon(name = "Moon") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19.5f, 14.5f)
                arcTo(7.5f, 7.5f, 0f, true, true, 9.5f, 4.5f)
                arcTo(6f, 6f, 0f, false, false, 19.5f, 14.5f)
                close()
            }
        }
    }

    /**
     * Hàm tiện ích khởi tạo [ImageVector] chuẩn 24×24 dp dùng chung cho toàn bộ icon.
     *
     * Tác dụng:
     * Tránh lặp lại cấu hình khung nhìn `24f × 24f` khi định nghĩa từng biểu tượng vector.
     *
     * Đầu vào:
     * @param name Tên định danh của biểu tượng vector.
     * @param block Khối dựng các đường vẽ `path` bên trong [ImageVector.Builder].
     *
     * Đầu ra:
     * @return Thể hiện [ImageVector] đã hoàn thiện.
     */
    private inline fun buildStrokeIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()
}
