package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The shipped wizard prepares only what its book holds, no more than its Prepared Spells column allows, and a log
// telling otherwise can't be folded, so a save holding it is refused as damaged; and the Long Rest's question of what
// to change ends, whatever the player replaced, once it keeps them, as the rules' tactics do at once.

/** The shipped wizard at level 2: its book holds six spells, and its table prepares five. */
private fun aLevel2Wizard(): DndState = aRunAs(SHIPPED_WIZARD).playing(DndEffect.LevelUp, times = 1)

/** A spell of the shipped rules no wizard's book holds. */
private val GUIDING_BOLT = Spell.Id(requireNotNull(ContentId.parse("srd52:spell/guiding-bolt")))

class PreparedAsTheBookAllowsTest {
    @Test
    fun `a wizard told it prepares all six spells of its book, where its table prepares five, can't be folded`() {
        // Given
        val wizard = aLevel2Wizard()
        val six = wizard.player.bookOf(WIZARD_CLASS).map { it.id }
        val expected = "player can't prepare $six"

        // When
        val actual = assertFailsWith<Refusal> { SHIPPED_RULES.applyEvent(wizard, DndEvent.SpellsPrepared(ActorId.PLAYER, six)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard told it prepares a spell its book does not hold can't be folded`() {
        // Given
        val wizard = aLevel2Wizard()
        val prepared = listOf(GUIDING_BOLT)
        val expected = "player can't prepare $prepared"

        // When
        val actual = assertFailsWith<Refusal> { SHIPPED_RULES.applyEvent(wizard, DndEvent.SpellsPrepared(ActorId.PLAYER, prepared)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest's question of what to change ends once the player keeps them, after replacing three times`() {
        // Given: the player replaces its first prepared spell three times, then the policy answers
        var replaced = 0
        val wizard = aLevel2Wizard()
        val expected = List(3) { "replace" } + PrepareChoice.KEEP.id.value

        // When
        val played = wizard.playing(DndEffect.LongRest) { decision, _ ->
            decision.options.getOrNull(1)?.id?.takeIf { (decision.resume as? PrepareChoice)?.mode == PrepareChoice.Mode.Change && replaced++ < 3 }
        }
        val actual = played.asked.filter { (decision, _) -> (decision.resume as? PrepareChoice)?.mode == PrepareChoice.Mode.Change }
            .map { (_, answer) -> answer.value.substringBefore(':') }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules' tactics, which the smart bot plays, keep the prepared spells after a long rest`() {
        // Given
        val wizard = aLevel2Wizard()
        val asked = wizard.playing(DndEffect.LongRest).asked.first { (decision, _) -> decision.resume is PrepareChoice }.first
        val expected: Option.Id? = PrepareChoice.KEEP.id

        // When
        val actual = SHIPPED_RULES.tactical(asked, wizard, SeededDice(RngState.fromSeed("312")))

        // Then
        assertEquals(expected, actual)
    }
}
