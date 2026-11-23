package com.tixbox.app.ui.format

/**
 * Tiện ích định dạng đơn vị tiền tệ Việt Nam đồng cho giao diện TixBox.
 *
 * Tác dụng:
 * Chuyển đổi số tiền nguyên (VND) thành chuỗi phân cách hàng nghìn bằng dấu chấm
 * kèm ký hiệu đồng chuẩn tiếng Việt (ví dụ: `75000` → `"75.000 ₫"`),
 * độc lập với ngôn ngữ hệ thống của thiết bị hoặc môi trường chạy kiểm thử.
 *
 * Đầu vào:
 * Không lưu trạng thái nội bộ; nhận giá trị số nguyên qua hàm [formatVnd].
 *
 * Đầu ra:
 * Cung cấp chuỗi tiền tệ tiếng Việt nhất quán dùng cho nhãn phân khu và giao diện.
 */
object PriceFormatter {
    /**
     * Định dạng số tiền VND sang chuỗi tiếng Việt có dấu chấm phân cách hàng nghìn.
     *
     * Tác dụng:
     * Nhóm từng ba chữ số từ phải sang trái và nối hậu tố `" ₫"`.
     *
     * Đầu vào:
     * @param amountVnd Số tiền tính bằng đồng Việt Nam (không âm).
     *
     * Đầu ra:
     * @return Chuỗi tiền tệ định dạng chuẩn (ví dụ: `"75.000 ₫"`, `"210.000 ₫"`).
     */
    fun formatVnd(amountVnd: Long): String {
        require(amountVnd >= 0L) { "Số tiền định dạng không được âm: $amountVnd" }
        val digits = amountVnd.toString()
        val builder = StringBuilder(digits.length + digits.length / 3 + 2)
        val remainder = digits.length % 3
        for (index in digits.indices) {
            if (index > 0 && (index - remainder) % 3 == 0) {
                builder.append('.')
            }
            builder.append(digits[index])
        }
        builder.append(" ₫")
        return builder.toString()
    }
}
