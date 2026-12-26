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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.picointerior.p83c4a91e.R
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.Material

@Composable
fun HomeStage() {
    var selection by rememberSaveable { mutableIntStateOf(Furniture.CHAIR.ordinal) }
    var leftItem by rememberSaveable { mutableIntStateOf(-1) }
    var rightItem by rememberSaveable { mutableIntStateOf(-1) }
    var sideIndex by rememberSaveable { mutableIntStateOf(PlacementSide.LEFT.ordinal) }
    val side = PlacementSide.entries[sideIndex]
    val selected = Furniture.entries[selection]
    val placedIndex = if (side == PlacementSide.LEFT) leftItem else rightItem
    val scene = remember { arrayOfNulls<FurnitureScene>(1) }
    val size = panelSize(420.dp, Dp.Unspecified)
    DisposableEffect(Unit) {
        onDispose {
            scene[0]?.destroy()
            scene[0] = null
        }
    }

    SpatialView(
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
                    Text(selected.label, style = PicoTheme.typography.titleMedium)
                    Text(selected.dimensions(), style = PicoTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { selection = (selection + 1) % Furniture.entries.size }) {
                            Text(stringResource(R.string.next_item))
                        }
                        Button(onClick = { sideIndex = 1 - sideIndex }) {
                            Text(stringResource(if (side == PlacementSide.LEFT) R.string.side_left else R.string.side_right))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = placedIndex != selection,
                            onClick = {
                                if (side == PlacementSide.LEFT) leftItem = selection else rightItem = selection
                            },
                        ) {
                            Text(stringResource(if (placedIndex < 0) R.string.place_item else R.string.replace_item))
                        }
                        Button(
                            enabled = placedIndex >= 0,
                            onClick = { if (side == PlacementSide.LEFT) leftItem = -1 else rightItem = -1 },
                        ) {
                            Text(stringResource(R.string.remove_item))
                        }
                    }
                }
            }
        },
        initial = { content, attachments ->
            val furnitureScene = FurnitureScene()
            scene[0] = furnitureScene
            content.addEntity(furnitureScene.root)
            attachments.entity("room-catalog")?.let { panel ->
                panel.components[TransformComponent::class.java]?.setPosition(Vector3(0f, 1.86f, -1.25f))
                furnitureScene.root.addChild(panel)
            }
        },
        update = { _, _ ->
            scene[0]?.show(PlacementSide.LEFT, Furniture.entries.getOrNull(leftItem))
            scene[0]?.show(PlacementSide.RIGHT, Furniture.entries.getOrNull(rightItem))
        },
    )
}
