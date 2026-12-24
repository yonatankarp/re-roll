package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// What the player's wizard is asked of its spellbook, in words: Corin Vale at the roadside, asked whether to change
// what he has prepared, and what to prepare, each spell drawn as a level's spell is.

/** Corin asked [mode], offered [options] under the ids the rules give them, their labels the rules' own. */
private fun asking(mode: PrepareChoice.Mode, vararg options: String): Pending<DndFrame, DndResume> {
    val choice = PrepareChoice(ActorId.PLAYER, mode)
    val offered = options.map { Option(Option.Id(it), it) }
    return Pending.OfSystem(Decision(choice.key, ActorId.PLAYER, choice.prompt, offered, choice))
}

private val MAGIC_MISSILE_ID = MAGIC_MISSILE.id.toString()

private val SHIELD_ID = SHIELD.id.toString()

class PrepareChoicesTest {
    @Test
    fun `whether to change is asked as keeping the prepared spells or replacing each by its name`() {
        // Given
        val asked = asking(PrepareChoice.Mode.Change, "keep", "replace:$MAGIC_MISSILE_ID")
        val expected = listOf("keep" to "Keep my prepared spells", "replace:$MAGIC_MISSILE_ID" to "Replace Magic Missile")

        // When
        val actual = THE_VIEW.choices(asked, corinAtTheRoadside()).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell to prepare, as one more or in place of another, is worded as the same spell is at a level`() {
        // Given
        val level = LevelChoice(ActorId.PLAYER, emptyList(), Level.of(2), CharacterClass.Choice.Spells(1), listOf(Pick.LearnedSpell(SHIELD)))
        val atALevel = Pending.OfSystem(Decision<DndFrame, DndResume>(level.key, ActorId.PLAYER, level.prompt, level.options, level))
        val expected = THE_VIEW.choices(atALevel, corinAtTheRoadside()).labels().map { it.second }

        // When
        val actual = listOf(PrepareChoice.Mode.Fill, PrepareChoice.Mode.Replace(MAGIC_MISSILE.id)).flatMap { mode ->
            THE_VIEW.choices(asking(mode, SHIELD_ID), corinAtTheRoadside()).labels().map { it.second }
        }.distinct()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell to prepare is drawn as a card under the spellbook's heading`() {
        // Given
        val asked = asking(PrepareChoice.Mode.Fill, MAGIC_MISSILE_ID, SHIELD_ID)
        val expected = "Spellbook" to listOf(MAGIC_MISSILE_ID, SHIELD_ID)

        // When
        val creation = THE_VIEW.creation(asked, corinAtTheRoadside())
        val actual = creation?.heading to creation?.choices?.map { it.option.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whether to change is asked as plain choices, with no cards`() {
        // Given
        val asked = asking(PrepareChoice.Mode.Change, "keep", "replace:$MAGIC_MISSILE_ID")
        val expected = null

        // When
        val actual = THE_VIEW.creation(asked, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell to prepare in place of another is headed by the replaced spell's name`() {
        // Given
        val asked = asking(PrepareChoice.Mode.Replace(MAGIC_MISSILE.id), SHIELD_ID)
        val expected = "Prepare in place of Magic Missile."

        // When
        val actual = THE_VIEW.creation(asked, corinAtTheRoadside())?.intro

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell to prepare as one more has no words under the heading`() {
        // Given
        val asked = asking(PrepareChoice.Mode.Fill, SHIELD_ID)
        val expected = null

        // When
        val actual = THE_VIEW.creation(asked, corinAtTheRoadside())?.intro

        // Then
        assertEquals(expected, actual)
    }
}
