package com.example.picointerior.p83c4a91e.content

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot

internal const val MAX_SUGGESTED_PIECES = 6
private const val GRID_METERS = 0.25f

internal enum class DeskPreference { ANY, LEFT, RIGHT, FARTHER }

internal data class LayoutIntent(
    val items: List<Furniture>,
    val deskPreference: DeskPreference = DeskPreference.ANY,
    val openCenter: Boolean = false,
)

internal enum class LayoutSource { LOCAL_AI, OFFLINE }

internal data class LayoutSuggestions(
    val source: LayoutSource,
    val options: List<List<FurniturePlacement>>,
)

/** Places the requested pieces in two visibly different arrangements using the measured Stage axes. */
internal fun findLayouts(
    intent: LayoutIntent,
    area: FloorRect,
    regions: List<MappedRegion>,
): List<List<FurniturePlacement>> {
    if (intent.items.size !in 1..MAX_SUGGESTED_PIECES) return emptyList()
    val obstacles = regions.filter { it.kind != RegionKind.PLANNING_AREA }.map { it.footprint }
    val items = intent.items.sortedByDescending { it.width * it.depth }
    val acrossSteps = ceil(area.width / GRID_METERS).toInt().coerceIn(1, 32)
    val depthSteps = ceil(area.depth / GRID_METERS).toInt().coerceIn(1, 32)
    val candidates = items.mapIndexed { index, item ->
        buildList {
            repeat(acrossSteps) { column ->
                val across = area.width * ((column + 0.5f) / acrossSteps - 0.5f)
                repeat(depthSteps) { row ->
                    val along = area.depth * ((row + 0.5f) / depthSteps - 0.5f)
                    val point = area.localPoint(across, along)
                    for (turn in 0..3) {
                        val yaw = (area.yaw + turn * 90f + 360f) % 360f
                        val piece = FurniturePlacement(-index - 1, item, point.x, point.z, yaw)
                        val shape = piece.footprint
                        if (area.contains(shape) && obstacles.none(shape::overlaps)) {
                            add(Candidate(piece, shape, across, along, turn))
                        }
                    }
                }
            }
        }
    }
    if (candidates.any { it.isEmpty() }) return emptyList()

    val first = choose(candidates, area, intent, -1, null) ?: return emptyList()
    val second = choose(candidates, area, intent, 1, first) ?: return emptyList()
    return listOf(first, second).filter { option ->
        option.all { area.contains(it.footprint) } && checkClearance(option, regions).values.none { it.hasConflict }
    }.takeIf { it.size == 2 }.orEmpty()
}

private data class Candidate(
    val piece: FurniturePlacement,
    val shape: FloorRect,
    val across: Float,
    val along: Float,
    val turn: Int,
)

private fun choose(
    candidates: List<List<Candidate>>,
    area: FloorRect,
    intent: LayoutIntent,
    direction: Int,
    differentFrom: List<FurniturePlacement>?,
): List<FurniturePlacement>? {
    val ranked = candidates.map { choices ->
        choices.sortedBy { score(it, area, intent, direction) }
    }
    val placed = mutableListOf<Candidate>()
    var attempts = 0
    fun visit(index: Int): Boolean {
        if (index == ranked.size) {
            return differentFrom == null || placed.any { candidate ->
                differentFrom.none {
                    it.item == candidate.piece.item && hypot(it.x - candidate.piece.x, it.z - candidate.piece.z) < 0.55f
                }
            }
        }
        for (candidate in ranked[index]) {
            if (++attempts > 40_000) return false
            if (placed.any { it.shape.overlaps(candidate.shape) }) continue
            placed.add(candidate)
            if (visit(index + 1)) return true
            placed.removeAt(placed.lastIndex)
        }
        return false
    }
    return if (visit(0)) placed.map { it.piece } else null
}

private fun score(candidate: Candidate, area: FloorRect, intent: LayoutIntent, direction: Int): Float {
    val item = candidate.piece.item
    val x = candidate.across / area.width
    val z = candidate.along / area.depth
    val edge = abs(x) + abs(z)
    val preferredSide = when (intent.deskPreference) {
        DeskPreference.LEFT -> -1
        DeskPreference.RIGHT -> 1
        else -> direction
    }
    return when (item) {
        Furniture.DESK -> -x * preferredSide * 3f + z * 1.6f +
            (if (intent.deskPreference == DeskPreference.FARTHER) z * 3f else 0f)
        Furniture.COFFEE_TABLE -> if (intent.openCenter) -edge + x * direction else edge * 3f
        else -> x * direction * 2.5f + z * 1.4f - if (intent.openCenter) edge * 2f else 0f
    } + (if (candidate.turn == 0) 0f else 0.12f)
}

