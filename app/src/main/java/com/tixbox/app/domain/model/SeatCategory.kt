package com.tixbox.app.domain.model

/**
 * Phân loại hạng ghế trong phòng chiếu TixBox.
 *
 * Tác dụng:
 * Tách biệt bản chất hạng ghế (giá vé, độ rộng cột, sức chứa người ngồi)
 * khỏi trạng thái khả dụng của ghế. Lớp vẽ dựa vào phân loại này để tạo hình dáng ghế tương ứng.
 *
 * Đầu vào:
 * @property defaultPriceVnd Giá vé mặc định cho mỗi đối tượng ghế, tính bằng VND.
 * @property columnSpan Số cột lưới mà đối tượng ghế chiếm trên sơ đồ (1 cho ghế đơn, 2 cho ghế đôi).
 * @property viewerCapacity Số người ngồi tối đa trên một đối tượng ghế.
 *
 * Đầu ra:
 * Các hằng số hạng ghế bất biến dùng chung giữa tầng dữ liệu, hình học và trình bày.
 */
enum class SeatCategory(
    val defaultPriceVnd: Long,
    val columnSpan: Int,
    val viewerCapacity: Int,
) {
    /** Ghế đơn tiêu chuẩn thuộc phân khu phía trước. */
    STANDARD(
        defaultPriceVnd = 75_000L,
        columnSpan = 1,
        viewerCapacity = 1,
    ),

    /** Ghế đơn hạng VIP ở vùng trung tâm có góc nhìn và âm thanh tối ưu. */
    VIP(
        defaultPriceVnd = 115_000L,
        columnSpan = 1,
        viewerCapacity = 1,
    ),

    /** Ghế đôi liền khối dành cho 2 người, chiếm 2 cột liền kề ở các hàng cuối. */
    COUPLE(
        defaultPriceVnd = 210_000L,
        columnSpan = 2,
        viewerCapacity = 2,
    ),
}
