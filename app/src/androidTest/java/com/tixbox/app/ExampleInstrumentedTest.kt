package com.tixbox.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Bài kiểm thử tích hợp khởi tạo mặc định chạy trên thiết bị hoặc emulator Android.
 *
 * Tác dụng:
 * Xác minh gói ứng dụng được cài đặt đúng với `applicationId` của TixBox.
 *
 * Đầu vào:
 * Ngữ cảnh thiết bị từ [InstrumentationRegistry].
 *
 * Đầu ra:
 * Xác nhận tên gói ứng dụng là `com.tixbox.app`.
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    /**
     * Kiểm tra tên gói ứng dụng trong ngữ cảnh chạy trên Android.
     *
     * Tác dụng:
     * Đảm bảo cấu hình `applicationId` trong `app/build.gradle.kts` khớp với thiết bị kiểm thử.
     *
     * Đầu vào:
     * Ngữ cảnh đích từ [InstrumentationRegistry.getInstrumentation].
     *
     * Đầu ra:
     * Xác nhận `packageName` bằng `"com.tixbox.app"`.
     */
    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.tixbox.app", appContext.packageName)
    }
}
