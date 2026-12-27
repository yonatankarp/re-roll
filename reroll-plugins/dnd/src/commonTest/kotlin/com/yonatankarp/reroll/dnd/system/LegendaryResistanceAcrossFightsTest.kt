package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.after
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Legendary Resistance against the DC a save is made at, and across fights: a goblin warrior made up with it three
// times a day (10 Hit Points, Constitution +0) spends a use in its fight, the party runs, and the fight met again
// fields it with the uses it has left, or with all three after a Long Rest between the fights.

private val LAIR = encounterOf("lair", null, DndEncounter.Fielded(THRICE_LEGENDARY_GOBLIN, 1))

// The lair's goblin in [this] fight.
private val DndState.theGoblin: Actor get() = actors.values.single { it.side == Actor.Side.Enemy }

/** The fighter in the lair, its goblin having failed a Constitution save against DC 15 on a 5 and resisted it. */
private fun theLairOnceResisted(): DndState {
    val fight = aRunAs(SRD_FIGHTER, ARENA_RULES).fighting(LAIR, "start-0", ARENA_RULES)
    val save = fight.theGoblin.rollSave(Ability.Constitution, Dc.of(15), fight, ARENA_RULEBOOK, ScriptedDice(listOf(5)))
    return fight.after(save.events.map { Occurrence.Own(it) })
}

/** The lair met again after the party ran from [this] fight, [between] happening in between. */
private fun DndState.metAgain(vararg between: DndEvent): DndState =
    after(fled(this, ARENA_RULEBOOK)).after(*between).fighting(LAIR, "start-0", ARENA_RULES)

class LegendaryResistanceAcrossFightsTest {
    @Test
    fun `a legendary goblin failing a save at the DC printed for it resists it`() {
        // Given
        val wizard = aWizard(1)
        val expected = listOf(
            aSave(GOBLIN, Ability.Constitution, 17, 14, 14), aResistanceSpent(), DndEvent.Damaged(GOBLIN, 6, false, false, DamageType.Fire),
        ).map { Occurrence.Own(it) }

        // When
        val actual = anArena(wizard to Square(5, 5), aLegendaryGoblin() to Square(5, 4))
            .savedAgainst(
                wizard, Ability.Constitution, mapOf(DamageType.Fire to 12), SavedDamage.Half, GOBLIN, ARENA_RULEBOOK, ScriptedDice(listOf(14)),
                dc = Dc.of(17),
            )
            .events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin that spent a use before the party ran has the others left when the fight is met again`() {
        // Given
        val once = theLairOnceResisted()
        val expected = 2 to 2

        // When
        val actual = once.theGoblin.legendaryResistanceLeft(ARENA_RULEBOOK, null) to once.metAgain().theGoblin.legendaryResistanceLeft(ARENA_RULEBOOK, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest between the fights gives a legendary goblin back the use it spent`() {
        // Given
        val expected = 3

        // When
        val actual = theLairOnceResisted().metAgain(DndEvent.RestFinished(Rest.Long, 8)).theGoblin.legendaryResistanceLeft(ARENA_RULEBOOK, null)

        // Then
        assertEquals(expected, actual)
    }
}
