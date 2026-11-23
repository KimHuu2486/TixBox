package com.tixbox.app.domain.model

/**
 * Thông tin suất chiếu giả lập hiển thị ở phần đầu màn hình phòng chiếu.
 *
 * Tác dụng:
 * Đóng gói dữ liệu mô tả phim, rạp, phòng chiếu và khung giờ chiếu dưới dạng bất biến
 * để truyền từ kho dữ liệu qua ViewModel đến giao diện người dùng.
 *
 * Đầu vào:
 * @property movieTitle Tên phim hiển thị bằng tiếng Việt.
 * @property cinemaName Tên cụm rạp chiếu phim.
 * @property hallName Tên phòng chiếu và định dạng chiếu.
 * @property showtimeText Chuỗi ngày giờ của suất chiếu.
 *
 * Đầu ra:
 * Đối tượng thông tin suất chiếu bất biến dùng cho tầng UI.
 */
data class ShowtimeInfo(
    val movieTitle: String,
    val cinemaName: String,
    val hallName: String,
    val showtimeText: String,
)
