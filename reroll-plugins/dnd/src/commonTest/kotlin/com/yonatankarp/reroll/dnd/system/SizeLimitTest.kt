package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The size limits the SRD prints (SRD 5.2.1): Push mastery moves a creature Large or smaller (06-equipment.txt:205-207);
// an Unarmed Strike's Grapple and Shove only one no more than one size larger than the striker
// (08-rules-glossary.txt:2080-2088); a spell's push and a stat block's grapple only one no larger than the size each
// prints (07-spells.txt:831-832, the Arcane Hand's Forceful Hand; 11-monsters-and-animals.txt:921). A creature of no
// known size is never moved or held by a size limit, which plays weaker than printed, never stronger. The striker on
// 5,5 and the creature it acts on beside it on 5,4.

private val NO_KNOWN_SIZE = listOf(null)

private val EVERY_SIZE = Size.entries + NO_KNOWN_SIZE

/** Whether the fighter's warhammer hit pushes a goblin made up at [size]. */
private fun pushedByAWarhammer(size: Size?) =
    anArena(theFighterMastering("warhammer") to Square(5, 5), aSizedGoblin(size) to Square(5, 4))
        .masteryOfTheHit(swinging("warhammer"), 7).first.isNotEmpty()

/** Whether [striker] is offered to grapple and shove [foe] beside it, each of the three. */
private fun offered(striker: Actor, foe: Actor): Boolean {
    val choices = striker.grapplingAndShoving(anArena(striker to Square(5, 5), foe to Square(5, 4)), ARENA_RULEBOOK)
    check(choices.isEmpty() || choices.size == 3) { "Grapple, Shove Prone and Shove away come together: $choices" }
    return choices.isNotEmpty()
}

/** The player as the fighter, a character of a species made up at [size]. */
private fun aFighterSized(size: Size?) = ofSpeciesSized(thePlayer(SRD_FIGHTER), size)

/** Where a failed save against a spell pushing 10 feet with [rider] leaves a goblin made up at [size]. */
private fun pushedBySpell(rider: Rider, size: Size?): List<Occurrence<DndEvent>> {
    val wizard = aThunderingWizard()
    val state = anArena(wizard to Square(5, 5), aSizedGoblin(size) to Square(5, 4))
    return state.savedAgainst(
        wizard, Ability.Constitution, mapOf(DamageType.Thunder to 1), SavedDamage.Half, GOBLIN, ARENA_RULEBOOK, ScriptedDice(listOf(2)),
        THUNDERWAVE.id, rider,
    ).events.filter { (it as? Occurrence.Own)?.event is DndEvent.Moved }
}

/** Whether the sized grappler's hit with its action at [place] grapples [target] beside it. */
private fun grappledByTheSizedGrappler(place: Int, target: Actor): Boolean {
    val grappler = fighter(ActorId("grappler"), Actor.Side.Enemy, hp = 85, statBlock = A_SIZED_GRAPPLER)
    val state = anArena(grappler to Square(5, 4), target to Square(5, 5))
    return state.grappledOnAHit(grappler, KnownAction.Id.Printed(place), target.id, emptyList(), ARENA_RULEBOOK).isNotEmpty()
}

class SizeLimitTest {
    @Test
    fun `push mastery moves a Large creature but not a Huge or Gargantuan one, nor one of no known size`() {
        // Given
        val expected = EVERY_SIZE.associateWith { it != null && it <= Size.Large }

        // When
        val actual = EVERY_SIZE.associateWith(::pushedByAWarhammer)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Medium character may grapple and shove a creature one size larger, but not two`() {
        // Given
        val expected = EVERY_SIZE.associateWith { it != null && it <= Size.Large }

        // When
        val actual = EVERY_SIZE.associateWith { offered(aFighterSized(Size.Medium), aSizedGoblin(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Small character may grapple and shove a Medium creature, but not a Large one`() {
        // Given
        val expected = mapOf(Size.Small to true, Size.Medium to true, Size.Large to false)

        // When
        val actual = expected.keys.associateWith { offered(aFighterSized(Size.Small), aSizedGoblin(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Small stat block may grapple and shove a character one size larger, but not two`() {
        // Given
        val expected = mapOf(Size.Medium to true, Size.Large to false)

        // When
        val actual = expected.keys.associateWith { offered(aSizedGoblin(Size.Small), aFighterSized(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature of no known size neither grapples nor shoves, even a Tiny one`() {
        // Given
        val expected = false

        // When
        val actual = offered(aFighterSized(null), aSizedGoblin(Size.Tiny))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Gargantuan creature may grapple and shove a creature of any size`() {
        // Given
        val expected = Size.entries.associateWith { true }

        // When
        val actual = Size.entries.associateWith { offered(aSizedGoblin(Size.Gargantuan), aFighterSized(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's push of a Huge or smaller creature moves a Huge one but not a Gargantuan one`() {
        // Given
        val expected = EVERY_SIZE.associateWith { it != null && it <= Size.Huge }

        // When
        val actual = EVERY_SIZE.associateWith { pushedBySpell(Rider.PushedAway(10, Size.Huge), it).isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's push with no size limit, as Thunderwave's, moves a creature of any size`() {
        // Given
        val expected = EVERY_SIZE.associateWith { true }

        // When
        val actual = EVERY_SIZE.associateWith { pushedBySpell(Rider.PushedAway(10), it).isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's grapple of a Medium or smaller creature holds a Medium character but not a Large one`() {
        // Given
        val expected = EVERY_SIZE.associateWith { it != null && it <= Size.Medium }

        // When
        val actual = EVERY_SIZE.associateWith { grappledByTheSizedGrappler(0, aFighterSized(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's grapple with no size limit holds a creature of any size`() {
        // Given
        val expected = EVERY_SIZE.associateWith { true }

        // When
        val actual = EVERY_SIZE.associateWith { grappledByTheSizedGrappler(1, aSizedGoblin(it, ActorId("held"))) }

        // Then
        assertEquals(expected, actual)
    }
}
