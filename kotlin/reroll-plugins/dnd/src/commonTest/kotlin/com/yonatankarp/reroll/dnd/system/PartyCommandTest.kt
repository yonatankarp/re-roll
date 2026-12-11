package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.COMMAND
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A cleric companion weighing Command at a goblin: the chance its Wisdom save fails times what the command the cleric
// would pick, the first offered, takes from it: halting, most of its round for the one turn it lasts of the fight's
// likely rounds; grovelling, that and Prone's share for half a round. Less the slot's price. The cleric knowing it and
// Bless on 5,5, a goblin warrior 20 feet north on 5,1, the fighter player far off on 20,20.

/** Command with grovelling its only command, so the cleric would pick it. */
private val GROVEL_ONLY = Spell(
    spellId("command"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Commanded(listOf(GROVEL))),
)

/** The cleric companion knowing [command] and Bless. */
private fun aCommandingCompanion(command: Spell = COMMAND): Actor =
    aCompanion(pregen = SRD_CLERIC, build = clericPregen(1, levelled = listOf(command, BLESS)).built())

private val COMMAND_AT_G1 = TurnChoice.Cast(COMMAND.id, TurnChoice.Cast.Aim.At(goblinNumbered(1), TurnChoice.Use.Looks.HitPoints(0)))

/** The cleric companion knowing [command] before a goblin on [hp] 20 feet north with [effects] on it. */
private fun theClericBeforeAGoblin(
    command: Spell = COMMAND,
    hp: Int = 10,
    effects: List<ActiveEffect> = emptyList(),
): DndState = theCompanionAmong(aCommandingCompanion(command), aGoblin(goblinNumbered(1), hp = hp, effects = effects) to Square(5, 1))

/** The companion's own halt already on the goblin. */
private val HALTED_BY_THE_CLERIC = ActiveEffect(
    COMMANDING, ALLY, ActiveEffect.What.Changes(Modifier.Halted), ActiveEffect.Lasts.UntilEnded,
)

class PartyCommandTest {
    @Test
    fun `command at an unhurt goblin is worth halting it for a turn`() {
        // Given
        val fight = theClericBeforeAGoblin()
        val expected = 0.5901395800781253

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `command at a goblin nearly dead is worth halting what little it would deal`() {
        // Given
        val fight = theClericBeforeAGoblin(hp = 3)
        val expected = 0.45478125000000014

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `command at a goblin the cleric already holds is worth nothing`() {
        // Given
        val fight = theClericBeforeAGoblin(effects = listOf(HALTED_BY_THE_CLERIC))
        val expected = 0.0

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `command at a goblin with no attack is worth nothing, however much the average foe deals`() {
        // Given
        val fight = theCompanionAmong(aCommandingCompanion(), aGoblin(goblinNumbered(1), statBlock = HARMLESS) to Square(5, 1))
        val expected = 0.0

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a command to grovel at a goblin with no attack is worth a quarter of an average foe's round prone, less the slot`() {
        // Given
        val fight = theCompanionAmong(
            aCommandingCompanion(GROVEL_ONLY),
            aGoblin(goblinNumbered(1), statBlock = HARMLESS) to Square(5, 1),
        )
        val expected = -0.1044791015625

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `command among four goblins is worth a turn of a longer fight, its slot cheap`() {
        // Given
        val fight = theCompanionAmong(
            aCommandingCompanion(),
            *(1..4).map { aGoblin(goblinNumbered(it)) to Square(3 + it, 1) }.toTypedArray(),
        )
        val expected = 0.3021046875000001

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a command to grovel adds half a round of prone to the halt`() {
        // Given
        val fight = theClericBeforeAGoblin(command = GROVEL_ONLY)
        val expected = 0.659620612792969

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a command to grovel at a goblin already prone is worth only the halt`() {
        // Given
        val fight = theClericBeforeAGoblin(command = GROVEL_ONLY, effects = listOf(given(Condition.Prone, goblinNumbered(1))))
        val expected = 0.308353665375

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a command to grovel at a goblin the cleric already holds is worth its prone, less the slot`() {
        // Given
        val fight = theClericBeforeAGoblin(command = GROVEL_ONLY, effects = listOf(HALTED_BY_THE_CLERIC))
        val expected = -0.17415177978515628

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `command at a goblin another caster halted is worth halting it all the same`() {
        // Given
        val fight = theClericBeforeAGoblin(effects = listOf(HALTED_BY_THE_CLERIC.copy(caster = ActorId.PLAYER)))
        val expected = 0.5901395800781253

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(COMMAND_AT_G1))

        // Then
        assertEquals(expected, actual, 1e-9)
    }
}
