package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.goblinAmbush
import com.yonatankarp.reroll.run.fixtures.hauntedHouse
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.taken
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.story.state.StoryEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// Saves whose start lost the event of entering the first scene: the run they fold to stands in no scene, where
// nothing is offered, so no answer after the start was asked, and a start alone has not settled.
class ResumeNoSceneTest {
    private val house = Game(D6System, hauntedHouse)
    private val goblins = Game(D6System, goblinAmbush)

    // The log, its start without the scene it entered.
    private fun List<LogEntry<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>>.enteringNoScene() =
        listOf(LogEntry(first().input, first().events.filterNot { it is Happened.OfStory && it.event is StoryEvent.SceneEntered })) +
            drop(1)

    @Test
    fun `a goblin ambush whose start entered no scene is refused as answering what was not asked`() {
        // Given
        val log = goblins.logOf("ambush", "0", "takeTime").enteringNoScene()
        val expected = Resumption.Refused(listOf(Resumption.Finding.AnsweredUnasked))

        // When
        val actual = goblins.resume(aSaveOf(log, seed = Seed("ambush")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a haunted house whose start entered no scene is refused as answering what was not asked`() {
        // Given
        val log = house.logOf("hallway", "0", "0", "0").enteringNoScene()
        val expected = Resumption.Refused(listOf(Resumption.Finding.AnsweredUnasked))

        // When
        val actual = house.resume(aSaveOf(log))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save holding only a start that entered no scene is refused as unsettled`() {
        // Given
        val log = house.logOf("hallway").enteringNoScene()
        val expected = Resumption.Refused(listOf(Resumption.Finding.Unsettled))

        // When
        val actual = house.resume(aSaveOf(log))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose start entered its scene is taken up where it stood`() {
        // Given
        val log = house.logOf("hallway", "0", "0", "0")
        val expected = house.fold(log)

        // When
        val actual = house.resume(aSaveOf(log)).taken

        // Then
        assertEquals(expected, actual)
    }
}
