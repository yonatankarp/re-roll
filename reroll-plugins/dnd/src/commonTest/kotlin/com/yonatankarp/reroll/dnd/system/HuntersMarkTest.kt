package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Hunter's Mark cast with a slot, and the ranger's hits on the goblin it marks: its rapier (1d8 and 3, against Armor
// Class 15) deals 1d6 Force more, rolled after the rapier's die and dealt after it, both doubled on a Critical Hit. The
// mark is the ranger's alone: its hits on another foe, and an ally's on the marked goblin, deal no more. A mark of the
// weapon's own type is dealt apart from it, and two effects of one mark deal its dice once.

private val PLAYER = ActorId.PLAYER

private val HEAVY_CROSSBOW = KnownAction.Id.Wielded(srdItem("heavy-crossbow"))

private val THE_GOBLIN = TurnChoice.Cast(HUNTERS_MARK.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(10)))

private fun damaged(target: ActorId, amount: Int, type: DamageType, critical: Boolean = false): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(target, amount, critical, false, type))

/** The damage [attacker]'s attack with [action] at [target] deals on d20 and damage dice showing [faces], and who drops. */
private fun DndState.dealing(attacker: ActorId, action: KnownAction.Id, target: ActorId, vararg faces: Int) =
    played(DndFrame.AttackRoll(attacker, action, target), *faces, rules = RANGER_RULES).events.filter {
        it is Occurrence.Told || (it is Occurrence.Own && it.event is DndEvent.Damaged)
    }

class HuntersMarkTest {
    @Test
    fun `cast with a slot it spends the bonus action and the slot and marks the goblin while the ranger concentrates`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)), slotSpent(1), THE_TURNS_SLOT,
            Occurrence.Own(DndEvent.ConcentrationStarted(PLAYER, MARKING)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, MARKED_BY_THE_RANGER)),
        )

        // When
        val actual = theRangerBesideTheGoblins().played(DndFrame.TakeAction(PLAYER, THE_GOBLIN), rules = RANGER_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ranger's rapier hit on the marked goblin deals 1d6 force after its piercing`() {
        // Given
        val expected = listOf(damaged(GOBLIN, 8, DamageType.Piercing), damaged(GOBLIN, 4, DamageType.Force), defeated(GOBLIN))

        // When
        val actual = theRangerAndItsMarkedGoblin().dealing(PLAYER, RAPIER, GOBLIN, 15, 5, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit doubles the mark's dice as it does the rapier's`() {
        // Given
        val expected = listOf(
            damaged(GOBLIN, 14, DamageType.Piercing, critical = true), defeated(GOBLIN),
            damaged(GOBLIN, 7, DamageType.Force, critical = true),
        )

        // When
        val actual = theRangerAndItsMarkedGoblin().dealing(PLAYER, RAPIER, GOBLIN, 20, 5, 6, 4, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ranged hit on the marked goblin deals the mark too`() {
        // Given
        val fight = anArena(
            aRangerMarking() to Square(5, 5), aGoblin(effects = listOf(MARKED_BY_THE_RANGER)) to Square(5, 1),
            aGoblin(GOBLIN_2) to Square(9, 5),
        )
        val expected = listOf(damaged(GOBLIN, 8, DamageType.Piercing), damaged(GOBLIN, 4, DamageType.Force), defeated(GOBLIN))

        // When
        val actual = fight.dealing(PLAYER, HEAVY_CROSSBOW, GOBLIN, 15, 5, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ranger's hit on a foe it has not marked deals no more`() {
        // Given
        val fight = anArena(
            aRangerMarking() to Square(5, 5), aGoblin(effects = listOf(MARKED_BY_THE_RANGER)) to Square(5, 4),
            aGoblin(GOBLIN_2) to Square(5, 6),
        )
        val expected = listOf(damaged(GOBLIN_2, 8, DamageType.Piercing))

        // When
        val actual = fight.dealing(PLAYER, RAPIER, GOBLIN_2, 15, 5, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally's hit on the goblin the ranger marked deals no more`() {
        // Given
        val fight = anArena(
            aRangerMarking() to Square(5, 5), aGoblin(effects = listOf(MARKED_BY_THE_RANGER)) to Square(5, 4),
            aCompanion(carrying = listOf(srdItem("longsword"))) to Square(6, 4),
        )
        val expected = listOf(damaged(GOBLIN, 8, DamageType.Slashing))

        // When
        val actual = fight.dealing(ALLY, KnownAction.Id.Wielded(srdItem("longsword")), GOBLIN, 15, 5, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark of the weapon's own damage type is dealt apart from it`() {
        // Given
        val piercingMark = MARKED_BY_THE_RANGER.copy(
            what = ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Piercing)),
        )
        val fight = theRangerBesideTheGoblins(aRangerMarking(), aGoblin(effects = listOf(piercingMark), hp = 20))
        val expected = listOf(damaged(GOBLIN, 8, DamageType.Piercing), damaged(GOBLIN, 4, DamageType.Piercing))

        // When
        val actual = fight.dealing(PLAYER, RAPIER, GOBLIN, 15, 5, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two effects of one mark deal its dice once`() {
        // Given
        val fight = theRangerBesideTheGoblins(aRangerMarking(), aGoblin(effects = listOf(MARKED_BY_THE_RANGER, MARKED_BY_THE_RANGER), hp = 20))
        val expected = listOf(damaged(GOBLIN, 8, DamageType.Piercing), damaged(GOBLIN, 4, DamageType.Force))

        // When
        val actual = fight.dealing(PLAYER, RAPIER, GOBLIN, 15, 5, 4, 6)

        // Then
        assertEquals(expected, actual)
    }
}
