package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A thrown weapon leaves the hand once the attack is rolled and lands where its target stands, hit or miss: on the
// thrower's own square when the target has none, and on the grid's first with neither. The wizard (dagger and shortbow)
// on 5,5 and a goblin warrior 20 feet off on 5,9.

private val PLAYER = ActorId.PLAYER
private val THE_DAGGER = srdItem("dagger")

private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

/** The mark a throw of the dagger, a Light weapon, leaves on the turn. */
private val THREW_A_LIGHT_WEAPON =
    Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.LightAttack(KnownAction.Id.Thrown(srdItem("dagger")))))

private fun theWizardAndAGoblin() = anArena(thePlayer(SRD_WIZARD) to Square(5, 5), aGoblin() to Square(5, 9))

private fun DndState.throwing() =
    TACTIC_RULES.runFrame(DndFrame.ThrowWeapon(PLAYER, THE_DAGGER, GOBLIN), this, noDice()).events

private fun landed(at: Square) = listOf(Occurrence.Own(DndEvent.WeaponThrown(PLAYER, THE_DAGGER, at)))

class ThrowTest {
    @Test
    fun `throwing the dagger spends the action and marks a light weapon thrown, rolls, then lets the dagger go`() {
        // Given
        val choice = TurnChoice.Use(THROWN_DAGGER, GOBLIN, UNHURT)
        val expected = listOf(Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)), THREW_A_LIGHT_WEAPON) to listOf(
            Next.Run(DndFrame.AttackRoll(PLAYER, THROWN_DAGGER, GOBLIN)),
            Next.Run(DndFrame.ThrowWeapon(PLAYER, THE_DAGGER, GOBLIN)),
            Next.Run(DndFrame.CheckCombatEnd),
            Next.Run(DndFrame.AfterAction(PLAYER)),
        )

        // When
        val actual = theWizardAndAGoblin().taking(PLAYER, choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabbing with the dagger keeps it in hand`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 5), aGoblin() to Square(5, 4))
        val choice = TurnChoice.Use(DAGGER, GOBLIN, UNHURT)
        val expected = listOf(
            Next.Run(DndFrame.AttackRoll(PLAYER, DAGGER, GOBLIN)), Next.Run(DndFrame.CheckCombatEnd),
            Next.Run(DndFrame.AfterAction(PLAYER)),
        )

        // When
        val actual = fight.taking(PLAYER, choice).second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dagger lands on the goblin's square`() {
        // Given
        val expected = landed(Square(5, 9))

        // When
        val actual = theWizardAndAGoblin().throwing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `thrown at a goblin with no square the dagger lands on the wizard's`() {
        // Given
        val expected = landed(Square(5, 5))

        // When
        val actual = theWizardAndAGoblin().withoutSquare(GOBLIN).throwing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with neither on a square the dagger lands on the grid's first`() {
        // Given
        val expected = landed(Square(0, 0))

        // When
        val actual = theWizardAndAGoblin().withoutSquare(GOBLIN).withoutSquare(PLAYER).throwing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger no longer carried is not thrown`() {
        // Given
        val fight = theWizardAndAGoblin().withPlayer {
            it.copy(inventory = Actor.Inventory(listOf(srdItem("shortbow")), emptyList()))
        }
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.throwing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger stowed in the pack is not thrown`() {
        // Given
        val fight = theWizardAndAGoblin().withPlayer {
            it.copy(inventory = Actor.Inventory(it.inventory.items, listOf(THE_DAGGER)))
        }
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.throwing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's thrown dagger hits, then lands, and its turn goes on`() {
        // Given
        val choice = TurnChoice.Use(THROWN_DAGGER, GOBLIN, UNHURT)
        val threw = DndFrame.TakeAction(PLAYER, choice)
        val expected = listOf(
            FrameRun(threw, listOf(Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)), THREW_A_LIGHT_WEAPON)),
            FrameRun(DndFrame.AttackRoll(PLAYER, THROWN_DAGGER, GOBLIN), listOf(reported(PLAYER, THROWN_DAGGER, 15, 19, GOBLIN, 15, A_HIT))),
            FrameRun(
                DndFrame.ApplyHit(PLAYER, THROWN_DAGGER, GOBLIN, critical = false, edge = Edge.None),
                listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 5, critical = false, massive = false, type = DamageType.Piercing))),
            ),
            FrameRun(DndFrame.CheckCombatEnd, emptyList()),
            FrameRun(DndFrame.ThrowWeapon(PLAYER, THE_DAGGER, GOBLIN), landed(Square(5, 9))),
            FrameRun(DndFrame.CheckCombatEnd, emptyList()),
            FrameRun(DndFrame.AfterAction(PLAYER), emptyList()),
        ) to null

        // When
        val actual = theWizardAndAGoblin().playedOut(threw, 15, 3)

        // Then
        assertEquals(expected, actual)
    }
}
