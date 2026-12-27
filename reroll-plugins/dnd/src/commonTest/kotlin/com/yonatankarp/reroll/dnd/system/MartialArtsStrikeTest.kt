package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.MARTIAL_ARTS
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Martial Arts' Bonus Unarmed Strike (SRD 5.2.1 Monk, Martial Arts): offered with the Bonus Action at a foe in reach
// only while the monk wears no armour, holds no Shield and wields only Monk weapons, whatever it holds counted; taken,
// it spends the Bonus Action and rolls an Unarmed Strike, unless armour, a Shield or a weapon bars it by then. The monk
// on 0,0 beside a goblin on 1,0.

private val PLAYER = ActorId.PLAYER

private val STRIKE = TurnChoice.UseFeature(
    PLAYER, MARTIAL_ARTS.id, 0, "Martial Arts", TurnChoice.UseFeature.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)),
)

/** The monk's Bonus Unarmed Strike taken in [fight]: what it logs, and what runs next. */
private fun DndState.striking() =
    THE_RULES.runFrame(DndFrame.TakeAction(PLAYER, STRIKE), this, ScriptedDice(emptyList())).let { it.events to it.next }

private val BONUS_ACTION_TAKEN = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction))

class MartialArtsStrikeTest {
    @Test
    fun `a monk with nothing in hand is offered its bonus unarmed strike`() {
        // Given
        val expected = listOf(bonusStrikeAt())

        // When
        val actual = featuresOffered(aMonkCarrying())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a simple weapon or a light martial weapon in hand keeps the bonus unarmed strike`() {
        // Given
        val expected = listOf(listOf(bonusStrikeAt()), listOf(bonusStrikeAt()))

        // When
        val actual = listOf(aMonkCarrying("dagger", "mace"), aMonkCarrying("shortsword")).map(::featuresOffered)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no bonus unarmed strike in armour or with a shield`() {
        // Given
        val expected = listOf(emptyList<String>(), emptyList())

        // When
        val actual = listOf(aMonkCarrying("leather-armor"), aMonkCarrying("shield")).map(::featuresOffered)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no bonus unarmed strike while a martial weapon without light is in hand beside a monk weapon`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(aMonkCarrying("dagger", "longsword"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour stowed bars nothing and the same armour donned bars the strike`() {
        // Given
        val expected = listOf(listOf(bonusStrikeAt()), emptyList())

        // When
        val actual = listOf(aMonkCarrying("leather-armor", stowed = listOf("leather-armor")), aMonkCarrying("leather-armor"))
            .map(::featuresOffered)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no bonus unarmed strike once the bonus action is spent`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(aMonkCarrying(budget = BONUS_ACTION_SPENT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bonus unarmed strike takes the bonus action and rolls an unarmed strike at the goblin`() {
        // Given
        val expected = listOf(BONUS_ACTION_TAKEN) to listOf(
            Next.Run(DndFrame.AttackRoll(PLAYER, KnownAction.Id.UnarmedStrike, GOBLIN)),
            Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)),
        )

        // When
        val actual = aMonkCarrying("dagger").striking()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus unarmed strike made in armour rolls nothing`() {
        // Given: a strike chosen before the armour went on
        val expected = listOf(BONUS_ACTION_TAKEN) to listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))

        // When
        val actual = aMonkCarrying("leather-armor").striking()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk's grapple dc uses dexterity out of armour and strength in it`() {
        // Given: 8, +2 proficiency and +3 Dexterity; in armour Strength's +0
        val expected = listOf(13, 10)

        // When
        val actual = listOf(theMonkCarrying(emptyList()), theMonkCarrying(items("leather-armor")))
            .map { it.unarmedDc(SRD_RULEBOOK).value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden monk stays hidden until its bonus unarmed strike is rolled`() {
        // Given: the attack roll ends the hiding, after its Advantage, as for any attack
        val expected = listOf(BONUS_ACTION_TAKEN)

        // When
        val hidden = aMonkCarrying().let { fight ->
            DndState(fight.actors.values.map { if (it.id == PLAYER) it.copy(effects = hiding(PLAYER)) else it }, fight.gold, fight.difficulty, fight.combat)
        }
        val actual = hidden.striking().first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue's off-hand club keeps its strength, dexterity being only a monk's to swing it with`() {
        // Given: Strength 8 to Dexterity 17; the club's d4 shows 3 both times Savage Attacker rolls it, and the
        // off-hand attack keeps only a negative modifier, Strength's -1
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 2, critical = false, massive = false, type = DamageType.Bludgeoning)))
        val rogue = aSkirmish(thePlayer(SRD_ROGUE).copy(inventory = Actor.Inventory(items("club", "club"), emptyList())))

        // When
        val hit = DndFrame.ApplyHit(PLAYER, swinging("club"), GOBLIN, critical = false, edge = Edge.None, withoutModifier = true)
        val actual = MASTERY_RULES.runFrame(hit, rogue, ScriptedDice(listOf(3, 3))).events
            .filter { it is Occurrence.Own && it.event is DndEvent.Damaged }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk's off-hand club leaves out its dexterity, the ability it is swung with`() {
        // Given: Dexterity 16 to Strength 10; the club's d4 rises to the d6, which shows 1 both times
        // Savage Attacker rolls it, and the off-hand attack adds no modifier
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 1, critical = false, massive = false, type = DamageType.Bludgeoning)))

        // When
        val hit = DndFrame.ApplyHit(PLAYER, swinging("club"), GOBLIN, critical = false, edge = Edge.None, withoutModifier = true)
        val actual = MASTERY_RULES.runFrame(hit, aMonkCarrying("club", "club"), ScriptedDice(listOf(1, 1))).events
            .filter { it is Occurrence.Own && it.event is DndEvent.Damaged }

        // Then
        assertEquals(expected, actual)
    }
}
