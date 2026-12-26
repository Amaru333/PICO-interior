package com.example.picointerior.p83c4a91e.content

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.ceil

private const val WALL_THICKNESS = 0.12f

/** Owns the room subtree and shares render resources across plan changes. */
internal class RoomScene {
    val root = Entity().apply { setName("Measured room") }
    // Explicit ownership keeps resources alive when the last model of a plan is destroyed.
    private val cube = MeshResource.createBox(Vector3(1f, 1f, 1f)).apply { toGlobal() }
    private val finishes = mutableMapOf<Int, UnlitMaterial>()
    private var currentPlan: RoomPlan? = null
    private var roomRoot: Entity? = null

    fun show(plan: RoomPlan) {
        if (plan == currentPlan) return
        roomRoot?.destroy()
        roomRoot = root.group(plan.name, Vector3(-plan.width / 2, 0f, 0.75f)).apply {
            buildShell(plan)
            plan.furniture.forEach { placement ->
                group(placement.item.id, Vector3(placement.x, 0f, -placement.depth))
                    .apply {
                        transform.setEulerAngles(EulerAngles(yaw = placement.quarterTurns * 90f))
                        buildFurniture(placement.item)
                    }
            }
        }
        currentPlan = plan
    }

    fun destroy() {
        root.destroy()
        cube.close()
        finishes.values.forEach { it.close() }
        finishes.clear()
    }

    private fun Entity.buildShell(plan: RoomPlan) {
        box("Subfloor", plan.width / 2, -0.075f, -plan.depth / 2, plan.width, 0.13f, plan.depth, 0x705340)
        val plankCount = ceil(plan.width / 0.28f).toInt()
        val plankWidth = plan.width / plankCount
        val plankColors = listOf(0xB3815A, 0xA97650, 0xBC8B63, 0xAE7C56, 0xB58560)
        repeat(plankCount) { index ->
            box("Oak plank", (index + 0.5f) * plankWidth, -0.005f, -plan.depth / 2,
                plankWidth - 0.005f, 0.01f, plan.depth, plankColors[index % plankColors.size])
        }
        box("Ceiling", plan.width / 2, plan.height + 0.035f, -plan.depth / 2,
            plan.width + WALL_THICKNESS * 2, 0.07f, plan.depth + WALL_THICKNESS * 2, 0xF0E8DB)
        box("Woven rug", plan.width * 0.51f, 0.008f, -plan.depth * 0.46f,
            plan.width * 0.50f, 0.016f, plan.depth * 0.51f, 0xDED0B2)
        box("Rug inset", plan.width * 0.51f, 0.017f, -plan.depth * 0.46f,
            plan.width * 0.46f, 0.004f, plan.depth * 0.46f, 0xEAE0C8)

        for (wall in Wall.entries) {
            val openings = plan.openings.filter { it.wall == wall }.sortedBy(Opening::offset)
            val color = when (wall) {
                Wall.BACK -> 0xA8B8A8
                Wall.LEFT -> 0xE0D7C9
                Wall.RIGHT -> 0xCFC4B4
                Wall.FRONT -> 0xE3DBCC
            }
            fun wallSection(from: Float, to: Float, bottom: Float, top: Float) {
                if (to > from && top > bottom) {
                    wallBox(plan, wall, "Wall section", from, to, bottom, top, WALL_THICKNESS, 0f, color)
                }
            }

            var from = 0f
            for (opening in openings) {
                wallSection(from, opening.offset, 0f, plan.height)
                wallSection(opening.offset, opening.end, 0f, opening.bottom)
                wallSection(opening.offset, opening.end, opening.top, plan.height)
                trimOpening(plan, opening)
                from = opening.end
            }
            wallSection(from, plan.wallLength(wall), 0f, plan.height)
        }
    }

