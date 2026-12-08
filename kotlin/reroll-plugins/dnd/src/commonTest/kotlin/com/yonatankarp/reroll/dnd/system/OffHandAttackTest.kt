package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.roguePregenFightingWithTwoWeapons
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The off-hand attack taken: an attack with a Light weapon marks the turn, the off-hand attack spends the Bonus Action
// or Nick's use and deals no damage from the ability modifier, unless with Two-Weapon Fighting, and one still to make
// keeps the turn open. The rogue (or fighter) on 5,5 and a goblin warrior beside it on 5,4.

private val PLAYER = ActorId.PLAYER
private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

/** The off-hand attack with the srd52 [weapon] at the goblin, then whether the fight is over and the turn goes on. */
private fun offHandAttack(weapon: String, withoutModifier: Boolean = true) = listOf(
    Next.Run(DndFrame.AttackRoll(PLAYER, KnownAction.Id.Wielded(srdItem(weapon)), GOBLIN, withoutModifier)),
    Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)),
)

class OffHandAttackTest {
    @Test
    fun `a rogue's shortsword attack marks the turn for the off-hand`() {
        // Given
        val fight = theRogueAfter(listOf("shortsword", "shortsword"), budget = Actor.Budget.Whole)
        val choice = TurnChoice.Use(SHORTSWORD, GOBLIN, UNHURT)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, SHORTSWORD_SWUNG)),
        )

        // When
        val actual = fight.taking(PLAYER, choice).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shortbow, no light weapon, marks nothing`() {
        // Given
        val fight = theRogueAfter(listOf("shortsword", "shortbow"), budget = Actor.Budget.Whole)
        val expected = listOf(Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)))

        // When
        val actual = fight.taking(PLAYER, TurnChoice.Use(SHORTBOW, GOBLIN, UNHURT)).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's off-hand attack spends its bonus action and leaves out its modifier`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("offhand"))),
        ) to offHandAttack("shortsword")

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG)
            .taking(PLAYER, TurnChoice.OffHand(SHORTSWORD, GOBLIN, UNHURT, nick = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's off-hand dagger with nick costs only nick's use`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("mastery:nick"))),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("offhand"))),
        ) to offHandAttack("dagger")

        // When
        val actual = theFighterAfter(listOf("dagger", "dagger"), DAGGER_SWUNG)
            .taking(PLAYER, TurnChoice.OffHand(DAGGER, GOBLIN, UNHURT, nick = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue fighting with two weapons keeps its modifier off-hand`() {
        // Given
        val styled = thePlayer(SRD_ROGUE).copy(build = roguePregenFightingWithTwoWeapons().built())
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("offhand"))),
        ) to offHandAttack("shortsword", withoutModifier = false)

        // When
        val actual = aPlayerAfterItsAttack(styled, listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG)
            .taking(PLAYER, TurnChoice.OffHand(SHORTSWORD, GOBLIN, UNHURT, nick = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an off-hand attack to make keeps the turn open after the action`() {
        // Given
        val held = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG).withPlayer {
            it.copy(effects = listOf(given(Condition.Grappled, by = GOBLIN)))
        }
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = TACTIC_RULES.runFrame(DndFrame.AfterAction(PLAYER), held, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no light weapon swung the held rogue's turn ends after the action`() {
        // Given
        val held = theRogueAfter(listOf("shortsword", "shortsword")).withPlayer {
            it.copy(effects = listOf(given(Condition.Grappled, by = GOBLIN)))
        }
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = TACTIC_RULES.runFrame(DndFrame.AfterAction(PLAYER), held, noDice()).events

        // Then
        assertEquals(expected, actual)
    }
}
