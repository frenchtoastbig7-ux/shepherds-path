package com.sovereignedge.shepherdspath.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class MapCameraTest {
    private val canvas = Size(1000f, 2000f)

    @Test
    fun pinchKeepsTheSpotUnderTheFingersStill() {
        val start = MapCamera(canvas, 2f, 0.5f, 0.5f)
        val fingers = Offset(650f, 1200f)
        val under = start.toMap(fingers)
        val zoomed = start.moved(fingers, Offset.Zero, 1.5f)
        assertEquals(3f, zoomed.zoom, 0.001f)
        val after = zoomed.at(under)
        assertEquals(fingers.x, after.x, 0.5f)
        assertEquals(fingers.y, after.y, 0.5f)
    }

    @Test
    fun dragMovesTheMapWithTheFinger() {
        val start = MapCamera(canvas, 3f, 0.5f, 0.5f)
        val spot = 0.4f to 0.45f
        val before = start.at(spot)
        val after = start.moved(Offset(500f, 1000f), Offset(60f, -40f), 1f).at(spot)
        assertEquals(before.x + 60f, after.x, 0.5f)
        assertEquals(before.y - 40f, after.y, 0.5f)
    }

    @Test
    fun zoomAndFocusStayInBounds() {
        val whole = MapCamera(canvas, 1f, 0.5f, 0.5f)
        // The whole map cannot be dragged away, and shrinks no further than MIN_ZOOM, staying centred.
        val dragged = whole.moved(Offset(500f, 1000f), Offset(400f, 400f), 0.5f)
        assertEquals(MIN_ZOOM, dragged.zoom, 0.001f)
        assertEquals(0.5f, dragged.focusX, 0.001f)
        assertEquals(0.5f, dragged.focusY, 0.001f)
        assertEquals(MAX_ZOOM, whole.moved(Offset(500f, 1000f), Offset.Zero, 100f).zoom, 0.001f)
    }
}
