package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.NAP
import com.yonatankarp.reroll.run.fixtures.POLISH
import com.yonatankarp.reroll.run.fixtures.PRAY
import com.yonatankarp.reroll.run.fixtures.Tally
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.inn
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.story.state.StoryEvent
import kotlin.test.Test
import kotlin.test.assertEquals

private val MARKED = Occurrence.Own(Marked)

/** What a turn recorded of the story's and the rule system's, without the run's own frames and dice. */
private fun Turn<*, *, *, *, *>.told(): List<Happened<*, *, *, *, *>> = events.filter { it !is Happened.OfRun }

/** The rests and the actions among the options of a scene's decision: none for any other. */
private fun Pending<*, *>?.apart(): Pair<Set<String>, Set<String>> = when (this) {
    is Pending.OfStory -> rests.map { it.value }.toSet() to actions.map { it.value }.toSet()
    is Pending.OfSystem, null -> emptySet<String>() to emptySet()
}

/** The rests and the actions among the options of the scene's decision the run stopped on: none for any other. */
private fun Turn<*, *, *, *, *>.apart(): Pair<Set<String>, Set<String>> = pending.apart()

// Between a scene's choices the rule system may offer rests and actions: a scene offers its open choices, then the
// rule system's rests, each by its id after "rest:", then its actions. A rest is offered only where the scene leaves
// time to rest, once a visit; an action that takes a rest's time likewise, as often as it likes. Taking a rest records
// it and hands the rule system its effect; an action hands its effect and records nothing of the story's. A scene with
// no open choice is a dead end whatever the rule system offers. As a scene is entered, what the rule system tells of
// it follows the scene entered.
class BetweenChoicesTest {
    private val croupier = Croupier(restsOffered = listOf(NAP), actionsOffered = listOf(POLISH, PRAY))
    private val game = Game(croupier, inn)

    @Test
    fun `a scene offers its choices then the rule system's rests then its actions, each rest and action known as such`() {
        // Given
        val expected = "scene scene:hall options linger,up,down,leave,rest:nap,polish:boots,pray:shrine" to
            (setOf("rest:nap") to setOf("polish:boots", "pray:shrine"))

        // When
        val hall = game.started("inn")
        val actual = hall.pending.shown() to hall.apart()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run brought back to a scene from its state alone waits on the same rests and actions, known as such`() {
        // Given
        val hall = game.started("inn")
        val expected = hall.pending.shown() to (setOf("rest:nap") to setOf("polish:boots", "pray:shrine"))

        // When
        val waiting = game.pending(hall.state)
        val actual = waiting.shown() to waiting.apart()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene that leaves no time to rest offers no rest and no action that takes a rest's time`() {
        // Given
        val expected = "scene scene:attic options back,polish:boots" to (emptySet<String>() to setOf("polish:boots"))

        // When
        val attic = game.answered(game.started("inn"), "up")
        val actual = attic.pending.shown() to attic.apart()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking a rest records it then hands the rule system its effect`() {
        // Given
        val expected = listOf(story(StoryEvent.RestTaken)) to listOf(NAP.effect)

        // When
        val rested = game.answered(game.started("inn"), "rest:nap")
        val actual = rested.told() to croupier.applied.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest taken is offered no more in the same visit, and again once the party comes back`() {
        // Given
        val expected = listOf(
            "scene scene:hall options linger,up,down,leave,polish:boots,pray:shrine",
            "scene scene:hall options linger,up,down,leave,polish:boots,pray:shrine",
            "scene scene:attic options back,polish:boots",
            "scene scene:hall options linger,up,down,leave,rest:nap,polish:boots,pray:shrine",
        )

        // When
        val actual = game.answering(game.started("inn"), "rest:nap", "linger", "up", "back").map { it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action hands the rule system its effect, records nothing of the story's, and can be taken again`() {
        // Given
        val expected = listOf(emptyList<Happened<*, *, *, *, *>>(), emptyList()) to listOf(POLISH.effect, POLISH.effect)

        // When
        val polished = game.answering(game.started("inn"), "polish:boots", "polish:boots")
        val actual = polished.map { it.told() } to croupier.applied.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest the scene does not offer is refused as not offered`() {
        // Given
        val attic = game.answered(game.started("inn"), "up")
        val expected = Step.Refused.NotOffered(Option.Id("rest:nap"))

        // When
        val actual = game.step(attic.state, Input.Answer("scene:attic", Option.Id("rest:nap")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene with no open choice is a dead end whatever rests and actions the rule system offers`() {
        // Given
        val expected = null to EndReason.DeadEnd

        // When
        val cellar = game.answered(game.started("inn"), "down")
        val actual = cellar.pending to cellar.state.story.ended

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the rule system tells of a scene entered follows the scene entered, told from the state before it`() {
        // Given
        val telling = Croupier(onEntered = listOf(Marked))
        val expected = listOf(story(entered("hall")), system(MARKED), story(entered("attic")), system(MARKED)) to
            listOf(Tally(0), Tally(1))

        // When
        val game = Game(telling, inn)
        val hall = game.started("inn")
        val attic = game.answered(hall, "up")
        val actual = (hall.told() + attic.told()) to telling.scenesEntered

        // Then
        assertEquals(expected, actual)
    }
}
