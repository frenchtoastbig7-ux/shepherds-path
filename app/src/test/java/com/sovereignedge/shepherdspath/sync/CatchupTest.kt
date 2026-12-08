package com.sovereignedge.shepherdspath.sync

import com.sovereignedge.shepherdspath.data.Entry
import com.sovereignedge.shepherdspath.data.Kind
import com.sovereignedge.shepherdspath.data.Source
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatchupTest {
    private fun entry(id: Long, kind: Kind, category: String, title: String, done: Boolean = false) =
        Entry(id, kind, "", category, title, "", "", id.toInt(), if (done) 1L else 0L, Source.PACK, "", "")

    private val placed = listOf(
        entry(1, Kind.MISSION, "Opening", "The sacrifice", done = true),
        entry(2, Kind.MISSION, "Darkwood", "First"),
        entry(3, Kind.MISSION, "Darkwood", "Second"),
        entry(5, Kind.MISSION, "Anura", "Third"),
        entry(7, Kind.MISSION, "Woolhaven", "Into the snow"),
        entry(8, Kind.MISSION, "Woolhaven", "The flock of Woolhaven"),
        entry(6, Kind.TAROT, "Base", "Hideout one"),
    )
    private val rules = AchievementRule.parse(
        """[
          {"name": "End of One", "requirement": "Finish act 1.", "proves": {"mission": "Second"}},
          {"name": "Stone Cold", "requirement": "Finish Hearts of Stone.", "proves": {"mission": "The flock of Woolhaven"}},
          {"name": "It's a Start!", "requirement": "Finish the first mission.", "proves": {"mission": "First"}},
          {"name": "Clean Out", "requirement": "Rob a hideout.", "proves": {"entries": [{"kind": "TAROT", "title": "Hideout one"}, {"kind": "TAROT", "title": "Not in the guide"}]}},
          {"name": "Sharpshooter", "requirement": "Land 100 headshots.", "proves": null}
        ]""",
    )

    @Test fun anExpansionAchievementTicksOnlyItsOwnStoryline() {
        assertEquals(listOf("Into the snow", "The flock of Woolhaven"), Catchup.plan(listOf("Stone Cold"), rules, placed).map { it.entry.title })
    }

    @Test fun steamProfilesAndStatsAreRead() {
        assertEquals("https://steamcommunity.com/id/lamb_r", SteamSync.profileUrl("https://steamcommunity.com/id/lamb_r/"))
        assertEquals("https://steamcommunity.com/profiles/76561197960287930", SteamSync.profileUrl("76561197960287930"))
        assertEquals("https://steamcommunity.com/profiles/76561197960287930", SteamSync.profileUrl("steamcommunity.com/profiles/76561197960287930/stats"))
        assertEquals("https://steamcommunity.com/id/wolf", SteamSync.profileUrl(" wolf "))
        assertNull(SteamSync.profileUrl("not a profile!"))
        assertNull(SteamSync.profileUrl("https://example.com/id/x"))
    }

    @Test fun aMissionAchievementTicksTheStoryUpToItButNotWhatIsDone() {
        val plan = Catchup.plan(listOf("End of One", "It's a Start!"), rules, placed)
        assertEquals(listOf("First", "Second"), plan.map { it.entry.title })
        assertTrue(plan.all { it.because == "End of One" })
    }

    @Test fun namesMatchWhateverThePunctuation() {
        assertEquals(listOf("First"), Catchup.plan(listOf("IT’S A START"), rules, placed).map { it.entry.title })
    }

    @Test fun anotherSpellingOfTheNameCounts() {
        val censored = AchievementRule.parse("""[{"name": "T**s Up", "also": ["Tits Up"], "requirement": "", "proves": {"mission": "First"}}]""")
        assertEquals(listOf("First"), Catchup.plan(listOf("Tits Up"), censored, placed).map { it.entry.title })
        assertEquals(listOf("First"), Catchup.plan(listOf("T**s Up"), censored, placed).map { it.entry.title })
    }

    @Test fun entryAchievementsTickOnlyEntriesTheGuideHas() {
        assertEquals(listOf("Hideout one"), Catchup.plan(listOf("Clean Out", "Sharpshooter"), rules, placed).map { it.entry.title })
    }

    @Test fun nothingUnlockedPlansNothing() {
        assertTrue(Catchup.plan(emptyList(), rules, placed).isEmpty())
        assertTrue(Catchup.plan(listOf("Some other game's achievement"), rules, placed).isEmpty())
    }

    @Test fun xboxAnswersAreRead() {
        val xsts = JSONObject("""{"Token": "tok", "DisplayClaims": {"xui": [{"uhs": "hash", "xid": "123", "gtg": "Player"}]}}""")
        val session = XboxLive.session(xsts)!!
        assertEquals("XBL3.0 x=hash;tok", session.header)
        assertEquals("123", session.xuid)
        assertNull(XboxLive.session(JSONObject("""{"Token": "tok"}""")))

        val history = JSONObject("""{"titles": [{"titleId": "1", "name": "Another Game"}, {"titleId": "42", "name": "Cult of the Lamb – Complete Edition"}]}""")
        assertEquals("42", XboxLive.titleId(history, "Cult of the Lamb"))
        assertNull(XboxLive.titleId(history, "Not Played"))

        val page = JSONObject("""{"achievements": [{"name": "A", "progressState": "Achieved"}, {"name": "B", "progressState": "NotStarted"}], "pagingInfo": {"continuationToken": null}}""")
        assertEquals(listOf("A"), XboxLive.unlockedNames(page))
    }

    @Test fun signInRefusalsAreExplained() {
        assertTrue(XboxLive.describe("Xbox sign-in", 401, """{"XErr": 2148916233}""").contains("no Xbox profile"))
        assertTrue(XboxLive.describe("Xbox sign-in", 401, """{"XErr": 2148916238}""").contains("child account"))
    }
}
