package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.Showcase
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.fixtures.theAmbush
import com.yonatankarp.reroll.application.fixtures.theFoeDrivenOff
import com.yonatankarp.reroll.application.fixtures.theLuckGained
import com.yonatankarp.reroll.application.fixtures.theLuckSpent
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush from bot-4 through the showcase, which plays luck spent as a blow to the hero and luck gained as
// luck's favour and a foe defeated as its going down: the hero takes time over the first goblin's cost, spends luck over the second's, and gains it back
// driving the goblins off.
class SessionCuesTest {
    private val table = theAmbush(view = Showcase)
    private val showcase = Shelf(GOBLIN_AMBUSH to Opened.Ready(table))

    private fun Session.takenUpAgain(): Session = when (val loaded = table.load(saved())) {
        is Loaded.Playing -> loaded.session
        is Loaded.Refused -> error("Refused: ${loaded.findings}")
    }

    @Test
    fun `spending luck plays the blow it is shown as and the foes driven off going down, a shared event, at its own answer`() {
        // Given
        val expected = listOf(theLuckSpent(ActorId.PLAYER, luck = 1), theFoeDrivenOff(THE_GOBLIN), theFoeDrivenOff(THE_CHIEF))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0", "takeTime", "spendLuck").cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the answer after plays only what it brought about and not the luck spent before it`() {
        // Given
        val expected = listOf(theLuckGained(ActorId.PLAYER))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0", "takeTime", "spendLuck", "0").cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up again from its save plays nothing`() {
        // Given
        val expected = emptyList<Cue>()

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0", "takeTime", "spendLuck").takenUpAgain().cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run played again plays what its last answer brought about`() {
        // Given
        val expected = listOf(theLuckSpent(ActorId.PLAYER, luck = 1), theFoeDrivenOff(THE_GOBLIN), theFoeDrivenOff(THE_CHIEF))

        // When
        val actual = ReplayRunService(aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0", "takeTime", "spendLuck")).session.cues

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_GOBLIN = ActorId("d6-base:foe/goblin")
        val THE_CHIEF = ActorId("goblin-ambush:foe/chief")
    }
}