    private fun Entity.trimOpening(plan: RoomPlan, opening: Opening) {
        val frame = 0.045f
        val color = if (opening.kind == OpeningKind.WINDOW) 0xF3ECE0 else 0x66584A
        fun trim(name: String, from: Float, to: Float, bottom: Float, top: Float) =
            wallBox(plan, opening.wall, name, from, to, bottom, top, 0.035f, -0.075f, color)

        trim("Opening jamb", opening.offset - frame, opening.offset, opening.bottom, opening.top)
        trim("Opening jamb", opening.end, opening.end + frame, opening.bottom, opening.top)
        trim("Opening head", opening.offset - frame, opening.end + frame, opening.top, opening.top + frame)
        if (opening.kind == OpeningKind.WINDOW) {
            wallBox(plan, opening.wall, "Window glazing", opening.offset, opening.end,
                opening.bottom, opening.top, 0.018f, 0.035f, 0x90B8C8)
            trim("Window sill", opening.offset - frame, opening.end + frame,
                opening.bottom - frame, opening.bottom)
            val middle = opening.offset + opening.width / 2
            trim("Window mullion", middle - frame / 2, middle + frame / 2, opening.bottom, opening.top)
        }
    }

    // The wall body sits outside the measured interior. Offsets run left-to-right
    // on the front/back walls and front-to-back on the side walls.
    private fun Entity.wallBox(
        plan: RoomPlan, wall: Wall, name: String, from: Float, to: Float, bottom: Float,
        top: Float, thickness: Float, normalOffset: Float, color: Int,
    ) {
        val along = (from + to) / 2
        val length = to - from
        val y = (bottom + top) / 2
        val height = top - bottom
        val normal = WALL_THICKNESS / 2 + normalOffset
        when (wall) {
            Wall.FRONT -> box(name, along, y, normal, length, height, thickness, color)
            Wall.BACK -> box(name, along, y, -plan.depth - normal, length, height, thickness, color)
            Wall.LEFT -> box(name, -normal, y, -along, thickness, height, length, color)
            Wall.RIGHT -> box(name, plan.width + normal, y, -along, thickness, height, length, color)
        }
    }

    private fun Entity.buildFurniture(item: Furniture) {
        when (item) {
            Furniture.SOFA -> seating(item, 3, 0xAF785E, 0xC08A70)
            Furniture.LOVESEAT -> seating(item, 2, 0x687C70, 0x819589)
            Furniture.CHAIR -> seating(item, 1, 0x8C7B62, 0xC5AB82)
            Furniture.DESK -> table(item, 0x8C5F40, 0x473C34)
            Furniture.COFFEE_TABLE -> table(item, 0xB58D63, 0x664F3F)
        }
    }

    private fun Entity.seating(item: Furniture, seats: Int, body: Int, cushion: Int) {
        val arm = 0.12f
        val back = 0.15f
        val insideWidth = item.width - arm * 2
        val seatDepth = item.depth - back
        box("Seat base", 0f, 0.22f, 0f, item.width, 0.26f, item.depth, body)
        box("Backrest", 0f, (item.height + 0.26f) / 2, -(item.depth - back) / 2,
            item.width, item.height - 0.26f, back, cushion)
        for (side in listOf(-1f, 1f)) {
            box("Armrest", side * (item.width - arm) / 2, 0.45f, back / 2,
                arm, 0.25f, seatDepth, body)
        }
        val cushionWidth = insideWidth / seats
        repeat(seats) { index ->
            box("Seat cushion", -insideWidth / 2 + (index + 0.5f) * cushionWidth, 0.39f, back / 2,
                cushionWidth - 0.015f, 0.11f, seatDepth - 0.018f, cushion)
        }
        legs(item, 0.09f, 0.075f, 0x594538)
    }

    private fun Entity.table(item: Furniture, top: Int, leg: Int) {
        val thickness = 0.055f
        box("Table top", 0f, item.height - thickness / 2, 0f, item.width, thickness, item.depth, top)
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
    ) {
        val material = finishes.getOrPut(color) {
            UnlitMaterial.create().apply {
                toGlobal()
                setBaseColor(Color4((color shr 16 and 255) / 255f, (color shr 8 and 255) / 255f,
                    (color and 255) / 255f, 1f))
            }
        }
        val model = ModelEntity(cube, material)
        model.setName(name)
        model.transform.setPosition(Vector3(x, y, z))
        model.transform.setScaleVector(Vector3(width, height, depth))
        addChild(model)
    }

    private val Entity.transform
        get() = requireNotNull(components[TransformComponent::class.java])
}
