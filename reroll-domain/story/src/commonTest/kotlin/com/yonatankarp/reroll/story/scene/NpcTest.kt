package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.secretId
import kotlin.test.Test
import kotlin.test.assertEquals

class NpcTest {
    @Test
    fun `keeps what it knows when the callers list changes`() {
        // Given
        val knows = mutableListOf(secretId("letter"), secretId("knock"))
        val npc = Npc(npcId("hale"), 0, knows, null, name = "Someone", pronouns = "they/them", motive = "To get by.")
        val expected = listOf(secretId("letter"), secretId("knock"))

        // When
        knows.clear()
        knows += secretId("well")
        val actual = npc.knows

        // Then
        assertEquals(expected, actual)
    }
}
