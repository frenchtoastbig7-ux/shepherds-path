package com.sovereignedge.shepherdspath.data

typealias Outline = List<Pair<Float, Float>>

/**
 * A region of the game world. On the world map it is a shield at [label] (fractions of the world map's width and
 * height). Opening it shows its own map, [atlas] (every land shares the world map), centred on
 * [focus] at [zoom]. [home] is where the region's catch-all pin sits on that map, for entries that name no place.
 */
data class Region(
    val name: String,
    val tagline: String,
    val atlas: String,
    val focus: Pair<Float, Float> = 0.5f to 0.5f,
    val zoom: Float = 1f,
    val home: Pair<Float, Float> = focus,
) {
    val map: Atlas get() = Atlas.byId(atlas) ?: AtlasData.all.first()

    /** Where the region's shield stands on the world map. */
    val label: Pair<Float, Float> get() = Regions.world.anchors[name] ?: (0.5f to 0.5f)
}

/**
 * The lands of Cult of the Lamb, on a schematic world map of our own design: the cult grounds in the middle, the four
 * bishops' lands around them (Darkwood, Anura, Anchordeep, Silk Cradle) and Woolhaven's mountains to the north. The
 * world map is an [Atlas] (id "world"); each land opens the same map, zoomed on that land. See content/maps/README.md.
 */
object Regions {
    val world: Atlas get() = AtlasData.WORLD

    /** Width over height of the world map. */
    val ASPECT: Float get() = AtlasData.WORLD.aspect

    val all = listOf(
        Region("Cult", "The cult grounds, where the flock lives", atlas = "world", focus = 0.5f to 0.5f, zoom = 2.2f, home = 0.5f to 0.49f),
        Region("Darkwood", "Leshy's forest, the first crusade", atlas = "world", focus = 0.23f to 0.6f, zoom = 1.9f, home = 0.23f to 0.6f),
        Region("Anura", "Heket's meadows and mushrooms", atlas = "world", focus = 0.28f to 0.28f, zoom = 2f, home = 0.28f to 0.28f),
        Region("Anchordeep", "Kallamar's drowned caverns", atlas = "world", focus = 0.77f to 0.58f, zoom = 1.9f, home = 0.77f to 0.58f),
        Region("Silk Cradle", "Shamura's web of crystal", atlas = "world", focus = 0.52f to 0.82f, zoom = 2f, home = 0.52f to 0.82f),
        Region("Woolhaven", "The snowbound expansion lands", atlas = "world", focus = 0.67f to 0.19f, zoom = 1.8f, home = 0.67f to 0.19f),
    )

    /** Where entries tied to no land gather on the world map. */
    val ACROSS: Pair<Float, Float> get() = world.anchors["Across"] ?: (0.15f to 0.9f)
    val VIZIMA: Pair<Float, Float>? get() = null

    val names: List<String> get() = all.map { it.name }

    /** Other spellings a model may use for a land, as lowercase letters only. */
    private val aliases = mapOf(
        "Cult" to listOf("cultgrounds", "thecult", "base", "cultbase", "yourcult"),
        "Darkwood" to listOf("thedarkwood"),
        "Anura" to listOf("anuraislands"),
        "Anchordeep" to listOf("anchordeepcaverns"),
        "Silk Cradle" to listOf("silkcradle", "thesilkcradle"),
        "Woolhaven" to listOf("woolhavendlc"),
    )

    /** Words distinctive enough that finding one inside a longer answer settles the land. */
    private val markers = mapOf(
        "Cult" to "cultgrounds", "Darkwood" to "darkwood", "Anura" to "anura", "Anchordeep" to "anchordeep",
        "Silk Cradle" to "silkcradle", "Woolhaven" to "woolhaven",
    )

    /**
     * Maps whatever spelling a model or a research file used ("the Darkwood", "Silk Cradle caves") to a
     * region name, or "" when it names none. A whole-name or alias match is tried first; after that only a region's
     * distinctive word counts.
     */
    fun canonical(raw: String): String {
        val key = raw.lowercase().filter { it.isLetter() }.removePrefix("the")
        if (key.isEmpty()) return ""
        all.firstOrNull { region ->
            key == region.name.lowercase().filter { it.isLetter() } || aliases[region.name].orEmpty().any { it.removePrefix("the") == key }
        }?.let { return it.name }
        return all.firstOrNull { region -> key.contains(markers.getValue(region.name)) }?.name ?: ""
    }

    /**
     * The region whose shield is at a point of the world map, or null. Shields are small, so the nearest one counts
     * within a generous reach.
     */
    fun at(x: Float, y: Float, reach: Float = 0.07f): Region? = all
        .map { it to kotlin.math.hypot((it.label.first - x) * ASPECT, it.label.second - y) }
        .filter { it.second <= reach }.minByOrNull { it.second }?.first
}
