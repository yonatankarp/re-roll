package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.finding.Reference
import com.yonatankarp.reroll.story.finding.ReferenceOrigin
import com.yonatankarp.reroll.story.finding.UnknownReference
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.clock
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.fixtures.hallWith
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.slug
import kotlin.test.Test
import kotlin.test.assertEquals

class FactionTest {
    // Read through the adventure, which is the only reader a faction's clocks have: the clock the caller swaps in
    // afterwards would make "dread" unknown and "tide" a duplicate.
    @Test
    fun `keeps its clocks when the callers list changes`() {
        // Given
        val clocks = mutableListOf(clock("dread"), clock("tide"))
        val house = Faction(Faction.Id(slug("house")), clocks, name = "A side", goal = "To have its way.")
        val expected =
            listOf(UnknownReference(Reference.Clock(clockId("dusk")), ReferenceOrigin.InScene(sceneId("hall"))))

        // When
        clocks[0] = clock("tide")
        clocks += clock("dusk")
        val actual =
            findings(adventure(scenes = hallWith(choice(advance("dread"), advance("dusk"))), factions = listOf(house)))

        // Then
        assertEquals(expected, actual)
    }
}
