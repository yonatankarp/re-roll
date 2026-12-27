package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.CountingChronicle
import com.yonatankarp.reroll.application.fixtures.Wanderer
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.theAmbush
import com.yonatankarp.reroll.application.fixtures.theAmbushOf
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

// What a session works out from its whole log, or by trying its choices, read a second time: the goblin ambush through
// a chronicle that counts what it is asked, in its fight from the seed 1 and spending luck from bot-4; on its road from
// the seed 1 under a d6 system that counts the scenes it enters; and under rules that break past its first scene.
class SessionReadAgainTest {
    private val chronicle = CountingChronicle()
    private val ambush = theAmbush(view = chronicle)

    @Test
    fun `the story read again after spending luck is the same and asks the chronicle for no line anew`() {
        // Given
        val spent = ambush.start(Seed("bot-4"), emptyMap()).answering("0", "takeTime", "spendLuck")
        val expected = spent.story to chronicle.asked

        // When
        val actual = spent.story to chronicle.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rolls read again after spending luck are the same and ask the chronicle for no roll anew`() {
        // Given
        val spent = ambush.start(Seed("bot-4"), emptyMap()).answering("0", "takeTime", "spendLuck")
        val expected = spent.rolls to chronicle.asked

        // When
        val actual = spent.rolls to chronicle.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tally read again is the same and asks the chronicle for no tally anew`() {
        // Given
        val fight = ambush.start(Seed("1"), emptyMap()).answering("0")
        val expected = fight.tally to chronicle.asked

        // When
        val actual = fight.tally to chronicle.asked

        // Then
        assertEquals(expected, actual)
    }

    // Turning back is tried as far as the village, so each time it is tried the system enters a scene.
    @Test
    fun `the roads choices that end it early read again are the same and are not tried anew`() {
        // Given
        val wanderer = Wanderer()
        val road = theAmbushOf(wanderer).start(Seed("1"), emptyMap())
        val expected = road.endsEarly to wanderer.entered

        // When
        val actual = road.endsEarly to wanderer.entered

        // Then
        assertEquals(expected, actual)
    }

    // Turning back passes into the village, where the rules break, and checking the treeline rolls before it gets there.
    @Test
    fun `rules that break past the road leave nothing on it ending early and do not fail`() {
        // Given
        val road = theAmbushOf(Wanderer(breaksAt = 2)).start(Seed("1"), emptyMap())
        val expected = emptySet<Option.Id>()

        // When
        val actual = road.endsEarly

        // Then
        assertEquals(expected, actual)
    }
}
