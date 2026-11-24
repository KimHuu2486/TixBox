package com.tixbox.app.ui.screen

import android.app.Application
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.os.Parcel
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.SavedStateViewModelFactory
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.enableSavedStateHandles
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.test.platform.app.InstrumentationRegistry
import com.tixbox.app.MainActivity
import com.tixbox.app.domain.model.SeatAvailability
import com.tixbox.app.domain.model.SeatCategory
import com.tixbox.app.ui.components.ACTIVE_FILTER_BANNER_TEST_TAG
import com.tixbox.app.ui.components.SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.SHEET_SELECTED_LIST_TEST_TAG
import com.tixbox.app.ui.components.SHEET_TOGGLE_BUTTON_TEST_TAG
import com.tixbox.app.ui.components.SHEET_TOTAL_PRICE_TEST_TAG
import com.tixbox.app.ui.components.selectedSeatRowTestTag
import com.tixbox.app.ui.format.PriceFormatter
import com.tixbox.app.ui.state.SeatFilter
import com.tixbox.app.ui.state.SeatTapFeedback
import com.tixbox.app.ui.viewmodel.SeatMapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Rule
import org.junit.Test

/**
 * Bộ kiểm thử tích hợp bảo toàn trạng thái trên [MainActivity] thật khi xoay màn hình và tái tạo Activity.
 *
 * Tác dụng:
 * Xác minh [MainActivity] khởi tạo [SeatMapViewModel] qua `SavedStateViewModelFactory` không lỗi,
 * đồng thời giữ nguyên danh sách ghế đã chọn, tổng tiền và trạng thái Bottom Sheet mở rộng
 * xuyên suốt quá trình tái tạo Activity (`recreate()`) và xoay dọc ↔ ngang (ca P3-S5).
 *
 * Đầu vào:
 * Khởi chạy [MainActivity] thật bằng [createAndroidComposeRule].
 *
 * Đầu ra:
 * Xác nhận trạng thái UI và ViewModel nhất quán sau cả `recreate()` lẫn xoay hướng màn hình.
 */
class MainActivityStateRestorationInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /**
     * Ca P3-S5: Chọn ghế và mở rộng Bottom Sheet trên [MainActivity], sau đó thực hiện `recreate()`
     * và xoay dọc → ngang → dọc; toàn bộ danh sách chọn, tổng tiền và trạng thái mở rộng sheet
     * phải được giữ nguyên.
     *
     * Tác dụng:
     * Kiểm chứng đường dẫn thực tế của `SavedStateHandle` + `ViewModelProvider` + `rememberSaveable`
     * của `BottomSheetScaffoldState` trong vòng đời Activity thật của Android.
     *
     * Đầu vào:
     * Hai ghế còn trống (1 Ghế thường, 1 Ghế đôi) và trạng thái Bottom Sheet `Expanded` trên [MainActivity].
     *
     * Đầu ra:
     * Xác nhận sau `recreate()`, sau xoay ngang và sau xoay dọc trở lại, cả hai ghế, tổng tiền `285.000 ₫`
     * và nút `Đặt vé` (trạng thái mở rộng của sheet) vẫn hiển thị chính xác.
     */
    @Test
    fun selectedSeatsTotalAndExpandedSheetSurviveActivityRecreationAndRotation() {
        val initialViewModel = ViewModelProvider(composeRule.activity)[SeatMapViewModel::class.java]
        val seats = initialViewModel.uiState.value.seats
        val standardSeat = seats.first {
            it.category == SeatCategory.STANDARD && it.baseAvailability == SeatAvailability.AVAILABLE
        }
        val coupleSeat = seats.first {
            it.category == SeatCategory.COUPLE && it.baseAvailability == SeatAvailability.AVAILABLE
        }

        composeRule.runOnIdle {
            initialViewModel.onCanvasTapped(standardSeat.id)
            initialViewModel.onCanvasTapped(coupleSeat.id)
            initialViewModel.toggleCategoryFilter(SeatCategory.VIP)
            initialViewModel.toggleAvailabilityFilter(SeatAvailability.AVAILABLE)
        }
        composeRule.waitForIdle()

        // Mở rộng Bottom Sheet trước khi tái tạo/xoay màn hình.
        composeRule.onNodeWithTag(SHEET_TOGGLE_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG).assertIsDisplayed()

        val expectedTotal = PriceFormatter.formatVnd(285_000L)
        val expectedIds = listOf(standardSeat.id, coupleSeat.id)
        val expectedFilter = SeatFilter(
            categories = setOf(SeatCategory.VIP),
            availabilities = setOf(SeatAvailability.AVAILABLE),
        )

        try {
            // 1. Tái tạo Activity (recreate).
            composeRule.activityRule.scenario.recreate()
            composeRule.waitForIdle()
            assertStateRestored(expectedIds, expectedTotal, expectedFilter)

            // 2. Xoay sang chế độ ngang (landscape) và đợi cấu hình mới hoàn tất.
            rotateAndWait(
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                expectedConfigOrientation = Configuration.ORIENTATION_LANDSCAPE,
            )
            assertStateRestored(expectedIds, expectedTotal, expectedFilter)

            // 3. Xoay trở lại chế độ dọc (portrait) và đợi cấu hình mới hoàn tất.
            rotateAndWait(
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
                expectedConfigOrientation = Configuration.ORIENTATION_PORTRAIT,
            )
            assertStateRestored(expectedIds, expectedTotal, expectedFilter)
        } finally {
            composeRule.activityRule.scenario.onActivity { activity ->
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    /**
     * Kiểm chứng khôi phục thực sự qua cơ chế Android `SavedStateRegistry` + `Bundle` + `Parcel`
     * sang một owner mới hoàn toàn với `ViewModelStore` mới và `SavedStateHandle` mới.
     *
     * Tác dụng:
     * Khác với `recreate()` vốn giữ lại `ViewModelStore` trong bộ nhớ, bài test này thực thi đầy đủ
     * chu trình lưu `performSave(Bundle)` → tuần tự hóa qua `Parcel` → tạo owner mới `performRestore(Bundle)`
     * → khởi tạo `SeatMapViewModel` mới qua `SavedStateViewModelFactory` để xác nhận danh sách chọn,
     * danh sách đã đặt trong phiên, tổng tiền và phản hồi chạm được khôi phục nguyên vẹn từ dữ liệu Android đã lưu.
     *
     * Đầu vào:
     * Hai thể hiện [SavedStateViewModelTestOwner] độc lập dùng chung [Application] của [MainActivity].
     *
     * Đầu ra:
     * Xác nhận `restoredVm !== originalVm` và mọi trường Phase 3–4 (`selectedSeatIds`, `bookedSeatIds`,
     * `totalPriceVnd`, `tapFeedback`, `filter`) khớp 100% sau vòng tuần tự hóa `Bundle`/`Parcel`.
     */
    @Test
    fun androidSavedStateRegistryRoundTripRestoresSelectionBookingTotalFeedbackAndFilterIntoNewOwner() {
        val application = composeRule.activity.application
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val owner1 = SavedStateViewModelTestOwner(application)
            owner1.restoreAndStart(savedState = null)
            val originalVm = ViewModelProvider(owner1)[SeatMapViewModel::class.java]

            val availables = originalVm.uiState.value.seats.filter {
                it.baseAvailability == SeatAvailability.AVAILABLE
            }
            val bookedSeat = availables.first { it.category == SeatCategory.VIP }
            val selectedStandard = availables.first {
                it.category == SeatCategory.STANDARD && it.id != bookedSeat.id
            }
            val selectedCouple = availables.first {
                it.category == SeatCategory.COUPLE && it.id != bookedSeat.id
            }

            // Tạo đủ trạng thái Phase 3 (đặt trong phiên, chọn, tổng tiền, phản hồi chạm) và Phase 4 (bộ lọc).
            originalVm.onCanvasTapped(bookedSeat.id)
            originalVm.confirmBooking()
            originalVm.onCanvasTapped(selectedStandard.id)
            originalVm.onCanvasTapped(selectedCouple.id)
            originalVm.toggleCategoryFilter(SeatCategory.VIP)
            originalVm.toggleAvailabilityFilter(SeatAvailability.AVAILABLE)

            val savedBundle = Bundle()
            owner1.saveState(savedBundle)
            owner1.destroy()

            // Tuần tự hóa và giải tuần tự hóa qua Parcel thật của Android để chứng minh tương thích Bundle.
            val restoredBundle = roundTripThroughParcel(savedBundle)

            val owner2 = SavedStateViewModelTestOwner(application)
            owner2.restoreAndStart(savedState = restoredBundle)
            val restoredVm = ViewModelProvider(owner2)[SeatMapViewModel::class.java]

            assertNotSame("Phải tạo thể hiện SeatMapViewModel mới gắn SavedStateHandle mới", originalVm, restoredVm)
            val restoredState = restoredVm.uiState.value
            assertEquals(setOf(bookedSeat.id), restoredState.bookedSeatIds)
            assertEquals(listOf(selectedStandard.id, selectedCouple.id), restoredState.selectedSeatIds)
            assertEquals(285_000L, restoredState.totalPriceVnd)
            assertEquals(SeatTapFeedback.SeatHit(selectedCouple.id), restoredState.tapFeedback)
            assertEquals(
                SeatFilter(
                    categories = setOf(SeatCategory.VIP),
                    availabilities = setOf(SeatAvailability.AVAILABLE),
                ),
                restoredState.filter,
            )
            owner2.destroy()
        }
    }

    /**
     * Tuần tự hóa một [Bundle] qua [Parcel] thật của Android rồi đọc ngược ra một [Bundle] mới.
     *
     * Tác dụng:
     * Mô phỏng chính xác bước đóng gói IPC khi hệ điều hành Android lưu và khôi phục trạng thái tiến trình.
     *
     * Đầu vào:
     * @param source [Bundle] chứa dữ liệu đã lưu từ `SavedStateRegistryController.performSave`.
     *
     * Đầu ra:
     * @return Thể hiện [Bundle] mới đã đi qua chu trình ghi/đọc [Parcel].
     */
    private fun roundTripThroughParcel(source: Bundle): Bundle {
        val parcel = Parcel.obtain()
        return try {
            parcel.writeBundle(source)
            parcel.setDataPosition(0)
            parcel.readBundle(MainActivity::class.java.classLoader)!!
        } finally {
            parcel.recycle()
        }
    }

    /**
     * Chủ sở hữu vòng đời, `ViewModelStore` và `SavedStateRegistry` độc lập mô phỏng một Activity mới
     * để kiểm chứng khôi phục `SavedStateHandle` qua `SavedStateViewModelFactory`.
     *
     * Tác dụng:
     * Cho phép bài test chạy chu trình `performSave` → `Parcel` → owner mới `performRestore` → tạo
     * `SeatMapViewModel` mới mà không tái sử dụng `ViewModelStore` cũ.
     *
     * Đầu vào:
     * @property application Đối tượng [Application] truyền vào [SavedStateViewModelFactory].
     *
     * Đầu ra:
     * Cung cấp đầy đủ hợp đồng [LifecycleOwner], [ViewModelStoreOwner], [SavedStateRegistryOwner]
     * và [HasDefaultViewModelProviderFactory] giống [androidx.activity.ComponentActivity].
     */
    private class SavedStateViewModelTestOwner(
        private val application: Application,
    ) : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner, HasDefaultViewModelProviderFactory {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val viewModelStore: ViewModelStore = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        override val defaultViewModelProviderFactory: ViewModelProvider.Factory
            get() = SavedStateViewModelFactory(application, this, null)

        override val defaultViewModelCreationExtras: CreationExtras
            get() = MutableCreationExtras().apply {
                set(ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY, application)
                set(SAVED_STATE_REGISTRY_OWNER_KEY, this@SavedStateViewModelTestOwner)
                set(VIEW_MODEL_STORE_OWNER_KEY, this@SavedStateViewModelTestOwner)
            }

        /**
         * Khởi tạo bộ lưu trạng thái từ [savedState] và đưa vòng đời owner lên trạng thái `RESUMED`.
         *
         * Tác dụng:
         * Chuẩn bị đầy đủ `SavedStateRegistry` và `enableSavedStateHandles()` trước khi tạo ViewModel.
         *
         * Đầu vào:
         * @param savedState [Bundle] đã lưu trước đó hoặc `null` khi khởi tạo mới.
         *
         * Đầu ra:
         * Owner sẵn sàng cung cấp [SeatMapViewModel] qua [ViewModelProvider].
         */
        fun restoreAndStart(savedState: Bundle?) {
            savedStateController.performAttach()
            enableSavedStateHandles()
            savedStateController.performRestore(savedState)
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        /**
         * Ghi toàn bộ trạng thái đã đăng ký trong `SavedStateRegistry` vào [outBundle].
         *
         * Tác dụng:
         * Kích hoạt các `SavedStateProvider` của `SavedStateHandle` ghi xuống [Bundle].
         *
         * Đầu vào:
         * @param outBundle [Bundle] đích nhận dữ liệu lưu trạng thái.
         *
         * Đầu ra:
         * [outBundle] chứa đầy đủ dữ liệu trạng thái đã lưu của owner hiện tại.
         */
        fun saveState(outBundle: Bundle) {
            savedStateController.performSave(outBundle)
        }

        /**
         * Giải phóng `ViewModelStore` và đưa vòng đời owner về trạng thái `DESTROYED`.
         *
         * Tác dụng:
         * Dọn sạch tài nguyên của owner giả lập sau khi hoàn tất bước kiểm thử.
         *
         * Đầu vào:
         * Không nhận tham số.
         *
         * Đầu ra:
         * Kết thúc vòng đời owner và xóa sạch `ViewModelStore`.
         */
        fun destroy() {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
            viewModelStore.clear()
        }
    }

    /**
     * Yêu cầu xoay hướng [MainActivity] và chờ đến khi Activity tái tạo xong với đúng hướng mới.
     *
     * Tác dụng:
     * Đồng bộ hóa vòng đời Activity sau khi gọi `requestedOrientation` trước khi thực hiện
     * các truy vấn semantics Compose ở cấu hình màn hình mới.
     *
     * Đầu vào:
     * @param requestedOrientation Hằng số hướng của [ActivityInfo] cần áp dụng.
     * @param expectedConfigOrientation Hằng số hướng của [Configuration] cần chờ xuất hiện.
     *
     * Đầu ra:
     * Hoàn tất khi Activity đang hoạt động ở đúng hướng màn hình [expectedConfigOrientation].
     */
    private fun rotateAndWait(
        requestedOrientation: Int,
        expectedConfigOrientation: Int,
    ) {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.requestedOrientation = requestedOrientation
        }
        val deadline = System.currentTimeMillis() + 10_000L
        while (System.currentTimeMillis() < deadline) {
            var matched = false
            composeRule.activityRule.scenario.onActivity { activity ->
                matched = activity.resources.configuration.orientation == expectedConfigOrientation
            }
            if (matched) break
            Thread.sleep(100L)
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        composeRule.waitForIdle()
    }

    /**
     * Khẳng định danh sách ghế chọn, tổng tiền, bộ lọc và trạng thái mở rộng của Bottom Sheet vẫn đúng sau thay đổi vòng đời.
     *
     * Tác dụng:
     * Tập trung các khẳng định dùng lại sau mỗi mốc `recreate()` và xoay màn hình dọc ↔ ngang.
     *
     * Đầu vào:
     * @param expectedIds Danh sách mã ghế kỳ vọng còn giữ trong `ViewModel`.
     * @param expectedTotal Chuỗi tổng tiền VND kỳ vọng trên Bottom Sheet.
     * @param expectedFilter Điều kiện lọc [SeatFilter] kỳ vọng được bảo toàn.
     *
     * Đầu ra:
     * Ném lỗi kiểm thử nếu bất kỳ trạng thái nào bị mất hoặc sheet bị đóng ngoài ý muốn.
     */
    private fun assertStateRestored(
        expectedIds: List<String>,
        expectedTotal: String,
        expectedFilter: SeatFilter,
    ) {
        val currentViewModel = ViewModelProvider(composeRule.activity)[SeatMapViewModel::class.java]
        assertEquals(expectedIds, currentViewModel.uiState.value.selectedSeatIds)
        assertEquals(285_000L, currentViewModel.uiState.value.totalPriceVnd)
        assertEquals(expectedFilter, currentViewModel.uiState.value.filter)

        val totalText = composeRule.onNodeWithTag(SHEET_TOTAL_PRICE_TEST_TAG)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString(separator = "") { it.text }
        assertEquals(expectedTotal, totalText)

        composeRule.onNodeWithTag(ACTIVE_FILTER_BANNER_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(SHEET_SELECTED_LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(selectedSeatRowTestTag(expectedIds.first())))
        composeRule.onNodeWithTag(selectedSeatRowTestTag(expectedIds.first())).assertIsDisplayed()
        // Ở chế độ ngang chiều cao hẹp, nút Đặt vé nằm trong danh sách cuộn hợp nhất của sheet mở rộng.
        runCatching {
            composeRule.onNodeWithTag(SHEET_SELECTED_LIST_TEST_TAG)
                .performScrollToNode(hasTestTag(SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG))
        }
        composeRule.onNodeWithTag(SHEET_CONFIRM_BOOKING_BUTTON_TEST_TAG).assertIsDisplayed()
    }
}
