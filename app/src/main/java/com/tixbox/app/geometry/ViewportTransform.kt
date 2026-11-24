package com.tixbox.app.geometry

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.max
import kotlin.math.min

/**
 * Trạng thái biến đổi tuyến tính giữa hệ tọa độ thế giới (world) và tọa độ màn hình (screen).
 *
 * Tác dụng:
 * Đóng gói tỷ lệ phóng [scale] và độ dịch chuyển [offset] dùng chung giữa lớp vẽ Canvas
 * và bộ hit-testing theo hai công thức khả nghịch:
 * `worldToScreen(w) = w * scale + offset` và `screenToWorld(p) = (p - offset) / scale`.
 *
 * Đầu vào:
 * @property scale Tỷ lệ phóng từ đơn vị thế giới sang pixel màn hình, bắt buộc lớn hơn 0.
 * @property offset Độ dịch chuyển tính bằng pixel màn hình đặt gốc tọa độ thế giới `(0, 0)`.
 *
 * Đầu ra:
 * Thể hiện bất biến phục vụ biến đổi điểm, hình chữ nhật và bước cử chỉ pan/zoom quanh tâm.
 */
data class ViewportState(
    val scale: Float = 1f,
    val offset: Offset = Offset.Zero,
) {
    init {
        require(scale.isFinite() && scale > 0f) {
            "Tỷ lệ phóng phải hữu hạn và lớn hơn 0, nhận được $scale."
        }
        require(offset.x.isFinite() && offset.y.isFinite()) {
            "Độ dịch chuyển viewport phải hữu hạn, nhận được $offset."
        }
    }

    /**
     * Chuyển đổi một điểm từ hệ tọa độ thế giới sang tọa độ pixel trên màn hình.
     *
     * Tác dụng:
     * Áp dụng phép biến đổi `screen = world * scale + offset`, khớp tuyệt đối với ma trận
     * `translate(offset)` rồi `scale(scale, pivot = Offset.Zero)` của Canvas.
     *
     * Đầu vào:
     * @param worldPoint Tọa độ điểm trong hệ tọa độ thế giới.
     *
     * Đầu ra:
     * @return Tọa độ điểm tương ứng tính bằng pixel trên màn hình.
     */
    fun worldToScreen(worldPoint: Offset): Offset = Offset(
        x = worldPoint.x * scale + offset.x,
        y = worldPoint.y * scale + offset.y,
    )

    /**
     * Chuyển đổi một điểm từ tọa độ pixel trên màn hình về hệ tọa độ thế giới.
     *
     * Tác dụng:
     * Thực hiện phép nghịch đảo `world = (screen - offset) / scale` để kiểm tra chạm ghế
     * và xác định điểm neo khi phóng thu.
     *
     * Đầu vào:
     * @param screenPoint Tọa độ điểm trên màn hình, tính bằng pixel.
     *
     * Đầu ra:
     * @return Tọa độ tương ứng trong hệ tọa độ thế giới.
     */
    fun screenToWorld(screenPoint: Offset): Offset = Offset(
        x = (screenPoint.x - offset.x) / scale,
        y = (screenPoint.y - offset.y) / scale,
    )

    /**
     * Chuyển đổi một hình chữ nhật từ hệ tọa độ thế giới sang tọa độ pixel màn hình.
     *
     * Tác dụng:
     * Biến đổi đồng thời góc trên-trái và dưới-phải để xác định vùng chiếm dụng thực tế
     * của sơ đồ hoặc của một ghế trên màn hình.
     *
     * Đầu vào:
     * @param worldRect Hình chữ nhật trong hệ tọa độ thế giới.
     *
     * Đầu ra:
     * @return Hình chữ nhật tương ứng tính bằng pixel trên màn hình.
     */
    fun worldToScreen(worldRect: Rect): Rect = Rect(
        topLeft = worldToScreen(worldRect.topLeft),
        bottomRight = worldToScreen(worldRect.bottomRight),
    )

    /**
     * Chuyển đổi một hình chữ nhật trên màn hình về hệ tọa độ thế giới.
     *
     * Tác dụng:
     * Tính khung nhìn thế giới `visibleWorld` dùng để cắt lọc (culling) các ghế ngoài màn hình
     * khi phóng to sơ đồ.
     *
     * Đầu vào:
     * @param screenRect Hình chữ nhật vùng nhìn trên màn hình, tính bằng pixel.
     *
     * Đầu ra:
     * @return Hình chữ nhật tương ứng trong hệ tọa độ thế giới.
     */
    fun screenToWorld(screenRect: Rect): Rect = Rect(
        topLeft = screenToWorld(screenRect.topLeft),
        bottomRight = screenToWorld(screenRect.bottomRight),
    )

    /**
     * Tính hình chữ nhật vùng nhìn hiện tại của Canvas trong hệ tọa độ thế giới.
     *
     * Tác dụng:
     * Dùng chung một định nghĩa vùng nhìn `visibleWorld` cho cả lớp vẽ ([com.tixbox.app.ui.canvas.SeatMapRenderer])
     * và luồng kiểm tra chạm ([SeatHitTester]) để ghế khuất hoàn toàn ngoài biên Canvas không bao giờ
     * nhận chạm nhầm qua phần dung sai mở rộng.
     *
     * Đầu vào:
     * @param canvasWidth Chiều rộng hiện tại của bề mặt Canvas, tính bằng pixel (`> 0`).
     * @param canvasHeight Chiều cao hiện tại của bề mặt Canvas, tính bằng pixel (`> 0`).
     *
     * Đầu ra:
     * @return Hình chữ nhật [Rect] tương ứng với khung `[0..canvasWidth] × [0..canvasHeight]` trong tọa độ thế giới.
     */
    fun visibleWorldRect(canvasWidth: Float, canvasHeight: Float): Rect =
        screenToWorld(Rect(left = 0f, top = 0f, right = canvasWidth, bottom = canvasHeight))

    /**
     * Tính trạng thái viewport mới sau một bước kết hợp kéo (pan) và phóng/thu (pinch-zoom).
     *
     * Tác dụng:
     * Giữ điểm thế giới nằm dưới tâm hai ngón ở khung trước ([previousCentroid]) đi theo đúng
     * tới tâm mới (`previousCentroid + panDelta`) ở tỷ lệ phóng đã kẹp trong `[minScale, maxScale]`,
     * tránh cộng đôi độ dịch chuyển khi vừa kéo vừa phóng.
     *
     * Đầu vào:
     * @param previousCentroid Tâm các ngón tay ở sự kiện trước (`calculateCentroid(useCurrent = false)`), tính bằng pixel.
     * @param panDelta Độ dịch chuyển tâm cử chỉ giữa khung trước và khung hiện tại, tính bằng pixel.
     * @param zoomFactor Hệ số thay đổi khoảng cách giữa hai ngón tay (`> 0`).
     * @param minScale Tỷ lệ phóng tối thiểu cho phép (`> 0`).
     * @param maxScale Tỷ lệ phóng tối đa cho phép (`>= minScale`).
     *
     * Đầu ra:
     * @return Trạng thái [ViewportState] mới chưa áp ràng buộc biên vị trí.
     */
    fun zoomAndPan(
        previousCentroid: Offset,
        panDelta: Offset,
        zoomFactor: Float,
        minScale: Float,
        maxScale: Float,
    ): ViewportState {
        require(minScale > 0f && maxScale >= minScale) {
            "Khoảng tỷ lệ phóng không hợp lệ: [$minScale, $maxScale]."
        }
        val safeZoom = if (zoomFactor.isFinite() && zoomFactor > 0f) zoomFactor else 1f
        val newScale = (scale * safeZoom).coerceIn(minScale, maxScale)
        val anchorWorld = screenToWorld(previousCentroid)
        val newOffset = Offset(
            x = (previousCentroid.x + panDelta.x) - anchorWorld.x * newScale,
            y = (previousCentroid.y + panDelta.y) - anchorWorld.y * newScale,
        )
        return ViewportState(scale = newScale, offset = newOffset)
    }

    /**
     * Các giá trị hằng số dùng chung cho [ViewportState].
     *
     * Tác dụng:
     * Cung cấp trạng thái đồng nhất mặc định trước khi Canvas hoàn tất phép đo kích thước đầu tiên.
     *
     * Đầu vào:
     * Không nhận tham số khởi tạo.
     *
     * Đầu ra:
     * Thể hiện [Identity] với `scale = 1f` và `offset = Offset.Zero`.
     */
    companion object {
        /** Trạng thái đồng nhất (`scale = 1f`, `offset = (0, 0)`). */
        val Identity: ViewportState = ViewportState()

        /**
         * Nội suy tuyến tính giữa hai trạng thái [ViewportState] phục vụ animation camera mượt.
         *
         * Tác dụng:
         * Tính tỷ lệ phóng và độ dịch chuyển trung gian theo tham số [fraction] (`0f..1f`)
         * dùng cho thao tác định vị ghế (`focusOn`) và đặt lại góc nhìn (`resetView`).
         *
         * Đầu vào:
         * @param start Trạng thái camera lúc bắt đầu hoạt ảnh.
         * @param target Trạng thái camera đích.
         * @param fraction Tiến độ nội suy trong khoảng `[0f, 1f]`.
         *
         * Đầu ra:
         * @return Trạng thái [ViewportState] trung gian tại thời điểm [fraction].
         */
        fun lerp(start: ViewportState, target: ViewportState, fraction: Float): ViewportState {
            val t = fraction.coerceIn(0f, 1f)
            return ViewportState(
                scale = start.scale + (target.scale - start.scale) * t,
                offset = Offset(
                    x = start.offset.x + (target.offset.x - start.offset.x) * t,
                    y = start.offset.y + (target.offset.y - start.offset.y) * t,
                ),
            )
        }
    }
}

