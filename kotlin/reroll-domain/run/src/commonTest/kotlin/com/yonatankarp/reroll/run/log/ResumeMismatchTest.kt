package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.D6
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.taken
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

private val ANSWERED_UNASKED = Resumption.Refused(listOf(Resumption.Finding.AnsweredUnasked))

// Saves whose parts disagree with each other: a header naming another seed than the one the log was played from,
// and answers that name another decision than the one the run waited on, as a log spliced or cut in the middle of a
// piece of work has them.
class ResumeMismatchTest {
    private val house = Game(D6System, hauntedHouse)
    private val goblins = Game(D6System, goblinAmbush)

    // The log, its entry at [place] answering the decision [decision] in place of the one it answered.
    private fun List<LogEntry<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>>.answering(place: Int, decision: String) =
        mapIndexed { index, entry ->
            when (val input = entry.input) {
                is Input.Answer -> if (index == place) LogEntry(Input.Answer(decision, input.option), entry.events) else entry
                is Input.Start -> entry
            }
        }

    @Test
    fun `a save naming another seed than its log was played from is refused as of another seed`() {
        // Given
        val save = aSaveOf(house.logOf("hallway", "0"), seed = Seed("cellar"))
        val expected = Resumption.Refused(listOf(Resumption.Finding.AnotherSeed))

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save under another rule system naming another seed is refused for both in that order`() {
        // Given
        val another = PluginId.of("tarot")
        val save = aSaveOf(house.logOf("hallway", "0"), system = another, seed = Seed("cellar"))
        val expected = Resumption.Refused(
            listOf(Resumption.Finding.AnotherSystem(another, D6), Resumption.Finding.AnotherSeed),
        )

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save with no run start naming another seed is refused only as having no run start`() {
        // Given
        val save = aSaveOf(house.logOf("hallway", "0", "0").drop(1), seed = Seed("cellar"))
        val expected = Resumption.Refused(listOf(Resumption.Finding.NoRunStart))

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    // The house from hallway, its second answer lost: the third answers the cellar door, where the run stood at the
    // footsteps above.
    @Test
    fun `a save whose log lost an answer in the middle is refused as answering what was not asked`() {
        // Given
        val log = house.logOf("hallway", "0", "0", "0")
        val save = aSaveOf(log.take(2) + log.drop(3))
        val expected = ANSWERED_UNASKED

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose first answer names another scenes decision is refused as answering what was not asked`() {
        // Given
        val save = aSaveOf(house.logOf("hallway", "0", "0", "0").answering(1, "scene:cellar-door"))
        val expected = ANSWERED_UNASKED

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose last answer names another scenes decision is refused as answering what was not asked`() {
        // Given
        val save = aSaveOf(house.logOf("hallway", "0", "0", "0").answering(3, "scene:hallway"))
        val expected = ANSWERED_UNASKED

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    // The goblins from ambush: the cost the first goblin asks, answered as if the road still waited.
    @Test
    fun `a save answering the scene where the rule system asked for a cost is refused as answering what was not asked`() {
        // Given
        val log = goblins.logOf("ambush", "0", "takeTime", "spendLuck", "0")
        val save = aSaveOf(log.answering(2, "scene:road"), seed = Seed("ambush"))
        val expected = ANSWERED_UNASKED

        // When
        val actual = goblins.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    // The house played to its end, then answered again as if the hallway still waited.
    @Test
    fun `a save answering after its adventure ended is refused as answering what was not asked`() {
        // Given
        val log = house.logOf("hallway", "0", "0", "0")
        val save = aSaveOf(log + LogEntry(Input.Answer("scene:hallway", Option.Id("0")), emptyList()))
        val expected = ANSWERED_UNASKED

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save each of whose answers names the decision waiting is taken up`() {
        // Given
        val log = goblins.logOf("ambush", "0", "takeTime", "spendLuck", "0")
        val expected = goblins.fold(log)

        // When
        val actual = goblins.resume(aSaveOf(log, seed = Seed("ambush"))).taken

        // Then
        assertEquals(expected, actual)
    }
}
