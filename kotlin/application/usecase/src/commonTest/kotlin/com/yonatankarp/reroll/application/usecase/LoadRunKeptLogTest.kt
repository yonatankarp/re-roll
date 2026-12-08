package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.LOCKED
import com.yonatankarp.reroll.application.fixtures.aSceneScreen
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.choice
import com.yonatankarp.reroll.application.fixtures.flag
import com.yonatankarp.reroll.application.fixtures.refusal
import com.yonatankarp.reroll.application.fixtures.screen
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.story.state.StoryEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// A run is taken up from what its save says happened, never played again from its seed: so a save whose log says
// the key to the lamp room was found, where the run that was played came to the locked door's dead end, offers the
// door. Its seed must still be the one its log was played from.
class LoadRunKeptLogTest {
    private val keeping = Keeping()
    private val loadRun = LoadRunService(keeping.shelf, keeping.chest)
    private val kept = SaveName(LIGHTHOUSE, "kept")

    // The lighthouse from bot-2, up the stairs and the lamp missed: its last entry tells of the key found in place of
    // the dead end.
    private fun keptWithTheKey(): Save<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged> {
        val save = keeping.saveOf(keeping.aRunOf(LIGHTHOUSE, "bot-2").answering("0", "1"))
        val last = save.log.last()
        val found = Happened.OfStory(StoryEvent.FlagSet(flag("key"), true))
        val withTheKey = save.log.dropLast(1) + LogEntry(last.input, last.events.dropLast(1) + found)
        return Save(save.header, withTheKey).also { keeping.keep(kept, it) }
    }

    @Test
    fun `a save whose log says the key was found offers the locked door`() {
        // Given
        keptWithTheKey()
        val expected = aSceneScreen("lamp-room", LOCKED, emptyList(), choice("0", "Unlock the door"))

        // When
        val actual = loadRun(kept).session.screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run loaded is saved again with the log it was loaded with`() {
        // Given
        val expected = keptWithTheKey().log

        // When
        val actual = keeping.saveOf(loadRun(kept).session).log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save naming another seed than its log was played from is refused as of another seed`() {
        // Given
        val save = keeping.saveOf(keeping.aRunOf(LIGHTHOUSE, "bot-2").answering("0"))
        keeping.keep(kept, Save(save.header.copy(seed = Seed("other")), save.log))
        val expected = listOf(Loaded.Finding.Unresumable(Resumption.Finding.AnotherSeed))

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }

    // Taken up from what its log says happened, a run whose answer names an option its seed never offered loads; only
    // playing it again finds the option.
    @Test
    fun `a save answered with an option never offered loads and is refused when played again naming the option`() {
        // Given
        val save = keeping.saveOf(keeping.aRunOf(LIGHTHOUSE, "bot-2").answering("0"))
        val answer = save.log.last()
        val seven = Option.Id("7")
        val unoffered = when (val input = answer.input) {
            is Input.Answer -> LogEntry(Input.Answer(input.decision, seven), answer.events)
            is Input.Start -> answer
        }
        keeping.keep(kept, Save(save.header, save.log.dropLast(1) + unoffered))
        val expected = Step.Refused.NotOffered(seven)

        // When
        val actual = ReplayRunService(loadRun(kept).session).refusal

        // Then
        assertEquals(expected, actual)
    }

    // A run whose start entered no scene was offered nothing, so its answer was not asked.
    @Test
    fun `a save whose start entered no scene is refused as answering what was not asked`() {
        // Given
        val save = keeping.saveOf(keeping.aRunOf(LIGHTHOUSE, "bot-2").answering("0"))
        val start = save.log.first()
        val entered = start.events.filterNot { it is Happened.OfStory && it.event is StoryEvent.SceneEntered }
        keeping.keep(kept, Save(save.header, listOf(LogEntry(start.input, entered)) + save.log.drop(1)))
        val expected = listOf(Loaded.Finding.Unresumable(Resumption.Finding.AnsweredUnasked))

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }
}
