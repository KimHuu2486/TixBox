package com.tixbox.app.ui.theme

/**
 * Tùy chọn chế độ giao diện của ứng dụng TixBox.
 *
 * Tác dụng:
 * Cho phép người dùng chuyển đổi tức thì giữa chế độ tự động bám theo hệ điều hành Android
 * ([SYSTEM]), chế độ sáng Clean Ticket ([LIGHT]) và chế độ tối trung tính ([DARK]).
 *
 * Đầu vào:
 * Khai báo cố định ba chế độ giao diện chuẩn của ứng dụng.
 *
 * Đầu ra:
 * Cung cấp hàm [isDark] suy ra trạng thái tối thực tế và [fromStorageValue] khôi phục an toàn từ `SharedPreferences`.
 */
enum class ThemeMode {
    /** Tự động đồng bộ theo cài đặt Sáng/Tối hiện hành của hệ điều hành Android (mặc định). */
    SYSTEM,

    /** Luôn hiển thị bảng màu sáng TixBox — Clean Ticket. */
    LIGHT,

    /** Luôn hiển thị bảng màu tối trung tính với điểm nhấn cam tương phản cao. */
    DARK,
    ;

    /**
     * Xác định giao diện thực tế có đang ở chế độ tối hay không dựa trên [systemInDarkTheme].
     *
     * Tác dụng:
     * Dùng thống nhất cho cả [TixBoxTheme] lẫn cấu hình màu biểu tượng thanh trạng thái/điều hướng
     * trong [com.tixbox.app.MainActivity].
     *
     * Đầu vào:
     * @param systemInDarkTheme `true` nếu hệ điều hành Android hiện đang bật Dark Theme.
     *
     * Đầu ra:
     * @return `true` nếu ứng dụng cần hiển thị chế độ tối; `false` nếu hiển thị chế độ sáng.
     */
    fun isDark(systemInDarkTheme: Boolean): Boolean = when (this) {
        SYSTEM -> systemInDarkTheme
        LIGHT -> false
        DARK -> true
    }

    /**
     * Bộ giải mã an toàn giá trị lưu trữ cho [ThemeMode].
     *
     * Tác dụng:
     * Chuyển chuỗi đã lưu trong `SharedPreferences` thành [ThemeMode], tự động rơi về [SYSTEM]
     * nếu chưa có dữ liệu hoặc giá trị lưu trữ bị hỏng.
     *
     * Đầu vào:
     * Không lưu trạng thái nội bộ; nhận chuỗi đầu vào qua [fromStorageValue].
     *
     * Đầu ra:
     * Trả về giá trị [ThemeMode] hợp lệ.
     */
    companion object {
        /**
         * Giải mã chuỗi tên enum đã lưu thành [ThemeMode] hợp lệ.
         *
         * Tác dụng:
         * Bảo đảm ứng dụng luôn khởi chạy an toàn ngay cả khi tệp tùy chọn trống hoặc chứa giá trị cũ/lạ.
         *
         * Đầu vào:
         * @param raw Chuỗi đọc từ `SharedPreferences`, có thể `null`.
         *
         * Đầu ra:
         * @return Giá trị [ThemeMode] tương ứng hoặc [SYSTEM] nếu [raw] không hợp lệ.
         */
        fun fromStorageValue(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}
