package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.LESSER_RESTORATION
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Lesser Restoration, a Life cleric's level 2 spell always prepared: offered with the Bonus Action and a level 2 slot
// left, the turn's slot not yet spent, at each of the cleric's side in reach of a touch, the dying included, whatever
// ails it; cast, it spends the Bonus Action, the slot and the turn's slot, gives the cleric's hiding away, then ends the
// worst of Paralyzed, Blinded, Poisoned and Deafened the creature has, every effect giving it. The level 3 Life cleric
// pregen on 5,5, a fighter ally beside it on 6,5 with the conditions the test names, and a goblin on 5,3.

private val PLAYER = ActorId.PLAYER

private const val LR_KEY = "spell:srd52:spell/lesser-restoration"

private val PAID = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
    slotSpent(2),
    THE_TURNS_SLOT,
)

private fun theClericBeside(ally: Actor, at: Square = Square(6, 5), cleric: Actor = theLifeCleric()) =
    anArena(cleric to Square(5, 5), ally to at, aGoblin() to Square(5, 3))

/** An ally on whom the goblin left [conditions]. */
private fun anAllyWith(vararg conditions: Condition, hp: Int = 12) = anAlly(hp = hp).copy(effects = conditions.map { given(it, GOBLIN) })

private fun restorationOffered(fight: DndState) =
    requireNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith(LR_KEY) }

private fun DndState.restored(target: ActorId) =
    ARENA_RULES.runFrame(castingAt(LESSER_RESTORATION.id, target), this, ScriptedDice(emptyList())).events

private fun ended(condition: Condition) = Occurrence.Own(DndEvent.ConditionRemoved(ALLY, condition))

class LesserRestorationTest {
    @Test
    fun `it is offered at the cleric and its poisoned ally beside it, in the initiative order`() {
        // Given
        val fight = theClericBeside(anAllyWith(Condition.Poisoned))
        val expected = listOf(castAt(LR_KEY, PLAYER, "24 HP"), castAt(LR_KEY, ALLY, "12 HP"))

        // When
        val actual = restorationOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 10 feet off is out of reach of a touch`() {
        // Given
        val fight = theClericBeside(anAlly(), at = Square(7, 5))
        val expected = listOf(castAt(LR_KEY, PLAYER, "24 HP"))

        // When
        val actual = restorationOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally may be touched`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 0))
        val expected = listOf(castAt(LR_KEY, PLAYER, "24 HP"), castAt(LR_KEY, ALLY, "0 HP"))

        // When
        val actual = restorationOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its level 2 slots spent it is not offered`() {
        // Given
        val fight = theClericBeside(anAlly(), cleric = theLifeCleric(spent = slotsSpent(2 to 2)))
        val expected = emptyList<Option>()

        // When
        val actual = restorationOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned ally is rid of poisoned`() {
        // Given
        val expected = PAID + ended(Condition.Poisoned)

        // When
        val actual = theClericBeside(anAllyWith(Condition.Poisoned)).restored(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of poisoned and blinded it ends blinded, the worse`() {
        // Given
        val expected = PAID + ended(Condition.Blinded)

        // When
        val actual = theClericBeside(anAllyWith(Condition.Poisoned, Condition.Blinded)).restored(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of poisoned and paralyzed it ends paralyzed, the worst`() {
        // Given
        val expected = PAID + ended(Condition.Paralyzed)

        // When
        val actual = theClericBeside(anAllyWith(Condition.Poisoned, Condition.Paralyzed)).restored(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of deafened and poisoned it ends poisoned`() {
        // Given
        val expected = PAID + ended(Condition.Poisoned)

        // When
        val actual = theClericBeside(anAllyWith(Condition.Deafened, Condition.Poisoned)).restored(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a deafened ally is rid of deafened`() {
        // Given
        val expected = PAID + ended(Condition.Deafened)

        // When
        val actual = theClericBeside(anAllyWith(Condition.Deafened)).restored(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of prone and poisoned it ends poisoned, as it cures no prone`() {
        // Given
        val expected = PAID + ended(Condition.Poisoned)

        // When
        val actual = theClericBeside(anAllyWith(Condition.Prone, Condition.Poisoned)).restored(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally with nothing it cures is cast at all the same`() {
        // Given
        val expected = PAID

        // When
        val actual = theClericBeside(anAllyWith(Condition.Prone)).restored(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally is rid of poisoned`() {
        // Given
        val expected = PAID + ended(Condition.Poisoned)

        // When
        val actual = theClericBeside(anAllyWith(Condition.Poisoned, hp = 0)).restored(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally poisoned by two is rid of both`() {
        // Given
        val twice = anAlly().copy(effects = listOf(given(Condition.Poisoned, GOBLIN), ActiveEffect(ActiveEffect.Source.of("test:other"), PLAYER, ActiveEffect.What.Has(Condition.Poisoned), ActiveEffect.Lasts.UntilEnded)))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = theClericBeside(twice).played(castingAt(LESSER_RESTORATION.id, ALLY)).state.actors.getValue(ALLY).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of poisoned and blinded the ally is left poisoned`() {
        // Given
        val expected = listOf(Condition.Poisoned)

        // When
        val after = theClericBeside(anAllyWith(Condition.Poisoned, Condition.Blinded)).played(castingAt(LESSER_RESTORATION.id, ALLY))
        val actual = Condition.entries.filter(after.state.actors.getValue(ALLY)::has)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned ally with a disease is rid of poisoned and keeps the disease`() {
        // Given
        val sick = Actor.Infection(requireNotNull(ContentId.parse("test:disease/a-fever")), onset = 0)
        val expected = listOf(sick)

        // When
        val ally = anAllyWith(Condition.Poisoned).copy(diseases = listOf(sick))
        val actual = theClericBeside(ally).played(castingAt(LESSER_RESTORATION.id, ALLY)).state.actors.getValue(ALLY).diseases

        // Then
        assertEquals(expected, actual)
    }
}
