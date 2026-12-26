package com.example.picointerior.p83c4a91e

import com.example.picointerior.p83c4a91e.content.FloorPoint
import com.example.picointerior.p83c4a91e.content.FloorRect
import com.example.picointerior.p83c4a91e.content.Furniture
import com.example.picointerior.p83c4a91e.content.FurniturePlacement
import com.example.picointerior.p83c4a91e.content.MappedRegion
import com.example.picointerior.p83c4a91e.content.RegionKind
import com.example.picointerior.p83c4a91e.content.checkClearance
import com.example.picointerior.p83c4a91e.content.fitScannedFootprint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomClearanceTest {
    @Test
    fun scannedVerticalDoorBecomesAnOrientedClearanceStrip() {
        val start = FloorPoint(2f, -3f)
        val end = FloorPoint(2f, -4.2f)
        val strip = requireNotNull(fitScannedFootprint(listOf(start, end), end - start, RegionKind.DOORWAY))
        assertEquals(2f, strip.x, 0.001f)
        assertEquals(-3.6f, strip.z, 0.001f)
        assertEquals(1.2f, strip.width, 0.001f)
        assertEquals(0.9f, strip.depth, 0.001f)
        assertEquals(90f, strip.yaw, 0.001f)
    }

    @Test
    fun touchingIsClearAndRotatedBoxesUseTheirActualEdges() {
        val square = FloorRect(0f, 0f, 1f, 1f)
        assertFalse(square.overlaps(square.copy(x = 1f)))
        assertTrue(square.overlaps(square.copy(x = 0.99f)))

        val narrow = FloorRect(0f, 0f, 2f, 0.2f, 45f)
        assertFalse(narrow.overlaps(narrow.copy(x = 0.35f, z = 0.35f)))
        assertTrue(narrow.overlaps(narrow.copy(x = 0.12f, z = 0.12f)))
    }

    @Test
    fun movingFurnitureClearsDoorwayAndObstacleWarnings() {
        val chair = FurniturePlacement(1, Furniture.CHAIR, 0f, -2f)
        val desk = FurniturePlacement(2, Furniture.DESK, 0f, -2f)
        val regions = listOf(
            MappedRegion("door", RegionKind.DOORWAY, FloorRect(0f, -2f, 0.9f, 1f)),
            MappedRegion("bench", RegionKind.OBSTACLE, FloorRect(-0.5f, -2f, 0.7f, 0.6f)),
        )
        val blocked = checkClearance(listOf(chair, desk), regions).getValue(chair.id)
        assertTrue(blocked.doorway)
        assertTrue(blocked.obstacle)
        assertTrue(blocked.furniture)

        val moved = checkClearance(listOf(chair.copy(x = 1.4f), desk), regions)
        assertFalse(moved.getValue(chair.id).hasConflict)
        assertTrue(moved.getValue(desk.id).doorway)
    }

    @Test
    fun rotationAloneCanClearADoorway() {
        val desk = FurniturePlacement(1, Furniture.DESK, 0f, 0f)
        val door = MappedRegion("door", RegionKind.DOORWAY, FloorRect(0.65f, 0f, 0.4f, 0.8f))
        assertTrue(checkClearance(listOf(desk), listOf(door)).getValue(desk.id).doorway)
        val turned = checkClearance(listOf(desk.copy(yaw = 90f)), listOf(door))
        assertFalse(turned.getValue(desk.id).doorway)
    }
}