private val numberTokens = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight")

internal fun requestedSeats(brief: String): Int? {
    val number = Regex("\\b(?:(?:seats?|seating)(?: for)?|space for)\\s+(\\d+|one|two|three|four|five|six|seven|eight)\\b")
        .find(brief.lowercase())?.groupValues?.get(1) ?: return null
    return number.toIntOrNull() ?: numberTokens.indexOf(number).takeIf { it > 0 }
}

internal fun List<Furniture>.seats() = fold(0) { total, item ->
    total + when (item) {
        Furniture.SOFA -> 3
        Furniture.LOVESEAT -> 2
        Furniture.CHAIR -> 1
        else -> 0
    }
}

/** Small offline vocabulary for judging the layout interaction when the model server is unavailable. */
internal fun offlineBrief(brief: String): LayoutIntent? {
    val text = brief.lowercase()
    val items = completeFurniture(emptyList(), text) ?: return null
    val side = when {
        Regex("\\b(left|left-hand)\\b").containsMatchIn(text) -> DeskPreference.LEFT
        Regex("\\b(right|right-hand)\\b").containsMatchIn(text) -> DeskPreference.RIGHT
        Regex("\\b(far|back)\\b").containsMatchIn(text) -> DeskPreference.FARTHER
        else -> DeskPreference.ANY
    }
    return LayoutIntent(items, side, "open center" in text || "center clear" in text)
}

internal fun completeFurniture(proposed: List<Furniture>, brief: String): List<Furniture>? {
    val text = brief.lowercase()
    val excluded = furnitureNames.filter { (_, name) ->
        Regex("\\b(?:no|without|skip|avoid|exclude|don't add|do not add)\\s+(?:(?:a|any|the|an)\\s+)?(?:$name)\\b")
            .containsMatchIn(text)
    }.keys
    val explicit = namedFurniture(text).filterNot { it in excluded }.groupingBy { it }.eachCount()
    val requiredSeats = requestedSeats(text) ?: 0
    val allowed = proposed.filterNot { it in excluded }
    val items = if (explicit.isEmpty()) allowed.toMutableList() else {
        explicit.flatMap { (item, count) -> List(count) { item } }.toMutableList().apply {
            // An explicit furniture list only grows when the brief also asks for extra seating.
            for (item in allowed) {
                if (size >= MAX_SUGGESTED_PIECES || seats() >= requiredSeats) break
                if (item !in explicit && listOf(item).seats() > 0) add(item)
            }
        }
    }
    val seating = listOf(Furniture.SOFA, Furniture.LOVESEAT, Furniture.CHAIR)
        .filterNot { it in excluded }
        .map { it to listOf(it).seats() }
    while (items.seats() < requiredSeats && items.size < MAX_SUGGESTED_PIECES) {
        val missing = requiredSeats - items.seats()
        val seat = seating.firstOrNull { it.second <= missing } ?: seating.lastOrNull() ?: return null
        items.add(seat.first)
    }
    return items.takeIf { it.size in 1..MAX_SUGGESTED_PIECES && it.seats() >= requiredSeats }
}

private val furnitureNames = mapOf(
    Furniture.SOFA to "sofas?|couch(?:es)?",
    Furniture.LOVESEAT to "love[ -]?seats?",
    Furniture.CHAIR to "(?:lounge )?chairs?",
    Furniture.DESK to "(?:writing )?desks?|workstations?",
    Furniture.COFFEE_TABLE to "coffee tables?",
)

private fun namedFurniture(text: String): List<Furniture> =
    furnitureNames.flatMap { (item, name) ->
        val match = Regex(
            "\\b(?:(\\d+|one|two|three|four|five|six)\\s+)?(?:$name)\\b",
        ).find(text) ?: return@flatMap emptyList()
        val number = match.groupValues[1]
        val count = number.toIntOrNull() ?: numberTokens.indexOf(number).takeIf { it > 0 } ?: 1
        List(count.coerceIn(0, MAX_SUGGESTED_PIECES + 1)) { item }
    }
