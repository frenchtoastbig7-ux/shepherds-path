package com.sovereignedge.shepherdspath.data

import android.content.Context
import org.json.JSONObject

/**
 * The doctrine planner's picks and the few real story decisions, from `assets/content/choices.json` (built from the
 * research files by tools/build_pack.py). Every doctrine tier offers two exclusive picks; the player logs which they
 * took in each playthrough (see [Repo.setChoice]). Story outcomes are spoilers, so the screen covers them until tapped.
 */
data class Choice(
    val id: String,
    /** The doctrine tier ("Work and Worship I") or the story step the decision is made in. */
    val quest: String,
    val prompt: String,
    val options: List<Option>,
    /** The doctrine the pick belongs to ("work_worship", "possession", ...) or "story" for a real story decision. */
    val affects: List<String>,
) {
    data class Option(val id: String, val label: String, val outcome: String, val good: Boolean? = null)
}

object Choices {
    private const val PATH = "content/choices.json"

    /** Names for the groups a pick can belong to, in the order the planner lists them. */
    val GROUPS = linkedMapOf(
        "work_worship" to "Work and Worship",
        "possession" to "Possession",
        "sustenance" to "Sustenance",
        "death" to "Afterlife",
        "law_order" to "Law and Order",
        "pleasure" to "Sin",
        "winter" to "Winter",
        "story" to "Story decisions",
        "other" to "Other",
    )

    /** Groups whose outcomes are story spoilers and stay covered until tapped. Doctrine effects are shown openly. */
    val SPOILER_GROUPS = setOf("story")

    @Volatile private var cached: List<Choice>? = null

    fun all(context: Context): List<Choice> = cached ?: runCatching {
        parse(context.assets.open(PATH).bufferedReader().use { it.readText() })
    }.getOrDefault(emptyList()).also { cached = it }

    fun parse(json: String): List<Choice> {
        val root = JSONObject(json).optJSONArray("choices") ?: return emptyList()
        return (0 until root.length()).mapNotNull { i ->
            val o = root.optJSONObject(i) ?: return@mapNotNull null
            val options = o.optJSONArray("options") ?: return@mapNotNull null
            Choice(
                id = o.optString("id").ifBlank { return@mapNotNull null },
                quest = o.optString("quest"),
                prompt = o.optString("prompt"),
                options = (0 until options.length()).mapNotNull { j ->
                    val p = options.optJSONObject(j) ?: return@mapNotNull null
                    Choice.Option(p.optString("id"), p.optString("label"), p.optString("outcome"), if (p.has("good")) p.optBoolean("good") else null)
                },
                affects = o.optJSONArray("affects")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty().ifEmpty { listOf("other") },
            )
        }
    }
}
