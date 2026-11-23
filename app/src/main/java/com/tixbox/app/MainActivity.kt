package com.tixbox.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.tixbox.app.ui.screen.SeatMapScreen
import com.tixbox.app.ui.theme.TixBoxTheme
import com.tixbox.app.ui.viewmodel.SeatMapViewModel

/**
 * Activity khởi chạy chính của ứng dụng đặt vé rạp chiếu phim TixBox.
 *
 * Tác dụng:
 * Cấu hình chế độ hiển thị tràn viền (edge-to-edge) với thanh hệ thống sáng phù hợp
 * chủ đề Clean Ticket, khởi tạo [SeatMapViewModel] qua [ViewModelProvider] và gắn nội dung
 * Jetpack Compose gốc là [SeatMapScreen] bên trong [TixBoxTheme].
 *
 * Đầu vào:
 * Được hệ điều hành Android khởi tạo theo khai báo trong `AndroidManifest.xml`.
 *
 * Đầu ra:
 * Hiển thị màn hình sơ đồ phòng chiếu TixBox trên cửa sổ chính của ứng dụng.
 */
class MainActivity : ComponentActivity() {
    /**
     * Khởi tạo vòng đời Activity và thiết lập giao diện Compose gốc.
     *
     * Tác dụng:
     * Bật thanh trạng thái/điều hướng phong cách sáng trên nền trong suốt,
     * lấy thể hiện [SeatMapViewModel] gắn với vòng đời Activity và dựng cây UI.
     *
     * Đầu vào:
     * @param savedInstanceState Trạng thái khôi phục của Activity từ hệ thống nếu có.
     *
     * Đầu ra:
     * Gắn nội dung [SeatMapScreen] được bọc trong [TixBoxTheme] vào cửa sổ Activity.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT,
            ),
        )
        val viewModel = ViewModelProvider(this)[SeatMapViewModel::class.java]
        setContent {
            TixBoxTheme {
                SeatMapScreen(viewModel = viewModel)
            }
        }
    }
}
