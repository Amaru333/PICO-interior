package com.example.picointerior.p83c4a91e

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.picointerior.p83c4a91e.content.Furniture
import com.example.picointerior.p83c4a91e.content.OpeningKind
import com.example.picointerior.p83c4a91e.content.RoomPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomPlanTest {
    @Test
    fun bothPlansLoadAtTheirOwnScaleWithTheFullCatalog() {
        val livingRoom = RoomPlan.parse(asset("living-room"))
        val compactRoom = RoomPlan.parse(asset("compact-room"))

        assertEquals(5.4f, livingRoom.width, 0.001f)
        assertEquals(4.2f, livingRoom.depth, 0.001f)
        assertEquals(2.65f, livingRoom.height, 0.001f)
        assertEquals(4.6f, compactRoom.width, 0.001f)
        assertEquals(3.8f, compactRoom.depth, 0.001f)
        assertEquals(2.5f, compactRoom.height, 0.001f)

        for (plan in listOf(livingRoom, compactRoom)) {
            assertEquals(Furniture.entries.toSet(), plan.furniture.map { it.item }.toSet())
            assertEquals(setOf(OpeningKind.DOOR, OpeningKind.WINDOW), plan.openings.map { it.kind }.toSet())
            val sofa = plan.furniture.single { it.item == Furniture.SOFA }
            assertEquals(Furniture.SOFA.depth, sofa.widthOnFloor, 0.001f)
            assertEquals(Furniture.SOFA.width, sofa.depthOnFloor, 0.001f)
        }
        assertTrue(livingRoom.openings.first().width > compactRoom.openings.first().width)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsFurnitureOutsideTheRoom() {
        RoomPlan.parse(asset("living-room").replace("\"x\": 1.72", "\"x\": -1.72"))
    }

    private fun asset(name: String): String =
        InstrumentationRegistry.getInstrumentation().targetContext.assets
            .open("rooms/$name.json").bufferedReader().use { it.readText() }
}