/**
 * Ràng buộc tỷ lệ phóng và biên dịch chuyển cho một sơ đồ trong khung nhìn màn hình.
 *
 * Tác dụng:
 * Tính tỷ lệ vừa khít mặc định [fitScale], khoảng phóng `[minScale, maxScale]` (từ `0.8x` đến `5.0x`
 * tỷ lệ vừa khít), góc nhìn mặc định căn giữa và phép kẹp biên độc lập trên hai trục X, Y
 * sao cho sơ đồ không bao giờ bị kéo ra khỏi vùng hiển thị.
 *
 * Đầu vào:
 * @property worldBounds Khung bao toàn bộ phòng chiếu trong hệ tọa độ thế giới (đã gồm lề nền `CANVAS_PADDING`).
 * @property viewportRect Vùng hiển thị hợp lệ trên Canvas tính bằng pixel (đã trừ lề ngoài và phần che đáy nếu có).
 *
 * Đầu ra:
 * Đối tượng ràng buộc bất biến dùng để tính [defaultViewport] và kẹp [ViewportState] qua [clamp].
 */
data class ViewportBounds(
    val worldBounds: Rect,
    val viewportRect: Rect,
) {
    init {
        require(worldBounds.width > 0f && worldBounds.height > 0f) {
            "Kích thước worldBounds phải dương: $worldBounds."
        }
        require(viewportRect.width > 0f && viewportRect.height > 0f) {
            "Kích thước viewportRect phải dương: $viewportRect."
        }
    }

    /** Tỷ lệ vừa khít toàn bộ sơ đồ vào bên trong [viewportRect]. */
    val fitScale: Float = min(
        viewportRect.width / worldBounds.width,
        viewportRect.height / worldBounds.height,
    )

    /** Tỷ lệ thu nhỏ tối thiểu bằng `0.8` lần [fitScale]. */
    val minScale: Float = fitScale * MIN_SCALE_MULTIPLIER

    /** Tỷ lệ phóng to tối đa bằng `5.0` lần [fitScale]. */
    val maxScale: Float = fitScale * MAX_SCALE_MULTIPLIER

    /**
     * Tính trạng thái góc nhìn mặc định vừa khít và căn giữa sơ đồ trong [viewportRect].
     *
     * Tác dụng:
     * Đưa tâm của [worldBounds] trùng khớp tâm của [viewportRect] ở đúng tỷ lệ [fitScale].
     *
     * Đầu vào:
     * Sử dụng [worldBounds], [viewportRect] và [fitScale] của đối tượng.
     *
     * Đầu ra:
     * @return Trạng thái [ViewportState] mặc định hợp lệ và đã căn giữa.
     */
    fun defaultViewport(): ViewportState {
        val defaultOffset = Offset(
            x = viewportRect.center.x - worldBounds.center.x * fitScale,
            y = viewportRect.center.y - worldBounds.center.y * fitScale,
        )
        return ViewportState(scale = fitScale, offset = defaultOffset)
    }

    /**
     * Tính trạng thái góc nhìn đưa điểm thế giới [worldPoint] vào giữa [viewportRect] ở tỷ lệ [targetScale],
     * sau đó kẹp biên hợp lệ hai trục.
     *
     * Tác dụng:
     * Phục vụ thao tác định vị ghế từ Bottom Sheet: các ghế ở giữa phòng sẽ nằm đúng tâm khung nhìn,
     * còn ghế sát biên/cuối sơ đồ (như `O7`) được kẹp mượt sát biên để toàn bộ ghế luôn hiển thị phía trên sheet.
     *
     * Đầu vào:
     * @param worldPoint Điểm đích trong hệ tọa độ thế giới (ví dụ tâm khung ghế).
     * @param targetScale Tỷ lệ phóng mong muốn (tự động kẹp vào `[minScale, maxScale]`).
     *
     * Đầu ra:
     * @return Trạng thái [ViewportState] đã kẹp hợp lệ trong [ViewportBounds].
     */
    fun centeredOn(worldPoint: Offset, targetScale: Float): ViewportState {
        val clampedScale = targetScale.coerceIn(minScale, maxScale)
        val rawOffset = Offset(
            x = viewportRect.center.x - worldPoint.x * clampedScale,
            y = viewportRect.center.y - worldPoint.y * clampedScale,
        )
        return clamp(ViewportState(scale = clampedScale, offset = rawOffset))
    }

    /**
     * Ràng buộc một [ViewportState] vào đúng giới hạn phóng và giới hạn biên độc lập từng trục.
     *
     * Tác dụng:
     * Kẹp tỷ lệ về `[minScale, maxScale]` trước, sau đó kẹp độc lập `offset.x` và `offset.y`
     * bằng [clampAxis] để trục chạm biên dừng mượt tại mép mà không làm sai lệch trục còn lại.
     *
     * Đầu vào:
     * @param viewport Trạng thái viewport thô cần kẹp biên.
     *
     * Đầu ra:
     * @return Trạng thái [ViewportState] đã thỏa mãn toàn bộ giới hạn phóng và biên hai trục.
     */
    fun clamp(viewport: ViewportState): ViewportState {
        val clampedScale = viewport.scale.coerceIn(minScale, maxScale)
        val clampedX = clampAxis(
            offset = viewport.offset.x,
            worldStart = worldBounds.left,
            worldEnd = worldBounds.right,
            viewStart = viewportRect.left,
            viewEnd = viewportRect.right,
            scale = clampedScale,
        )
        val clampedY = clampAxis(
            offset = viewport.offset.y,
            worldStart = worldBounds.top,
            worldEnd = worldBounds.bottom,
            viewStart = viewportRect.top,
            viewEnd = viewportRect.bottom,
            scale = clampedScale,
        )
        return ViewportState(
            scale = clampedScale,
            offset = Offset(clampedX, clampedY),
        )
    }

    /**
     * Kẹp độ dịch chuyển trên một trục đơn lẻ với biên sát [worldBounds] (`edgeMargin = 0f`).
     *
     * Tác dụng:
     * Áp dụng công thức liên tục `lo = min(viewStart - worldStart * s, viewEnd - worldEnd * s)`
     * và `hi = max(...)`: khi kích thước sơ đồ nhỏ hơn khung nhìn thì sơ đồ nằm trọn bên trong;
     * khi lớn hơn khung nhìn thì sơ đồ luôn phủ kín suốt trục đó.
     *
     * Đầu vào:
     * @param offset Độ dịch chuyển thô trên trục cần kẹp (pixel).
     * @param worldStart Biên đầu của sơ đồ trên trục đang xét (world).
     * @param worldEnd Biên cuối của sơ đồ trên trục đang xét (world).
     * @param viewStart Biên đầu của khung nhìn trên trục đang xét (pixel).
     * @param viewEnd Biên cuối của khung nhìn trên trục đang xét (pixel).
     * @param scale Tỷ lệ phóng hiện tại đã kẹp.
     *
     * Đầu ra:
     * @return Độ dịch chuyển đã được ràng buộc hợp lệ trên trục đang xét (pixel).
     */
    private fun clampAxis(
        offset: Float,
        worldStart: Float,
        worldEnd: Float,
        viewStart: Float,
        viewEnd: Float,
        scale: Float,
    ): Float {
        val alignStart = viewStart - worldStart * scale
        val alignEnd = viewEnd - worldEnd * scale
        val minOffset = min(alignStart, alignEnd)
        val maxOffset = max(alignStart, alignEnd)
        return offset.coerceIn(minOffset, maxOffset)
    }

    /**
     * Các hệ số giới hạn tỷ lệ phóng chuẩn của TixBox.
     *
     * Tác dụng:
     * Cố định tỷ lệ thu tối thiểu `0.8x` và phóng tối đa `5.0x` so với tỷ lệ vừa khít.
     *
     * Đầu vào:
     * Không nhận tham số khởi tạo.
     *
     * Đầu ra:
     * Hai hằng số hệ số phóng dùng trong [ViewportBounds] và kiểm thử đơn vị.
     */
    companion object {
        /** Hệ số thu nhỏ tối thiểu so với [fitScale]. */
        const val MIN_SCALE_MULTIPLIER = 0.8f

        /** Hệ số phóng to tối đa so với [fitScale]. */
        const val MAX_SCALE_MULTIPLIER = 5.0f
    }
}
