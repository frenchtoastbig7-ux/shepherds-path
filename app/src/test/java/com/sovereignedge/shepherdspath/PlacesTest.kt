package com.sovereignedge.shepherdspath

import com.sovereignedge.shepherdspath.data.Atlas
import com.sovereignedge.shepherdspath.data.Entry
import com.sovereignedge.shepherdspath.data.Kind
import com.sovereignedge.shepherdspath.data.Places
import com.sovereignedge.shepherdspath.data.Regions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacesTest {
    private fun entry(title: String, summary: String = "", body: String = "") = Entry(1, Kind.POI, "", "c", title, summary, body, 0)

    @Test
    fun pinsAnEntryToThePlaceItsTextNames() {
        assertEquals("Pilgrim's Passage", Places.locate(entry("Fishing", "Cast a line at Pilgrim's Passage."))?.name)
        assertEquals("Rami's Forge", Places.locate(entry("Legendary blade", "Bring the fragment to Rami's Forge."))?.name)
        // The title outranks the write-up.
        assertEquals("The Lighthouse", Places.locate(entry("The Lighthouse keeper", body = "Sail from Pilgrim's Passage."))?.name)
        assertNull(Places.locate(entry("Somewhere", "In a cave by the road")))
    }

    /** A place mentioned in passing in another land's write-up does not pull the entry there. */
    @Test
    fun aPassingMentionOfAnotherRegionIsIgnored() {
        val darkwood = Entry(1, Kind.SIDE, "Darkwood", "Darkwood", "Lost goods", "A merchant from Woolhaven lost a cart.", "", 0)
        assertNull(Places.locate(darkwood))
    }

    /** Every place sits on its own region's map, inside the drawing, and names a real region and map. */
    @Test
    fun everyPlaceIsOnItsMap() {
        for (place in Places.all) {
            // Places at sea belong to no land ("").
            assertTrue("${place.name}: unknown region", place.region.isEmpty() || Regions.all.any { it.name == place.region })
            val atlas = Atlas.byId(place.atlas)
            assertNotNull("${place.name}: unknown map", atlas)
            if (place.region.isNotEmpty()) assertEquals("${place.name}: region uses another map", Regions.all.first { it.name == place.region }.atlas, place.atlas)
            assertTrue("${place.name} off its map", place.x in 0f..1f && place.y in 0f..1f)
        }
        // Each region's catch-all pin is on its map too.
        Regions.all.forEach { assertTrue(it.name, it.home.first in 0f..1f && it.home.second in 0f..1f) }
    }
}
