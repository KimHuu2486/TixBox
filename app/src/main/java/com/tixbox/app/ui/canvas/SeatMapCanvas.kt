package com.tixbox.app.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.tixbox.app.R
import com.tixbox.app.domain.model.SeatSection
import com.tixbox.app.geometry.HallGeometry
import com.tixbox.app.ui.canvas.SeatMapRenderer.renderHall
import com.tixbox.app.ui.format.SeatLabels
import com.tixbox.app.ui.state.SeatMapUiState
import kotlin.math.min

/**
 * Thành phần Compose `Canvas` duy nhất hiển thị toàn bộ 192 ghế của phòng chiếu TixBox.
 *
 * Tác dụng:
 * Khởi tạo và lưu đệm [SeatMapResources] ngoài vòng vẽ, tự động tính tỷ lệ vừa khít
 * khung nhìn ban đầu (fit-to-viewport) để sơ đồ hiển thị cân đối, rõ ràng trên màn hình dọc,
 * rồi ủy quyền toàn bộ thao tác vẽ cho [SeatMapRenderer]. Không tạo Composable riêng cho từng ghế.
 * (Pan, Zoom và hit-testing sẽ được bổ sung vào thành phần này ở Phase 2.)
 *
 * Đầu vào:
 * @param uiState Trạng thái hiện tại chứa danh sách 192 ghế và trạng thái hiệu lực.
 * @param geometry Hình học tọa độ thế giới đã tính sẵn bởi [com.tixbox.app.geometry.HallLayoutEngine].
 * @param modifier [Modifier] bố cục từ màn hình cha.
 *
 * Đầu ra:
 * Hiển thị một bề mặt vẽ `Canvas` duy nhất chứa toàn bộ phòng chiếu, đã cắt gọn theo khung biên
 * và gắn mô tả ngữ nghĩa hỗ trợ trợ năng bằng tiếng Việt.
 */
@Composable
fun SeatMapCanvas(
    uiState: SeatMapUiState,
    geometry: HallGeometry,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val screenLabelText = stringResource(id = R.string.screen_label)
    val standardSectionName = stringResource(id = SeatLabels.sectionLabelRes(SeatSection.STANDARD_ZONE))
    val vipSectionName = stringResource(id = SeatLabels.sectionLabelRes(SeatSection.VIP_ZONE))
    val coupleSectionName = stringResource(id = SeatLabels.sectionLabelRes(SeatSection.COUPLE_ZONE))
    val canvasDescription = stringResource(
        id = R.string.seat_map_canvas_description,
        uiState.totalSeatCount,
    )

    val sectionNames = remember(standardSectionName, vipSectionName, coupleSectionName) {
        mapOf(
            SeatSection.STANDARD_ZONE to standardSectionName,
            SeatSection.VIP_ZONE to vipSectionName,
            SeatSection.COUPLE_ZONE to coupleSectionName,
        )
    }

    val resources = remember(geometry, textMeasurer, screenLabelText, sectionNames) {
        SeatMapResources.create(
            geometry = geometry,
            textMeasurer = textMeasurer,
            screenLabelText = screenLabelText,
            sectionNames = sectionNames,
        )
    }

    val viewportPaddingPx = with(LocalDensity.current) { 8.dp.toPx() }

    Canvas(
        modifier = modifier
            .clipToBounds()
            .semantics { contentDescription = canvasDescription },
    ) {
        val availableWidth = (size.width - viewportPaddingPx * 2f).coerceAtLeast(1f)
        val availableHeight = (size.height - viewportPaddingPx * 2f).coerceAtLeast(1f)
        val worldBounds = geometry.worldBounds
        val fitScale = min(
            availableWidth / worldBounds.width,
            availableHeight / worldBounds.height,
        )
        val offset = Offset(
            x = (size.width - worldBounds.width * fitScale) / 2f - worldBounds.left * fitScale,
            y = (size.height - worldBounds.height * fitScale) / 2f - worldBounds.top * fitScale,
        )

        renderHall(
            geometry = geometry,
            uiState = uiState,
            resources = resources,
            scale = fitScale,
            offset = offset,
        )
    }
}
