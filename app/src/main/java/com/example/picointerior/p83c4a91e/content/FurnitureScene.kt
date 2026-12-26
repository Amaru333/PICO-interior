package com.example.picointerior.p83c4a91e.content

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3

internal enum class PlacementSide(val x: Float, val z: Float, val yaw: Float) {
    LEFT(-1.08f, -2.1f, 55f), RIGHT(0.72f, -1.65f, -35f),
}

private data class RoundedBox(val width: Float, val height: Float, val depth: Float, val radius: Float)

/** Owns only the furniture added to the passthrough view. */
internal class FurnitureScene {
    val root = Entity().apply { setName("Furniture preview") }
    private val cube = MeshResource.createBox(Vector3(1f, 1f, 1f)).apply { toGlobal() }
    private val roundedMeshes = mutableMapOf<RoundedBox, MeshResource>()
    private val finishes = mutableMapOf<Int, UnlitMaterial>()
    private val placed = mutableMapOf<PlacementSide, Pair<Furniture, Entity>>()

    fun show(side: PlacementSide, item: Furniture?) {
        if (placed[side]?.first == item) return
        placed.remove(side)?.second?.destroy()
        if (item == null) return

        val model = root.group(item.id, Vector3(side.x, 0f, side.z)).apply {
            transform.setEulerAngles(EulerAngles(yaw = side.yaw))
            buildFurniture(item)
        }
        placed[side] = item to model
    }

    fun destroy() {
        root.destroy()
        placed.clear()
        cube.close()
        roundedMeshes.values.forEach { it.close() }
        roundedMeshes.clear()
        finishes.values.forEach { it.close() }
        finishes.clear()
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
        val material = finishes.getOrPut(color) {
            UnlitMaterial.create().apply {
                toGlobal()
                setBaseColor(Color4((color shr 16 and 255) / 255f, (color shr 8 and 255) / 255f,
                    (color and 255) / 255f, 1f))
            }
        }
        val size = Vector3(width, height, depth)
        val mesh = if (radius == 0f) cube else roundedMeshes.getOrPut(RoundedBox(width, height, depth, radius)) {
            MeshResource.createBox(size, radius).apply { toGlobal() }
        }
        val model = ModelEntity(mesh, material)
        model.setName(name)
        model.transform.setPosition(Vector3(x, y, z))
        if (radius == 0f) model.transform.setScaleVector(size)
        addChild(model)
    }

    private val Entity.transform
        get() = requireNotNull(components[TransformComponent::class.java])
}
