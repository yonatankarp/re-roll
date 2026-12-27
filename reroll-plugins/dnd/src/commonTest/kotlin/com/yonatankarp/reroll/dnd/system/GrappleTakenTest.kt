package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Grappling and shoving spend the action: the target saves with the better of its Strength and Dexterity (a goblin
// warrior's Dexterity, +2) against 8, the attacker's Strength modifier and its proficiency bonus, or is Grappled, falls
// Prone, or is pushed 5 feet away; then the attacker is done with its action. The player on 5,5 and the goblin on 5,4.

private val PLAYER = ActorId.PLAYER
private val DONE = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))
private val SPENT = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))

private fun dexterity(dc: Int, natural: Int, total: Int, by: ActorId = GOBLIN) = Occurrence.Own(aSave(by, Ability.Dexterity, dc, natural, total))

private fun effectOn(on: ActorId, source: String, condition: Condition) = Occurrence.Own(
    DndEvent.EffectAdded(
        on, ActiveEffect(ActiveEffect.Source.of(source), PLAYER, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.UntilEnded),
    ),
)

private fun DndState.taking(choice: TurnChoice, vararg faces: Int) =
    TACTIC_RULES.runFrame(DndFrame.TakeAction(PLAYER, choice), this, ScriptedDice(faces.toList())).let { it.events to it.next }

private fun theFighterBeside(goblin: Actor = aGoblin(), pregen: Pregen = SRD_FIGHTER) =
    anArena(thePlayer(pregen) to Square(5, 5), goblin to Square(5, 4))

class GrappleTakenTest {
    @Test
    fun `a goblin failing its save is grappled`() {
        // Given
        val expected = listOf(SPENT, dexterity(13, 10, 12), effectOn(GOBLIN, "tactic:grapple", Condition.Grappled)) to DONE

        // When
        val actual = theFighterBeside().taking(TurnChoice.Grapple(GOBLIN, Dc.of(13)), 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin meeting the dc stays free`() {
        // Given
        val expected = listOf(SPENT, dexterity(13, 11, 13)) to DONE

        // When
        val actual = theFighterBeside().taking(TurnChoice.Grapple(GOBLIN, Dc.of(13)), 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned goblin fails without a roll and is grappled`() {
        // Given
        val stunned = aGoblin(effects = listOf(given(Condition.Stunned, by = PLAYER)))
        val expected = listOf(SPENT, effectOn(GOBLIN, "tactic:grapple", Condition.Grappled)) to DONE

        // When
        val actual = theFighterBeside(stunned).taking(TurnChoice.Grapple(GOBLIN, Dc.of(13)), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin chief saves with its dexterity too`() {
        // Given
        val chief = aGoblin(REARGUARD_CHIEF, statBlock = GOBLIN_CHIEF)
        val expected = listOf(
            SPENT, dexterity(13, 9, 11, REARGUARD_CHIEF), effectOn(REARGUARD_CHIEF, "tactic:grapple", Condition.Grappled),
        ) to DONE

        // When
        val actual = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), chief to Square(5, 4))
            .taking(TurnChoice.Grapple(REARGUARD_CHIEF, Dc.of(13)), 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shove prone the goblin fails knocks it prone`() {
        // Given
        val expected = listOf(SPENT, dexterity(13, 5, 7), effectOn(GOBLIN, "tactic:shove", Condition.Prone)) to DONE

        // When
        val actual = theFighterBeside().taking(TurnChoice.Shove(GOBLIN, TurnChoice.Shove.How.Prone, Dc.of(13)), 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shove prone the goblin saves against does nothing`() {
        // Given
        val expected = listOf(SPENT, dexterity(13, 15, 17)) to DONE

        // When
        val actual = theFighterBeside().taking(TurnChoice.Shove(GOBLIN, TurnChoice.Shove.How.Prone, Dc.of(13)), 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shove away the goblin fails pushes it 5 feet, spending none of its movement`() {
        // Given
        val expected = listOf(SPENT, dexterity(13, 5, 7), Occurrence.Own(DndEvent.Moved(GOBLIN, Square(5, 3), 0, listOf(Square(5, 4), Square(5, 3))))) to DONE

        // When
        val actual = theFighterBeside().taking(TurnChoice.Shove(GOBLIN, TurnChoice.Shove.How.Away, Dc.of(13)), 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shove away into a wall moves the goblin nowhere`() {
        // Given
        val wall = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(5, 3)))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4), terrain = wall)
        val expected = listOf(SPENT, dexterity(13, 5, 7)) to DONE

        // When
        val actual = fight.taking(TurnChoice.Shove(GOBLIN, TurnChoice.Shove.How.Away, Dc.of(13)), 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin as strong as it is quick saves with its strength`() {
        // Given
        val expected = listOf(
            SPENT, Occurrence.Own(aSave(GOBLIN, Ability.Strength, 13, 5, 7)), effectOn(GOBLIN, "tactic:shove", Condition.Prone),
        ) to DONE

        // When
        val actual = theFighterBeside(aBruteGoblin()).taking(TurnChoice.Shove(GOBLIN, TurnChoice.Shove.How.Prone, Dc.of(13)), 5)

        // Then
        assertEquals(expected, actual)
    }
}
