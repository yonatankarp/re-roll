package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Legendary Resistance: when a monster with a use of it left fails a saving throw, with a roll or without one, it
// succeeds instead, where what the failure puts at stake is worth a use: anything lasting always, nothing that changes
// nothing, and damage alone only where the failure's would drop it to 0 Hit Points and the success's would not. The
// roll stays the one that failed, and the use follows it. Goblin warriors made up with it (10 Hit Points, Constitution
// +0), and the fighter (Wisdom +1), on the faces given.

/** Whether a save saved, and what the log keeps of it. */
private data class Thrown(val saved: Boolean, val events: List<DndEvent>)

/** [actor]'s save of [ability] against [dc] in a fight of its own, on d20s showing [faces], with [stakes] at stake. */
private fun thrownBy(actor: Actor, ability: Ability, dc: Int, vararg faces: Int, stakes: Stakes = Stakes.Lasting): Thrown {
    val state = anArena(actor to Square(5, 5))
    val save = state.actors.getValue(actor.id).rollSave(ability, Dc.of(dc), state, ARENA_RULEBOOK, ScriptedDice(faces.toList()), stakes = stakes)
    return Thrown(save.saved, save.events)
}

/** The goblin's Constitution save against DC 15, the d20 showing [natural]. */
private fun aConstitutionSave(natural: Int, actor: ActorId = GOBLIN) = aSave(actor, Ability.Constitution, 15, natural, natural)

/** What a failure's [failure] fire damage puts at stake, where a success deals [success]. */
private fun fire(failure: Int, success: Int) = Stakes.Damage(mapOf(DamageType.Fire to failure), mapOf(DamageType.Fire to success))

class LegendaryResistanceTest {
    @Test
    fun `a legendary goblin failing a save succeeds instead and spends a use`() {
        // Given
        val expected = Thrown(true, listOf(aConstitutionSave(5), aResistanceSpent()))

        // When
        val actual = thrownBy(aLegendaryGoblin(), Ability.Constitution, 15, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin with no use left fails`() {
        // Given
        val expected = Thrown(false, listOf(aConstitutionSave(5)))

        // When
        val actual = thrownBy(aLegendaryGoblin(spent = 1), Ability.Constitution, 15, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin with one of two uses left still resists`() {
        // Given
        val expected = Thrown(true, listOf(aConstitutionSave(5), aResistanceSpent()))

        // When
        val actual = thrownBy(aLegendaryGoblin(statBlock = TWICE_LEGENDARY_GOBLIN, spent = 1), Ability.Constitution, 15, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin that saves spends nothing`() {
        // Given
        val expected = Thrown(true, listOf(aConstitutionSave(15)))

        // When
        val actual = thrownBy(aLegendaryGoblin(), Ability.Constitution, 15, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed legendary goblin resists a dexterity save it fails without a roll`() {
        // Given
        val paralyzed = aLegendaryGoblin().copy(effects = listOf(given(Condition.Paralyzed, ActorId.PLAYER)))
        val expected = Thrown(true, listOf(aResistanceSpent()))

        // When
        val actual = thrownBy(paralyzed, Ability.Dexterity, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin without legendary resistance fails`() {
        // Given
        val expected = Thrown(false, listOf(aConstitutionSave(5)))

        // When
        val actual = thrownBy(aGoblin(), Ability.Constitution, 15, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character never resists`() {
        // Given
        val expected = Thrown(false, listOf(aSave(ActorId.PLAYER, Ability.Wisdom, 15, 5, 6)))

        // When
        val actual = thrownBy(thePlayer(SRD_FIGHTER), Ability.Wisdom, 15, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure that changes nothing spends no use`() {
        // Given
        val expected = Thrown(false, listOf(aConstitutionSave(5)))

        // When
        val actual = thrownBy(aLegendaryGoblin(), Ability.Constitution, 15, 5, stakes = Stakes.Harmless)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure whose damage would drop it to 0 spends a use`() {
        // Given
        val expected = Thrown(true, listOf(aConstitutionSave(5), aResistanceSpent()))

        // When
        val actual = thrownBy(aLegendaryGoblin(), Ability.Constitution, 15, 5, stakes = fire(10, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure whose damage leaves it 1 hit point spends no use`() {
        // Given
        val expected = Thrown(false, listOf(aConstitutionSave(5)))

        // When
        val actual = thrownBy(aLegendaryGoblin(), Ability.Constitution, 15, 5, stakes = fire(9, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that drops it on a success as well spends no use`() {
        // Given
        val expected = Thrown(false, listOf(aConstitutionSave(5)))

        // When
        val actual = thrownBy(aLegendaryGoblin(), Ability.Constitution, 15, 5, stakes = fire(20, 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points keep the damage from dropping it, so no use is spent`() {
        // Given
        val shielded = aLegendaryGoblin().copy(tempHp = 2)
        val expected = Thrown(false, listOf(aConstitutionSave(5)))

        // When
        val actual = thrownBy(shielded, Ability.Constitution, 15, 5, stakes = fire(11, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage it is immune to spends no use`() {
        // Given
        val expected = Thrown(false, listOf(aConstitutionSave(5)))

        // When
        val actual = thrownBy(aLegendaryGoblin(statBlock = FIREPROOF_LEGENDARY_GOBLIN), Ability.Constitution, 15, 5, stakes = fire(10, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a use spent lasts the rest of the fight, so its next failure stands`() {
        // Given
        val fight = anArena(aLegendaryGoblin() to Square(5, 5))
        val first = fight.actors.getValue(GOBLIN).rollSave(Ability.Constitution, Dc.of(15), fight, ARENA_RULEBOOK, ScriptedDice(listOf(5)))
        val later: DndState = fight.after(first.events.map { Occurrence.Own(it) })
        val expected = Thrown(false, listOf(aConstitutionSave(6)))

        // When
        val actual = later.actors.getValue(GOBLIN)
            .rollSave(Ability.Constitution, Dc.of(15), later, ARENA_RULEBOOK, ScriptedDice(listOf(6)))
            .let { Thrown(it.saved, it.events) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin with one use spent has none left`() {
        // Given
        val expected = 0

        // When
        val actual = aLegendaryGoblin(spent = 1).legendaryResistanceLeft(ARENA_RULEBOOK, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin without legendary resistance has no uses to count`() {
        // Given
        val expected: Int? = null

        // When
        val actual = aGoblin().legendaryResistanceLeft(ARENA_RULEBOOK, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a use of legendary resistance is named so for a goblin that has it, and nothing for one without`() {
        // Given
        val expected = listOf("Legendary Resistance", null)

        // When
        val actual = listOf(aLegendaryGoblin(), aGoblin()).map { it.actionSpending(LEGENDARY_RESISTANCE, ARENA_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in a legendary goblin's form names a use of the form's legendary resistance`() {
        // Given: its own stat block prints none, the form's prints it once a day
        val goblin = aGoblin().copy(
            effects = listOf(
                ActiveEffect(
                    ActiveEffect.Source.of("test:effect"), GOBLIN, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(LEGENDARY_GOBLIN), emptySet())),
                    ActiveEffect.Lasts.UntilEnded,
                ),
            ),
        )
        val expected = "Legendary Resistance"

        // When
        val actual = goblin.actionSpending(LEGENDARY_RESISTANCE, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin names its scimitar used twice a day by the scimitar and not as legendary resistance`() {
        // Given
        val goblin = aLegendaryGoblin(statBlock = LIMITED_LEGENDARY_GOBLIN)
        val expected = "Scimitar"

        // When
        val actual = goblin.actionSpending(Actor.Resource.of(LEGENDARY_SCIMITARS.name), ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
