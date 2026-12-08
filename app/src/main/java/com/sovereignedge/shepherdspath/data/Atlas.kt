package com.sovereignedge.shepherdspath.data

/** A river as a centre line; each point carries the river's width there, as a fraction of the map's width. */
data class River(val path: List<Triple<Float, Float, Float>>)

/** A name written on the map: a sea, a river, an island or a district. */
data class MapLabel(val text: String, val at: Pair<Float, Float>, val water: Boolean)

/**
 * One region's own map, like the separate maps the game has for each region. Coordinates are fractions of the map's
 * width and height. What is painted first depends on [base]: open land with water drawn over it, open sea with
 * islands ([land]) drawn over it, or mountains with [lowland] valleys cut into them.
 *
 * The data is generated from content/maps/region_maps.json by tools/build_maps.py (see [AtlasData]).
 */
data class Atlas(
    val id: String,
    val title: String,
    /** Width over height. */
    val aspect: Float,
    val base: Base,
    val land: List<Outline>,
    val water: List<Outline>,
    val lowland: List<Outline>,
    val highlands: List<Outline>,
    val forest: List<Outline>,
    val marsh: List<Outline>,
    val urban: List<Outline>,
    val rivers: List<River>,
    val roads: List<Outline>,
    val bridges: List<Outline>,
    val labels: List<MapLabel>,
    /** Areas painted in their own colour (ARGB), on the world map: lowlands, the northern lands, the isles' lit patch. */
    val fills: List<Pair<Long, Outline>> = emptyList(),
    /** Named spots on the world map: where each region's shield stands, and a few decorative ones. */
    val anchors: Map<String, Pair<Float, Float>> = emptyMap(),
    /** A compass rose drawn on the sea: centre x, y and radius as a fraction of the width. */
    val compass: Triple<Float, Float, Float>? = null,
) {
    enum class Base { LAND, SEA, MOUNTAIN }

    companion object {
        fun byId(id: String): Atlas? = AtlasData.all.firstOrNull { it.id == id }
    }
}
