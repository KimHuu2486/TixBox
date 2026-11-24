package com.tixbox.app.ui.screen

import android.content.Context
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.core.view.WindowCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.tixbox.app.MainActivity
import com.tixbox.app.data.ThemePreferenceStore
import com.tixbox.app.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Bộ kiểm thử tích hợp trên [MainActivity] thật cho lưu tùy chọn giao diện bằng `SharedPreferences`
 * và đồng bộ màu biểu tượng thanh trạng thái / thanh điều hướng hệ thống.
 *
 * Tác dụng:
 * Xác minh khi chọn `Tối` hoặc `Sáng` trên [MainActivity], tùy chọn được lưu bền vững qua [ThemePreferenceStore],
 * khôi phục đúng sau khi tái tạo Activity, và cập nhật chính xác `isAppearanceLightStatusBars` /
 * `isAppearanceLightNavigationBars` ngay cả khi khác chế độ hiện tại của Android.
 *
 * Đầu vào:
 * Khởi chạy [MainActivity] thật qua [createAndroidComposeRule].
 *
 * Đầu ra:
 * Xác nhận trạng thái lưu trữ, mục đánh dấu trong menu `Giao diện` và cấu hình thanh hệ thống nhất quán.
 */
class MainActivityThemePersistenceInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /**
     * Kiểm tra lưu và khôi phục tùy chọn `Tối` và `Sáng` qua `SharedPreferences.apply()`
     * cùng đồng bộ biểu tượng thanh trạng thái và thanh điều hướng trên [MainActivity].
     *
     * Tác dụng:
     * Chứng minh luồng thực tế từ thao tác người dùng trên menu `Giao diện` → `ThemePreferenceStore.saveThemeMode`
     * → `enableEdgeToEdge` → mở lại Activity đọc đúng từ `SharedPreferences`.
     *
     * Đầu vào:
     * [MainActivity] thật chạy trên emulator/thiết bị Android.
     *
     * Đầu ra:
     * Xác nhận `Tối` đặt thanh hệ thống sang biểu tượng sáng (`isAppearanceLight* == false`) và giữ nguyên sau `recreate()`,
     * còn `Sáng` đặt thanh hệ thống sang biểu tượng tối (`isAppearanceLight* == true`) và giữ nguyên sau `recreate()`.
     */
    @Test
    fun themePreferencePersistsAcrossRecreationAndSyncsSystemBars() {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val store = ThemePreferenceStore(targetContext)

        try {
            // 1. Chuyển sang chế độ Tối ngay trên MainActivity.
            composeRule.onNodeWithTag(THEME_BUTTON_TEST_TAG).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(themeOptionTestTag(ThemeMode.DARK)).performClick()
            composeRule.waitForIdle()

            assertEquals(ThemeMode.DARK, store.loadThemeMode())
            assertSystemBarsLightAppearance(expectedLightBars = false)

            // 2. Tái tạo Activity (đọc lại từ SharedPreferences) → vẫn ở chế độ Tối và biểu tượng thanh hệ thống sáng.
            composeRule.activityRule.scenario.recreate()
            composeRule.waitForIdle()
            assertSystemBarsLightAppearance(expectedLightBars = false)
            composeRule.onNodeWithTag(THEME_BUTTON_TEST_TAG).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(themeOptionTestTag(ThemeMode.DARK)).assertIsSelected()

            // 3. Chuyển sang chế độ Sáng → lưu SharedPreferences và biểu tượng thanh hệ thống tối.
            composeRule.onNodeWithTag(themeOptionTestTag(ThemeMode.LIGHT)).performClick()
            composeRule.waitForIdle()

            assertEquals(ThemeMode.LIGHT, store.loadThemeMode())
            assertSystemBarsLightAppearance(expectedLightBars = true)

            // 4. Tái tạo Activity lần nữa → vẫn ở chế độ Sáng và thanh hệ thống khớp chế độ sáng.
            composeRule.activityRule.scenario.recreate()
            composeRule.waitForIdle()
            assertSystemBarsLightAppearance(expectedLightBars = true)
            composeRule.onNodeWithTag(THEME_BUTTON_TEST_TAG).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(themeOptionTestTag(ThemeMode.LIGHT)).assertIsSelected()
            composeRule.onNodeWithTag(themeOptionTestTag(ThemeMode.SYSTEM)).performClick()
            composeRule.waitForIdle()
        } finally {
            targetContext.getSharedPreferences(ThemePreferenceStore.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
    }

    /**
     * Khẳng định trạng thái màu biểu tượng thanh trạng thái và thanh điều hướng trên [MainActivity].
     *
     * Tác dụng:
     * Đọc trực tiếp [androidx.core.view.WindowInsetsControllerCompat] của cửa sổ Activity đang hiển thị.
     *
     * Đầu vào:
     * @param expectedLightBars `true` nếu thanh hệ thống đang dùng biểu tượng tối (cho nền sáng);
     * `false` nếu dùng biểu tượng sáng (cho nền tối).
     *
     * Đầu ra:
     * Ném lỗi kiểm thử nếu thanh trạng thái hoặc thanh điều hướng không khớp [expectedLightBars].
     */
    private fun assertSystemBarsLightAppearance(expectedLightBars: Boolean) {
        var lightStatus = !expectedLightBars
        var lightNav = !expectedLightBars
        composeRule.activityRule.scenario.onActivity { activity ->
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            lightStatus = controller.isAppearanceLightStatusBars
            lightNav = controller.isAppearanceLightNavigationBars
        }
        if (expectedLightBars) {
            assertTrue("Chế độ Sáng phải dùng biểu tượng tối trên status bar", lightStatus)
            assertTrue("Chế độ Sáng phải dùng biểu tượng tối trên navigation bar", lightNav)
        } else {
            assertFalse("Chế độ Tối phải dùng biểu tượng sáng trên status bar", lightStatus)
            assertFalse("Chế độ Tối phải dùng biểu tượng sáng trên navigation bar", lightNav)
        }
    }
}
