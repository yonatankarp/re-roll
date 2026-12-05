package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.secretId
import kotlin.test.Test
import kotlin.test.assertEquals

class NpcTest {
    @Test
    fun keepsWhatItKnowsWhenTheCallersListChanges() {
        val knows = mutableListOf(secretId("letter"), secretId("knock"))
        val npc = Npc(npcId("hale"), 0, knows)
        knows.clear()
        knows += secretId("well")
        assertEquals(listOf(secretId("letter"), secretId("knock")), npc.knows)
    }
}
