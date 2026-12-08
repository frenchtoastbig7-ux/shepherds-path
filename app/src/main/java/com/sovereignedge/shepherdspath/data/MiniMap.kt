package com.sovereignedge.shepherdspath.data

import org.json.JSONObject

/**
 * A small map drawn beside a walkthrough: the place the objective happens, and the route through it.
 *
 * A site map ([shapes] not empty) shows the real place: building outlines, roads and water traced from the community
 * map of the game, north up and to scale ([span] metres across). What each building is, and where the route runs, is
 * still read from written guides. A map without shapes is an older sketch: boxes placed by description, not to scale.
 * Coordinates are on a grid [WIDTH] wide and [HEIGHT] tall with the origin at the top left.
 */
data class MiniMap(
    val areas: List<Area>,
    val points: List<Point>,
    val legend: List<Pair<String, String>>,
    val note: String,
    val shapes: List<Shape> = emptyList(),
    val labels: List<Label> = emptyList(),
    val span: Float = 0f,
    val site: String = "",
) {
    /** An outline from the real map. [kind] is b building, r road, w water, g greenery, s sand; [hole] cuts out of its kind. */
    data class Shape(val kind: String, val points: List<Float>, val hole: Boolean)

    /** A name written at a spot on a site map, usually on the building it names. */
    data class Label(val text: String, val x: Float, val y: Float)

    val isSite get() = shapes.isNotEmpty()

    /** A labelled shape: a building, a stretch of water, a road, a fenced zone, a danger or a pickup spot. */
    data class Area(val label: String, val kind: String, val x: Float, val y: Float, val w: Float, val h: Float)

    /** A stop on the route. [steps] are the walkthrough's objective numbers that happen here. */
    data class Point(val steps: List<Int>, val x: Float, val y: Float, val label: String)

    companion object {
        const val WIDTH = 100f
        const val HEIGHT = 70f
        val KINDS = listOf("building", "water", "road", "zone", "hazard", "pickup", "green")

        /** Null for an empty or malformed map: a page then simply shows no sketch. */
        fun parse(json: String): MiniMap? {
            if (json.isBlank()) return null
            return runCatching {
                val root = JSONObject(json)
                val areas = root.optJSONArray("areas")?.let { array ->
                    (0 until array.length()).map { i ->
                        val a = array.getJSONObject(i)
                        Area(a.optString("label"), a.optString("kind", "building"), a.getDouble("x").toFloat(), a.getDouble("y").toFloat(), a.getDouble("w").toFloat(), a.getDouble("h").toFloat())
                    }
                }.orEmpty()
                val points = root.getJSONArray("points").let { array ->
                    (0 until array.length()).map { i ->
                        val p = array.getJSONObject(i)
                        val steps = p.getJSONArray("steps").let { s -> (0 until s.length()).map { s.getInt(it) } }
                        Point(steps, p.getDouble("x").toFloat(), p.getDouble("y").toFloat(), p.optString("label"))
                    }
                }
                val legend = root.optJSONArray("legend")?.let { array ->
                    (0 until array.length()).map { i -> array.getJSONObject(i).let { it.optString("kind") to it.optString("label") } }
                }.orEmpty()
                val shapes = root.optJSONArray("shapes")?.let { array ->
                    (0 until array.length()).map { i ->
                        val shape = array.getJSONObject(i)
                        val p = shape.getJSONArray("p")
                        Shape(shape.optString("k", "b"), (0 until p.length()).map { p.getDouble(it).toFloat() }, shape.optBoolean("hole"))
                    }.filter { it.points.size >= 6 }
                }.orEmpty()
                val labels = root.optJSONArray("labels")?.let { array ->
                    (0 until array.length()).map { i -> array.getJSONObject(i).let { Label(it.optString("t"), it.getDouble("x").toFloat(), it.getDouble("y").toFloat()) } }
                }.orEmpty()
                MiniMap(areas, points, legend, root.optString("note"), shapes, labels, root.optDouble("span", 0.0).toFloat(), root.optString("site"))
                    .takeIf { it.points.isNotEmpty() }
            }.getOrNull()
        }
    }
}
