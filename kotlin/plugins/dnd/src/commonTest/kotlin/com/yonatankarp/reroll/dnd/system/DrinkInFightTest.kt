package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER

private val POTIONS = listOf(SrdItems.potionOfHealing, SrdItems.potionOfHealing)

private val DRINKING = DndFrame.TakeAction(PLAYER, DRINK_A_POTION)

private val BONUS_ACTION_USED = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction))

private val POTION_USED = Occurrence.Own(DndEvent.ItemUsed(PLAYER, SrdItems.potionOfHealing))

class DrinkInFightTest {
    @Test
    fun `drinking spends the Bonus Action, heals, and uses up the potion`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4) })
        val expected = listOf(BONUS_ACTION_USED, Occurrence.Own(DndEvent.Healed(PLAYER, 7)), POTION_USED)

        // When
        val actual = skirmish.running(DRINKING, ScriptedDice(listOf(2, 3))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing past the maximum is lost`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 11) })
        val expected = listOf(BONUS_ACTION_USED, Occurrence.Own(DndEvent.Healed(PLAYER, 1)), POTION_USED)

        // When
        val actual = skirmish.running(DRINKING, ScriptedDice(listOf(4, 4))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while something stops it healing the drinker rolls nothing and the potion is wasted`() {
        // Given
        val noHealing = ActiveEffect(
            ActiveEffect.Source.of("test:wound"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoHealing),
            ActiveEffect.Lasts.UntilEnded,
        )
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4, effects = listOf(noHealing)) })
        val expected = listOf(BONUS_ACTION_USED, POTION_USED)

        // When
        val actual = skirmish.running(DRINKING, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after drinking, whether the fight is over is checked, then whether the turn goes on`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4) })
        val expected = listOf(DndFrame.CheckCombatEnd, DndFrame.AfterAction(PLAYER))

        // When
        val actual = skirmish.running(DRINKING, ScriptedDice(listOf(2, 3))).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action left the drinker's turn goes on, with no potion to drink`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4) })
        val drank = skirmish.after(skirmish.running(DRINKING, ScriptedDice(listOf(2, 3))).events)
        val expected = Pair("dnd5.5e:turn:player:1:a0", false)

        // When
        val decision = checkNotNull(THE_RULES.nextDecision(drank))
        val actual = Pair(decision.id, decision.options.any { it.id.value.startsWith("item:") })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent the drinker's turn ends once it has drunk`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4, budget = ACTION_SPENT) })
        val drank = skirmish.after(skirmish.running(DRINKING, ScriptedDice(listOf(2, 3))).events)
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = drank.running(DndFrame.AfterAction(PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt wizard with its action spent waits on the potion it could drink`() {
        // Given
        val potion = listOf(SrdItems.potionOfHealing)
        val skirmish = aSkirmish(aHero(SRD_WIZARD, potion) { it.copy(hp = 3, budget = ACTION_SPENT) })
        val expected = Pair(emptyList<Occurrence<DndEvent>>(), listOf("item:${SrdItems.potionOfHealing}|player", "pass"))

        // When
        val after = skirmish.running(DndFrame.AfterAction(PLAYER)).events
        val actual = Pair(after, checkNotNull(THE_RULES.nextDecision(skirmish.after(after))).options.map { it.id.value })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard at full health with its action spent still waits while a potion is at hand`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_WIZARD, listOf(SrdItems.potionOfHealing)) { it.copy(budget = ACTION_SPENT) })
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = skirmish.running(DndFrame.AfterAction(PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard with its action spent and no potion ends its turn`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_WIZARD) { it.copy(hp = 3, budget = ACTION_SPENT) })
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = skirmish.running(DndFrame.AfterAction(PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard with its action spent and its potion in the pack ends its turn`() {
        // Given
        val potion = listOf(SrdItems.potionOfHealing)
        val skirmish = aSkirmish(aHero(SRD_WIZARD, potion, stowed = potion) { it.copy(hp = 3, budget = ACTION_SPENT) })
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = skirmish.running(DndFrame.AfterAction(PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }
}
