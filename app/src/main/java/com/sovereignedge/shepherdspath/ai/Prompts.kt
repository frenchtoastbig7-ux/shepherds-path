package com.sovereignedge.shepherdspath.ai

import com.sovereignedge.shepherdspath.data.Draft
import com.sovereignedge.shepherdspath.data.Entry
import com.sovereignedge.shepherdspath.data.Kind
import org.json.JSONArray

/** The fixed sections of the Reference tab. */
val REFERENCE_CATEGORIES = listOf("Tips", "Followers", "Traits", "Necklaces", "Food", "Farming", "Fishing", "Knucklebones", "Combat", "Crusade tips", "Co-op", "Woolhaven")

object Prompts {
    const val GAME = "Cult of the Lamb"

    /** [playthrough] is the player's own setup and progress (see [playthroughBrief]); only the Ask tab passes it. */
    fun system(webSearch: Boolean, spoilerFree: Boolean, playthrough: String? = null): String = buildString {
        append("You write for Shepherd's Path, an unofficial fan-made companion app for $GAME (Massive Monster / Devolver Digital, 2022) with its free updates ")
        append("(Relics of the Old Faith, Sins of the Flesh, Unholy Alliance) and the Woolhaven expansion, as on the current patch. The reader is a player with the game in front of them and this text on their phone.\n\n")
        append("Updates changed many systems and guides often disagree, so treat numbers, costs and card effects with care. ")
        if (webSearch) {
            append("Search the web before you state facts about quests, locations, items or numbers, and prefer what several sources agree on. ")
        } else {
            append("Web search is switched off, so you are working from memory alone: say plainly which parts you are unsure of. ")
        }
        append("Never fill a gap with an invented name, location, reward or step. A short accurate answer that says what could not be confirmed is worth more than a complete-looking one that sends the player to the wrong place.\n\n")
        append("Write in your own words; do not copy passages from guides or wikis. Keep it practical and compact for a phone screen: short paragraphs, numbered steps for sequences, bullets for options.")
        if (spoilerFree) append("\n\nThe reader has spoiler-free mode on. Do not reveal plot twists, character deaths or endings in titles or summaries, and in longer text describe only what is needed to complete the task at hand.")
        if (playthrough != null) {
            append("\n\nThis is the player's current playthrough. Fit your advice to how they want to play and the kind of cult they run, ")
            append("start from where they are now rather than from the beginning, and do not reveal story beyond the last story step they have completed.\n")
            append(playthrough)
        }
    }

    /**
     * A self-contained message for an assistant outside the app (the "AI" button): it knows nothing about this app,
     * so the game, the player's playthrough and the page they were on are all spelled out before the question.
     */
    fun handOff(question: String, playthrough: String?, entry: Entry?, spoilerFree: Boolean): String = buildString {
        append("I'm playing $GAME and want your help. Please check current guides rather than relying on memory where details matter, ")
        append("and tell me when you couldn't confirm something.")
        if (spoilerFree) append(" Don't spoil the story beyond the last main quest I've completed.")
        if (playthrough != null) append("\n\nMy playthrough:\n").append(playthrough.trimEnd())
        if (entry != null) {
            append("\n\nI'm looking at: ").append(entry.title).append(" (").append(entry.kind.label)
            if (entry.region.isNotBlank()) append(", ").append(entry.region)
            append(").")
            if (entry.summary.isNotBlank()) append(' ').append(entry.summary)
        }
        append("\n\n").append(question)
    }

    /** The playthrough as Claude sees it: the player's own words plus progress worked out from what they have ticked off. */
    fun playthroughBrief(playthrough: com.sovereignedge.shepherdspath.data.Playthrough, missions: List<Entry>, collectibles: List<Entry>): String = buildString {
        append("- Name: ").append(playthrough.name).append('\n')
        if (playthrough.style.isNotBlank()) append("- How they want to play: ").append(playthrough.style).append('\n')
        if (playthrough.build.isNotBlank()) append("- Character build they intend: ").append(playthrough.build).append('\n')
        if (playthrough.notes.isNotBlank()) append("- Where they say they are: ").append(playthrough.notes).append('\n')
        if (missions.isNotEmpty()) {
            append("- Main quests completed: ").append(missions.count { it.done }).append(" of ").append(missions.size).append(" listed in the app\n")
            missions.filter { it.done }.maxByOrNull { it.doneAt }?.let { append("- Last main quest completed: ").append(it.title).append(" (").append(it.category).append(")\n") }
            missions.firstOrNull { !it.done }?.let { append("- Next main quest not yet done: ").append(it.title).append(" (").append(it.category).append(")\n") }
        }
        if (collectibles.isNotEmpty()) append("- Side quests done: ").append(collectibles.count { it.done }).append(" of ").append(collectibles.size).append(" listed in the app\n")
    }

