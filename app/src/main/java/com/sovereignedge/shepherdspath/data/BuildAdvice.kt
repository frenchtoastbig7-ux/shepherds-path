package com.sovereignedge.shepherdspath.data

import org.json.JSONObject

/**
 * Advice on a guide page that only applies to some builds. The pack stores it per page as a small JSON object keyed
 * by "combat", "signs" and "alchemy"; a player is shown the piece for the build they chose when setting up the
 * playthrough (all of them for a hybrid build), so two players reading the same page get different guidance.
 */
object BuildAdvice {
    /** One piece of advice as shown: which build it is for, and what to do. [step] is the objective it names, or 0. */
    data class Tip(val key: String, val label: String, val text: String, val step: Int)

    private val STEP = Regex("""\bstep (\d{1,2})\b""", RegexOption.IGNORE_CASE)
    private val KEYS = listOf("benevolent", "ruthless", "devout")

    fun parse(json: String): Map<String, String> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val o = JSONObject(json)
            o.keys().asSequence().associateWith { o.optString(it) }.filterValues { it.isNotBlank() }
        }.getOrDefault(emptyMap())
    }

    fun forSetup(json: String, setup: Setup): List<Tip> {
        val all = parse(json)
        if (all.isEmpty() || setup.build.isEmpty()) return emptyList()
        val wanted = if (setup.build == "balanced") KEYS else listOf(setup.build)
        return wanted.mapNotNull { key ->
            all[key]?.let { Tip(key, Setup.BUILDS.first { it.first == key }.second + " cult", it, stepOf(it)) }
        }
    }

    /** Whether a page has anything to say to this build; used to put such pages first among suggestions. */
    fun matches(json: String, setup: Setup): Boolean = forSetup(json, setup).isNotEmpty()

    private fun stepOf(text: String) = STEP.find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
}
