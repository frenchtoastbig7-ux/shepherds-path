package com.sovereignedge.shepherdspath

import com.sovereignedge.shepherdspath.data.BuildAdvice
import com.sovereignedge.shepherdspath.data.Companion
import com.sovereignedge.shepherdspath.data.Entry
import com.sovereignedge.shepherdspath.data.Kind
import com.sovereignedge.shepherdspath.data.Setup
import com.sovereignedge.shepherdspath.data.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionTest {
    private var id = 0L
    private fun entry(kind: Kind, title: String, region: String, category: String = "c", doneAt: Long = 0, locksAfter: String = "") =
        Entry(++id, kind, region, category, title, "", "", id.toInt(), doneAt, locksAfter = locksAfter, missable = if (locksAfter.isEmpty()) "" else "Gone")

    @Test
    fun followsTheStoryAndSuggestsWhatIsNearby() {
        val placed = listOf(
            entry(Kind.MISSION, "One", "Cult", "Prologue", doneAt = 10),
            entry(Kind.MISSION, "Two", "Darkwood", "Act I"),
            entry(Kind.MISSION, "Three", "Darkwood", "Act I"),
            entry(Kind.TAROT, "Noonwraith", "Darkwood"),
            entry(Kind.TAROT, "Found already", "Darkwood", doneAt = 5),
            entry(Kind.RELIC, "Card", "Darkwood"),
            entry(Kind.FLEECE, "Elsewhere", "Anura"),
            entry(Kind.WEAPON, "Chest", "Darkwood"),
        )
        val standing = Companion.standing(placed, Setup(nearby = 2))
        assertEquals("Two", standing.next?.title)
        assertEquals("One", standing.last?.title)
        assertEquals("Act I", standing.chapter)
        assertEquals(0 to 2, standing.chapterDone to standing.chapterTotal)
        assertEquals("Darkwood", standing.region)
        // Only goals are suggested: with contracts off, the noonwraith is skipped.
        assertEquals(listOf("Card", "Chest"), Companion.standing(placed, Setup(goals = setOf("RELIC", "WEAPON"))).nearby.map { it.title }.sorted())
        // Two suggestions, mixed kinds, nothing done and nothing from another region.
        assertEquals(listOf("Noonwraith", "Card"), standing.nearby.map { it.title })
        assertEquals(listOf("Noonwraith", "Card", "Chest"), Companion.standing(placed, Setup(nearby = 8)).nearby.map { it.title })
    }

    @Test
    fun warnsAboutWhatTheNextQuestsLockOut() {
        val placed = listOf(
            entry(Kind.MISSION, "A", "Darkwood", doneAt = 1),
            entry(Kind.MISSION, "B", "Darkwood"),
            entry(Kind.MISSION, "C", "Darkwood"),
            entry(Kind.MISSION, "D", "Darkwood", "Act II"),
            entry(Kind.MISSION, "E", "Darkwood", "Act II"),
            entry(Kind.MISSION, "F", "Darkwood", "c"),
            entry(Kind.SIDE, "Locks at C", "Darkwood", locksAfter = "C"),
            entry(Kind.SIDE, "Locks at B", "Darkwood", locksAfter = "b"),
            entry(Kind.SIDE, "Locks at E (too far)", "Darkwood", locksAfter = "E"),
            entry(Kind.SIDE, "Locks at F (same act)", "Darkwood", locksAfter = "F"),
            entry(Kind.SIDE, "Locked at A, already past", "Darkwood", locksAfter = "A"),
            entry(Kind.RELIC, "Not a goal", "Darkwood", locksAfter = "B"),
        )
        val warnings = Companion.standing(placed, Setup(goals = setOf("SIDE"))).warnings
        assertEquals(listOf("Locks at B" to "B", "Locks at C" to "C", "Locks at F (same act)" to "F"), warnings.map { it.first.title to it.second.title })
    }

    @Test
    fun expansionsLeftOutAreNotPartOfTheStory() {
        val placed = listOf(
            entry(Kind.MISSION, "Base", "Darkwood", "Finale", doneAt = 1),
            entry(Kind.MISSION, "Into the snow", "Woolhaven", Setup.WOOLHAVEN),
        )
        assertEquals("Into the snow", Companion.standing(placed, Setup()).next?.title)
        val baseOnly = Companion.standing(placed, Setup(woolhaven = false))
        assertNull(baseOnly.next)
        assertEquals(1 to 1, baseOnly.storyDone to baseOnly.storyTotal)
    }

    @Test
    fun stylesSetDefaultsAndSetupSurvivesSaving() {
        assertEquals(setOf("MISSION", "SIDE"), Style.goalsFor(listOf("story")))
        assertEquals(8, Style.nearbyFor(listOf("story", "complete")))
        assertTrue("TAROT" in Style.goalsFor(listOf("story", "crusader")))
        val setup = Setup(
            styles = listOf("story", "crusader"), goals = setOf("TAROT"), build = "ruthless", difficulty = "hard", mode = "coop",
            woolhaven = true, nearby = 2, hideAhead = true, stepByStep = false,
        )
        assertEquals(setup, Setup.parse(setup.toJson()))
        assertEquals("Story first + Crusader", setup.styleLine())
        assertEquals("Ruthless cult  ·  Hard  ·  co-op  ·  with Woolhaven", setup.buildLine())
        assertEquals(Setup(), Setup.parse(""))
    }

    @Test
    fun buildAdviceShowsOnlyWhatThePlayerChose() {
        val page = """{"benevolent":"In step 3, feed them first.","ruthless":"Sacrifice the elder.","devout":"Pray at dawn."}"""
        val tips = BuildAdvice.forSetup(page, Setup(build = "benevolent"))
        assertEquals(listOf("Benevolent cult"), tips.map { it.label })
        assertEquals(3, tips[0].step)
        assertEquals(listOf("Benevolent cult", "Ruthless cult", "Devout cult"), BuildAdvice.forSetup(page, Setup(build = "balanced")).map { it.label })
        assertTrue(BuildAdvice.forSetup(page, Setup()).isEmpty())
        assertTrue(BuildAdvice.forSetup("", Setup(build = "ruthless")).isEmpty())
    }
}
