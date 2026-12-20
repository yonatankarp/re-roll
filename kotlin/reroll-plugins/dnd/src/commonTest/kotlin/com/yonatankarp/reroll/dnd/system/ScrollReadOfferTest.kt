package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A Spell Scroll of Magic Missile on offer in a fight: to a reader with a class's Spellcasting whose class lists the
// spell, held at hand, with the action left, nothing barring spells and a foe within 120 feet; its three darts at each
// foe, chosen one by one, or each at the foe with the fewest Hit Points, wherever the reader's slots stand.

private val SCROLL_OPTION = "item:$A_SCROLL|"

/** The options of this turn that read a scroll. */
private fun Actor.readingsOffered(goblin: Int = 10, hurtGoblin: Int = 10): List<Option> =
    checkNotNull(SCROLL_RULES.nextDecision(facingTwoGoblins(this, goblin, hurtGoblin))).options.filter { it.id.value.startsWith("item:") }

private val THE_WIZARD = carrying(aWizard(1), A_SCROLL)

private val EACH_WAY = listOf(
    readingOption(GOBLIN.value, "goblin (unhurt)"),
    readingOption(GOBLIN_2.value, "goblin-2 (unhurt)"),
    readingOption("pick", "choose where 3 go"),
    readingOption("all", "lowest HP first"),
)

private val BARRED = ActiveEffect(
    ActiveEffect.Source.of("test:effect"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded,
)

class ScrollReadOfferTest {
    @Test
    fun `the wizard may send the scroll's darts at either goblin, choose where they go, or at the weakest`() {
        // Given
        val wizard = carrying(aWizard(1), SrdItems.dagger, A_SCROLL)
        val expected = listOf(
            readingOption(GOBLIN.value, "goblin (unhurt)"),
            readingOption(GOBLIN_2.value, "goblin-2 (bloodied)"),
            readingOption("pick", "choose where 3 go"),
            readingOption("all", "lowest HP first"),
        )

        // When
        val actual = wizard.readingsOffered(hurtGoblin = 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the scroll is offered where it was come by, after the dagger and before the unarmed strike and the spells`() {
        // Given
        val fight = facingTwoGoblins(carrying(aWizard(1), SrdItems.dagger, A_SCROLL), hurtGoblin = 4)
        val expected = listOf(
            "weapon:${SrdItems.dagger}|goblin", "weapon:${SrdItems.dagger}|goblin-2",
            "throw:${SrdItems.dagger}|goblin", "throw:${SrdItems.dagger}|goblin-2",
            "${SCROLL_OPTION}goblin", "${SCROLL_OPTION}goblin-2", "${SCROLL_OPTION}pick", "${SCROLL_OPTION}all",
            "unarmed-strike|goblin", "unarmed-strike|goblin-2",
        )

        // When
        val actual = fight.actionsOffered().takeWhile { !it.startsWith("spell:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard who never learned magic missile reads it, the spell being on its class's list`() {
        // Given
        val wizard = carrying(thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, listOf(SLEEP)).built()), A_SCROLL)
        val expected = EACH_WAY

        // When
        val actual = wizard.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter, who casts no spells, is offered no reading`() {
        // Given
        val fighter = carrying(thePlayer(SRD_FIGHTER), SrdItems.longsword, A_SCROLL)
        val expected = emptyList<Option>()

        // When
        val actual = fighter.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric, whose list has no magic missile, is offered no reading`() {
        // Given
        val cleric = carrying(thePlayer(SRD_CLERIC), A_SCROLL)
        val expected = emptyList<Option>()

        // When
        val actual = cleric.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard in chain mail, armour it is not trained with, is offered no reading`() {
        // Given
        val wizard = carrying(aWizard(1), SrdItems.chainMail, A_SCROLL)
        val expected = emptyList<Option>()

        // When
        val actual = wizard.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scroll in the pack is not offered`() {
        // Given
        val wizard = carrying(aWizard(1), A_SCROLL, stowed = listOf(A_SCROLL))
        val expected = emptyList<Option>()

        // When
        val actual = wizard.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the action spent no reading is offered`() {
        // Given
        val wizard = THE_WIZARD.copy(budget = Actor.Budget(action = false, bonusAction = true, reaction = true))
        val expected = emptyList<Option>()

        // When
        val actual = wizard.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no spell slot left the scroll is still read`() {
        // Given
        val wizard = carrying(aWizard(1, slotsSpent(1 to 2)), A_SCROLL)
        val expected = EACH_WAY

        // When
        val actual = wizard.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two scrolls of the same spell are offered once`() {
        // Given
        val wizard = carrying(aWizard(1), A_SCROLL, A_SCROLL)
        val expected = EACH_WAY

        // When
        val actual = wizard.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `barred from casting spells the wizard is offered no reading`() {
        // Given
        val wizard = THE_WIZARD.copy(effects = listOf(BARRED))
        val expected = emptyList<Option>()

        // When
        val actual = wizard.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the only goblin 130 feet off no reading is offered`() {
        // Given
        val fight = anArena(THE_WIZARD to Square(5, 29), aGoblin() to Square(5, 3))
        val expected = emptyList<Option>()

        // When
        val actual = checkNotNull(SCROLL_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith("item:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 120 feet off is in the scroll's reach`() {
        // Given
        val fight = anArena(THE_WIZARD to Square(5, 29), aGoblin() to Square(5, 5))
        val expected = listOf(
            readingOption(GOBLIN.value, "goblin (unhurt)"), readingOption("pick", "choose where 3 go"),
            readingOption("all", "lowest HP first"),
        )

        // When
        val actual = checkNotNull(SCROLL_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith("item:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scroll of a spell that makes no darts is not read yet`() {
        // Given
        val cleric = carrying(thePlayer(SRD_CLERIC), A_SCROLL_OF_BLESS)
        val expected = emptyList<Option>()

        // When
        val actual = cleric.readingsOffered()

        // Then
        assertEquals(expected, actual)
    }
}
