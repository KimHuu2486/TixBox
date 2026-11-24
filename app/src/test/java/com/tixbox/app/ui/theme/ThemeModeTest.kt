package com.tixbox.app.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Bộ kiểm thử đơn vị cho [ThemeMode] và bảng màu Sáng/Tối của TixBox.
 *
 * Tác dụng:
 * Xác minh logic suy ra trạng thái tối theo 3 chế độ (`SYSTEM`, `LIGHT`, `DARK`), khả năng khôi phục
 * an toàn chuỗi lưu trữ và các bất biến màu sắc cùng tỷ lệ tương phản WCAG AA trên nền tối `#121212`
 * và nền cam `#F26430`.
 *
 * Đầu vào:
 * Các giá trị enum [ThemeMode] cùng hai thể hiện [LightTixBoxColors] và [DarkTixBoxColors].
 *
 * Đầu ra:
 * Xác nhận chế độ giao diện hoạt động xác định và đạt chuẩn tương phản trên cả Sáng lẫn Tối.
 */
class ThemeModeTest {
    /**
     * Kiểm tra [ThemeMode.isDark] cho đủ 3 chế độ khi hệ thống ở cả hai trạng thái Sáng và Tối.
     *
     * Tác dụng:
     * Bảo đảm `SYSTEM` bám theo hệ điều hành, còn `LIGHT`/`DARK` luôn giữ đúng lựa chọn của app
     * bất kể cài đặt Sáng/Tối hiện hành của Android.
     *
     * Đầu vào:
     * Tổ hợp 3 giá trị [ThemeMode] × 2 trạng thái `systemInDarkTheme`.
     *
     * Đầu ra:
     * Xác nhận toàn bộ 6 tổ hợp trả về đúng giá trị boolean kỳ vọng.
     */
    @Test
    fun isDarkResolvesAllThreeModesAccurately() {
        assertFalse(ThemeMode.SYSTEM.isDark(systemInDarkTheme = false))
        assertTrue(ThemeMode.SYSTEM.isDark(systemInDarkTheme = true))

        assertFalse(ThemeMode.LIGHT.isDark(systemInDarkTheme = false))
        assertFalse(ThemeMode.LIGHT.isDark(systemInDarkTheme = true))

        assertTrue(ThemeMode.DARK.isDark(systemInDarkTheme = false))
        assertTrue(ThemeMode.DARK.isDark(systemInDarkTheme = true))
    }

