package com.example.picointerior.p83c4a91e.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.picointerior.p83c4a91e.R
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import kotlin.math.roundToInt

internal enum class RoomScanStatus(val message: Int?) {
    IDLE(null),
    SCANNING(R.string.scan_running),
    COMPLETE(R.string.scan_complete),
    EMPTY(R.string.scan_empty),
    ERROR(R.string.scan_error),
    PERMISSION_DENIED(R.string.scan_permission_denied),
}

@Composable
internal fun RoomMapControls(mapping: RoomMapping, scanStatus: RoomScanStatus, onScan: () -> Unit) {
    Button(enabled = scanStatus != RoomScanStatus.SCANNING, onClick = onScan) {
        Text(stringResource(R.string.scan_room))
    }
    scanStatus.message?.let { Text(stringResource(it), style = PicoTheme.typography.bodyMedium) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FurnitureButton(R.string.mark_obstacle) { mapping.add(RegionKind.OBSTACLE) }
        FurnitureButton(R.string.mark_doorway) { mapping.add(RegionKind.DOORWAY) }
    }
    FurnitureButton(R.string.edit_planning_area) { mapping.add(RegionKind.PLANNING_AREA) }
    Text(stringResource(R.string.mapped_regions, mapping.regions.size), style = PicoTheme.typography.bodyMedium)
    val selected = mapping.selected ?: return
    val label = when (selected.kind) {
        RegionKind.DOORWAY -> R.string.doorway_zone
        RegionKind.OBSTACLE -> R.string.obstacle_zone
        RegionKind.PLANNING_AREA -> R.string.planning_area
    }
    Text(stringResource(label), style = PicoTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FurnitureButton(R.string.move_left) { mapping.edit { it.copy(x = it.x - 0.2f) } }
        FurnitureButton(R.string.move_right) { mapping.edit { it.copy(x = it.x + 0.2f) } }
        FurnitureButton(R.string.move_farther) { mapping.edit { it.copy(z = it.z - 0.2f) } }
        FurnitureButton(R.string.move_closer) { mapping.edit { it.copy(z = it.z + 0.2f) } }
    }
    Text(stringResource(R.string.region_width, (selected.footprint.width * 100).roundToInt()))
    Slider(
        value = selected.footprint.width,
        onValueChange = { width -> mapping.edit { it.copy(width = width) } },
        valueRange = 0.15f..6f,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(stringResource(R.string.region_depth, (selected.footprint.depth * 100).roundToInt()))
    Slider(
        value = selected.footprint.depth,
        onValueChange = { depth -> mapping.edit { it.copy(depth = depth) } },
        valueRange = 0.12f..6f,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FurnitureButton(R.string.turn_left) { mapping.edit { it.copy(yaw = (it.yaw + 15f) % 360f) } }
        FurnitureButton(R.string.turn_right) { mapping.edit { it.copy(yaw = (it.yaw - 15f) % 360f) } }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (mapping.regions.size > 1) FurnitureButton(R.string.next_region, mapping::selectNext)
        FurnitureButton(R.string.remove_region, mapping::removeSelected)
    }
}

@Composable
internal fun ClearanceStatus(warning: PlacementWarning?, hasMap: Boolean) {
    if (warning?.hasConflict == true) {
        val color = Color(0xFF9D1A18)
        if (warning.doorway) Text(stringResource(R.string.warning_doorway), color = color)
        if (warning.obstacle) Text(stringResource(R.string.warning_obstacle), color = color)
        if (warning.furniture) Text(stringResource(R.string.warning_furniture), color = color)
    } else {
        Text(
            stringResource(if (hasMap) R.string.mapped_clear else R.string.no_room_map),
            style = PicoTheme.typography.bodyMedium,
        )
    }
}
