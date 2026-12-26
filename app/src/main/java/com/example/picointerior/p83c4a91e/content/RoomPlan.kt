package com.example.picointerior.p83c4a91e.content

import org.json.JSONObject
import java.util.Locale

internal enum class Wall { FRONT, BACK, LEFT, RIGHT }
internal enum class OpeningKind { DOOR, WINDOW }
internal enum class Hinge { START, END }
internal enum class Swing { INWARD, OUTWARD }

internal data class Opening(
    val kind: OpeningKind,
    val wall: Wall,
    val offset: Float,
    val width: Float,
    val bottom: Float,
    val height: Float,
    val hinge: Hinge?,
    val swing: Swing?,
) {
    val end get() = offset + width
    val top get() = bottom + height
}

internal enum class Furniture(
    val id: String,
    val label: String,
    val width: Float,
    val depth: Float,
    val height: Float,
) {
    SOFA("sofa", "Three-seat sofa", 2.12f, 0.90f, 0.82f),
    LOVESEAT("loveseat", "Loveseat", 1.58f, 0.82f, 0.80f),
    CHAIR("chair", "Lounge chair", 0.76f, 0.78f, 0.79f),
    DESK("desk", "Writing desk", 1.35f, 0.62f, 0.75f),
    COFFEE_TABLE("coffee-table", "Coffee table", 1.05f, 0.60f, 0.42f);

    fun dimensions() = String.format(Locale.US, "%.2f × %.2f × %.2f m", width, depth, height)
}

internal data class Placement(val item: Furniture, val x: Float, val depth: Float, val quarterTurns: Int) {
    val widthOnFloor get() = if (quarterTurns % 2 == 0) item.width else item.depth
    val depthOnFloor get() = if (quarterTurns % 2 == 0) item.depth else item.width
}

/** Offsets are measured from the left wall or from the front edge, in meters. */
internal data class RoomPlan(
    val name: String,
    val width: Float,
    val depth: Float,
    val height: Float,
    val openings: List<Opening>,
    val furniture: List<Placement>,
) {
    fun wallLength(wall: Wall) = when (wall) {
        Wall.FRONT, Wall.BACK -> width
        Wall.LEFT, Wall.RIGHT -> depth
    }

    fun dimensions() = String.format(Locale.US, "%.2f × %.2f × %.2f m", width, depth, height)

    init {
        require(name.isNotBlank() && width > 0f && depth > 0f && height > 0f)
        openings.groupBy(Opening::wall).forEach { (wall, entries) ->
            val ordered = entries.sortedBy(Opening::offset)
            require(ordered.zipWithNext().all { (first, second) -> first.end <= second.offset })
            require(ordered.all { it.offset >= 0f && it.end <= wallLength(wall) && it.top <= height })
        }
        require(furniture.all {
            it.quarterTurns in 0..3 &&
                it.x - it.widthOnFloor / 2 >= 0f && it.x + it.widthOnFloor / 2 <= width &&
                it.depth - it.depthOnFloor / 2 >= 0f && it.depth + it.depthOnFloor / 2 <= depth &&
                it.item.height <= height
        })
    }

    companion object {
        fun parse(text: String): RoomPlan = JSONObject(text).let { plan ->
            RoomPlan(
                name = plan.getString("name"),
                width = plan.meters("width"),
                depth = plan.meters("depth"),
                height = plan.meters("height"),
                openings = plan.objects("openings") { opening ->
                    val kind = opening.enum<OpeningKind>("kind")
                    Opening(
                        kind = kind,
                        wall = opening.enum<Wall>("wall"),
                        offset = opening.meters("offset"),
                        width = opening.meters("width").also { require(it > 0f) },
                        bottom = opening.meters("bottom").also {
                            require(it >= 0f && (kind != OpeningKind.DOOR || it == 0f))
                        },
                        height = opening.meters("height").also { require(it > 0f) },
                        hinge = if (kind == OpeningKind.DOOR) opening.enum<Hinge>("hinge") else null,
                        swing = if (kind == OpeningKind.DOOR) opening.enum<Swing>("swing") else null,
                    )
                },
                furniture = plan.objects("furniture") { placement ->
                    val id = placement.getString("id")
                    Placement(
                        item = requireNotNull(Furniture.entries.find { it.id == id }) { "Unknown furniture ID: $id" },
                        x = placement.meters("x"),
                        depth = placement.meters("depth"),
                        quarterTurns = placement.getInt("quarterTurns"),
                    )
                },
            )
        }
    }
}

private fun JSONObject.meters(key: String) = getDouble(key).toFloat().also { require(it.isFinite()) }

private inline fun <reified T : Enum<T>> JSONObject.enum(key: String): T =
    enumValueOf(getString(key).uppercase(Locale.ROOT))

private inline fun <T> JSONObject.objects(key: String, read: (JSONObject) -> T): List<T> =
    getJSONArray(key).let { array -> List(array.length()) { read(array.getJSONObject(it)) } }