    /**
     * Asks for a list as JSON. [region] narrows it to one region of the map, [category] to one section of the
     * Reference tab; [existing] are titles already saved, so a second run only tops the list up.
     */
    fun list(kind: Kind, region: String?, category: String?, existing: List<String>): String = buildString {
        val where = if (region != null) "in the $region region of $GAME" else "in $GAME"
        when (kind) {
            Kind.MISSION -> append(
                "List the main quests of $GAME in the order a player meets them: base game, then Hearts of Stone, then Blood and Wine. " +
                    "Use the land as the category (Opening, Darkwood, Anura, Anchordeep, Silk Cradle, Finale, Post-game, Woolhaven), the step's name (a bishop, a land, a story event) as the title, and one sentence on what it asks of the player as the summary. " +
                    "Give the whole story, not one region: the app uses the order to track how far the player is.",
            )
            Kind.REFERENCE -> append(
                "List the ${category ?: "notable things"} of $GAME that a player would look up. Use \"${category ?: "General"}\" as the category for every row, " +
                    "the in-game name as the title, and one line of the facts that matter most as the summary.",
            )
            else -> append(
                "List the ${kind.label} $where (${kind.blurb.lowercase()}) that a player would go looking for. " +
                    "Use the land (or for tarot the release that added it, for doctrines the doctrine, for follower forms how they are obtained) as the category, a name that tells the entry apart from others of its type as the title, and where it is as the summary. " +
                    "For a sub-category with dozens of entries, give one row for the type with its total, plus individual rows only where a location is confirmed.",
            )
        }
        if (kind != Kind.REFERENCE) {
            append("\n\nThe map's regions are: ${com.sovereignedge.shepherdspath.data.Regions.names.joinToString(", ")}. ")
            append(
                if (region != null && kind != Kind.MISSION) "Every row belongs to $region, so give \"$region\" as its region."
                else "Give each row the region it takes place or starts in, spelled exactly as above, or an empty string if it isn't tied to one.",
            )
        }
        if (existing.isNotEmpty()) {
            append("\n\nThese are already in the app, so leave them out and list only what is missing:\n")
            existing.take(400).forEach { append("- ").append(it).append('\n') }
        }
        append(
            "\n\nReply with a JSON array and nothing after it, inside a ```json fence. Each element is an object with exactly the string keys " +
                "\"region\", \"category\", \"title\" and \"summary\". Leave out anything you could not confirm rather than guessing; an empty array is a valid answer.",
        )
    }

    fun body(entry: Entry): String = (if (entry.region.isNotBlank()) "\"${entry.title}\" (${entry.category}, ${entry.region})" else "\"${entry.title}\" (${entry.category})").let { what ->
        when (entry.kind) {
            Kind.MISSION ->
                "Write the walkthrough for the main quest $what in $GAME. Cover how to start it, the objectives in order as numbered steps, " +
                    "the choices and what each leads to, the parts players get stuck on, what it unlocks, and anything that can be missed for good."
            Kind.REFERENCE ->
                "Write the reference page for $what in $GAME: what it is, the facts and numbers a player needs, " +
                    "how to get or reach it, and how it is best used."
            else ->
                "Write the guide page for $what, one of the ${entry.kind.label} in $GAME: exactly where it is with nearby landmarks, the suggested level, " +
                    "anything that has to be done first, how to do it step by step (for a monster, its weaknesses: oil, sign, bomb), any choices, and what it gives."
        }
    } + (if (entry.summary.isNotBlank()) "\n\nThe app's one-line note for it reads: ${entry.summary}" else "") +
        "\n\nUse Markdown. If you searched, finish with a \"Sources\" heading listing the pages you relied on as links."
}

/**
 * Pulls the rows out of a list reply. The model is asked for a fenced JSON array, but replies that used web search
 * carry prose and bracketed citations around it, so this looks for the fence first and otherwise for the outermost
 * array of objects. Rows without a title are dropped.
 */
fun parseDrafts(reply: String, fallbackCategory: String): List<Draft> {
    val fenced = Regex("```(?:json)?\\s*(\\[.*])\\s*```", RegexOption.DOT_MATCHES_ALL).findAll(reply).lastOrNull()?.groupValues?.get(1)
    val raw = fenced ?: run {
        val start = Regex("\\[\\s*(\\{|])").find(reply)?.range?.first ?: return emptyList()
        val end = reply.lastIndexOf(']')
        if (end <= start) return emptyList()
        reply.substring(start, end + 1)
    }
    val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
    return (0 until array.length()).mapNotNull { index ->
        val row = array.optJSONObject(index) ?: return@mapNotNull null
        val title = row.optString("title").trim()
        if (title.isEmpty()) return@mapNotNull null
        Draft(
            category = row.optString("category").trim().ifEmpty { fallbackCategory },
            title = title,
            summary = row.optString("summary").trim(),
            region = row.optString("region").trim(),
        )
    }
}
