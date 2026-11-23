package com.tixbox.app

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Bài kiểm thử đơn vị khởi tạo mặc định của dự án TixBox.
 *
 * Tác dụng:
 * Kiểm tra môi trường chạy JUnit trên máy phát triển hoạt động bình thường.
 *
 * Đầu vào:
 * Không nhận tham số khởi tạo.
 *
 * Đầu ra:
 * Xác nhận phép cộng cơ bản chạy đúng trên JVM cục bộ.
 */
class ExampleUnitTest {
    /**
     * Kiểm tra phép cộng số nguyên cơ bản bằng JUnit.
     *
     * Tác dụng:
     * Xác minh cấu hình thực thi unit test của module `:app`.
     *
     * Đầu vào:
     * Hai hằng số nguyên `2` và `2`.
     *
     * Đầu ra:
     * Xác nhận tổng bằng `4`.
     */
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }
}
