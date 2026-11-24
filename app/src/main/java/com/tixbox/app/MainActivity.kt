package com.tixbox.app

import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModelProvider
import com.tixbox.app.data.ThemePreferenceStore
import com.tixbox.app.ui.screen.SeatMapScreen
import com.tixbox.app.ui.theme.DarkTixBoxColors
import com.tixbox.app.ui.theme.LightTixBoxColors
import com.tixbox.app.ui.theme.TixBoxTheme
import com.tixbox.app.ui.viewmodel.SeatMapViewModel

/**
 * Activity khởi chạy chính của ứng dụng đặt vé rạp chiếu phim TixBox.
 *
 * Tác dụng:
 * Đọc tùy chọn chế độ giao diện (`Theo hệ thống / Sáng / Tối`) từ [ThemePreferenceStore],
 * áp dụng ngay màu nền cửa sổ cùng kiểu biểu tượng thanh trạng thái và thanh điều hướng trước lượt
 * vẽ Compose đầu tiên (kể cả khi khác theme hiện hành của Android), khởi tạo [SeatMapViewModel]
 * qua [ViewModelProvider] và gắn [SeatMapScreen] bên trong [TixBoxTheme].
 *
 * Đầu vào:
 * Được hệ điều hành Android khởi tạo theo khai báo trong `AndroidManifest.xml`.
 *
 * Đầu ra:
 * Hiển thị màn hình sơ đồ phòng chiếu TixBox trên cửa sổ chính của ứng dụng.
 */
class MainActivity : ComponentActivity() {
    /**
     * Khởi tạo vòng đời Activity và thiết lập giao diện Compose gốc có hỗ trợ đổi Sáng/Tối.
     *
     * Tác dụng:
     * Đọc tùy chọn giao diện ban đầu từ [ThemePreferenceStore], áp dụng ngay màu nền cửa sổ và
     * thanh hệ thống trước `setContent` để tránh chớp nền/icon sai ở frame đầu, giữ nguyên
     * [SeatMapViewModel] gắn `SavedStateHandle` và tiếp tục đồng bộ qua [DisposableEffect]
     * khi người dùng đổi giao diện trong app.
     *
     * Đầu vào:
     * @param savedInstanceState Trạng thái khôi phục của Activity từ hệ thống nếu có.
     *
     * Đầu ra:
     * Gắn nội dung [SeatMapScreen] được bọc trong [TixBoxTheme] vào cửa sổ Activity.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val themeStore = ThemePreferenceStore(applicationContext)
        val initialThemeMode = themeStore.loadThemeMode()
        val initialSystemDark =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        applySystemAppearance(
            isDarkTheme = initialThemeMode.isDark(systemInDarkTheme = initialSystemDark),
        )

        val viewModel = ViewModelProvider(this)[SeatMapViewModel::class.java]

        setContent {
            var themeMode by remember { mutableStateOf(initialThemeMode) }
            val isDarkTheme = themeMode.isDark(systemInDarkTheme = isSystemInDarkTheme())

            DisposableEffect(isDarkTheme) {
                applySystemAppearance(isDarkTheme = isDarkTheme)
                onDispose {}
            }

            TixBoxTheme(darkTheme = isDarkTheme) {
                SeatMapScreen(
                    viewModel = viewModel,
                    themeMode = themeMode,
                    onThemeModeChange = { selectedMode ->
                        themeMode = selectedMode
                        themeStore.saveThemeMode(selectedMode)
                    },
                )
            }
        }
    }

    /**
     * Đồng bộ màu biểu tượng thanh trạng thái, thanh điều hướng và màu nền cửa sổ gốc theo [isDarkTheme].
     *
     * Tác dụng:
     * Dùng chung cho cả bước khởi tạo trước `setContent` trong [onCreate] lẫn [DisposableEffect]
     * khi người dùng chuyển chế độ giao diện trong ứng dụng, đảm bảo nhất quán ngay cả khi theme app
     * ngược với chế độ Sáng/Tối hiện hành của Android.
     *
     * Đầu vào:
     * @param isDarkTheme `true` để áp dụng kiểu tối (biểu tượng hệ thống sáng trên nền `#121212`);
     * `false` để áp dụng kiểu sáng (biểu tượng hệ thống tối trên nền `#FFFFFF`).
     *
     * Đầu ra:
     * Cập nhật `enableEdgeToEdge` cho thanh hệ thống và đặt màu nền `window.decorView`.
     */
    private fun applySystemAppearance(isDarkTheme: Boolean) {
        val barStyle = if (isDarkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                scrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT,
            )
        }
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle,
        )
        val backgroundColor = if (isDarkTheme) {
            DarkTixBoxColors.surface.toArgb()
        } else {
            LightTixBoxColors.surface.toArgb()
        }
        window.decorView.setBackgroundColor(backgroundColor)
    }
}
