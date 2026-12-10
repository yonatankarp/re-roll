package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.story.frame.StoryFrame
import kotlin.test.Test
import kotlin.test.assertEquals

// A scene's rests among its options, each with what it does in small print, as the old game showed it; its choices
// and what the sheet lets the player do keep none.

private val SHORT = Option(Option.Id("rest:short"), "Short rest (1 hour)")
private val LONG = Option(Option.Id("rest:long"), "Long rest (8 hours)")
private val STOW = Option(Option.Id("stow:srd52:item/shield"), "Stow Shield")
private val ROAD = Option(Option.Id("0"), "Take the road")

/** The scene's decision offering [options], of which [rests] are rests and [actions] what the sheet lets the player do. */
private fun aScene(options: List<Option>, rests: Set<Option.Id>, actions: Set<Option.Id> = emptySet()) = Pending.OfStory(
    Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>("scene:road", ActorId.PLAYER, "The road", options, TheRoadsChoice),
    rests, actions,
)

class RestChoicesTest {
    @Test
    fun `a scene's rests say what each does in small print and its choice and gear say nothing`() {
        // Given
        val expected = listOf(
            ChoiceGroup(
                null,
                listOf(
                    ChoiceGroup.Choice(ROAD.id, ROAD.label, null),
                    ChoiceGroup.Choice(SHORT.id, SHORT.label, "Spend Hit Dice to heal"),
                    ChoiceGroup.Choice(LONG.id, LONG.label, "Restore HP, Hit Dice and spell slots"),
                    ChoiceGroup.Choice(STOW.id, STOW.label, null),
                ),
            ),
        )

        // When
        val actual = THE_VIEW.choices(aScene(listOf(ROAD, SHORT, LONG, STOW), setOf(SHORT.id, LONG.id), setOf(STOW.id)), HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice that is no rest says nothing in small print whatever it is called`() {
        // Given
        val expected = listOf(ChoiceGroup(null, listOf(ChoiceGroup.Choice(SHORT.id, SHORT.label, null))))

        // When
        val actual = THE_VIEW.choices(aScene(listOf(SHORT), emptySet()), HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }
}
