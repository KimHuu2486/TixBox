package com.tixbox.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * `CompositionLocal` phân phối [TixBoxColorPalette] hiện hành cho toàn bộ cây Composable và lớp vẽ Canvas.
 */
val LocalTixBoxColors = staticCompositionLocalOf { LightTixBoxColors }

/**
 * Bảng màu Material 3 chế độ sáng bám sát 4 màu Clean Ticket trong [LightTixBoxColors].
 */
private val LightCleanTicketColorScheme = lightColorScheme(
    primary = LightTixBoxColors.accent,
    onPrimary = LightTixBoxColors.onAccent,
    primaryContainer = LightTixBoxColors.accent,
    onPrimaryContainer = LightTixBoxColors.onAccent,
    secondary = LightTixBoxColors.ink,
    onSecondary = LightTixBoxColors.onInk,
    secondaryContainer = LightTixBoxColors.neutral,
    onSecondaryContainer = LightTixBoxColors.ink,
    background = LightTixBoxColors.surface,
    onBackground = LightTixBoxColors.ink,
    surface = LightTixBoxColors.surface,
    onSurface = LightTixBoxColors.ink,
    surfaceVariant = LightTixBoxColors.neutral,
    onSurfaceVariant = LightTixBoxColors.secondaryInk,
    surfaceContainerLowest = LightTixBoxColors.surface,
    surfaceContainerLow = LightTixBoxColors.surfaceElevated,
    surfaceContainer = LightTixBoxColors.surfaceElevated,
    surfaceContainerHigh = LightTixBoxColors.neutral,
    surfaceContainerHighest = LightTixBoxColors.neutral,
    inverseSurface = LightTixBoxColors.ink,
    inverseOnSurface = LightTixBoxColors.onInk,
    outline = LightTixBoxColors.ink,
    outlineVariant = LightTixBoxColors.neutral,
)

/**
 * Bảng màu Material 3 chế độ tối trung tính ánh xạ từ [DarkTixBoxColors].
 */
private val DarkCleanTicketColorScheme = darkColorScheme(
    primary = DarkTixBoxColors.accent,
    onPrimary = DarkTixBoxColors.onAccent,
    primaryContainer = DarkTixBoxColors.accent,
    onPrimaryContainer = DarkTixBoxColors.onAccent,
    secondary = DarkTixBoxColors.ink,
    onSecondary = DarkTixBoxColors.onInk,
    secondaryContainer = DarkTixBoxColors.neutral,
    onSecondaryContainer = DarkTixBoxColors.ink,
    background = DarkTixBoxColors.surface,
    onBackground = DarkTixBoxColors.ink,
    surface = DarkTixBoxColors.surface,
    onSurface = DarkTixBoxColors.ink,
    surfaceVariant = DarkTixBoxColors.neutral,
    onSurfaceVariant = DarkTixBoxColors.secondaryInk,
    surfaceContainerLowest = DarkTixBoxColors.surface,
    surfaceContainerLow = DarkTixBoxColors.surfaceElevated,
    surfaceContainer = DarkTixBoxColors.surfaceElevated,
    surfaceContainerHigh = DarkTixBoxColors.neutral,
    surfaceContainerHighest = DarkTixBoxColors.neutral,
    inverseSurface = DarkTixBoxColors.ink,
    inverseOnSurface = DarkTixBoxColors.onInk,
    outline = DarkTixBoxColors.ink,
    outlineVariant = DarkTixBoxColors.neutral,
)

/**
 * Điểm truy cập ngắn gọn cho bảng màu hiện hành của [TixBoxTheme].
 *
 * Tác dụng:
 * Cho phép mọi Composable và Canvas đọc trực tiếp [TixBoxColorPalette] đang kích hoạt thông qua
 * `TixBoxTheme.colors` mà không phụ thuộc hằng số màu sáng cứng.
 *
 * Đầu vào:
 * Đọc giá trị từ [LocalTixBoxColors] trong phạm vi Composable hiện tại.
 *
 * Đầu ra:
 * Cung cấp thuộc tính [colors] trả về [TixBoxColorPalette] của chế độ Sáng hoặc Tối hiện hành.
 */
object TixBoxTheme {
    /** Bảng màu [TixBoxColorPalette] đang áp dụng cho cây Composable hiện tại. */
    val colors: TixBoxColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalTixBoxColors.current
}

/**
 * Chủ đề giao diện gốc của ứng dụng TixBox hỗ trợ chế độ Sáng Clean Ticket và chế độ Tối trung tính.
 *
 * Tác dụng:
 * Cung cấp đồng bộ [TixBoxColorPalette] (qua [LocalTixBoxColors]), [MaterialTheme.colorScheme]
 * và kiểu chữ [TixBoxTypography] cho toàn bộ cây Composable, tắt hoàn toàn Dynamic Color của hệ thống
 * để bảo toàn nhận diện thị giác và độ tương phản của sơ đồ ghế.
 *
 * Đầu vào:
 * @param darkTheme `true` để bật chế độ tối trung tính; `false` cho chế độ sáng Clean Ticket (mặc định theo hệ thống).
 * @param content Nội dung Composable con được bọc trong chủ đề TixBox.
 *
 * Đầu ra:
 * Hiển thị [content] với bảng màu và kiểu chữ nhất quán giữa Compose, Canvas và Snackbar.
 */
@Composable
fun TixBoxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkTixBoxColors else LightTixBoxColors
    val colorScheme = if (darkTheme) DarkCleanTicketColorScheme else LightCleanTicketColorScheme

    CompositionLocalProvider(LocalTixBoxColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TixBoxTypography,
            content = content,
        )
    }
}
