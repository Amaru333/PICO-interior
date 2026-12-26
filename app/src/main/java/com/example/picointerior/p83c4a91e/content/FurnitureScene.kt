package com.example.picointerior.p83c4a91e.content

import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.geometry.Offset3D

private data class RoundedBox(val width: Float, val height: Float, val depth: Float, val radius: Float)
private class FurnitureModel(val group: Entity, val hitBox: Entity, var pose: FurniturePlacement? = null)
private class RoomOutline(val group: Entity, val edges: List<Entity>, val color: Int) {
    var footprint: FloorRect? = null
}

/** Owns only the furniture added to the passthrough view. */
internal class FurnitureScene(private val content: SpatialViewContent) {
    val root = Entity().apply { setName("Furniture preview") }
    private val cube = MeshResource.createBox(Vector3(1f, 1f, 1f)).apply { toGlobal() }
    private val roundedMeshes = mutableMapOf<RoundedBox, MeshResource>()
    private val finishes = mutableMapOf<Int, UnlitMaterial>()
    private val models = mutableMapOf<Int, FurnitureModel>()
    private val outlines = mutableMapOf<String, RoomOutline>()

    fun show(placements: List<FurniturePlacement>) {
        val ids = placements.mapTo(mutableSetOf()) { it.id }
        models.entries.removeAll { (id, model) ->
            if (id in ids) false else {
                model.group.destroy()
                true
            }
        }
        for (placement in placements) {
            val existing = models[placement.id]
            if (existing != null && existing.pose?.item != placement.item) {
                existing.group.destroy()
                models.remove(placement.id)
            }
            val model = models.getOrPut(placement.id) { create(placement) }
            if (model.pose == placement) continue
            model.group.transform.setPosition(Vector3(placement.x, 0f, placement.z))
            model.group.transform.setEulerAngles(EulerAngles(yaw = placement.yaw))
            model.pose = placement
        }
    }

    fun placementAt(hit: Entity?): Int? =
        models.entries.firstOrNull { it.value.hitBox.id == hit?.id }?.key

    fun showClearances(
        placements: List<FurniturePlacement>,
        regions: List<MappedRegion>,
        warnings: Map<Int, PlacementWarning>,
    ) {
        val pieceFootprints = placements.associate { it.id to it.footprint }
        val visible = mutableSetOf<String>()
        for (region in regions) {
            val blocked = region.kind != RegionKind.PLANNING_AREA &&
                pieceFootprints.values.any { it.overlaps(region.footprint) }
            val color = when {
                blocked -> 0xF15D57
                region.kind == RegionKind.DOORWAY -> 0xFFBB4E
                region.kind == RegionKind.PLANNING_AREA -> 0x9C8DDE
                else -> 0x54B9D8
            }
            visible += region.id
            outline(region.id, region.footprint, color, 0.015f)
        }
        for ((id, footprint) in pieceFootprints) {
            if (warnings[id]?.hasConflict != true) continue
            val key = "conflict-$id"
            visible += key
            outline(key, footprint, 0xF15D57, 0.035f)
        }
        outlines.entries.removeAll { (id, outline) ->
            if (id in visible) false else {
                outline.group.destroy()
                true
            }
        }
    }

    private fun outline(id: String, rect: FloorRect, color: Int, height: Float) {
        val existing = outlines[id]
        val marker = if (existing?.color == color) existing else {
            existing?.group?.destroy()
            val group = root.group(id, Vector3.ZERO)
            val edges = List(4) {
                ModelEntity(cube, finish(color)).also { group.addChild(it) }
            }
            RoomOutline(group, edges, color).also { outlines[id] = it }
        }
        if (marker.footprint == rect) return
        marker.footprint = rect
        marker.group.transform.setPosition(Vector3(rect.x, height, rect.z))
        marker.group.transform.setEulerAngles(EulerAngles(yaw = rect.yaw))
        val stroke = 0.024f
        for ((index, sign) in listOf(-1f, 1f).withIndex()) {
            marker.edges[index].transform.apply {
                setPosition(Vector3(0f, 0f, sign * rect.depth / 2))
                setScaleVector(Vector3(rect.width + stroke, 0.006f, stroke))
            }
            marker.edges[index + 2].transform.apply {
                setPosition(Vector3(sign * rect.width / 2, 0f, 0f))
                setScaleVector(Vector3(stroke, 0.006f, rect.depth))
            }
        }
    }

    fun dragDelta(pixels: Offset3D): Vector3 {
        val destination = content.localSpatialCoordinateSpace
        val origin = content.convertPosition(Vector3.ZERO, ViewCoordinateSpace.Local, destination)
        val end = content.convertPosition(
            Vector3(pixels.x, pixels.y, pixels.z), ViewCoordinateSpace.Local, destination,
        )
        return Vector3(end.x - origin.x, end.y - origin.y, end.z - origin.z)
    }

