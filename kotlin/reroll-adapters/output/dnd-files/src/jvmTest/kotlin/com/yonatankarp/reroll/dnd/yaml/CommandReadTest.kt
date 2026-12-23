package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Commanded
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A failed save's effects given as commands its caster picks by name: halting and grovelling play; a command shaped
// otherwise, or named otherwise, is told under its name and left off; an effect under no command is told and the
// spell does not play.

/** A level 1 spell lasting no time, whose Wisdom save's failure gives the [onFail] effects. */
private fun aSpellCommanding(onFail: String): SpellEntry = aSpellCast(
    "cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [$onFail] }",
)

/** A limit of no actions and no speed until the end of the creature's next turn, under [option], lasting [until]. */
private fun noTurn(option: String, until: String = "itsNextTurnEnd", more: String = "") =
    "{ kind: modifier, modifier: { kind: actionLimit, noActions: true, speed: none$more }, duration: { until: $until }, option: $option }"

/** Prone at once, under [option], lasting [duration]. */
private fun prone(option: String, duration: String = "instantaneous") =
    "{ kind: applyCondition, condition: prone, duration: $duration, option: $option }"

private val HALT_AND_GROVEL = "${noTurn("Halt")}, ${prone("Grovel")}, ${noTurn("Grovel")}"

class CommandReadTest {
    @Test
    fun `halting and grovelling play as commands to pick`() {
        // Given
        val expected = Commanded(listOf(Commanded.Command.Halt, Commanded.Command.Grovel))

        // When
        val actual = aSpellCommanding(HALT_AND_GROVEL).spell?.let { seen(it).resolves[3] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a halt lasting until another moment is told and the rest plays`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0.duration", "duration")) to
            Commanded(listOf(Commanded.Command.Grovel))

        // When
        val actual = aSpellCommanding("${noTurn("Halt", until = "yourNextTurnEnd")}, ${prone("Grovel")}, ${noTurn("Grovel")}")
            .let { entry -> entry.notPlayed.drop(2) to entry.spell?.let { seen(it).resolves[3] } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grovel whose prone lasts minutes is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.1.duration", "duration")) to
            Commanded(listOf(Commanded.Command.Halt))

        // When
        val actual = aSpellCommanding("${noTurn("Halt")}, ${prone("Grovel", duration = "{ minutes: 1 }")}, ${noTurn("Grovel")}")
            .let { entry -> entry.notPlayed.drop(2) to entry.spell?.let { seen(it).resolves[3] } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grovel whose prone is kept off by immunity to another condition is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.1.immuneWith", "immuneWith")) to
            Commanded(listOf(Commanded.Command.Halt))

        // When
        val actual = aSpellCommanding(
            "${noTurn("Halt")}, ${prone("Grovel").replace(" }", ", immuneWith: incapacitated }")}, ${noTurn("Grovel")}",
        ).let { entry -> entry.notPlayed.drop(2) to entry.spell?.let { seen(it).resolves[3] } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grovel whose prone ends with another condition is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.1.endsWith", "endsWith")) to
            Commanded(listOf(Commanded.Command.Halt))

        // When
        val actual = aSpellCommanding(
            "${noTurn("Halt")}, ${prone("Grovel").replace(" }", ", endsWith: incapacitated }")}, ${noTurn("Grovel")}",
        ).let { entry -> entry.notPlayed.drop(2) to entry.spell?.let { seen(it).resolves[3] } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a halt that also takes the reaction is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0.modifier.noReactions", "noReactions")) to null

        // When
        val actual = aSpellCommanding(noTurn("Halt", more = ", noReactions: true")).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a command by another name is told under that name`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "Freeze")) to null

        // When
        val actual = aSpellCommanding(noTurn("Freeze")).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a command whose effects come in another order is told under its name`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "Grovel")) to null

        // When
        val actual = aSpellCommanding("${noTurn("Grovel")}, ${prone("Grovel")}").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect given whatever the command is told and the spell does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "option")) to null

        // When
        val actual = aSpellCommanding("$HALT_AND_GROVEL, { kind: applyCondition, condition: prone, duration: instantaneous }")
            .let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a command lasting no time is cast without concentration`() {
        // Given
        val expected: Int? = null

        // When
        val actual = aSpellCommanding(HALT_AND_GROVEL).spell?.concentration

        // Then
        assertEquals(expected, actual)
    }
}

