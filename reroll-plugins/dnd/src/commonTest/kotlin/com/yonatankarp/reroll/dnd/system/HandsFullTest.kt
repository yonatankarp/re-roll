package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero with a light burning in one hand and a weapon at hand for the other has no hand to spare for a spell that takes
// one, with a Somatic or a Material component: the shadow wizard's Fire Bolt and the wizard's Shield, at a hit or at
// Magic Missile, are written so.
// Healing Word, spoken alone, takes no hand.
// The wizard on 5,5 first in the order, a goblin on 5,6.

private val A_DAGGER = srdItem("dagger")

/** [wizard] carrying [carried] and nothing else, a torch burning in its hand when [burning]. */
private fun Actor.holding(vararg carried: ContentId, burning: Boolean) =
    copy(inventory = Actor.Inventory(carried.toList(), emptyList()), effects = if (burning) listOf(burning()) else emptyList())

/** The ids of the options the wizard's turn offers that cast Fire Bolt. */
private fun Actor.fireBoltsOffered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(anArena(this to Square(5, 5), aGoblin() to Square(5, 6)))).options
        .map { it.id.value }.filter { "fire-bolt" in it }

class HandsFullTest {
    @Test
    fun `with a torch burning and a dagger at hand fire bolt is not offered, though with either hand free it is`() {
        // Given
        val rows = mapOf(
            "torch burning, dagger at hand" to theShadowWizard().holding(TORCH, A_DAGGER, burning = true),
            "torch burning, no weapon" to theShadowWizard().holding(TORCH, burning = true),
            "torch unlit, dagger at hand" to theShadowWizard().holding(TORCH, A_DAGGER, burning = false),
        )
        val expected = mapOf(
            "torch burning, dagger at hand" to false,
            "torch burning, no weapon" to true,
            "torch unlit, dagger at hand" to true,
        )

        // When
        val actual = rows.mapValues { (_, wizard) -> wizard.fireBoltsOffered().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a torch burning and a dagger at hand the wizard casts no shield to turn a hit`() {
        // Given: a hit of 14 on its Armor Class of 12, which Shield's 5 more would turn
        val expected = listOf(null, Reaction.Cast(SHIELD.id, Spell.Level.of(1)))

        // When
        val actual = listOf(true, false).map { burning ->
            aWizard(1).holding(TORCH, A_DAGGER, burning = burning).wardFor(14, 12, critical = false, ARENA_RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a torch burning and a dagger at hand the wizard casts no shield at magic missile`() {
        // Given
        val torchBurning = listOf(true, false)
        val expected = listOf(null, Reaction.Cast(SHIELD.id, Spell.Level.of(1)))

        // When
        val actual = torchBurning.map { burning ->
            aWizard(1).holding(TORCH, A_DAGGER, burning = burning).wardAgainst(MAGIC_MISSILE.id, ARENA_RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a torch burning and a dagger at hand healing word spoken alone is still in reach, fire bolt not`() {
        // Given
        val wizard = theShadowWizard().holding(TORCH, A_DAGGER, burning = true)
        val expected = listOf(false, true)

        // When
        val actual = listOf(HEALING_WORD, FIRE_BOLT).map { wizard.handsTooFullFor(it, ARENA_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }
}
