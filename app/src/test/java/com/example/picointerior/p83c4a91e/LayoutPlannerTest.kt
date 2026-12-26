package com.example.picointerior.p83c4a91e

import com.example.picointerior.p83c4a91e.content.FloorRect
import com.example.picointerior.p83c4a91e.content.Furniture
import com.example.picointerior.p83c4a91e.content.LayoutIntent
import com.example.picointerior.p83c4a91e.content.MappedRegion
import com.example.picointerior.p83c4a91e.content.RegionKind
import com.example.picointerior.p83c4a91e.content.checkClearance
import com.example.picointerior.p83c4a91e.content.completeFurniture
import com.example.picointerior.p83c4a91e.content.findLayouts
import com.example.picointerior.p83c4a91e.content.footprint
import com.example.picointerior.p83c4a91e.content.offlineBrief
import com.example.picointerior.p83c4a91e.content.seats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutPlannerTest {
    @Test
    fun modelCountsAreReconciledWithExplicitSeatingAndExclusions() {
        val items = requireNotNull(completeFurniture(listOf(Furniture.CHAIR), "Seat four and add a desk without a sofa."))
        assertEquals(4, items.seats())
        assertTrue(Furniture.DESK in items)
        assertTrue(Furniture.SOFA !in items)
    }

    @Test
    fun aNamedFurnitureListDoesNotAddUnrequestedModelPieces() {
        val proposed = listOf(Furniture.CHAIR, Furniture.LOVESEAT, Furniture.LOVESEAT)
        val items = completeFurniture(proposed, "Place two chairs and a coffee table.")
        assertEquals(listOf(Furniture.CHAIR, Furniture.CHAIR, Furniture.COFFEE_TABLE), items)
    }

    @Test
    fun findsTwoDistinctClearArrangementsForTheBrief() {
        val area = FloorRect(0.5f, -2.8f, 4.2f, 3.1f, 24f)
        val regions = listOf(
            MappedRegion("door", RegionKind.DOORWAY, FloorRect(0f, -1.6f, 1f, 0.8f, 24f)),
            MappedRegion("bed", RegionKind.OBSTACLE, FloorRect(1.5f, -2.6f, 0.9f, 1.2f, 10f)),
            MappedRegion("area", RegionKind.PLANNING_AREA, area),
        )
        val intent = requireNotNull(offlineBrief("Seat four and add a desk on the right."))
        val options = findLayouts(intent, area, regions)

        assertEquals(2, options.size)
        assertNotEquals(options[0], options[1])
        options.forEach { option ->
            assertEquals(4, option.map { it.item }.seats())
            assertTrue(option.any { it.item == Furniture.DESK })
            assertTrue(option.all { area.contains(it.footprint) })
            assertTrue(checkClearance(option, regions).values.none { it.hasConflict })
        }
    }

    @Test
    fun refusesAPlanWithNoClearFloorAndDoesNotDropRequestedPieces() {
        val area = FloorRect(0f, -2f, 3f, 2f)
        val door = MappedRegion("only floor", RegionKind.DOORWAY, area)
        assertTrue(findLayouts(LayoutIntent(listOf(Furniture.CHAIR)), area, listOf(door)).isEmpty())
        assertTrue(findLayouts(LayoutIntent(List(6) { Furniture.SOFA }), area, emptyList()).isEmpty())
    }

    @Test
    fun changingTheBriefChangesTheFurnitureInBothOptions() {
        val area = FloorRect(0f, -2.5f, 4.2f, 3.1f)
        val dining = requireNotNull(offlineBrief("Place two chairs and a coffee table."))
        val work = requireNotNull(offlineBrief("A desk and one chair."))
        val socialOptions = findLayouts(dining, area, emptyList())
        val workOptions = findLayouts(work, area, emptyList())
        assertEquals(2, socialOptions.size)
        assertEquals(2, workOptions.size)
        socialOptions.forEach { assertEquals(2, it.count { piece -> piece.item == Furniture.CHAIR }) }
        workOptions.forEach { assertEquals(setOf(Furniture.DESK, Furniture.CHAIR), it.map { piece -> piece.item }.toSet()) }
    }
}
