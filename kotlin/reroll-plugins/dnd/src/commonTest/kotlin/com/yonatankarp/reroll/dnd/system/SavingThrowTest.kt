package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A saving throw: one d20 plus the ability's modifier, the proficiency bonus with a save the character is proficient
// in, and 2 less for each level of Exhaustion, saved at the DC. A goblin warrior (Constitution +0, Dexterity +2), the
// fighter (proficient in Strength and Constitution) and the wizard (in Intelligence and Wisdom), on the faces given.

private val PLAYER = ActorId.PLAYER

/** Whether [actor] saved, its roll as the log keeps it, and the d20s it took. */
data class Saved(val saved: Boolean, val rolled: DndEvent.RollReported?, val rolls: List<Int>)

/** [actor]'s save of [ability] against [dc], on d20s showing [faces], under [rulebook]. */
fun saving(
    actor: Actor,
    ability: Ability,
    dc: Int,
    vararg faces: Int,
    rulebook: Rulebook = rulebookOf(SRD_FIGHTER, SRD_WIZARD),
): Saved {
    val dice = ScriptedDice(faces.toList())
    val state = anArena(actor to Square(5, 5))
    val save = state.actors.getValue(actor.id).rollSave(ability, Dc.of(dc), state, rulebook, dice)
    return Saved(save.saved, save.rolled, faces.take(faces.size - dice.left.size))
}

/** The roll of [actor]'s save of [ability] against [dc], the d20 showing [natural], for a [total], the d20 [setAside] where two were rolled. */
fun aSave(actor: ActorId, ability: Ability, dc: Int, natural: Int, total: Int, setAside: Int? = null) =
    DndEvent.RollReported(actor, face(natural), total, DndEvent.RollReported.Against.Save(ability, Dc.of(dc)), setAside?.let(::face))

class SavingThrowTest {
    @Test
    fun `a goblin meeting the dc saves`() {
        // Given
        val expected = Saved(true, aSave(GOBLIN, Ability.Constitution, 10, 10, 10), listOf(10))

        // When
        val actual = saving(aGoblin(), Ability.Constitution, 10, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin falling one short fails`() {
        // Given
        val expected = Saved(false, aSave(GOBLIN, Ability.Constitution, 10, 9, 9), listOf(9))

        // When
        val actual = saving(aGoblin(), Ability.Constitution, 10, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin adds its dexterity modifier to a dexterity save`() {
        // Given
        val expected = Saved(false, aSave(GOBLIN, Ability.Dexterity, 15, 12, 14), listOf(12))

        // When
        val actual = saving(aGoblin(), Ability.Dexterity, 15, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two levels of exhaustion take 4 off a save`() {
        // Given
        val expected = Saved(false, aSave(GOBLIN, Ability.Constitution, 10, 11, 7), listOf(11))

        // When
        val actual = saving(aGoblin(exhaustion = 2), Ability.Constitution, 10, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter adds its proficiency to a strength save`() {
        // Given
        val expected = Saved(true, aSave(PLAYER, Ability.Strength, 15, 10, 15), listOf(10))

        // When
        val actual = saving(thePlayer(SRD_FIGHTER), Ability.Strength, 15, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter adds no proficiency to a dexterity save`() {
        // Given
        val expected = Saved(false, aSave(PLAYER, Ability.Dexterity, 15, 10, 11), listOf(10))

        // When
        val actual = saving(thePlayer(SRD_FIGHTER), Ability.Dexterity, 15, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard adds its proficiency to an intelligence save`() {
        // Given
        val expected = Saved(true, aSave(PLAYER, Ability.Intelligence, 13, 9, 14), listOf(9))

        // When
        val actual = saving(thePlayer(SRD_WIZARD), Ability.Intelligence, 13, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard too weak for its chain mail saves strength as ever`() {
        // Given
        val weighedDown = thePlayer(SRD_WIZARD).copy(
            inventory = Actor.Inventory(listOf(srdItem("chain-mail")), emptyList()),
        )
        val expected = Saved(true, aSave(PLAYER, Ability.Strength, 10, 14, 13), listOf(14))

        // When
        val actual = saving(weighedDown, Ability.Strength, 10, 14, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin poisoned or frightened saves as ever`() {
        // Given
        val expected = Saved(true, aSave(GOBLIN, Ability.Constitution, 10, 14, 14), listOf(14))

        // When
        val actual = saving(aGoblin(effects = listOf(given(Condition.Poisoned, by = PLAYER))), Ability.Constitution, 10, 14, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `help with checks gives a goblin's save no advantage`() {
        // Given
        val expected = Saved(false, aSave(GOBLIN, Ability.Constitution, 10, 3, 3), listOf(3))

        // When
        val actual = saving(aGoblin(effects = listOf(helpedWithChecksBy(PLAYER))), Ability.Constitution, 10, 3, 14)

        // Then
        assertEquals(expected, actual)
    }
}
