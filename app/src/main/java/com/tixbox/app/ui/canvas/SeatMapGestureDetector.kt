package com.tixbox.app.ui.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs
import kotlin.math.max

/**
 * Bộ nhận dạng cử chỉ hợp nhất cho sơ đồ phòng chiếu trên một `awaitEachGesture` duy nhất.
 *
 * Tác dụng:
 * Tách bạch hoàn toàn hai nhánh xử lý: nhánh Pan/Pinch chỉ cập nhật camera qua [onTransform],
 * còn nhánh Tap chỉ chạy qua [onTap] sau khi toàn bộ ngón tay nhấc lên và thỏa đủ điều kiện
 * chạm một ngón hợp lệ. Gọi ngay [onInteractionStart] khi nhận một `down` hợp lệ (chưa bị tiêu thụ)
 * để hủy lập tức mọi hoạt ảnh camera đang chạy. Kiểm soát cả lượt `Main` và lượt `Final` nhằm
 * xử lý đúng trường hợp `down` bị tiêu thụ sẵn, bị thành phần cha tiêu thụ ở lượt `Final`,
 * và hai ngón dưới ngưỡng `touchSlop` nhấc lần lượt theo bất kỳ thứ tự nào mà không sinh tap ảo.
 *
 * Đầu vào:
 * @param onTransform Callback cho nhánh Pan/Pinch, nhận `(previousCentroid, panDelta, zoomFactor)` bằng pixel.
 * @param onTap Callback cho nhánh Tap một ngón hợp lệ, nhận vị trí nhấc ngón trên màn hình bằng pixel.
 * @param onInteractionStart Callback gọi ngay khi Canvas nhận `down` hợp lệ chưa bị tiêu thụ (dùng để hủy animation camera).
 *
 * Đầu ra:
 * Chạy vòng lặp lắng nghe sự kiện chạm suốt vòng đời `pointerInput` và phát đúng nhánh tương ứng.
 */
suspend fun PointerInputScope.detectSeatMapGestures(
    onTransform: (previousCentroid: Offset, panDelta: Offset, zoomFactor: Float) -> Unit,
    onTap: (Offset) -> Unit,
    onInteractionStart: () -> Unit = {},
) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val firstDown = awaitFirstDown(
            requireUnconsumed = false,
            pass = PointerEventPass.Main,
        )
        val downId = firstDown.id
        val downPosition = firstDown.position

        var peakPointerCount = 1
        var isTransforming = false
        var transformCanceled = false
        var tapCanceled = firstDown.isConsumed
        var accumulatedPan = Offset.Zero
        var accumulatedZoom = 1f
        var upPosition: Offset? = null

        // Kiểm tra lượt Final của chính sự kiện down để phát hiện thành phần cha tiêu thụ down.
        val downFinal = awaitPointerEvent(PointerEventPass.Final)
        peakPointerCount = max(peakPointerCount, downFinal.changes.size)
        val downConsumed = firstDown.isConsumed || downFinal.changes.any { it.isConsumed }
        if (peakPointerCount > 1 || downConsumed) {
            tapCanceled = true
        }
        if (downConsumed) {
            transformCanceled = true
        } else {
            // Down hợp lệ thuộc về Canvas: hủy ngay mọi animation camera đang chạy để ngón tay chiếm quyền.
            onInteractionStart()
        }

        var anyPressed = downFinal.changes.any { it.pressed }
        while (anyPressed) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val pressedCount = event.changes.count { it.pressed }
            peakPointerCount = max(peakPointerCount, max(pressedCount, event.changes.size))
            if (peakPointerCount > 1) {
                tapCanceled = true
            }

            val consumedInMain = event.changes.any { it.isConsumed }
            val outOfBounds = event.changes.any { it.isOutOfBounds(size, extendedTouchPadding) }
            if (consumedInMain) {
                tapCanceled = true
                transformCanceled = true
            }
            if (outOfBounds) {
                tapCanceled = true
            }

            var consumedBySelf = false
            // Nhánh 1: Pan / Pinch — chỉ cập nhật camera, không đổi tọa độ tap hay tìm ghế.
            if (!transformCanceled) {
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                val previousCentroid = event.calculateCentroid(useCurrent = false)
                val centroidSize = event.calculateCentroidSize(useCurrent = false)

                if (!isTransforming) {
                    accumulatedZoom *= zoomChange
                    accumulatedPan += panChange
                    val zoomMotion = abs(1f - accumulatedZoom) * centroidSize
                    val panMotion = accumulatedPan.getDistance()
                    if (zoomMotion > touchSlop || panMotion > touchSlop) {
                        isTransforming = true
                        tapCanceled = true
                    }
                }

                if (isTransforming) {
                    if (
                        previousCentroid != Offset.Unspecified &&
                        (panChange != Offset.Zero || zoomChange != 1f)
                    ) {
                        onTransform(previousCentroid, panChange, zoomChange)
                    }
                    event.changes.forEach { change ->
                        if (change.positionChanged()) {
                            change.consume()
                            consumedBySelf = true
                        }
                    }
                }
            }

            // Kiểm tra lượt Final của cùng sự kiện để bắt trường hợp thành phần cha tiêu thụ ở lượt Main của cha.
            val finalEvent = awaitPointerEvent(PointerEventPass.Final)
            if (!consumedBySelf && finalEvent.changes.any { it.isConsumed }) {
                tapCanceled = true
                transformCanceled = true
            }

            if (
                pressedCount == 0 &&
                event.changes.size == 1 &&
                event.changes[0].id == downId &&
                event.changes[0].changedToUp()
            ) {
                upPosition = event.changes[0].position
            }

            anyPressed = pressedCount > 0
        }

        // Nhánh 2: Tap hợp lệ — chỉ chạy khi duy nhất 1 ngón, không vượt slop và không bị hủy/consume.
        val validUp = upPosition
        if (
            peakPointerCount == 1 &&
            !isTransforming &&
            !tapCanceled &&
            validUp != null &&
            (validUp - downPosition).getDistance() <= touchSlop
        ) {
            onTap(validUp)
        }
    }
}
