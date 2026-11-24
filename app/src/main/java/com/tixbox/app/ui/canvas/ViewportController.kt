package com.tixbox.app.ui.canvas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.tixbox.app.geometry.ViewportBounds
import com.tixbox.app.geometry.ViewportState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Bộ điều khiển góc nhìn (camera) của sơ đồ phòng chiếu ở tầng giao diện.
 *
 * Tác dụng:
 * Quản lý trạng thái pan/zoom ([viewport]), ràng buộc khung nhìn ([bounds]), hoạt ảnh định vị
 * ghế ([focusOn]) và vòng nhấn lan nhẹ ([focusPulse]) tách biệt khỏi dữ liệu nghiệp vụ trong `ViewModel`.
 * Thuộc tính [viewport] và [focusPulse] chỉ được đọc trong pha vẽ (`DrawScope`) và callback cử chỉ
 * để không gây recomposition trong suốt quá trình kéo/phóng hoặc hoạt ảnh.
 *
 * Đầu vào:
 * @property scope [CoroutineScope] dùng để chạy hoạt ảnh mượt; có thể là `null` trong kiểm thử JVM thuần.
 *
 * Đầu ra:
 * Duy trì [viewport] luôn hợp lệ trong [bounds] ở mọi bước cử chỉ cũng như mọi khung hình hoạt ảnh.
 */
