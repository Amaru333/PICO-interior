package com.example.picointerior.p83c4a91e.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.picointerior.p83c4a91e.R
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.data.InteractionKind
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.Material
import kotlin.math.roundToInt

private const val NUDGE_METERS = 0.20f
private const val TURN_DEGREES = 15f

@Composable
fun HomeStage() {
    val context = LocalContext.current
    val layout = rememberSaveable(saver = FurnitureLayout.Saver) { FurnitureLayout() }
    var catalogIndex by rememberSaveable { mutableIntStateOf(Furniture.CHAIR.ordinal) }
    val catalogItem = Furniture.entries[catalogIndex]
    val scene = remember { arrayOfNulls<FurnitureScene>(1) }
    val size = panelSize(420.dp, Dp.Unspecified)

    DisposableEffect(Unit) {
        onDispose {
            scene[0]?.destroy()
            scene[0] = null
        }
    }

    SpatialView(
        modifier = Modifier
            .pointerInput(context, layout) {
                detectSpatialTapGesture(
                    context, targetedToEntity = TargetEntity.any { scene[0]?.placementAt(it) != null },
                ) { event ->
                    scene[0]?.placementAt(event.targetEntity)?.let(layout::select)
                }
            }
            .pointerInput(context, layout) {
                detectSpatialDragGesture(
                    context, targetedToEntity = TargetEntity.any { scene[0]?.placementAt(it) != null },
                ) { event ->
                    val furnitureScene = scene[0] ?: return@detectSpatialDragGesture
                    val id = furnitureScene.placementAt(event.targetEntity) ?: return@detectSpatialDragGesture
                    val delta = furnitureScene.dragDelta(event.dragAmount)
                    // Ray input moves away when aimed higher. A direct pinch already carries depth.
                    val depth = if (event.interactionKind == InteractionKind.DirectPinch) delta.z else delta.z - delta.y
                    layout.select(id)
                    layout.move(id, delta.x, depth)
                }
            },
        attachments = {
            AttachmentPanel(id = "room-catalog", size = size) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .backgroundMaterial(enable = true, style = Material.Regular)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.furniture_catalog), style = PicoTheme.typography.titleLarge)
                    Text(catalogItem.label, style = PicoTheme.typography.titleMedium)
                    Text(catalogItem.dimensions(), style = PicoTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FurnitureButton(R.string.next_item) {
                            catalogIndex = (catalogIndex + 1) % Furniture.entries.size
                        }
                        FurnitureButton(R.string.place_item) { layout.add(catalogItem) }
                    }
                    layout.selected?.let { PlacementControls(layout, it) }
                }
            }
        },
        initial = { content, attachments ->
            val furnitureScene = FurnitureScene(content)
            scene[0] = furnitureScene
            content.addEntity(furnitureScene.root)
            attachments.entity("room-catalog")?.let { panel ->
                panel.components[TransformComponent::class.java]?.setPosition(Vector3(-0.64f, 1.72f, -1.35f))
                furnitureScene.root.addChild(panel)
            }
        },
        update = { _, _ -> scene[0]?.show(layout.placements) },
    )
}

@Composable
private fun PlacementControls(layout: FurnitureLayout, selected: FurniturePlacement) {
    Text(stringResource(R.string.editing_item, selected.item.label), style = PicoTheme.typography.titleMedium)
    Text(stringResource(R.string.drag_help), style = PicoTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FurnitureButton(R.string.move_left) { layout.move(selected.id, -NUDGE_METERS, 0f) }
        FurnitureButton(R.string.move_right) { layout.move(selected.id, NUDGE_METERS, 0f) }
        FurnitureButton(R.string.move_farther) { layout.move(selected.id, 0f, -NUDGE_METERS) }
        FurnitureButton(R.string.move_closer) { layout.move(selected.id, 0f, NUDGE_METERS) }
    }
    Text(stringResource(R.string.angle, selected.yaw.roundToInt() % 360), style = PicoTheme.typography.bodyMedium)
    Slider(
        value = selected.yaw,
        onValueChange = { layout.rotate(selected.id, it) },
        valueRange = 0f..359f,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FurnitureButton(R.string.turn_left) { layout.rotate(selected.id, selected.yaw + TURN_DEGREES) }
        FurnitureButton(R.string.turn_right) { layout.rotate(selected.id, selected.yaw - TURN_DEGREES) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (layout.placements.size > 1) {
            FurnitureButton(R.string.next_placed, layout::selectNext)
        }
        FurnitureButton(R.string.remove_item, layout::removeSelected)
    }
}

@Composable
private fun FurnitureButton(label: Int, onClick: () -> Unit) {
    Button(onClick = onClick) { Text(stringResource(label)) }
}
