package com.tixbox.app.geometry

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.abs

/**
 * Bộ kiểm tra chạm (hit-testing) ghế trong hệ tọa độ thế giới.
 *
 * Tác dụng:
 * Xác định đối tượng [SeatGeometry] tương ứng với một điểm chạm đã được chuyển về tọa độ thế giới
 * bằng [ViewportState.screenToWorld]. Dùng chung danh sách hình chữ nhật ghế của [HallLayoutEngine]
 * và cùng điều kiện giao cắt với vùng nhìn `visibleWorld` như lớp vẽ Canvas để ghế khuất hoàn toàn
 * bị loại khỏi ứng viên, trong khi ghế còn thấy một phần ở biên vẫn nhận chạm hợp lệ.
 *
 * Đầu vào:
 * Không lưu trạng thái nội bộ; nhận danh sách ghế, điểm chạm, dung sai và vùng nhìn qua [findSeat].
 *
 * Đầu ra:
 * Trả về [SeatGeometry] trúng gần nhất hoặc `null` nếu điểm chạm rơi vào lối đi hoặc vùng trống.
 */
object SeatHitTester {
    /**
     * Tìm ghế trúng điểm chạm [worldPoint] trong hệ tọa độ thế giới.
     *
     * Tác dụng:
     * Nếu [visibleWorld] được cung cấp, loại trước mọi ghế không giao với [visibleWorld]
     * (`!rect.overlaps(visibleWorld)` — trùng khớp tuyệt đối điều kiện cắt lọc của renderer)
     * nhằm chặn việc chạm vào mép trống của Canvas nhưng trúng ghế đang khuất hẳn ngoài biên.
     * Các ghế còn hiển thị (kể cả thấy một phần) được mở rộng dung sai [tolerance] về bốn phía;
     * khi có nhiều ứng viên, ưu tiên bình phương khoảng cách tới biên hình chữ nhật gốc nhỏ nhất
     * (bằng `0` trên toàn bộ bề rộng ghế kể cả hai đầu ghế đôi), rồi tới khoảng cách bình phương tới tâm.
     *
     * Đầu vào:
     * @param seatGeometries Danh sách hình học của toàn bộ 192 ghế.
     * @param worldPoint Tọa độ điểm chạm đã chuyển sang hệ tọa độ thế giới.
     * @param tolerance Dung sai mở rộng mỗi cạnh tính theo đơn vị thế giới (không âm, mặc định `3f`).
     * @param visibleWorld Vùng nhìn hiện tại của Canvas trong tọa độ thế giới (từ [ViewportState.visibleWorldRect]),
     * hoặc `null` khi kiểm tra hình học thuần không giới hạn khung nhìn.
     *
     * Đầu ra:
     * @return Đối tượng [SeatGeometry] phù hợp nhất hoặc `null` nếu không trúng ghế nào.
     */
    fun findSeat(
        seatGeometries: List<SeatGeometry>,
        worldPoint: Offset,
        tolerance: Float = HallLayoutEngine.HIT_TEST_TOLERANCE,
        visibleWorld: Rect? = null,
    ): SeatGeometry? {
        require(tolerance >= 0f) { "Dung sai hit-testing phải không âm, nhận được $tolerance." }

        var bestCandidate: SeatGeometry? = null
        var bestEdgeDistanceSq = Float.MAX_VALUE
        var bestCenterDistanceSq = Float.MAX_VALUE

        for (index in seatGeometries.indices) {
            val candidate = seatGeometries[index]
            val rect = candidate.rect
            if (visibleWorld != null && !rect.overlaps(visibleWorld)) {
                continue
            }
            if (
                worldPoint.x < rect.left - tolerance ||
                worldPoint.x > rect.right + tolerance ||
                worldPoint.y < rect.top - tolerance ||
                worldPoint.y > rect.bottom + tolerance
            ) {
                continue
            }

            val edgeDistanceSq = squaredDistanceToRect(point = worldPoint, rect = rect)
            val centerDistanceSq = (worldPoint - rect.center).getDistanceSquared()

            val isBetterEdge = edgeDistanceSq < bestEdgeDistanceSq - DISTANCE_EPSILON
            val isTiedEdge = abs(edgeDistanceSq - bestEdgeDistanceSq) <= DISTANCE_EPSILON
            if (isBetterEdge || (isTiedEdge && centerDistanceSq < bestCenterDistanceSq)) {
                bestCandidate = candidate
                bestEdgeDistanceSq = edgeDistanceSq
                bestCenterDistanceSq = centerDistanceSq
            }
        }

        return bestCandidate
    }

    /**
     * Tính bình phương khoảng cách Euclid từ điểm [point] đến điểm gần nhất trên hình chữ nhật [rect].
     *
     * Tác dụng:
     * Trả về `0f` tại mọi điểm nằm bên trong hoặc trên cạnh của [rect] (bao gồm cả hai đầu của ghế đôi),
     * và đo chính xác bình phương khoảng cách ra ngoài cạnh gần nhất khi điểm nằm trong vùng dung sai.
     *
     * Đầu vào:
     * @param point Điểm cần đo trong hệ tọa độ thế giới.
     * @param rect Hình chữ nhật gốc của ghế trong hệ tọa độ thế giới.
     *
     * Đầu ra:
     * @return Bình phương khoảng cách không âm tính theo đơn vị thế giới bình phương.
     */
    private fun squaredDistanceToRect(point: Offset, rect: Rect): Float {
        val dx = when {
            point.x < rect.left -> rect.left - point.x
            point.x > rect.right -> point.x - rect.right
            else -> 0f
        }
        val dy = when {
            point.y < rect.top -> rect.top - point.y
            point.y > rect.bottom -> point.y - rect.bottom
            else -> 0f
        }
        return dx * dx + dy * dy
    }

    /** Sai số dấu phẩy động khi so sánh khoảng cách bình phương giữa hai ghế ứng viên. */
    private const val DISTANCE_EPSILON = 1e-4f
}
