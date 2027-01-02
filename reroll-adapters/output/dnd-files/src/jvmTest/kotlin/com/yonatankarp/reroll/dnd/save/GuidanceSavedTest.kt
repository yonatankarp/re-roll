package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Guidance's d4 on checks with one skill as a save keeps it: read back with its skill, and refused with none.

private val GUIDED = DndEvent.EffectAdded(
    THE_ROGUE,
    ActiveEffect(
        ActiveEffect.Source.of("spell:srd52:spell/guidance"), ActorId.PLAYER,
        ActiveEffect.What.Changes(Modifier.Adds(RollBonus(RollBonus.Roll.Checks, DiceExpression.of("1d4"), skill = Skill.Stealth))),
        ActiveEffect.Lasts.WhileConcentrating,
    ),
)

/** That effect as a save holds it, the bonus naming its skill as [skill] writes it. */
private fun theGuidanceWith(skill: String) =
    """{"kind":"dnd5.5e:effectAdded","actor":"${THE_ROGUE.value}","effect":{"source":"spell:srd52:spell/guidance","caster":"player",""" +
        """"what":{"is":"changes","modifier":{"is":"adds","to":"Checks","dice":"1d4"$skill}},""" +
        """"lasts":"WhileConcentrating","endsOnDamage":false,"shaken":false}}"""

private const val THE_MODIFIER = "save.log.0.events.1.effect.what.modifier"

class GuidanceSavedTest {
    @Test
    fun `a d4 on stealth checks is written with its skill`() {
        // Given
        val expected = theGuidanceWith(""","skill":"Stealth"""")

        // When
        val actual = theJsonOfTheOneIn(aSaveHolding(events = listOf(GUIDED)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a d4 on stealth checks reads back as it was`() {
        // Given
        val save = aSaveHolding(events = listOf(GUIDED))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a d4 on checks with no skill is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_MODIFIER))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(theGuidanceWith("")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a d4 on checks with a skill there is none of is malformed where it stands`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_MODIFIER.skill"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(theGuidanceWith(""","skill":"Juggling"""")))

        // Then
        assertEquals(expected, actual)
    }
}
