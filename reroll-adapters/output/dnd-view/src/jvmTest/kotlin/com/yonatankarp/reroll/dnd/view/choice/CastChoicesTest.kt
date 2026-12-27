package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.hollisHurtWithAClericCompanion
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.story.frame.StoryFrame
import kotlin.test.Test
import kotlin.test.assertEquals

// A cast between fights among a scene's options, in words: the player's by its spell, a companion's by its name too, the cleric pregen Dara Wynn;
// and the question of whom a spell is cast on, each member by name, then never mind.

private val ROAD = Option(Option.Id("0"), "Take the road")

/** The scene's decision offering the road and [casts], the answers a sheet gives. */
private fun aSceneOffering(vararg casts: String) = Pending.OfStory(
    Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>(
        "scene:road", ActorId.PLAYER, "The road", listOf(ROAD) + casts.map { Option(Option.Id(it), it) }, TheRoadsChoice,
    ),
    emptySet(), casts.map(Option::Id).toSet(),
)

class CastChoicesTest {
    @Test
    fun `the wizards mage armor among a scenes options is worded by its name`() {
        // Given
        val mageArmor = "cast:player:srd52:spell/mage-armor"
        val expected = listOf(
            ChoiceGroup(null, listOf(ChoiceGroup.Choice(ROAD.id, ROAD.label, null), ChoiceGroup.Choice(Option.Id(mageArmor), "Cast Mage Armor", null))),
        )

        // When
        val actual = THE_VIEW.choices(aSceneOffering(mageArmor), aRunAs(SRD_WIZARD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companions cast is worded by its name and the spells`() {
        // Given
        val cure = "cast:ally:srd52:spell/cure-wounds"
        val run = hollisHurtWithAClericCompanion()
        val expected = "Dara Wynn: cast Cure Wounds"

        // When
        val actual = THE_VIEW.choices(aSceneOffering(cure), run).single().choices.last().label

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whom a spell is cast on is asked by name, then never mind`() {
        // Given
        val run = hollisHurtWithAClericCompanion(hp = 2)
        val asked = CastOn(ALLY, CURE_WOUNDS.id, ritual = false, listOf(ActorId.PLAYER, ALLY))
        val decision = Decision("dnd5.5e:castOn:ally:srd52:spell/cure-wounds", ActorId.PLAYER, "Cast it on whom?", asked.options, asked)
        val expected = listOf("Hollis Brand", "Dara Wynn", "Never mind")

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(decision), run).single().choices.map { it.label }

        // Then
        assertEquals(expected, actual)
    }
}
