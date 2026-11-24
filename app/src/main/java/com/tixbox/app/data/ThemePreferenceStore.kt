package com.tixbox.app.data

import android.content.Context
import android.content.SharedPreferences
import com.tixbox.app.ui.theme.ThemeMode

/**
 * Kho lưu trữ bền vững cho tùy chọn chế độ giao diện ([ThemeMode]) bằng [SharedPreferences].
 *
 * Tác dụng:
 * Tách biệt tùy chọn hiển thị toàn ứng dụng khỏi dữ liệu nghiệp vụ đặt vé trong
 * [com.tixbox.app.ui.viewmodel.SeatMapViewModel], giúp lựa chọn `Theo hệ thống / Sáng / Tối`
 * được bảo toàn xuyên suốt các lần đóng và mở lại ứng dụng.
 *
 * Đầu vào:
 * @property preferences Thể hiện [SharedPreferences] dùng để đọc và ghi khóa cấu hình giao diện.
 *
 * Đầu ra:
 * Cung cấp [loadThemeMode] (mặc định [ThemeMode.SYSTEM]) và [saveThemeMode] ghi bất đồng bộ qua `apply()`.
 */
class ThemePreferenceStore(
    private val preferences: SharedPreferences,
) {
    /**
     * Khởi tạo [ThemePreferenceStore] trực tiếp từ [Context] ứng dụng.
     *
     * Tác dụng:
     * Mở tệp [SharedPreferences] riêng của TixBox ở chế độ nội bộ (`MODE_PRIVATE`).
     *
     * Đầu vào:
     * @param context [Context] dùng để truy xuất `applicationContext.getSharedPreferences`.
     *
     * Đầu ra:
     * Thể hiện [ThemePreferenceStore] sẵn sàng đọc/ghi tùy chọn giao diện.
     */
    constructor(context: Context) : this(
        preferences = context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE,
        ),
    )

    /**
     * Đọc chế độ giao diện đã lưu gần nhất.
     *
     * Tác dụng:
     * Khôi phục đúng lựa chọn của người dùng khi mở lại ứng dụng; trả về [ThemeMode.SYSTEM]
     * ở lần cài đặt đầu tiên hoặc nếu dữ liệu lưu không hợp lệ.
     *
     * Đầu vào:
     * Không nhận tham số.
     *
     * Đầu ra:
     * @return [ThemeMode] hiện đang lưu trong [SharedPreferences].
     */
    fun loadThemeMode(): ThemeMode =
        ThemeMode.fromStorageValue(preferences.getString(KEY_THEME_MODE, null))

    /**
     * Lưu chế độ giao diện [mode] xuống [SharedPreferences] bằng `apply()`.
     *
     * Tác dụng:
     * Cập nhật ngay bộ nhớ đệm nội bộ và ghi bất đồng bộ xuống ổ đĩa mà không chặn luồng giao diện chính.
     *
     * Đầu vào:
     * @param mode Chế độ giao diện người dùng vừa chọn.
     *
     * Đầu ra:
     * Ghi khóa [KEY_THEME_MODE] với giá trị `mode.name`.
     */
    fun saveThemeMode(mode: ThemeMode) {
        preferences.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    /**
     * Các hằng số tên tệp và khóa lưu trữ của [ThemePreferenceStore].
     *
     * Tác dụng:
     * Đồng bộ tên tệp `SharedPreferences` và khóa đọc/ghi giữa lớp ứng dụng và kiểm thử tự động.
     *
     * Đầu vào:
     * Không nhận tham số khởi tạo.
     *
     * Đầu ra:
     * Cung cấp [PREFS_NAME] và [KEY_THEME_MODE].
     */
    companion object {
        /** Tên tệp `SharedPreferences` lưu tùy chọn người dùng của TixBox. */
        const val PREFS_NAME = "tixbox_preferences"

        /** Khóa lưu tên enum của [ThemeMode]. */
        const val KEY_THEME_MODE = "theme_mode"
    }
}
