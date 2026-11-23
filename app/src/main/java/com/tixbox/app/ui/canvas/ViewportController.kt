package com.tixbox.app.ui.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.tixbox.app.geometry.ViewportBounds
import com.tixbox.app.geometry.ViewportState

/**
 * Bộ điều khiển góc nhìn (camera) của sơ đồ phòng chiếu ở tầng giao diện.
 *
 * Tác dụng:
 * Quản lý trạng thái pan/zoom ([viewport]) và ràng buộc khung nhìn ([bounds]) tách biệt
 * khỏi dữ liệu nghiệp vụ trong `ViewModel`. Thuộc tính [viewport] chỉ nên được đọc bên trong
 * pha vẽ (`DrawScope`) và callback cử chỉ để tránh kích hoạt recomposition khi người dùng kéo/phóng.
 *
 * Đầu vào:
 * Khởi tạo không tham số; nhận cập nhật khung nhìn qua [updateBounds] và cử chỉ qua [applyTransform].
 *
 * Đầu ra:
 * Duy trì [viewport] luôn hợp lệ trong phạm vi [bounds].
 */
@Stable
class ViewportController {
    /** Trạng thái phóng và dịch chuyển hiện tại của sơ đồ trên Canvas. */
    var viewport: ViewportState by mutableStateOf(ViewportState.Identity)
        private set

    /** Ràng buộc khung nhìn hiện tại, hoặc `null` trước lần bố trí kích thước đầu tiên của Canvas. */
    var bounds: ViewportBounds? by mutableStateOf(null)
        private set

    /**
     * Cập nhật ràng buộc khung nhìn khi kích thước Canvas hoặc hình học thay đổi.
     *
     * Tác dụng:
     * Chỉ đặt lại [viewport] về [ViewportBounds.defaultViewport] khi chưa có ràng buộc trước đó
     * hoặc khi [newBounds] thực sự khác [bounds] (ví dụ xoay màn hình hay thay đổi kích thước khung nhìn).
     * Mọi lần gọi lặp lại với cùng [newBounds] đều bỏ qua để bảo toàn góc nhìn đang phóng/kéo.
     *
     * Đầu vào:
     * @param newBounds Ràng buộc khung nhìn mới tính từ `worldBounds` và `viewportRect` thực tế.
     *
     * Đầu ra:
     * Cập nhật [bounds] và [viewport] nếu kích thước thực sự thay đổi; ngược lại không làm gì.
     */
    fun updateBounds(newBounds: ViewportBounds) {
        if (newBounds == bounds) return
        bounds = newBounds
        viewport = newBounds.defaultViewport()
    }

    /**
     * Áp dụng một bước cử chỉ kéo một ngón hoặc phóng/thu hai ngón lên góc nhìn hiện tại.
     *
     * Tác dụng:
     * Gọi [ViewportState.zoomAndPan] quanh tâm [previousCentroid] rồi áp kẹp biên hai trục
     * bằng [ViewportBounds.clamp] để sơ đồ luôn nằm trong giới hạn hợp lệ.
     *
     * Đầu vào:
     * @param previousCentroid Tâm các ngón tay ở khung sự kiện trước, tính bằng pixel.
     * @param panDelta Độ dịch chuyển tâm cử chỉ giữa khung trước và khung hiện tại, tính bằng pixel.
     * @param zoomFactor Hệ số phóng/thu tương đối giữa hai khung sự kiện.
     *
     * Đầu ra:
     * Cập nhật [viewport] sang trạng thái mới đã kẹp biên; bỏ qua nếu [bounds] chưa sẵn sàng.
     */
    fun applyTransform(
        previousCentroid: Offset,
        panDelta: Offset,
        zoomFactor: Float,
    ) {
        val currentBounds = bounds ?: return
        val candidate = viewport.zoomAndPan(
            previousCentroid = previousCentroid,
            panDelta = panDelta,
            zoomFactor = zoomFactor,
            minScale = currentBounds.minScale,
            maxScale = currentBounds.maxScale,
        )
        viewport = currentBounds.clamp(candidate)
    }
}

/**
 * Tạo và ghi nhớ một thể hiện [ViewportController] gắn với vòng đời Composable hiện tại.
 *
 * Tác dụng:
 * Bảo toàn trạng thái camera giữa các lần recomposition của màn hình sơ đồ ghế.
 *
 * Đầu vào:
 * Không nhận tham số.
 *
 * Đầu ra:
 * @return Thể hiện [ViewportController] được lưu đệm bằng `remember`.
 */
@Composable
fun rememberViewportController(): ViewportController = remember { ViewportController() }
