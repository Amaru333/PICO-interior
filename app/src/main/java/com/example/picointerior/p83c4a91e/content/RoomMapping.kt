package com.example.picointerior.p83c4a91e.content

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal data class FloorPoint(val x: Float, val z: Float) {
    operator fun minus(other: FloorPoint) = FloorPoint(x - other.x, z - other.z)
    infix fun dot(other: FloorPoint) = x * other.x + z * other.z
}

/** Stage-space footprint in meters. Positive yaw rotates local +X toward -Z. */
internal data class FloorRect(
    val x: Float,
    val z: Float,
    val width: Float,
    val depth: Float,
    val yaw: Float = 0f,
) {
    private val angle get() = yaw * (PI.toFloat() / 180f)
    private val right get() = FloorPoint(cos(angle), -sin(angle))
    private val away get() = FloorPoint(sin(angle), cos(angle))

    fun overlaps(other: FloorRect): Boolean {
        val aRight = right
        val aAway = away
        val bRight = other.right
        val bAway = other.away
        val offset = FloorPoint(other.x - x, other.z - z)
        return listOf(aRight, aAway, bRight, bAway).all { axis ->
            val radiusA = (abs(aRight dot axis) * width + abs(aAway dot axis) * depth) / 2
            val radiusB = (abs(bRight dot axis) * other.width + abs(bAway dot axis) * other.depth) / 2
            abs(offset dot axis) < radiusA + radiusB - 0.001f
        }
    }
}

internal enum class RegionKind { OBSTACLE, DOORWAY }

internal fun fitScannedFootprint(points: List<FloorPoint>, axis: FloorPoint, kind: RegionKind): FloorRect? {
    val length = hypot(axis.x, axis.z)
    if (points.isEmpty() || length < 0.01f) return null
    val right = FloorPoint(axis.x / length, axis.z / length)
    val depthAxis = FloorPoint(-right.z, right.x)
    val along = points.map { it dot right }
    val across = points.map { it dot depthAxis }
    val width = along.max() - along.min()
    val depth = if (kind == RegionKind.DOORWAY) 0.9f else across.max() - across.min()
    if (width < 0.15f || depth < 0.12f) return null
    val centerAlong = (along.max() + along.min()) / 2
    val centerAcross = (across.max() + across.min()) / 2
    return FloorRect(
        x = centerAlong * right.x + centerAcross * depthAxis.x,
        z = centerAlong * right.z + centerAcross * depthAxis.z,
        width = width,
        depth = depth,
        yaw = atan2(-right.z, right.x) * (180f / PI.toFloat()),
    )
}

internal data class MappedRegion(
    val id: String,
    val kind: RegionKind,
    val footprint: FloorRect,
    val scanned: Boolean = false,
)

internal data class PlacementWarning(
    val doorway: Boolean,
    val obstacle: Boolean,
    val furniture: Boolean,
) {
    val hasConflict get() = doorway || obstacle || furniture
}

internal val FurniturePlacement.footprint
    get() = FloorRect(x, z, item.width, item.depth, yaw)

internal fun checkClearance(
    placements: List<FurniturePlacement>,
    regions: List<MappedRegion>,
): Map<Int, PlacementWarning> {
    val footprints = placements.associate { it.id to it.footprint }
    return footprints.mapValues { (id, footprint) ->
        val overlapping = regions.filter { footprint.overlaps(it.footprint) }
        PlacementWarning(
            doorway = overlapping.any { it.kind == RegionKind.DOORWAY },
            obstacle = overlapping.any { it.kind == RegionKind.OBSTACLE },
            furniture = footprints.any { (otherId, other) -> id != otherId && footprint.overlaps(other) },
        )
    }
}

internal class RoomMapping {
    var regions by mutableStateOf(emptyList<MappedRegion>())
        private set
    private var selectedId by mutableStateOf<String?>(null)
    private var nextId = 1
    val selected get() = regions.firstOrNull { it.id == selectedId }

    fun add(kind: RegionKind) {
        val id = "manual-${nextId++}"
        val width = if (kind == RegionKind.DOORWAY) 0.9f else 1f
        val depth = if (kind == RegionKind.DOORWAY) 0.9f else 0.8f
        regions = regions + MappedRegion(id, kind, FloorRect(0f, -2.2f, width, depth))
        selectedId = id
    }

    fun replaceScan(scan: List<MappedRegion>) {
        regions = regions.filterNot { it.scanned } + scan
        if (selected == null) selectedId = regions.firstOrNull()?.id
    }

    fun selectNext() {
        if (regions.isEmpty()) return
        val index = regions.indexOfFirst { it.id == selectedId }
        selectedId = regions[(index + 1) % regions.size].id
    }

    fun edit(transform: (FloorRect) -> FloorRect) {
        val id = selectedId ?: return
        regions = regions.map {
            if (it.id == id) it.copy(footprint = transform(it.footprint)) else it
        }
    }

    fun removeSelected() {
        regions = regions.filterNot { it.id == selectedId }
        selectedId = regions.lastOrNull()?.id
    }
}
