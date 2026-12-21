package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HEX
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Hex cast by the warlock companion on 5,5 at the goblin warrior beside it on 5,4 (another on 9,5): it spends the Bonus
// Action and the warlock's slot, begins Concentration and curses the goblin with 1d6 Necrotic on the warlock's hits for
// an hour at most; then the warlock picks which of the six abilities the curse hinders, the goblin's checks with it at
// Disadvantage for as long. A companion picks Strength, the first offered; for the player the pick is no tactic.

private val CURSING = DndFrame.TakeAction(ALLY, TurnChoice.Cast(HEX.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(10))))

private fun theWarlockBesideTwoGoblins(warlock: Actor = aHexingWarlock(), goblin: Actor = aGoblin()) =
    theCompanionAmong(warlock, goblin to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 5))

private fun own(event: DndEvent): Occurrence<DndEvent> = Occurrence.Own(event)

class HexCastTest {
    @Test
    fun `cast with the bonus action and the warlock's slot it curses the goblin while the warlock concentrates`() {
        // Given
        val expected = listOf(
            own(DndEvent.BudgetSpent(ALLY, Actor.Budget.Part.BonusAction)),
            own(DndEvent.ResourceSpent(ALLY, Actor.Resource.SpellSlot(1), 1)),
            own(DndEvent.OncePerTurnUsed(ALLY, Actor.TurnMark.of("slotSpent"))),
            own(DndEvent.ConcentrationStarted(ALLY, HEXING)),
            own(DndEvent.EffectAdded(GOBLIN, hexedInRound())),
        )

        // When
        val actual = theWarlockBesideTwoGoblins().played(CURSING, rules = HEX_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warlock is then asked which of the six abilities the curse hinders on the goblin`() {
        // Given
        val expected = ChooseHindrance(ALLY, HEXING, GOBLIN, Ability.entries)

        // When
        val actual = theWarlockBesideTwoGoblins().played(CURSING, rules = HEX_RULES).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ability is offered by its name`() {
        // Given
        val expected = listOf("Strength", "Dexterity", "Constitution", "Intelligence", "Wisdom", "Charisma")

        // When
        val actual = ChooseHindrance(ALLY, HEXING, GOBLIN, Ability.entries).options.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hindering dexterity puts disadvantage on the goblin's dexterity checks for as long as the curse`() {
        // Given
        val cursed = theWarlockBesideTwoGoblins(aWarlockHexing(), aGoblin(effects = listOf(hexedInRound())))
        val expected = listOf(own(DndEvent.EffectAdded(GOBLIN, hinderedInRound(Ability.Dexterity))))

        // When
        val actual = cursed.played(DndFrame.Hinder(ALLY, HEXING, GOBLIN, Ability.Dexterity), rules = HEX_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's curse hinders strength, the first offered`() {
        // Given
        val cursed = theWarlockBesideTwoGoblins(aWarlockHexing(), aGoblin(effects = listOf(hexedInRound())))
        val choice = ChooseHindrance(ALLY, HEXING, GOBLIN, Ability.entries)
        val decision = Decision("dnd5.5e:option:goblin", ALLY, "Which effect on goblin?", choice.options, choice)
        val expected = Option.Id("Strength")

        // When
        val actual = HEX_RULES.policy(decision, cursed, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ability a curse hinders is no tactic the bot is told`() {
        // Given
        val choice = ChooseHindrance(ALLY, HEXING, GOBLIN, Ability.entries)
        val decision = Decision("dnd5.5e:option:goblin", ALLY, "Which effect on goblin?", choice.options, choice)
        val expected: Option.Id? = null

        // When
        val actual = HEX_RULES.tactical(decision, theWarlockBesideTwoGoblins(), noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warlock's crossbow hit on the cursed goblin deals 1d6 necrotic after its piercing`() {
        // Given
        val cursed = theCompanionAmong(aWarlockHexing(), aGoblin(effects = listOf(hexedInRound()), hp = 20) to Square(5, 1))
        val expected = listOf(
            own(DndEvent.Damaged(GOBLIN, 6, false, false, DamageType.Piercing)),
            own(DndEvent.Damaged(GOBLIN, 4, false, false, DamageType.Necrotic)),
        )

        // When
        val actual = cursed.played(DndFrame.AttackRoll(ALLY, KnownAction.Id.Wielded(srdItem("light-crossbow")), GOBLIN), 15, 5, 4, rules = HEX_RULES)
            .events.filter { it is Occurrence.Own && it.event is DndEvent.Damaged }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pick is asked as the option decision on the goblin, of the warlock`() {
        // Given
        val expected = listOf("dnd5.5e:option:goblin" to ALLY)

        // When
        val actual = HEX_RULES.runFrame(CURSING, theWarlockBesideTwoGoblins(), noDice()).next
            .filterIsInstance<Next.Ask<DndFrame, DndResume>>().map { it.decision.id to it.decision.actor }

        // Then
        assertEquals(expected, actual)
    }
}
