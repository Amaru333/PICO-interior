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
import androidx.compose.ui.platform.LocalContext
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
    val assets = LocalContext.current.assets
    val plans = remember(assets) {
        listOf("rooms/living-room.json", "rooms/compact-room.json").map { path ->
            assets.open(path).bufferedReader().use { RoomPlan.parse(it.readText()) }
        }
    }
    var planIndex by rememberSaveable { mutableIntStateOf(0) }
    val plan = plans[planIndex]
    val scene = remember { arrayOfNulls<RoomScene>(1) }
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
                    Text(plan.name, style = PicoTheme.typography.titleLarge)
                    Text(plan.dimensions(), style = PicoTheme.typography.bodyMedium)
                    Text(stringResource(R.string.furniture_catalog), style = PicoTheme.typography.titleMedium)
                    Furniture.entries.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(item.label, style = PicoTheme.typography.bodyMedium)
                            Text(item.dimensions(), style = PicoTheme.typography.bodyMedium)
                        }
                    }
                    Button(onClick = { planIndex = 1 - planIndex }) {
                        Text(stringResource(R.string.open_room, plans[1 - planIndex].name))
                    }
                }
            }
        },
        initial = { content, attachments ->
            val roomScene = RoomScene()
            scene[0] = roomScene
            content.addEntity(roomScene.root)
            roomScene.show(plan)
            attachments.entity("room-catalog")?.let { panel ->
                panel.components[TransformComponent::class.java]?.setPosition(Vector3(-0.55f, 1.60f, -1.25f))
                roomScene.root.addChild(panel)
            }
        },
        update = { _, _ -> scene[0]?.show(plan) },
    )
}
