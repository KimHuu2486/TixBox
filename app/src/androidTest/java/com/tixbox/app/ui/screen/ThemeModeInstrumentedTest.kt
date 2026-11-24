package com.tixbox.app.ui.screen

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.SavedStateHandle
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.geometry.HallLayoutEngine
import com.tixbox.app.ui.canvas.SEAT_MAP_CANVAS_TEST_TAG
import com.tixbox.app.ui.canvas.ViewportController
import com.tixbox.app.ui.canvas.rememberViewportController
import com.tixbox.app.ui.components.SHEET_SELECTED_LIST_TEST_TAG
import com.tixbox.app.ui.components.SHEET_TOGGLE_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.categoryFilterChipTestTag
import com.tixbox.app.ui.components.selectedSeatRowTestTag
import com.tixbox.app.ui.state.SeatFilter
import com.tixbox.app.ui.theme.DarkTixBoxColors
import com.tixbox.app.ui.theme.LightTixBoxColors
import com.tixbox.app.ui.theme.ThemeMode
import com.tixbox.app.ui.theme.TixBoxColorPalette
import com.tixbox.app.ui.theme.TixBoxTheme
import com.tixbox.app.ui.viewmodel.SeatMapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Bộ kiểm thử tích hợp cho menu chọn giao diện (`Theo hệ thống / Sáng / Tối`) và tính bất biến của camera,
 * danh sách ghế chọn cũng như bộ lọc khi đổi giao diện.
 *
 * Tác dụng:
 * Xác minh đổi Sáng/Tối trong app áp dụng tức thì đúng bảng màu [LightTixBoxColors]/[DarkTixBoxColors],
 * giữ nguyên hoàn toàn `scale`, `offset`, `bounds`, ghế chọn và bộ lọc đang kích hoạt, đồng thời
 * chứng minh chế độ [ThemeMode.SYSTEM] tự động bám theo cấu hình Sáng/Tối của Android.
 *
 * Đầu vào:
 * Khởi chạy [SeatMapScreen] trong [TixBoxTheme] bằng [createComposeRule].
 *
 * Đầu ra:
 * Xác nhận hành vi đổi giao diện trong app ổn định, đúng nhãn trợ năng và không làm mất trạng thái người dùng.
 */
class ThemeModeInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * Kiểm tra đổi giao diện `Theo hệ thống → Tối → Sáng` trong lúc đang phóng to vào ghế `E2`,
     * đang chọn `E2` và đang bật bộ lọc `Ghế VIP`: bảng màu đổi tức thì còn góc nhìn, lựa chọn và bộ lọc giữ nguyên.
     *
     * Tác dụng:
     * Đảm bảo thao tác đổi giao diện trong menu `Giao diện` không gây đặt lại camera, không xóa ghế chọn
     * và luôn đánh dấu chính xác mục đang chọn.
     *
     * Đầu vào:
     * Màn hình [SeatMapScreen] khởi đầu với `ThemeMode.SYSTEM`, ghế `E2` đang chọn & phóng lớn, lọc `Ghế VIP`.
     *
     * Đầu ra:
     * Xác nhận `TixBoxTheme.colors` chuyển đúng sang `DarkTixBoxColors` rồi `LightTixBoxColors`
     * với `bounds`, `scale`, `offset`, `selectedSeatIds` và `filter` không đổi.
     */
    @Test
    fun themeSwitchWhileZoomedPreservesCameraSelectionFilterAndUpdatesPalette() {
        val viewModel = SeatMapViewModel(SavedStateHandle())
        var currentMode by mutableStateOf(ThemeMode.SYSTEM)
        lateinit var controller: ViewportController
        lateinit var activePalette: TixBoxColorPalette

        composeRule.setContent {
            val dark = currentMode.isDark(systemInDarkTheme = isSystemInDarkTheme())
            TixBoxTheme(darkTheme = dark) {
                activePalette = TixBoxTheme.colors
                controller = rememberViewportController()
                SeatMapScreen(
                    viewModel = viewModel,
                    viewportController = controller,
                    themeMode = currentMode,
                    onThemeModeChange = { currentMode = it },
                )
            }
        }
        composeRule.waitForIdle()

        val geometry = HallLayoutEngine.buildGeometry(viewModel.uiState.value.seats)
        val e2 = geometry.seatById.getValue("E2")
        val defaultViewport = controller.bounds!!.defaultViewport()

        // 1. Chọn E2, mở sheet và định vị E2 để đưa camera vào trạng thái đang phóng lớn.
        composeRule.onNodeWithTag(SEAT_MAP_CANVAS_TEST_TAG).performTouchInput {
            click(defaultViewport.worldToScreen(e2.rect.center))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SHEET_SELECTED_LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(selectedSeatRowTestTag("E2")))
        composeRule.onNodeWithTag(selectedSeatRowTestTag("E2")).performClick()
        composeRule.waitForIdle()

        // 2. Bật bộ lọc Ghế VIP trong khi đang phóng lớn.
        composeRule.onNodeWithTag(categoryFilterChipTestTag(SeatCategory.VIP)).performClick()
        composeRule.waitForIdle()

        val boundsBefore = controller.bounds!!
        val zoomedViewport = controller.viewport
        val expectedFilter = SeatFilter(categories = setOf(SeatCategory.VIP))
        assertTrue("Camera phải đang phóng lớn trước khi đổi theme", zoomedViewport.scale >= defaultViewport.scale * 2.0f)

        // 3. Mở menu Giao diện (tìm bằng nhãn trợ năng), xác nhận Theo hệ thống đang chọn, chuyển sang Tối.
        composeRule.onNodeWithContentDescription("Giao diện").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(themeOptionTestTag(ThemeMode.SYSTEM)).assertIsSelected()
        composeRule.onNodeWithTag(themeOptionTestTag(ThemeMode.DARK)).performClick()
        composeRule.waitForIdle()

        assertEquals(ThemeMode.DARK, currentMode)
        assertEquals(DarkTixBoxColors, activePalette)
        assertEquals(boundsBefore, controller.bounds)
        assertEquals(zoomedViewport.scale, controller.viewport.scale, 1e-4f)
        assertTrue((controller.viewport.offset - zoomedViewport.offset).getDistance() < 1e-3f)
        assertEquals(listOf("E2"), viewModel.uiState.value.selectedSeatIds)
        assertEquals(expectedFilter, viewModel.uiState.value.filter)

        // 4. Mở lại menu, xác nhận Tối đang được đánh dấu, chuyển sang Sáng và kiểm tra mọi trạng thái vẫn giữ nguyên.
        composeRule.onNodeWithTag(THEME_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(themeOptionTestTag(ThemeMode.DARK)).assertIsSelected()
        composeRule.onNodeWithTag(themeOptionTestTag(ThemeMode.LIGHT)).performClick()
        composeRule.waitForIdle()

        assertEquals(ThemeMode.LIGHT, currentMode)
        assertEquals(LightTixBoxColors, activePalette)
        assertEquals(boundsBefore, controller.bounds)
        assertEquals(zoomedViewport.scale, controller.viewport.scale, 1e-4f)
        assertTrue((controller.viewport.offset - zoomedViewport.offset).getDistance() < 1e-3f)
        assertEquals(listOf("E2"), viewModel.uiState.value.selectedSeatIds)
        assertEquals(expectedFilter, viewModel.uiState.value.filter)
    }

    /**
     * Kiểm tra chế độ [ThemeMode.SYSTEM] tự động đổi giữa [LightTixBoxColors] và [DarkTixBoxColors]
     * khi cấu hình `uiMode` của Android đổi giữa ngày và đêm.
     *
     * Tác dụng:
     * Xác minh nhánh `Theo hệ thống` phản ứng đúng với `isSystemInDarkTheme()` của Compose.
     *
     * Đầu vào:
     * Chuyển đổi `Configuration.uiMode` giữa `UI_MODE_NIGHT_NO` và `UI_MODE_NIGHT_YES`.
     *
     * Đầu ra:
     * Xác nhận `TixBoxTheme.colors` tự đổi giữa `LightTixBoxColors` và `DarkTixBoxColors`.
     */
    @Test
    fun systemThemeModeFollowsAndroidDarkModeConfiguration() {
        var simulateAndroidNight by mutableStateOf(false)
        lateinit var activePalette: TixBoxColorPalette

        composeRule.setContent {
            val baseConfig = LocalConfiguration.current
            val effectiveConfig = Configuration(baseConfig).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    if (simulateAndroidNight) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(LocalConfiguration provides effectiveConfig) {
                val isDark = ThemeMode.SYSTEM.isDark(systemInDarkTheme = isSystemInDarkTheme())
                TixBoxTheme(darkTheme = isDark) {
                    activePalette = TixBoxTheme.colors
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(LightTixBoxColors, activePalette)

        composeRule.runOnIdle { simulateAndroidNight = true }
        composeRule.waitForIdle()
        assertEquals(DarkTixBoxColors, activePalette)

        composeRule.runOnIdle { simulateAndroidNight = false }
        composeRule.waitForIdle()
        assertEquals(LightTixBoxColors, activePalette)
    }
}
