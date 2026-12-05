package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals

class EffectsTest {
    // Every list of effects in the TypeScript schemas is min(1): a choice's, a threshold's, a variant option's and
    // an encounter outcome's ("… []" and "no effects" rows of oracle-story.ts, all refused).
    @Test
    fun needsAnEffect() {
        assertEquals("Something has to happen: no effects given", refusal { Effects(emptyList()) })
    }

    @Test
    fun keepsItsEffectsInOrderWhenTheCallersListChanges() {
        val first = goto("hall")
        val second = reveal("letter")
        val given = mutableListOf(first, second)
        val effects = Effects(given)
        given.reverse()
        given.clear()
        assertEquals(listOf<StoryEffect>(first, second), effects.all)
    }
}
