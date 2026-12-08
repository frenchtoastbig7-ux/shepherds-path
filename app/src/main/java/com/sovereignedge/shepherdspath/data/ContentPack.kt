package com.sovereignedge.shepherdspath.data

import android.content.Context
import org.json.JSONObject

/**
 * The guide that ships inside the app: `assets/content/pack.json`, written for this app and loaded into the database
 * the first time the app runs and again whenever an update brings a newer pack. This is what makes the app work with
 * no network and no AI.
 */
object ContentPack {
    private const val PATH = "content/pack.json"

    /** [skipped] holds the titles of rows that were dropped as invalid, so an import can keep the pages it already has. */
    class Pack(val version: Int, val rows: List<Pair<Kind, Draft>>, val skipped: Set<String> = emptySet())

    fun read(context: Context): Pack = parse(context.assets.open(PATH).bufferedReader().use { it.readText() })

    /**
     * Rows with an unknown kind or no title are dropped, so one bad row cannot stop the rest from loading; their titles
     * go in [Pack.skipped]. A pack with no `entries` list at all is broken, not empty, and throws.
     */
    fun parse(json: String): Pack {
        val root = JSONObject(json)
        val entries = root.optJSONArray("entries") ?: throw IllegalArgumentException("The guide pack has no entries list.")
        val skipped = mutableSetOf<String>()
        val rows = (0 until entries.length()).mapNotNull { index ->
            val row = entries.optJSONObject(index) ?: return@mapNotNull null
            val title = row.optString("title").trim()
            val kind = Kind.entries.firstOrNull { it.name == row.optString("kind") }
            if (kind == null || title.isEmpty()) {
                if (title.isNotEmpty()) skipped += title
                return@mapNotNull null
            }
            kind to Draft(
                category = row.optString("category"),
                title = title,
                summary = row.optString("summary"),
                region = row.optString("region"),
                body = row.optString("body"),
                map = row.optJSONObject("map")?.toString().orEmpty(),
                build = row.optJSONObject("build")?.toString().orEmpty(),
                level = row.optInt("level", 0),
                missable = row.optJSONObject("missable")?.optString("note").orEmpty(),
                locksAfter = row.optJSONObject("missable")?.optString("locks_after").orEmpty(),
            )
        }
        return Pack(root.optInt("version", 0), rows, skipped)
    }
}
