package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Rage's Strength Advantage: while raging, the barbarian (Strength +3, Dexterity +1, Constitution +2, proficient in
// Strength and Constitution saves) rolls two d20s for Strength saves and checks and keeps the higher; other saves roll
// one. Saves against DC 15; escaping the goblin's grapple is an Athletics check against its DC 9.

private val PLAYER = ActorId.PLAYER

private val GRAPPLE = ActiveEffect.Source.of("tactic:grapple")

private val calm = aBarbarian()
private val raging = aBarbarian(*raged(101).toTypedArray())

/** What the barbarian's escape from the goblin's grapple does, on d20s showing [faces], and the d20s it took. */
private fun escaping(raging: Boolean, vararg faces: Int): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val effects = listOf(grappledBy(GOBLIN)) + if (raging) raged(101) else emptyList()
    val held = anArena(aBarbarian(*effects.toTypedArray()) to Square(5, 5), aGoblin() to Square(5, 4))
    val dice = ScriptedDice(faces.toList())
    val escape = TurnChoice.Escape(GOBLIN, GRAPPLE, Dc.of(1), present = true)
    return TACTIC_RULES.runFrame(DndFrame.TakeAction(PLAYER, escape), held, dice).events to faces.take(faces.size - dice.left.size)
}

/** The barbarian's action spent on escaping, its Athletics check, the d20 showing [natural], for [total], and its freedom. */
private fun anEscape(natural: Int, total: Int, setAside: Int? = null): List<Occurrence<DndEvent>> = listOf(
    DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action),
    DndEvent.RollReported(
        PLAYER, face(natural), total,
        DndEvent.RollReported.Against.Check(Dc.of(9), DndEvent.RollReported.Against.Check.Made.ToEscape(Skill.Athletics)),
        setAside?.let(::face),
    ),
    DndEvent.EffectEnded(PLAYER, GRAPPLE, GOBLIN),
).map { Occurrence.Own(it) }

class RageStrengthTest {
    @Test
    fun `a calm barbarian's strength save rolls one d20`() {
        // Given
        val expected = Saved(false, aSave(PLAYER, Ability.Strength, 15, 4, 9), listOf(4))

        // When
        val actual = saving(calm, Ability.Strength, 15, 4, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's strength save keeps the higher of two d20s, the second`() {
        // Given
        val expected = Saved(true, aSave(PLAYER, Ability.Strength, 15, 18, 23, setAside = 4), listOf(4, 18))

        // When
        val actual = saving(raging, Ability.Strength, 15, 4, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's strength save keeps the higher of two d20s, the first`() {
        // Given
        val expected = Saved(true, aSave(PLAYER, Ability.Strength, 15, 18, 23, setAside = 4), listOf(18, 4))

        // When
        val actual = saving(raging, Ability.Strength, 15, 18, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's dexterity save rolls one d20`() {
        // Given
        val expected = Saved(false, aSave(PLAYER, Ability.Dexterity, 15, 4, 5), listOf(4))

        // When
        val actual = saving(raging, Ability.Dexterity, 15, 4, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's constitution save rolls one d20`() {
        // Given
        val expected = Saved(false, aSave(PLAYER, Ability.Constitution, 15, 4, 8), listOf(4))

        // When
        val actual = saving(raging, Ability.Constitution, 15, 4, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a calm barbarian escapes a grapple on one d20`() {
        // Given
        val expected = anEscape(4, 9) to listOf(4)

        // When
        val actual = escaping(raging = false, 4, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's athletics to escape keeps the higher of two d20s`() {
        // Given
        val expected = anEscape(18, 23, setAside = 4) to listOf(4, 18)

        // When
        val actual = escaping(raging = true, 4, 18)

        // Then
        assertEquals(expected, actual)
    }
}
