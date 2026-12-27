package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.story.frame.StoryFrame
import kotlin.test.Test
import kotlin.test.assertEquals

// Choices outside a turn: the story's own, and the choice of a character with ready heroes and a hero built.

class OtherChoicesTest {
    @Test
    fun `a scenes choices are one plain list as the story words them`() {
        // Given
        val options = listOf(Option(Option.Id("0"), "Take the road"), Option(Option.Id("1"), "Wait for dark"))
        val road = Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>(
            "road", ActorId.PLAYER, "The road", options, TheRoadsChoice,
        )
        val expected = listOf(
            ChoiceGroup(
                null,
                listOf(
                    ChoiceGroup.Choice(Option.Id("0"), "Take the road", null),
                    ChoiceGroup.Choice(Option.Id("1"), "Wait for dark", null),
                ),
            ),
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfStory(road), THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero is offered by its class and a hero may be built`() {
        // Given
        val choice = ChooseCharacter(listOf(SRD_FIGHTER), listOf(CLERIC))
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:chooseCharacter", ActorId.PLAYER, "Choose", choice.options, choice)
        val expected = listOf(
            null to listOf(
                "srd52:pregen/fighter" to "Human Fighter",
                "ready:srd52:class/cleric" to "Ready hero: Cleric",
                "build" to "Build a hero yourself",
            ),
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), aNewRun())
            .map { group -> group.title to group.choices.map { it.option.value to it.label } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no class to make a ready hero of only the pregens are offered`() {
        // Given
        val choice = ChooseCharacter(listOf(SRD_FIGHTER), emptyList())
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:chooseCharacter", ActorId.PLAYER, "Choose", choice.options, choice)
        val expected = listOf("srd52:pregen/fighter" to "Human Fighter")

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), aNewRun()).labels()

        // Then
        assertEquals(expected, actual)
    }
}
