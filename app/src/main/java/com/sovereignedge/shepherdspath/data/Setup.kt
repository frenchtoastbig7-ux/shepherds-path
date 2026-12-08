package com.sovereignedge.shepherdspath.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * The choices made when a playthrough is set up. They steer what the app puts in front of the player: which groups
 * count as goals, whether the Woolhaven expansion is part of the run, how many suggestions the Now tab makes, whether
 * story steps open one objective at a time, and whether the story ahead stays hidden. The cult style steers the
 * doctrine and follower advice.
 */
data class Setup(
    /** Ways of playing this run, by [Style.id]; any number of them. */
    val styles: List<String> = emptyList(),
    /** The groups the player cares about this run, as [Kind] names. The story is always tracked. */
    val goals: Set<String> = Kind.REGIONAL.map { it.name }.toSet(),
    /** How the Lamb runs the cult: one of [BUILDS] ("benevolent", "ruthless", "devout", "balanced") or "" for none. */
    val build: String = "",
    /** One of [DIFFICULTIES] by id, or "". */
    val difficulty: String = "",
    /** "solo", "coop" or "" for undecided. */
    val mode: String = "",
    /** Whether the Woolhaven expansion's story counts toward the story this run. */
    val woolhaven: Boolean = true,
    /** Anything else about the run, in the player's own words. */
    val buildNotes: String = "",
    /** True to open story steps one objective at a time; false for players who only want the summary. */
    val stepByStep: Boolean = true,
    /** How many things the Now tab suggests: 0 turns suggestions off. */
    val nearby: Int = 4,
    /** Keep the names and summaries of story steps beyond the next one hidden. */
    val hideAhead: Boolean = false,
) {
    fun goal(kind: Kind) = kind == Kind.MISSION || kind.name in goals

    /** Whether a story step in [category] is part of this run's story. */
    fun inStory(category: String) = when (category) {
        WOOLHAVEN -> woolhaven
        else -> true
    }

    /** The play styles as one line, e.g. "Story first + Crusader". Shown under the playthrough's name. */
    fun styleLine(): String = styles.mapNotNull { id -> Style.all.firstOrNull { it.id == id }?.label }.joinToString(" + ")

    /** The run as one line, for the playthrough list and for an assistant the question is handed to. */
    fun buildLine(): String = listOfNotNull(
        BUILDS.firstOrNull { it.first == build }?.second?.let { "$it cult" },
        DIFFICULTIES.firstOrNull { it.first == difficulty }?.second,
        when (mode) { "solo" -> "solo"; "coop" -> "co-op"; else -> null },
        "with Woolhaven".takeIf { woolhaven },
        buildNotes.trim().takeIf { it.isNotEmpty() },
    ).joinToString("  ·  ")

    fun toJson(): String = JSONObject()
        .put("styles", JSONArray(styles)).put("goals", JSONArray(goals.toList()))
        .put("build", build).put("difficulty", difficulty).put("mode", mode)
        .put("woolhaven", woolhaven).put("buildNotes", buildNotes)
        .put("stepByStep", stepByStep).put("nearby", nearby).put("hideAhead", hideAhead).toString()

    companion object {
        const val WOOLHAVEN = "Woolhaven"

        val BUILDS = listOf("benevolent" to "Benevolent", "ruthless" to "Ruthless", "devout" to "Devout", "balanced" to "Balanced")
        val DIFFICULTIES = listOf("easy" to "Easy", "medium" to "Medium", "hard" to "Hard", "extrahard" to "Very Hard", "permadeath" to "Permadeath")
        val MODES = listOf("" to "Undecided", "solo" to "Solo", "coop" to "Co-op")
        val NEARBY_CHOICES = listOf(0 to "Off", 2 to "A couple", 4 to "A few", 8 to "Lots")

        /** One line on what a cult style leans on. */
        fun buildTip(build: String) = when (build) {
            "benevolent" -> "Benevolent: keep followers fed, rested and happy; loyalty and kind rituals carry the cult."
            "ruthless" -> "Ruthless: fear, sacrifice and harsh commandments; followers serve until they are spent."
            "devout" -> "Devout: everything bends toward faith and devotion, so the Lamb grows strong fastest."
            "balanced" -> "Balanced: a bit of everything. Advice for all three styles is shown."
            else -> ""
        }

        private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }

        fun parse(json: String): Setup {
            if (json.isBlank()) return Setup()
            return runCatching {
                val o = JSONObject(json)
                Setup(
                    styles = o.optJSONArray("styles").strings(),
                    goals = o.optJSONArray("goals").strings().toSet(),
                    build = o.optString("build"),
                    difficulty = o.optString("difficulty"),
                    mode = o.optString("mode"),
                    woolhaven = o.optBoolean("woolhaven", true),
                    buildNotes = o.optString("buildNotes"),
                    stepByStep = o.optBoolean("stepByStep", true),
                    nearby = o.optInt("nearby", 4),
                    hideAhead = o.optBoolean("hideAhead", false),
                )
            }.getOrDefault(Setup())
        }
    }
}

/** A way of playing, and what choosing it sets up by default. The player can change every default afterwards. */
data class Style(val id: String, val label: String, val effect: String, val goals: List<Kind>, val nearby: Int) {
    companion object {
        val all = listOf(
            Style("story", "Story first", "Follow the crusade; the app stays out of the way with only a couple of suggestions.", listOf(Kind.MISSION, Kind.SIDE), 2),
            Style("complete", "Complete everything", "Track every collection and suggest as much as possible.", Kind.REGIONAL, 8),
            Style("cult", "Cult builder", "Doctrines, structures and follower forms first: a thriving, well-run flock.", listOf(Kind.MISSION, Kind.DOCTRINE, Kind.STRUCTURE, Kind.FOLLOWER), 4),
            Style("crusader", "Crusader", "Tarot, relics, fleeces and weapons that make runs easier.", listOf(Kind.MISSION, Kind.TAROT, Kind.RELIC, Kind.FLEECE, Kind.WEAPON), 4),
            Style("explorer", "Explorer", "Side quests, places and the people of the lands.", listOf(Kind.MISSION, Kind.SIDE, Kind.POI), 4),
        )

        /** The goals a set of styles implies: everything any of them cares about. With none chosen, everything. */
        fun goalsFor(ids: List<String>): Set<String> =
            all.filter { it.id in ids }.flatMap { it.goals }.map { it.name }.toSet().ifEmpty { Kind.REGIONAL.map { it.name }.toSet() }

        /** The most generous suggestion count among the chosen styles; a few when none is chosen. */
        fun nearbyFor(ids: List<String>): Int = all.filter { it.id in ids }.maxOfOrNull { it.nearby } ?: 4
    }
}
