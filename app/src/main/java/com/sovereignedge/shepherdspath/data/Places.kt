package com.sovereignedge.shepherdspath.data

/**
 * A named spot on a region's map: a town, a castle, a landmark. [x] and [y] are fractions of the map named by
 * [atlas], read off where the place sits on the region's map. [aliases] are lowercase phrases that mean this place in
 * guide text.
 */
data class Place(val name: String, val region: String, val atlas: String, val x: Float, val y: Float, val aliases: List<String>)

/**
 * The places the maps can pin things to. Guide entries carry a written location, not coordinates, so an entry is
 * pinned to the first place its text names; that puts it in the right town, not on the exact spot. Entries that name
 * none of these stay at region level. The list is generated with the maps (see [AtlasData]).
 */
object Places {
    val all: List<Place> get() = AtlasData.places

    /** Longest alias first, so "novigrad lighthouse" is not taken for "novigrad". */
    private val index by lazy { all.flatMap { p -> (p.aliases + p.name.lowercase()).distinct().map { it to p } }.sortedByDescending { it.first.length } }

    /**
     * The place an entry's text names, or null. The title counts first, then the summary, then the write-up. A place
     * in another region than the entry's own is only taken from the title, so a Velen quest that mentions Novigrad in
     * passing stays in Velen.
     */
    fun locate(entry: Entry): Place? {
        for ((i, text) in listOf(entry.title, entry.summary, entry.body).withIndex()) {
            val lower = text.lowercase()
            index.firstOrNull { (alias, place) ->
                alias in lower && (i == 0 || entry.region.isEmpty() || place.region == entry.region)
            }?.let { return it.second }
        }
        return null
    }
}