@Stable
class ViewportController(
    private val scope: CoroutineScope? = null,
) {
    /** Trạng thái phóng và dịch chuyển hiện tại của sơ đồ trên Canvas. */
    var viewport: ViewportState by mutableStateOf(ViewportState.Identity)
        private set

    /** Ràng buộc khung nhìn hiện tại, hoặc `null` trước lần bố trí kích thước đầu tiên của Canvas. */
    var bounds: ViewportBounds? by mutableStateOf(null)
        private set

    /** Tiến độ vòng nhấn định vị ghế (`0f → 1f`; giá trị `1f` biểu thị không hiển thị vòng lan). */
    val focusPulse: Animatable<Float, *> = Animatable(1f)

    /** Tác vụ coroutine của hoạt ảnh camera hiện hành (định vị hoặc đặt lại góc nhìn). */
    private var cameraAnimationJob: Job? = null

    /** Tác vụ coroutine của hiệu ứng vòng nhấn định vị hiện hành. */
    private var pulseAnimationJob: Job? = null

    /**
     * Hủy ngay lập tức hoạt ảnh camera đang chạy và giữ nguyên góc nhìn tại khung hình hiện tại.
     *
     * Tác dụng:
     * Được gọi ngay khi Canvas nhận một thao tác `down` hợp lệ để người dùng giành lại quyền điều khiển
     * tức thì, đồng thời cho phép tap trúng chính xác ghế đang hiển thị tại thời điểm dừng.
     *
     * Đầu vào:
     * Không nhận tham số.
     *
     * Đầu ra:
     * Hủy [cameraAnimationJob] mà không làm thay đổi [viewport].
     */
    fun cancelAnimation() {
        cameraAnimationJob?.cancel()
        cameraAnimationJob = null
    }

    /**
     * Cập nhật ràng buộc khung nhìn khi kích thước Canvas hoặc hình học thực sự thay đổi.
     *
     * Tác dụng:
     * Chỉ hủy mọi hoạt ảnh đang chạy và đặt lại [viewport] về [ViewportBounds.defaultViewport]
     * khi chưa có ràng buộc trước đó hoặc khi [newBounds] khác [bounds] (ví dụ xoay màn hình).
     * Bỏ qua hoàn toàn nếu [newBounds] bằng [bounds] để bảo toàn góc nhìn đang kéo/phóng.
     *
     * Đầu vào:
     * @param newBounds Ràng buộc khung nhìn mới tính từ `worldBounds` và `viewportRect` phía trên sheet thu gọn.
     *
     * Đầu ra:
     * Cập nhật [bounds] và [viewport] khi khung nhìn đổi; ngược lại giữ nguyên.
     */
    fun updateBounds(newBounds: ViewportBounds) {
        if (newBounds == bounds) return
        cancelAnimation()
        pulseAnimationJob?.cancel()
        pulseAnimationJob = null
        bounds = newBounds
        viewport = newBounds.defaultViewport()
    }

    /**
     * Áp dụng một bước cử chỉ kéo một ngón hoặc phóng/thu hai ngón lên góc nhìn hiện tại.
     *
     * Tác dụng:
     * Hủy mọi hoạt ảnh camera đang chạy, gọi [ViewportState.zoomAndPan] quanh tâm [previousCentroid]
     * rồi áp kẹp biên hai trục bằng [ViewportBounds.clamp].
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
        cancelAnimation()
        val candidate = viewport.zoomAndPan(
            previousCentroid = previousCentroid,
            panDelta = panDelta,
            zoomFactor = zoomFactor,
            minScale = currentBounds.minScale,
            maxScale = currentBounds.maxScale,
        )
        viewport = currentBounds.clamp(candidate)
    }

    /**
     * Di chuyển và phóng mượt camera tới khung ghế [seatRect] trong vùng nhìn phía trên Bottom Sheet.
     *
     * Tác dụng:
     * Tính đích phóng ít nhất `2.5x fitScale` (hoặc giữ nguyên nếu đang phóng lớn hơn),
     * đưa tâm ghế về tâm `viewportRect` có kẹp biên hai trục (bảo đảm ghế cuối như `O7` nằm trọn
     * phía trên sheet thu gọn), chạy hoạt ảnh kẹp biên ở từng khung và kích hoạt vòng nhấn định vị.
     *
     * Đầu vào:
     * @param seatRect Hình chữ nhật của ghế cần định vị trong hệ tọa độ thế giới.
     *
     * Đầu ra:
     * Chuyển mượt [viewport] tới vị trí định vị ghế và chạy hiệu ứng vòng nhấn [focusPulse].
     */
    fun focusOn(seatRect: Rect) {
        val currentBounds = bounds ?: return
        val targetScale = max(
            viewport.scale,
            currentBounds.fitScale * FOCUS_SCALE_MULTIPLIER,
        ).coerceIn(currentBounds.minScale, currentBounds.maxScale)
        val target = currentBounds.centeredOn(
            worldPoint = seatRect.center,
            targetScale = targetScale,
        )
        animateViewportTo(target = target)
        triggerFocusPulse()
    }

    /**
     * Đưa mượt camera về góc nhìn toàn cảnh vừa khít phòng chiếu ([ViewportBounds.defaultViewport]).
     *
     * Tác dụng:
     * Chỉ điều khiển góc nhìn camera bằng hoạt ảnh mượt có kẹp biên từng khung hình (và dừng ngay
     * nếu người dùng chạm màn hình giữa chừng); không bao giờ tự xóa danh sách ghế đang chọn,
     * bộ lọc hay trạng thái phản hồi chạm.
     *
     * Đầu vào:
     * Sử dụng [bounds] hiện tại để xác định trạng thái vừa khít mặc định.
     *
     * Đầu ra:
     * Chuyển mượt [viewport] về [ViewportBounds.defaultViewport] nếu [bounds] đã sẵn sàng.
     */
    fun resetView() {
        val currentBounds = bounds ?: return
        animateViewportTo(target = currentBounds.defaultViewport())
    }

    /**
     * Chạy hoạt ảnh nội suy camera từ trạng thái hiện tại đến [target] có kẹp biên ở từng khung hình.
     *
     * Tác dụng:
     * Bảo đảm mọi trạng thái trung gian trong suốt hoạt ảnh đều nằm trong [bounds]; nếu không có
     * [scope] (trong kiểm thử JVM thuần) thì nhảy trực tiếp sang đích đã kẹp biên.
     *
     * Đầu vào:
     * @param target Trạng thái [ViewportState] đích mong muốn.
     *
     * Đầu ra:
     * Cập nhật dần [viewport] theo tiến độ hoạt ảnh hoặc dừng ngay khi [cancelAnimation] được gọi.
     */
    internal fun animateViewportTo(target: ViewportState) {
        cancelAnimation()
        val start = viewport
        val coroutineScope = scope
        if (coroutineScope == null) {
            viewport = bounds?.clamp(target) ?: target
            return
        }
        cameraAnimationJob = coroutineScope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = CAMERA_ANIMATION_DURATION_MS,
                    easing = FastOutSlowInEasing,
                ),
            ) { progress, _ ->
                val activeBounds = bounds ?: return@animate
                val interpolated = ViewportState.lerp(start, target, progress)
                viewport = activeBounds.clamp(interpolated)
            }
            cameraAnimationJob = null
        }
    }

    /**
     * Kích hoạt hai nhịp lan vòng nhấn `#D84315` quanh ghế vừa được định vị từ Bottom Sheet.
     *
     * Tác dụng:
     * Giúp người dùng nhận ra tức thì vị trí ghế sau khi camera di chuyển tới.
     *
     * Đầu vào:
     * Sử dụng [scope] và [focusPulse] của bộ điều khiển.
     *
     * Đầu ra:
     * Chạy hoạt ảnh [focusPulse] từ `0f` tới `1f` hai lần liên tiếp.
     */
    private fun triggerFocusPulse() {
        val coroutineScope = scope ?: return
        pulseAnimationJob?.cancel()
        pulseAnimationJob = coroutineScope.launch {
            repeat(FOCUS_PULSE_COUNT) {
                focusPulse.snapTo(0f)
                focusPulse.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = FOCUS_PULSE_DURATION_MS),
                )
            }
            pulseAnimationJob = null
        }
    }

    /**
     * Các hằng số thời lượng và tỷ lệ phóng cho hoạt ảnh điều khiển camera.
     *
     * Tác dụng:
     * Chuẩn hóa tốc độ chuyển động mượt và mức phóng tối thiểu khi định vị một ghế.
     *
     * Đầu vào:
     * Không nhận tham số khởi tạo.
     *
     * Đầu ra:
     * Các hằng số nội bộ cho [ViewportController].
     */
    companion object {
        /** Hệ số phóng tối thiểu khi định vị ghế từ Bottom Sheet so với `fitScale`. */
        const val FOCUS_SCALE_MULTIPLIER = 2.5f

        /** Thời lượng hoạt ảnh di chuyển camera tính bằng mili giây. */
        const val CAMERA_ANIMATION_DURATION_MS = 380

        /** Thời lượng mỗi nhịp vòng nhấn định vị ghế tính bằng mili giây. */
        private const val FOCUS_PULSE_DURATION_MS = 550

        /** Số nhịp lan vòng nhấn sau mỗi lần định vị. */
        private const val FOCUS_PULSE_COUNT = 2
    }
}

/**
 * Tạo và ghi nhớ một thể hiện [ViewportController] gắn với vòng đời và [CoroutineScope] hiện tại.
 *
 * Tác dụng:
 * Bảo toàn trạng thái camera giữa các lần recomposition và cấp coroutine scope cho hoạt ảnh mượt.
 *
 * Đầu vào:
 * Không nhận tham số.
 *
 * Đầu ra:
 * @return Thể hiện [ViewportController] được lưu đệm bằng `remember`.
 */
@Composable
fun rememberViewportController(): ViewportController {
    val scope = rememberCoroutineScope()
    return remember(scope) { ViewportController(scope = scope) }
}
