package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A Radiant or Necrotic spark taken: the action, a use of Channel Divinity, then 1d8 plus the cleric's Wisdom modifier
// (+3) rolled, then the goblin's Constitution save against its spell save DC (13 at level 2), taking all of it on a
// failure and half, rounded down, on a success, as its defences make of it; then the fight's end is asked about and the
// turn goes on. The level 2 cleric pregen on 5,5 and a goblin warrior (+0 to Constitution saves) on 5,3, on the faces
// given.

private val PLAYER = ActorId.PLAYER

private val DONE = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))

private val PAID = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
    Occurrence.Own(DndEvent.ResourceSpent(PLAYER, CHANNEL_DIVINITY_POOL, 1)),
)

private fun theGoblinSaving(natural: Int, dc: Int = 13): Occurrence<DndEvent> =
    Occurrence.Own(aSave(GOBLIN, Ability.Constitution, dc, natural, natural))

private fun theGoblinTaking(damage: Int, type: DamageType = DamageType.Radiant): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(GOBLIN, damage, false, false, type))

private fun theClericFacing(goblin: Actor = aGoblin(), cleric: Actor = theClericAt(2)) =
    anArena(cleric to Square(5, 5), goblin to Square(5, 3))

private fun DndState.taking(spark: DndFrame.TakeAction, vararg faces: Int) =
    ARENA_RULES.runFrame(spark, this, ScriptedDice(faces.toList())).let { it.events to it.next }

class SparkTakenTest {
    @Test
    fun `a goblin failing its save takes the radiant spark whole`() {
        // Given
        val expected = PAID + theGoblinSaving(3) + theGoblinTaking(8) to DONE

        // When
        val actual = theClericFacing().taking(usingARadiantSpark(GOBLIN), 5, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin saving takes half of an odd spark, rounded down`() {
        // Given
        val expected = PAID + theGoblinSaving(18) + theGoblinTaking(3) to DONE

        // When
        val actual = theClericFacing().taking(usingARadiantSpark(GOBLIN), 4, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin saving takes half of an even spark`() {
        // Given
        val expected = PAID + theGoblinSaving(18) + theGoblinTaking(4) to DONE

        // When
        val actual = theClericFacing().taking(usingARadiantSpark(GOBLIN), 5, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that comes to the dc exactly succeeds`() {
        // Given
        val expected = PAID + theGoblinSaving(13) + theGoblinTaking(4) to DONE

        // When
        val actual = theClericFacing().taking(usingARadiantSpark(GOBLIN), 5, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save one short of the dc fails`() {
        // Given
        val expected = PAID + theGoblinSaving(12) + theGoblinTaking(8) to DONE

        // When
        val actual = theClericFacing().taking(usingARadiantSpark(GOBLIN), 5, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the necrotic spark deals as much on a failure`() {
        // Given
        val expected = PAID + theGoblinSaving(10) + theGoblinTaking(9, DamageType.Necrotic) to DONE

        // When
        val actual = theClericFacing().taking(usingANecroticSpark(GOBLIN), 6, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the necrotic spark deals half on a success`() {
        // Given
        val expected = PAID + theGoblinSaving(20) + theGoblinTaking(2, DamageType.Necrotic) to DONE

        // When
        val actual = theClericFacing().taking(usingANecroticSpark(GOBLIN), 1, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spark that takes the goblin's last hit points defeats it`() {
        // Given
        val defeated = Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN))
        val expected = PAID + theGoblinSaving(2) + theGoblinTaking(8) + defeated to DONE

        // When
        val actual = theClericFacing(aGoblin(hp = 3)).taking(usingARadiantSpark(GOBLIN), 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin resisting radiant damage halves the half it takes on a success`() {
        // Given
        val expected = PAID + theGoblinSaving(18) + theGoblinTaking(1) to DONE

        // When
        val actual = theClericFacing(aGoblin(statBlock = testMonster("radiant-resistant")))
            .taking(usingARadiantSpark(GOBLIN), 4, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin resisting radiant damage halves the whole on a failure`() {
        // Given
        val expected = PAID + theGoblinSaving(2) + theGoblinTaking(3) to DONE

        // When
        val actual = theClericFacing(aGoblin(statBlock = testMonster("radiant-resistant")))
            .taking(usingARadiantSpark(GOBLIN), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the necrotic spark is whole on a goblin resisting only radiant damage`() {
        // Given
        val expected = PAID + theGoblinSaving(2) + theGoblinTaking(7, DamageType.Necrotic) to DONE

        // When
        val actual = theClericFacing(aGoblin(statBlock = testMonster("radiant-resistant")))
            .taking(usingANecroticSpark(GOBLIN), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to radiant damage takes none`() {
        // Given
        val expected = PAID + theGoblinSaving(18) to DONE

        // When
        val actual = theClericFacing(aGoblin(statBlock = testMonster("radiant-immune")))
            .taking(usingARadiantSpark(GOBLIN), 4, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden cleric gives itself away before the goblin saves`() {
        // Given
        val hidden = theClericAt(2, effects = hiding(PLAYER))
        val givenAway = Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null))
        val expected = PAID + givenAway + theGoblinSaving(3) + theGoblinTaking(8) to DONE

        // When
        val actual = theClericFacing(cleric = hidden).taking(usingARadiantSpark(GOBLIN), 5, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodging goblin saves with one d20, as dodging helps only dexterity saves`() {
        // Given
        val expected = PAID + theGoblinSaving(3) + theGoblinTaking(8) to DONE

        // When
        val actual = theClericFacing(aGoblin(effects = listOf(tookThe(Tactic.Dodge, GOBLIN)))).taking(usingARadiantSpark(GOBLIN), 5, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one use already spent the spark spends the last`() {
        // Given
        val expected = PAID + theGoblinSaving(3) + theGoblinTaking(8) to DONE

        // When
        val actual = theClericFacing(cleric = theClericAt(2, spent = usesSpent("cleric-channel-divinity" to 1)))
            .taking(usingARadiantSpark(GOBLIN), 5, 3)

        // Then
        assertEquals(expected, actual)
    }
}
