package com.sovereignedge.shepherdspath

import com.sovereignedge.shepherdspath.data.Choices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoicesTest {
    private val all = Choices.parse(
        """{"choices": [
          {"id": "ww1", "quest": "Work and Worship I", "prompt": "First stone", "affects": ["work_worship"],
           "options": [{"id": "a", "label": "Pick A", "outcome": "Does A"}, {"id": "b", "label": "Pick B", "outcome": "Does B"}]},
          {"id": "end", "quest": "The finale", "prompt": "Accept?", "affects": ["story"],
           "options": [{"id": "yes", "label": "Accept", "good": true}, {"id": "no", "label": "Refuse"}]},
          {"id": "misc", "quest": "Somewhere", "prompt": "Something", "affects": [],
           "options": [{"id": "x", "label": "X", "outcome": "Y"}]},
          {"id": "", "quest": "Broken", "options": []}
        ]}""",
    )

    @Test fun parsesPicksAndDefaultsTheirGroup() {
        assertEquals(listOf("ww1", "end", "misc"), all.map { it.id })
        assertEquals(listOf("other"), all.last().affects)
        assertEquals("Y", all.last().options.single().outcome)
        assertEquals(true, all[1].options[0].good)
        assertEquals(null, all[1].options[1].good)
    }

    @Test fun onlyStoryOutcomesAreSpoilers() {
        assertTrue("story" in Choices.SPOILER_GROUPS)
        assertTrue("work_worship" !in Choices.SPOILER_GROUPS)
        assertTrue(Choices.GROUPS.keys.containsAll(listOf("work_worship", "possession", "sustenance", "death", "law_order", "pleasure")))
    }
}
