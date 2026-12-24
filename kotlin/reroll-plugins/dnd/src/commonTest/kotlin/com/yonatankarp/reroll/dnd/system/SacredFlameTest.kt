package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Sacred Flame: the cleric's cantrip, a Dexterity save against its spell save DC (13 at level 1) or 1d8 Radiant. The
// d8 is rolled before the save, whether or not it lands. The cleric on 5,5, its ally on 6,5, a goblin warrior (+2 to
// Dexterity saves) on 5,4.

private val PLAYER = ActorId.PLAYER
private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))

private fun theClericBesideAGoblin(cleric: Actor = aCleric(1), goblin: Actor = aGoblin()) =
    anArena(cleric to Square(5, 5), anAlly() to Square(6, 5), goblin to Square(5, 4))

private val THE_FLAME = castingAt(SACRED_FLAME.id, GOBLIN)

private fun DndState.calling(vararg faces: Int) = ARENA_RULES.runFrame(THE_FLAME, this, ScriptedDice(faces.toList())).events

private fun theGoblinSaving(natural: Int, total: Int, dc: Int = 13, setAside: Int? = null): Occurrence<DndEvent> =
    Occurrence.Own(aSave(GOBLIN, Ability.Dexterity, dc, natural, total, setAside = setAside))

private fun theGoblinTaking(damage: Int): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(GOBLIN, damage, false, false, DamageType.Radiant))

class SacredFlameTest {
    @Test
    fun `the cleric may call sacred flame down on the goblin`() {
        // Given
        val fight = theClericBesideAGoblin()
        val expected = listOf(castAt(SACRED_FLAME_KEY, GOBLIN, "unhurt"))

        // When
        val actual = fight.castingOffered(SACRED_FLAME_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin failing its save takes the d8 rolled before it`() {
        // Given
        val fight = theClericBesideAGoblin()
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(6, 8), theGoblinTaking(5))

        // When
        val actual = fight.calling(5, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin saving takes nothing, though the d8 was rolled first`() {
        // Given
        val fight = theClericBesideAGoblin()
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(15, 17))

        // When
        val actual = fight.calling(6, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin whose save comes to the dc exactly takes nothing`() {
        // Given
        val fight = theClericBesideAGoblin()
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(11, 13))

        // When
        val actual = fight.calling(6, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin one short of the dc takes the damage`() {
        // Given
        val fight = theClericBesideAGoblin()
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(10, 12), theGoblinTaking(6))

        // When
        val actual = fight.calling(6, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally standing between gives the goblin half cover, two more on its save`() {
        // Given
        val fight = anArena(aCleric(1) to Square(5, 5), anAlly() to Square(5, 3), aGoblin() to Square(5, 1))
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(9, 13))

        // When
        val actual = fight.calling(6, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric hiding gives itself away before the goblin saves`() {
        // Given
        val fight = theClericBesideAGoblin(aCleric(1).copy(effects = hiding(PLAYER)))
        val gaveAway = Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null))
        val expected = listOf(THE_ACTION_SPENT, gaveAway, theGoblinSaving(3, 5), theGoblinTaking(2))

        // When
        val actual = fight.calling(2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 5 cleric rolls two d8 against a dc of 14`() {
        // Given
        val fight = theClericBesideAGoblin(aCleric(5), aGoblin(hp = 30))
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(3, 5, dc = 14), theGoblinTaking(3))

        // When
        val actual = fight.calling(1, 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodging goblin saves with advantage, its two d20 rolled after the d8`() {
        // Given
        val fight = theClericBesideAGoblin(goblin = aGoblin(effects = listOf(tookThe(Tactic.Dodge, GOBLIN))))
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(15, 17, setAside = 6))

        // When
        val actual = fight.calling(5, 6, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodging goblin keeps the higher d20 whichever comes first`() {
        // Given
        val fight = theClericBesideAGoblin(goblin = aGoblin(effects = listOf(tookThe(Tactic.Dodge, GOBLIN))))
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(15, 17, setAside = 6))

        // When
        val actual = fight.calling(5, 15, 6)

        // Then
        assertEquals(expected, actual)
    }
}
