package com.blur.notch.notificationbar.ui.island

import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.IslandFamilyGeometry
import com.blur.notch.notificationbar.ui.island.model.IslandCategory
import com.blur.notch.notificationbar.ui.island.model.IslandStateInventory
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import com.blur.notch.notificationbar.ui.screens.defaultPlaygroundCatalog
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandReferenceParityTest {

    @Test
    fun testUniversalReferenceTokens() {
        // Universal 100% Solid Black Contract
        assertEquals(Color(0xFF000000), IslandReferenceTokens.BackgroundColor)

        // Standard Reference Corner Radii
        assertEquals(50.dp, IslandReferenceTokens.PillCornerRadius)
        assertEquals(42.dp, IslandReferenceTokens.ExpandedCornerRadius)

        // Standard Reference Heights
        assertEquals(35.dp, IslandReferenceTokens.CompactHeight)
        assertEquals(367.dp, IslandReferenceTokens.ExpandedStandardWidth)
    }

    @Test
    fun testReferenceStateInventoryIntegrity() {
        val states = IslandStateInventory.allStates
        assertTrue("Inventory must contain at least 25 reference states", states.size >= 25)

        for (spec in states) {
            assertNotNull(spec.id)
            assertTrue("Title must not be empty", spec.title.isNotBlank())
            assertTrue("Description must not be empty", spec.description.isNotBlank())
            assertTrue(
                "Reference-backed states need a layout; target-only states need an explicit variant note",
                spec.referenceLayout?.isNotBlank() == true || spec.referenceVariant?.isNotBlank() == true
            )

            if (spec.isCompact) {
                assertTrue("Compact width must be at least 110dp", spec.widthDp >= 110f)
                assertTrue("Compact width must not exceed 240dp", spec.widthDp <= 240f)
                assertEquals("Compact height must be exactly 35dp", 35f, spec.heightDp)
                assertEquals("Compact corner radius must be 50dp", 50f, spec.radiusDp)
            } else {
                assertEquals("Expanded standard width must be 367dp", 367f, spec.widthDp)
                assertTrue("Expanded height must be at least 30dp", spec.heightDp >= 30f)
                if (spec.heightDp <= 30f) {
                    // Slim reference banners (charging/low battery/volume) are full capsules:
                    // reference declares _90sdp which clamps to height/2.
                    assertTrue(
                        "Slim banner radius must be a full capsule (>= height/2)",
                        spec.radiusDp >= spec.heightDp / 2f
                    )
                } else {
                    assertEquals("Expanded card corner radius must be 42dp", 42f, spec.radiusDp)
                }
            }
        }
    }

    @Test
    fun testPlaygroundCatalogCoversAllCategories() {
        val categories = defaultPlaygroundCatalog.map { it.category }.toSet()
        val expectedCategories = setOf(
            "Media", "Calls", "Alerts", "System", "Live", "Capture", "Controls", "Standby", "Sports"
        )
        for (expected in expectedCategories) {
            assertTrue(
                "Playground catalog must have entries for category $expected",
                categories.contains(expected)
            )
        }
    }

    @Test
    fun testIslandFamilyGeometrySafeTargetResolution() {
        // Every single IslandDemoState must resolve safely without throwing NoSuchElementException
        for (demoState in IslandDemoState.entries) {
            val target = IslandFamilyGeometry.target(demoState)
            assertNotNull(target)
            assertTrue("Width must be positive", target.width > 0f)
            assertTrue("Height must be positive", target.height > 0f)
            assertTrue("Radius must be positive", target.radius > 0f)
        }
    }
}
