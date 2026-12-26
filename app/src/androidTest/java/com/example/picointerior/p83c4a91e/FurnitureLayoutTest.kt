package com.example.picointerior.p83c4a91e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.picointerior.p83c4a91e.content.Furniture
import com.example.picointerior.p83c4a91e.content.FurnitureLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FurnitureLayoutTest {
    @Test
    fun floorMovementAndFreeYawOnlyChangeTheTargetPiece() {
        val layout = FurnitureLayout()
        layout.add(Furniture.CHAIR)
        val chair = requireNotNull(layout.selected)
        layout.add(Furniture.DESK)
        val desk = requireNotNull(layout.selected)

        layout.select(chair.id)
        layout.move(chair.id, 1.37f, -0.42f)
        layout.rotate(chair.id, -32.5f)

        val moved = requireNotNull(layout.selected)
        assertEquals(chair.x + 1.37f, moved.x, 0.001f)
        assertEquals(chair.z - 0.42f, moved.z, 0.001f)
        assertEquals(327.5f, moved.yaw, 0.001f)
        assertEquals(desk, layout.placements.single { it.id == desk.id })
        layout.removeSelected()
        assertEquals(desk, layout.selected)
        layout.removeSelected()
        assertNull(layout.selected)
        layout.add(Furniture.LOVESEAT)
        assertTrue(requireNotNull(layout.selected).id > desk.id)
    }
}
