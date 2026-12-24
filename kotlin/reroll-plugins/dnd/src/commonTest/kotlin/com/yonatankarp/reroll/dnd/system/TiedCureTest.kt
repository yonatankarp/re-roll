package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.LESSER_RESTORATION
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Lesser Restoration on a creature that has a condition, or a modifier, lasting only while it has another condition
// from the same source and caster ("while Poisoned in this way"): ending that other ends it too; where the worst
// condition the spell could end is the one tied to another it can also end, it ends that other instead, so both go;
// where it cannot end the other, it ends the tied one alone. An effect tied to the same condition from another source
// stays, and one whose condition is already gone is ended itself. The level 3 Life cleric pregen on 5,5, a fighter ally beside it on 6,5 and a goblin on 5,3.

private val PLAYER = ActorId.PLAYER

private val PAID = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
    slotSpent(2),
    THE_TURNS_SLOT,
)

private val A_VENOM = ActiveEffect.Source.of("test:venom")

private val ANOTHER_VENOM = ActiveEffect.Source.of("test:another-venom")

/** What the goblin's venom ([from]) leaves on the ally: [what], lasting only while it has [endsWith], if any. */
private fun venoms(what: ActiveEffect.What, endsWith: Condition? = null, from: ActiveEffect.Source = A_VENOM) =
    ActiveEffect(from, GOBLIN, what, ActiveEffect.Lasts.UntilEnded, endsWith = endsWith)

private fun poisoned(from: ActiveEffect.Source = A_VENOM) = venoms(ActiveEffect.What.Has(Condition.Poisoned), from = from)

/** [condition] the venom ([from]) leaves while the ally is Poisoned by it. */
private fun whilePoisoned(condition: Condition, from: ActiveEffect.Source = A_VENOM) =
    venoms(ActiveEffect.What.Has(condition), Condition.Poisoned, from)

private fun theClericBeside(vararg effects: ActiveEffect): DndState =
    anArena(theLifeCleric() to Square(5, 5), anAlly().copy(effects = effects.toList()) to Square(6, 5), aGoblin() to Square(5, 3))

private fun DndState.restored() = ARENA_RULES.runFrame(castingAt(LESSER_RESTORATION.id, ALLY), this, ScriptedDice(emptyList())).events

private fun DndState.conditionsAfterRestoring(): List<Condition> =
    Condition.entries.filter(played(castingAt(LESSER_RESTORATION.id, ALLY)).state.actors.getValue(ALLY)::has)

private fun ended(condition: Condition) = Occurrence.Own(DndEvent.ConditionRemoved(ALLY, condition))

private fun ranOut(effect: ActiveEffect) = Occurrence.Own(DndEvent.EffectRanOut(ALLY, effect))

class TiedCureTest {
    @Test
    fun `curing the poison ends the sleep that lasts while poisoned`() {
        // Given
        val asleep = whilePoisoned(Condition.Unconscious)
        val expected = PAID + ended(Condition.Poisoned) + ranOut(asleep)

        // When
        val actual = theClericBeside(poisoned(), asleep).restored()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally cured of the poison is neither poisoned nor unconscious`() {
        // Given
        val expected = emptyList<Condition>()

        // When
        val actual = theClericBeside(poisoned(), whilePoisoned(Condition.Unconscious)).conditionsAfterRestoring()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of a paralysis that lasts while poisoned it ends the poison, so both go`() {
        // Given
        val paralyzed = whilePoisoned(Condition.Paralyzed)
        val expected = PAID + ended(Condition.Poisoned) + ranOut(paralyzed)

        // When
        val actual = theClericBeside(poisoned(), paralyzed).restored()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of a paralysis of its own beside a poison with its sleep it ends the paralysis and the poison holds the sleep`() {
        // Given
        val expected = listOf(Condition.Poisoned, Condition.Unconscious)

        // When
        val actual = theClericBeside(given(Condition.Paralyzed, GOBLIN), poisoned(), whilePoisoned(Condition.Unconscious))
            .conditionsAfterRestoring()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of a blindness of its own beside a poison with its sleep it ends the blindness alone`() {
        // Given
        val expected = PAID + ended(Condition.Blinded)

        // When
        val actual = theClericBeside(given(Condition.Blinded, GOBLIN), poisoned(), whilePoisoned(Condition.Unconscious)).restored()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blindness that lasts while charmed ends alone, as the spell cannot end the charm`() {
        // Given
        val charmed = venoms(ActiveEffect.What.Has(Condition.Charmed))
        val blinded = venoms(ActiveEffect.What.Has(Condition.Blinded), Condition.Charmed)
        val expected = PAID + ended(Condition.Blinded)

        // When
        val actual = theClericBeside(charmed, blinded).restored()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleep another venom left while poisoned by it stays when only this venom's poison was there to cure`() {
        // Given
        val otherSleep = whilePoisoned(Condition.Unconscious, ANOTHER_VENOM)
        val expected = PAID + ended(Condition.Poisoned)

        // When
        val actual = theClericBeside(poisoned(), otherSleep).restored()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleep of its own beside a poison and its tied sleep stays when the poison is cured`() {
        // Given
        val expected = listOf(Condition.Unconscious)

        // When
        val actual = theClericBeside(given(Condition.Unconscious, GOBLIN), poisoned(), whilePoisoned(Condition.Unconscious))
            .conditionsAfterRestoring()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poison from two venoms is cured with the sleep each left while poisoned`() {
        // Given
        val asleep = whilePoisoned(Condition.Unconscious)
        val otherSleep = whilePoisoned(Condition.Unconscious, ANOTHER_VENOM)
        val expected = PAID + ended(Condition.Poisoned) + ranOut(asleep) + ranOut(otherSleep)

        // When
        val actual = theClericBeside(poisoned(), asleep, poisoned(ANOTHER_VENOM), otherSleep).restored()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `curing the poison ends what keeps the ally from healing while poisoned`() {
        // Given
        val unhealing = venoms(ActiveEffect.What.Changes(Modifier.NoHealing), Condition.Poisoned)
        val expected = PAID + ended(Condition.Poisoned) + ranOut(unhealing)

        // When
        val actual = theClericBeside(poisoned(), unhealing).restored()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralysis tied to a poison the ally no longer has is ended itself`() {
        // Given
        val expected = PAID + ended(Condition.Paralyzed)

        // When
        val actual = theClericBeside(whilePoisoned(Condition.Paralyzed)).restored()

        // Then
        assertEquals(expected, actual)
    }
}