    fun destroy() {
        root.destroy()
        models.clear()
        outlines.clear()
        cube.close()
        roundedMeshes.values.forEach { it.close() }
        roundedMeshes.clear()
        finishes.values.forEach { it.close() }
        finishes.clear()
    }

    private fun create(placement: FurniturePlacement): FurnitureModel {
        val item = placement.item
        val group = root.group("${item.id}-${placement.id}", Vector3.ZERO)
        group.buildFurniture(item)
        val hitBox = group.group("Furniture hit box", Vector3(0f, item.height / 2, 0f))
        hitBox.components.set(InteractableComponent())
        hitBox.components.set(
            CollisionComponent(
                collisionShape = listOf(ShapeResource.createBox(Vector3(item.width, item.height, item.depth))),
                physicsMaterial = PhysicsMaterialResource(),
            ),
        )
        return FurnitureModel(group, hitBox)
    }

    private fun Entity.buildFurniture(item: Furniture) {
        when (item) {
            Furniture.SOFA -> seating(item, 3, 0xAF785E, 0xC08A70)
            Furniture.LOVESEAT -> seating(item, 2, 0x687C70, 0x819589)
            Furniture.CHAIR -> seating(item, 1, 0x557370, 0x7B9A93)
            Furniture.DESK -> table(item, 0x8C5F40, 0x473C34)
            Furniture.COFFEE_TABLE -> table(item, 0xB58D63, 0x664F3F)
        }
    }

    private fun Entity.seating(item: Furniture, seats: Int, body: Int, cushion: Int) {
        val arm = 0.12f
        val back = 0.15f
        val insideWidth = item.width - arm * 2
        val seatDepth = item.depth - back
        box("Seat base", 0f, 0.22f, 0f, item.width, 0.26f, item.depth, body, 0.04f)
        box("Backrest", 0f, (item.height + 0.26f) / 2, -(item.depth - back) / 2,
            item.width, item.height - 0.26f, back, cushion, 0.06f)
        for (side in listOf(-1f, 1f)) {
            box("Armrest", side * (item.width - arm) / 2, 0.45f, back / 2,
                arm, 0.25f, seatDepth, body, 0.04f)
        }
        val cushionWidth = insideWidth / seats
        repeat(seats) { index ->
            box("Seat cushion", -insideWidth / 2 + (index + 0.5f) * cushionWidth, 0.39f, back / 2,
                cushionWidth - 0.015f, 0.11f, seatDepth - 0.018f, cushion, 0.045f)
        }
        legs(item, 0.09f, 0.075f, 0x594538)
    }

    private fun Entity.table(item: Furniture, top: Int, leg: Int) {
        val thickness = 0.055f
        box("Table top", 0f, item.height - thickness / 2, 0f, item.width, thickness, item.depth, top, 0.024f)
        legs(item, item.height - thickness, 0.067f, leg)
    }

    private fun Entity.legs(item: Furniture, height: Float, thickness: Float, color: Int) {
        for (x in listOf(-1f, 1f)) for (z in listOf(-1f, 1f)) {
            box("Leg", x * (item.width / 2 - 0.08f), height / 2, z * (item.depth / 2 - 0.07f),
                thickness, height, thickness, color)
        }
    }

    private fun Entity.group(name: String, position: Vector3) = Entity().also {
        it.setName(name)
        it.transform.setPosition(position)
        addChild(it)
    }

    private fun Entity.box(
        name: String, x: Float, y: Float, z: Float, width: Float, height: Float, depth: Float, color: Int,
        radius: Float = 0f,
    ) {
        val size = Vector3(width, height, depth)
        val mesh = if (radius == 0f) cube else roundedMeshes.getOrPut(RoundedBox(width, height, depth, radius)) {
            MeshResource.createBox(size, radius).apply { toGlobal() }
        }
        val model = ModelEntity(mesh, finish(color))
        model.setName(name)
        model.transform.setPosition(Vector3(x, y, z))
        if (radius == 0f) model.transform.setScaleVector(size)
        addChild(model)
    }

    private fun finish(color: Int) = finishes.getOrPut(color) {
        UnlitMaterial.create().apply {
            toGlobal()
            setBaseColor(Color4((color shr 16 and 255) / 255f, (color shr 8 and 255) / 255f,
                (color and 255) / 255f, 1f))
        }
    }

    private val Entity.transform
        get() = requireNotNull(components[TransformComponent::class.java])
}
