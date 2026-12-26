package com.example.picointerior.p83c4a91e.content

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue

internal data class FurniturePlacement(
    val id: Int,
    val item: Furniture,
    val x: Float,
    val z: Float,
    val yaw: Float = 0f,
)

internal class FurnitureLayout {
    var placements by mutableStateOf(emptyList<FurniturePlacement>())
        private set
    private var selection by mutableStateOf<Int?>(null)
    private var nextId = 1
    val selected get() = placements.firstOrNull { it.id == selection }

    fun add(item: Furniture) {
        val id = nextId++
        // Start in view, choosing the spawn point farthest from existing pieces.
        val x = listOf(0f, -1.25f, 1.25f).maxBy { candidate ->
            placements.minOfOrNull { (it.x - candidate) * (it.x - candidate) + (it.z + 2.2f) * (it.z + 2.2f) }
                ?: 0f
        }
        placements = placements + FurniturePlacement(id, item, x, -2.2f)
        selection = id
    }

    fun select(id: Int) {
        if (placements.any { it.id == id }) selection = id
    }

    fun selectNext() {
        if (placements.isEmpty()) return
        val index = placements.indexOfFirst { it.id == selection }
        selection = placements[(index + 1) % placements.size].id
    }

    fun move(id: Int, dx: Float, dz: Float) {
        if (!dx.isFinite() || !dz.isFinite() || (dx == 0f && dz == 0f)) return
        edit(id) { it.copy(x = it.x + dx, z = it.z + dz) }
    }

    fun rotate(id: Int, yaw: Float) {
        edit(id) { it.copy(yaw = ((yaw % 360f) + 360f) % 360f) }
    }

    fun removeSelected() {
        val id = selection ?: return
        placements = placements.filterNot { it.id == id }
        selection = placements.lastOrNull()?.id
    }

    fun useLayout(option: List<FurniturePlacement>) {
        placements = option.map { it.copy(id = nextId++) }
        selection = placements.firstOrNull()?.id
    }

    private fun edit(id: Int, transform: (FurniturePlacement) -> FurniturePlacement) {
        placements = placements.map { if (it.id == id) transform(it) else it }
    }

    companion object {
        val Saver = listSaver<FurnitureLayout, Any>(
            save = { layout ->
                listOf(layout.selection ?: 0, layout.nextId) + layout.placements.flatMap {
                    listOf(it.id, it.item.id, it.x, it.z, it.yaw)
                }
            },
            restore = { saved ->
                FurnitureLayout().apply {
                    selection = (saved.first() as Int).takeIf { it != 0 }
                    nextId = saved[1] as Int
                    placements = saved.drop(2).chunked(5).map { (id, item, x, z, yaw) ->
                        FurniturePlacement(
                            id as Int, Furniture.entries.first { it.id == item }, x as Float, z as Float, yaw as Float,
                        )
                    }
                }
            },
        )
    }
}
