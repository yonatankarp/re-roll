package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.StoryEffect
import kotlin.test.Test
import kotlin.test.assertEquals

class StoryFrameTest {
    // effectsFrame in engine/story/runtime.ts ("goto goes last" rows of oracle-story7.ts; tests/engine.test.ts
    // "applies a goto only after the choice's other effects, and the last one wins").
    @Test
    fun `a goto waits for everything else and only the last one lands`() {
        // Given
        val a = setFlag("a")
        val b = setFlag("b")
        val rows = mapOf(
            "none" to (listOf(a, b) to listOf(a, b)),
            "only" to (listOf(goto("attic")) to listOf(goto("attic"))),
            "first" to (listOf(goto("attic"), a, b) to listOf(a, b, goto("attic"))),
            "middle" to (listOf(a, goto("attic"), b) to listOf(a, b, goto("attic"))),
            "last" to (listOf(a, b, goto("attic")) to listOf(a, b, goto("attic"))),
            "two, the later kept" to (listOf(goto("cellar"), a, goto("attic"), b) to listOf(a, b, goto("attic"))),
            "two, already last" to (listOf(a, goto("attic"), goto("cellar")) to listOf(a, goto("cellar"))),
            "three" to (listOf(goto("hall"), goto("cellar"), a, goto("attic")) to listOf(a, goto("attic"))),
            "only gotos" to (listOf(goto("attic"), goto("cellar")) to listOf(goto("cellar"))),
            "the same scene twice" to (listOf(goto("attic"), a, goto("attic")) to listOf(a, goto("attic"))),
            "back to the first" to
                (listOf(goto("cellar"), a, goto("attic"), goto("cellar")) to listOf(a, goto("cellar"))),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) -> StoryFrame.ApplyEffects(Effects(row.first)).effects.all }

        // Then
        assertEquals(expected, actual)
    }

    // With the caller's list cut short the wait would forget what a won encounter carries on with, and with a goto
    // put first it would land where the choice never led. An effect written twice waits twice.
    @Test
    fun `the wait for an encounter keeps what was still to happen when the callers list changes`() {
        // Given
        val rest = mutableListOf<StoryEffect<Nothing>>(setFlag("a"), setFlag("a"), setFlag("b"))
        val frame = StoryFrame.AfterEncounter(Encounter.Id("rats"), rest)
        val expected = listOf(setFlag("a"), setFlag("a"), setFlag("b"))

        // When
        rest.removeLast()
        rest.add(0, goto("attic"))
        val actual = frame.effects

        // Then
        assertEquals(expected, actual)
    }
}
