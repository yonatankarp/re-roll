package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.story.fixtures.caravan
import com.yonatankarp.reroll.story.fixtures.foe
import kotlin.test.Test
import kotlin.test.assertEquals

class AdventureContentTest {
    // The caravan names a foe wherever an adventure can, and each is listed as often as it is named: the foes of
    // each encounter as listed (the bandits', the wolves', the ambush's); then what its own effects lure, at the
    // alarm's two thresholds, in the guard's and the cargo's options, and after the bandits (won, fled) and the
    // ambush (won, lost, fled); then who the guide, the porter and the rival are, the cook being nobody the rules know;
    // then what the choices lure, scene by scene and choice by choice, a check's results in the order written and the
    // two foes of one lure in the order it calls them.
    @Test
    fun `an adventure names the rule systems content in the order it comes to it`() {
        // Given
        val caravan = caravan()
        val expected = listOf(
            "bandit", "chief", "wolf", "bandit",
            "scout", "chief", "sentry", "rat", "crow", "hound", "raven", "vulture", "fox", "scout",
            "guide", "guide", "rival",
            "cat", "mule", "jackal", "vulture", "hawk", "jackal", "hound",
        ).map(::foe)

        // When
        val actual = caravan.references

        // Then
        assertEquals(expected, actual)
    }
}