    /**
     * Kiểm tra [ThemeMode.fromStorageValue] khôi phục đúng giá trị hợp lệ và rơi an toàn về [ThemeMode.SYSTEM].
     *
     * Tác dụng:
     * Chống lỗi khi `SharedPreferences` chưa có khóa hoặc chứa chuỗi lạ.
     *
     * Đầu vào:
     * Các chuỗi `"SYSTEM"`, `"LIGHT"`, `"DARK"`, `null`, rỗng và chuỗi không hợp lệ.
     *
     * Đầu ra:
     * Xác nhận giải mã chính xác và rơi về [ThemeMode.SYSTEM] với mọi đầu vào không hợp lệ.
     */
    @Test
    fun fromStorageValueFallsBackSafelyToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageValue("SYSTEM"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageValue("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageValue("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageValue(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageValue(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageValue("LEGACY_MODE"))
    }

    /**
     * Kiểm tra mã màu cốt lõi của chế độ Sáng và chế độ Tối cùng chuẩn tương phản WCAG AA (>= 4.5:1).
     *
     * Tác dụng:
     * Khẳng định chế độ sáng giữ nguyên Clean Ticket (`#FFFFFF`, `#171717`, `#E5E7EB`, `#D84315`),
     * chế độ tối dùng nền `#121212`, cam `#F26430` với chữ/dấu tích `#121212` trên nền cam và đều vượt ngưỡng 4.5:1.
     *
     * Đầu vào:
     * Hai hằng số [LightTixBoxColors] và [DarkTixBoxColors].
     *
     * Đầu ra:
     * Xác nhận đúng mã màu và tỷ lệ tương phản đạt chuẩn đọc.
     */
    @Test
    fun lightAndDarkPalettesPreserveTokensAndMeetWcagContrast() {
        assertEquals(Color(0xFFFFFFFF), LightTixBoxColors.surface)
        assertEquals(Color(0xFF171717), LightTixBoxColors.ink)
        assertEquals(Color(0xFFE5E7EB), LightTixBoxColors.neutral)
        assertEquals(Color(0xFFD84315), LightTixBoxColors.accent)
        assertEquals(Color(0xFFFFFFFF), LightTixBoxColors.onAccent)

        assertEquals(Color(0xFF121212), DarkTixBoxColors.surface)
        assertEquals(Color(0xFFF3F4F6), DarkTixBoxColors.ink)
        assertEquals(Color(0xFFF26430), DarkTixBoxColors.accent)
        assertEquals(Color(0xFF121212), DarkTixBoxColors.onAccent)

        val accentOnDark = contrastRatio(DarkTixBoxColors.accent, DarkTixBoxColors.surface)
        val onAccentOnDarkOrange = contrastRatio(DarkTixBoxColors.onAccent, DarkTixBoxColors.accent)
        val inkOnDark = contrastRatio(DarkTixBoxColors.ink, DarkTixBoxColors.surface)

        assertTrue("Cam tối trên nền #121212 phải >= 4.5:1 (hiện $accentOnDark)", accentOnDark >= 4.5)
        assertTrue("Chữ/dấu tích #121212 trên nền cam #F26430 phải >= 4.5:1 (hiện $onAccentOnDarkOrange)", onAccentOnDarkOrange >= 4.5)
        assertTrue("Chữ sáng trên nền #121212 phải >= 10:1 (hiện $inkOnDark)", inkOnDark >= 10.0)
    }

    /**
     * Kiểm tra màu ghế còn trống theo hạng ghế ở cả bảng màu Sáng lẫn Tối.
     *
     * Tác dụng:
     * Bảo đảm ghế còn trống nổi rõ trên nền màn hình, viền tách khỏi ruột ghế, ba hạng ghế có màu khác nhau
     * và không trùng sắc cam của ghế đang chọn hay màu nền của ghế đã đặt.
     *
     * Đầu vào:
     * Hai hằng số [LightTixBoxColors] và [DarkTixBoxColors].
     *
     * Đầu ra:
     * Xác nhận viền ghế đạt tương phản tối thiểu 3:1 (WCAG 1.4.11) và các màu hạng ghế phân biệt nhau.
     */
    @Test
    fun seatTonesStandOutFromBackgroundAndStayDistinct() {
        for (palette in listOf(LightTixBoxColors, DarkTixBoxColors)) {
            val tones = listOf(palette.standardSeat, palette.vipSeat, palette.coupleSeat)
            for (tone in tones) {
                val outlineOnSurface = contrastRatio(tone.outline, palette.surface)
                val outlineOnFill = contrastRatio(tone.outline, tone.fill)
                assertTrue("Viền ghế trên nền màn hình phải >= 3:1 (hiện $outlineOnSurface)", outlineOnSurface >= 3.0)
                assertTrue("Viền ghế trên ruột ghế phải >= 3:1 (hiện $outlineOnFill)", outlineOnFill >= 3.0)
                assertTrue("Ruột ghế trống phải khác nền ghế đã đặt", tone.fill != palette.neutral)
                assertTrue("Viền ghế trống phải khác màu nhấn của ghế đang chọn", tone.outline != palette.accent)
            }
            assertEquals("Ba hạng ghế phải có ba màu viền khác nhau", 3, tones.map { it.outline }.toSet().size)
            assertEquals("Ba hạng ghế phải có ba màu ruột khác nhau", 3, tones.map { it.fill }.toSet().size)
        }
    }

    /**
     * Tính tỷ lệ tương phản WCAG 2.1 giữa hai màu không trong suốt [first] và [second].
     *
     * Tác dụng:
     * Cung cấp phép đo định lượng chuẩn cho bộ kiểm thử độ tương phản của bảng màu Sáng/Tối.
     *
     * Đầu vào:
     * @param first Màu thứ nhất.
     * @param second Màu thứ hai.
     *
     * Đầu ra:
     * @return Tỷ lệ tương phản trong khoảng `[1.0, 21.0]`.
     */
    private fun contrastRatio(first: Color, second: Color): Double {
        val l1 = relativeLuminance(first)
        val l2 = relativeLuminance(second)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    /**
     * Tính độ chói tương đối (relative luminance) theo chuẩn sRGB của WCAG 2.1.
     *
     * Tác dụng:
     * Quy đổi ba kênh RGB tuyến tính sang độ chói chuẩn để tính [contrastRatio].
     *
     * Đầu vào:
     * @param color Màu cần tính độ chói.
     *
     * Đầu ra:
     * @return Giá trị độ chói trong khoảng `[0.0, 1.0]`.
     */
    private fun relativeLuminance(color: Color): Double =
        0.2126 * linearizeChannel(color.red) +
            0.7152 * linearizeChannel(color.green) +
            0.0722 * linearizeChannel(color.blue)

    /**
     * Tuyến tính hóa một kênh màu sRGB chuẩn hóa `[0f..1f]` theo công thức WCAG 2.1.
     *
     * Tác dụng:
     * Chuyển đổi giá trị gamma sRGB sang cường độ tuyến tính phục vụ tính độ chói [relativeLuminance].
     *
     * Đầu vào:
     * @param channel Giá trị một kênh màu đỏ/lục/lam trong khoảng `[0f, 1f]`.
     *
     * Đầu ra:
     * @return Giá trị cường độ tuyến tính của kênh màu.
     */
    private fun linearizeChannel(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
}
