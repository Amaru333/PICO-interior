package com.example.picointerior.p83c4a91e.content

import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val NUDGE_METERS = 0.20f
private const val TURN_DEGREES = 15f
private enum class InteriorTab { FURNITURE, MAP, SUGGESTIONS }

@Composable
fun HomeStage() {
    val context = LocalContext.current
    val layout = rememberSaveable(saver = FurnitureLayout.Saver) { FurnitureLayout() }
    val mapping = remember { RoomMapping() }
    var tabIndex by rememberSaveable { mutableIntStateOf(InteriorTab.FURNITURE.ordinal) }
    val tab = InteriorTab.entries[tabIndex]
    var brief by rememberSaveable { mutableStateOf("") }
    var options by remember { mutableStateOf<LayoutSuggestions?>(null) }
    var generatedFor by remember { mutableStateOf<List<MappedRegion>?>(null) }
    var previewIndex by remember { mutableIntStateOf(0) }
    var generating by remember { mutableStateOf(false) }
    var generationMessage by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    var scanStatus by remember { mutableStateOf(RoomScanStatus.IDLE) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scanStatus = if (granted) RoomScanStatus.SCANNING else RoomScanStatus.PERMISSION_DENIED
    }
    val regions = mapping.regions
    val suggestions = options.takeIf { generatedFor == regions }
    val preview = if (tab == InteriorTab.SUGGESTIONS) suggestions?.options?.getOrNull(previewIndex) else null
    val placements = preview ?: layout.placements
    val warnings = remember(placements, regions) { checkClearance(placements, regions) }
    val outlines = if (tab == InteriorTab.SUGGESTIONS && regions.none { it.kind == RegionKind.PLANNING_AREA }) {
        regions + MappedRegion("preview-area", RegionKind.PLANNING_AREA, mapping.planningArea)
    } else regions
    var catalogIndex by rememberSaveable { mutableIntStateOf(Furniture.CHAIR.ordinal) }
    val catalogItem = Furniture.entries[catalogIndex]
    val scene = remember { arrayOfNulls<FurnitureScene>(1) }
    val size = panelSize(420.dp, Dp.Unspecified)
    val editingFurniture = tab == InteriorTab.FURNITURE

    fun generate() {
        if (generating || brief.isBlank()) return
        val requestedBrief = brief.trim()
        val mapSnapshot = mapping.regions
        val areaSnapshot = mapping.planningArea
        generating = true
        generationMessage = null
        scope.launch {
            try {
                val interpreted = interpretBrief(requestedBrief)
                if (interpreted == null) {
                    generationMessage = R.string.layout_brief_unrecognized
                    return@launch
                }
                val layouts = withContext(Dispatchers.Default) {
                    findLayouts(interpreted.intent, areaSnapshot, mapSnapshot)
                }
                if (mapping.regions != mapSnapshot) {
                    generationMessage = R.string.layout_map_changed
                } else if (layouts.size != 2) {
                    generationMessage = R.string.no_clear_layouts
                } else {
                    generatedFor = mapSnapshot
                    options = LayoutSuggestions(interpreted.source, layouts)
                    previewIndex = 0
                }
            } finally {
                generating = false
            }
        }
    }

    LaunchedEffect(scanStatus == RoomScanStatus.SCANNING) {
        if (scanStatus != RoomScanStatus.SCANNING) return@LaunchedEffect
        val stageRoot = scene[0]?.root ?: return@LaunchedEffect
        try {
            val scanned = scanRoom(stageRoot)
            mapping.replaceScan(scanned)
            scanStatus = if (scanned.isEmpty()) RoomScanStatus.EMPTY else RoomScanStatus.COMPLETE
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.w("PicoInterior", "Room plane scan failed", failure)
            scanStatus = RoomScanStatus.ERROR
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            scene[0]?.destroy()
            scene[0] = null
        }
    }

    SpatialView(
        modifier = Modifier
            .pointerInput(context, layout, editingFurniture) {
                if (!editingFurniture) return@pointerInput
                detectSpatialTapGesture(
                    context, targetedToEntity = TargetEntity.any { scene[0]?.placementAt(it) != null },
                ) { event ->
                    scene[0]?.placementAt(event.targetEntity)?.let(layout::select)
                }
            }
            .pointerInput(context, layout, editingFurniture) {
                if (!editingFurniture) return@pointerInput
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
                    when (tab) {
                        InteriorTab.MAP -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stringResource(R.string.room_map), style = PicoTheme.typography.titleLarge)
                                FurnitureButton(R.string.back_to_furniture) { tabIndex = InteriorTab.FURNITURE.ordinal }
                            }
                            RoomMapControls(mapping, scanStatus) {
                                if (ContextCompat.checkSelfPermission(context, SPATIAL_DATA_PERMISSION) ==
                                    PackageManager.PERMISSION_GRANTED
                                ) {
                                    scanStatus = RoomScanStatus.SCANNING
                                } else {
                                    permission.launch(SPATIAL_DATA_PERMISSION)
                                }
                            }
                        }
                        InteriorTab.SUGGESTIONS -> LayoutSuggestionPanel(
                            brief = brief,
                            area = mapping.planningArea,
                            hasDoorway = regions.any { it.kind == RegionKind.DOORWAY },
                            generating = generating,
                            message = generationMessage,
                            suggestions = suggestions,
                            previewIndex = previewIndex,
                            onBriefChanged = {
                                brief = it.take(500)
                                options = null
                                generationMessage = null
                            },
                            onGenerate = ::generate,
                            onPreview = { previewIndex = it },
                            onApply = {
                                if (preview != null && mapping.regions == generatedFor &&
                                    checkClearance(preview, mapping.regions).values.none { it.hasConflict }
                                ) {
                                    layout.useLayout(preview)
                                    tabIndex = InteriorTab.FURNITURE.ordinal
                                }
                            },
                            onBack = { tabIndex = InteriorTab.FURNITURE.ordinal },
                        )
                        InteriorTab.FURNITURE -> {
                            Text(stringResource(R.string.furniture_catalog), style = PicoTheme.typography.titleLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FurnitureButton(R.string.room_map) { tabIndex = InteriorTab.MAP.ordinal }
                                FurnitureButton(R.string.layout_suggestions) { tabIndex = InteriorTab.SUGGESTIONS.ordinal }
                            }
                            Text(catalogItem.label, style = PicoTheme.typography.titleMedium)
                            Text(catalogItem.dimensions(), style = PicoTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FurnitureButton(R.string.next_item) {
                                    catalogIndex = (catalogIndex + 1) % Furniture.entries.size
                                }
                                FurnitureButton(R.string.place_item) { layout.add(catalogItem) }
                            }
                            layout.selected?.let {
                                ClearanceStatus(warnings[it.id], regions.any { region -> region.kind != RegionKind.PLANNING_AREA })
                                PlacementControls(layout, it)
                            }
                        }
                    }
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
        update = { _, _ ->
            scene[0]?.apply {
                show(placements)
                showClearances(placements, outlines, warnings)
            }
        },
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
internal fun FurnitureButton(label: Int, onClick: () -> Unit) {
    Button(onClick = onClick) { Text(stringResource(label)) }
}
