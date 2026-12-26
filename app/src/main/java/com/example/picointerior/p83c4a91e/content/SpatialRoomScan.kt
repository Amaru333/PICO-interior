package com.example.picointerior.p83c4a91e.content

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.sense.base.AnchorUpdate
import com.pico.spatial.sense.base.SemanticLabelType
import com.pico.spatial.sense.plane.PlaneAnchor
import com.pico.spatial.sense.plane.PlaneOrientation
import com.pico.spatial.sense.plane.PlaneTrackingManager
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.math.hypot

internal const val SPATIAL_DATA_PERMISSION = "com.picovr.permission.SPATIAL_DATA"

/** Scans only on request and snapshots the latest usable planes in the Stage's coordinates. */
internal suspend fun scanRoom(stageRoot: Entity): List<MappedRegion> = coroutineScope {
    val tracked = mutableMapOf<UUID, PlaneAnchor>()
    val updates = launch(start = CoroutineStart.UNDISPATCHED) {
        PlaneTrackingManager.anchorUpdates().collect { update ->
            val anchor = update.anchor
            when (update.event) {
                AnchorUpdate.Event.ADDED, AnchorUpdate.Event.UPDATED -> tracked[anchor.anchorUUID] = anchor
                AnchorUpdate.Event.REMOVED -> tracked.remove(anchor.anchorUUID)
                else -> Unit
            }
        }
    }
    try {
        PlaneTrackingManager.start()
        delay(4_500)
        val snapshot = withTimeoutOrNull(2_000) { PlaneTrackingManager.loadAllAnchors() }
        val anchors = if (!snapshot.isNullOrEmpty()) snapshot.asList() else tracked.values
        anchors.mapNotNull { it.toRegion(stageRoot) }
    } finally {
        updates.cancel()
        PlaneTrackingManager.stop()
    }
}

private val furnitureSurfaces = setOf(
    SemanticLabelType.TABLE, SemanticLabelType.SOFA, SemanticLabelType.CHAIR,
    SemanticLabelType.CABINET, SemanticLabelType.BED, SemanticLabelType.COLUMN,
)

private fun PlaneAnchor.toRegion(root: Entity): MappedRegion? {
    val kind = when {
        semantics == SemanticLabelType.DOOR || semantics == SemanticLabelType.OPENING -> RegionKind.DOORWAY
        semantics in furnitureSurfaces && planeOrientation == PlaneOrientation.HORIZONTAL_UPWARD ->
            RegionKind.OBSTACLE
        else -> return null
    }
    val rotation = transform.rotation.toQuat()
    val origin = transform.position
    val points = vertices.map { root.convertPositionFrom(origin + rotation.rotateVector(it), null) }
    if (points.size < 3 || points.any { !it.x.isFinite() || !it.y.isFinite() || !it.z.isFinite() }) return null
    val floor = points.map { FloorPoint(it.x, it.z) }
    val axis = if (kind == RegionKind.DOORWAY) {
        // Reject raised apertures and use the horizontal span of the detected doorway.
        val low = points.minOf { it.y }
        if (low > 0.30f || points.maxOf { it.y } - low < 0.75f) return null
        val horizontal = floor.maxBy { it.x } - floor.minBy { it.x }
        val depth = floor.maxBy { it.z } - floor.minBy { it.z }
        if (hypot(horizontal.x, horizontal.z) >= hypot(depth.x, depth.z)) horizontal else depth
    } else {
        val localX = root.convertPositionFrom(origin + rotation.rotateVector(Vector3(1f, 0f, 0f)), null)
        val localOrigin = root.convertPositionFrom(origin, null)
        FloorPoint(localX.x - localOrigin.x, localX.z - localOrigin.z)
    }
    return MappedRegion(
        id = "plane-$anchorUUID",
        kind = kind,
        footprint = fitScannedFootprint(floor, axis, kind) ?: return null,
        scanned = true,
    )
}
