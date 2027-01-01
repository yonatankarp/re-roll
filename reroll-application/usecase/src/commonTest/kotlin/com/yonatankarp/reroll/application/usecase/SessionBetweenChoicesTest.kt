package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Napping
import com.yonatankarp.reroll.application.fixtures.Rubbing
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.theRestingAmbush
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush from bot-4 under a d6 system that lets the party nap and the player rub a charm between a scene's
// choices: the session shows the scene's choices apart from its rests and from what a sheet lets the player do, and
// each rest in full where the view shows it so.
class SessionBetweenChoicesTest {
    private val shelf = Shelf(GOBLIN_AMBUSH to Opened.Ready(theRestingAmbush()))

    private fun choice(id: String, label: String) = ChoiceGroup.Choice(Option.Id(id), label, null)

    @Test
    fun `a scene's choices are shown without its rests and without what a sheet lets the player do`() {
        // Given
        val expected = listOf(ChoiceGroup(null, listOf(choice("0", "Check the treeline"), choice("1", "Turn back and warn the village"))))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = shelf).choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene's rests and its actions are each shown apart from its choices`() {
        // Given
        val expected = listOf(choice("rest:nap", "Nap")) to listOf(choice("rub:charm", "Rub the charm"))

        // When
        val session = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = shelf)
        val actual = session.rests to session.actions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene's action is shown in the words the view draws it in, not under the rule system's label`() {
        // Given
        val rubbing = Shelf(GOBLIN_AMBUSH to Opened.Ready(theRestingAmbush(Rubbing)))
        val expected = listOf(choice("rub:charm", Rubbing.WORDS))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = rubbing).actions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the camp shows each rest the view shows in full by its option, read where the scene stands`() {
        // Given
        val napping = Shelf(GOBLIN_AMBUSH to Opened.Ready(theRestingAmbush(Napping)))
        val expected = mapOf(Napping.NAP to Rest("Nap", "1 hour", Icon.ShortRest, listOf("The hero, with 1 luck")))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = napping).camp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision of the rule system's own shows nothing at the camp`() {
        // Given
        val napping = Shelf(GOBLIN_AMBUSH to Opened.Ready(theRestingAmbush(Napping)))
        val expected = emptyMap<Option.Id, Rest>()

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = napping).answering("0").camp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision of the rule system's own has no rests and no actions`() {
        // Given
        val expected = emptyList<ChoiceGroup.Choice>() to emptyList<ChoiceGroup.Choice>()

        // When
        val cost = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = shelf).answering("0")
        val actual = cost.rests to cost.actions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest taken is shown no more in the same scene, while the action stays`() {
        // Given
        val expected = emptyList<ChoiceGroup.Choice>() to listOf(choice("rub:charm", "Rub the charm"))

        // When
        val rested = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = shelf).answering("rest:nap")
        val actual = rested.rests to rested.actions

        // Then
        assertEquals(expected, actual)
    }
}
