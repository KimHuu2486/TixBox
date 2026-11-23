package com.tixbox.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Bảng màu Material 3 sáng cố định cho TixBox — Clean Ticket.
 *
 * Tác dụng:
 * Ánh xạ đúng 4 màu cốt lõi từ [TixBoxColors] vào các vai trò chuẩn của Material 3,
 * không dùng Dark Mode và không dùng Dynamic Color để bảo toàn nhận diện thị giác.
 *
 * Đầu vào:
 * Sử dụng các hằng số màu trong [TixBoxColors].
 *
 * Đầu ra:
 * Thể hiện [androidx.compose.material3.ColorScheme] sáng cố định dùng cho [TixBoxTheme].
 */
private val CleanTicketColorScheme = lightColorScheme(
    primary = TixBoxColors.TicketAccent,
    onPrimary = TixBoxColors.CleanWhite,
    primaryContainer = TixBoxColors.TicketAccent,
    onPrimaryContainer = TixBoxColors.CleanWhite,
    secondary = TixBoxColors.CleanInk,
    onSecondary = TixBoxColors.CleanWhite,
    secondaryContainer = TixBoxColors.CleanNeutral,
    onSecondaryContainer = TixBoxColors.CleanInk,
    background = TixBoxColors.CleanWhite,
    onBackground = TixBoxColors.CleanInk,
    surface = TixBoxColors.CleanWhite,
    onSurface = TixBoxColors.CleanInk,
    surfaceVariant = TixBoxColors.CleanNeutral,
    onSurfaceVariant = TixBoxColors.SecondaryInk,
    surfaceContainerLowest = TixBoxColors.CleanWhite,
    surfaceContainerLow = TixBoxColors.CleanWhite,
    surfaceContainer = TixBoxColors.CleanWhite,
    surfaceContainerHigh = TixBoxColors.CleanNeutral,
    surfaceContainerHighest = TixBoxColors.CleanNeutral,
    outline = TixBoxColors.CleanInk,
    outlineVariant = TixBoxColors.CleanNeutral,
)

/**
 * Chủ đề giao diện gốc của ứng dụng TixBox theo ngôn ngữ thiết kế Clean Ticket.
 *
 * Tác dụng:
 * Áp dụng cố định bảng màu sáng [CleanTicketColorScheme] và kiểu chữ [TixBoxTypography]
 * cho toàn bộ cây Composable, tắt hoàn toàn Dynamic Color của hệ thống.
 *
 * Đầu vào:
 * @param content Nội dung Composable con được bọc trong chủ đề TixBox.
 *
 * Đầu ra:
 * Hiển thị [content] với cấu hình [MaterialTheme] đồng nhất trên mọi phiên bản Android.
 */
@Composable
fun TixBoxTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CleanTicketColorScheme,
        typography = TixBoxTypography,
        content = content,
    )
}
