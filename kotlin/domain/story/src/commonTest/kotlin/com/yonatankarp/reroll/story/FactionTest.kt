package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals

class FactionTest {
    // Read through the adventure, which is the only reader a faction's clocks have: the clock the caller swaps in
    // afterwards would make "dread" unknown and "tide" a duplicate.
    @Test
    fun keepsItsClocksWhenTheCallersListChanges() {
        val clocks = mutableListOf(clock("dread"), clock("tide"))
        val house = Faction(FactionId(slug("house")), clocks)
        clocks[0] = clock("tide")
        clocks += clock("dusk")
        assertEquals(
            listOf(UnknownReference(Reference.Clock(clockId("dusk")), ReferenceOrigin.InScene(sceneId("hall")))),
            findings(adventure(scenes = hallWith(choice(advance("dread"), advance("dusk"))), factions = listOf(house))),
        )
    }
}
