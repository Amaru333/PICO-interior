package com.example.picointerior.p83c4a91e.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.picointerior.p83c4a91e.R
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.Material

@Composable
fun HomeStage() {
    val sceneRoot = remember { arrayOfNulls<Entity>(1) }
    val size = panelSize(360.dp, Dp.Unspecified)
    DisposableEffect(Unit) {
        onDispose {
            sceneRoot[0]?.destroy()
            sceneRoot[0] = null
        }
    }

    SpatialView(
        attachments = {
            AttachmentPanel(id = "starter-panel", size = size) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .backgroundMaterial(enable = true, style = Material.Regular)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.app_name), style = PicoTheme.typography.titleLarge)
                    Text(stringResource(R.string.starter_status), style = PicoTheme.typography.bodyMedium)
                }
            }
        },
        initial = { content, attachments ->
            val root = Entity()
            sceneRoot[0] = root
            content.addEntity(root)
            attachments.entity("starter-panel")?.let { panel ->
                panel.components[TransformComponent::class.java]?.setPosition(Vector3(0f, 1.5f, -1.4f))
                root.addChild(panel)
            }
        },
    )
}
