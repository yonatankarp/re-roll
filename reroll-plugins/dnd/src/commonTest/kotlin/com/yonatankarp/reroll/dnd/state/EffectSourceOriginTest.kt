package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.RAGE
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.featureSource
import kotlin.test.Test
import kotlin.test.assertEquals

// What an effect came from: the name each kind of source is saved under, and what that name is read back as.

class EffectSourceOriginTest {
    @Test
    fun `a spell cast with a slot leaves a source saved under the spell, read back as the spell`() {
        // Given
        val expected = "spell:srd52:spell/hunter-s-mark" to ActiveEffect.Source.Origin.Entry(HUNTERS_MARK.id.content)

        // When
        val actual = ActiveEffect.Source.ofSpell(HUNTERS_MARK.id).let { it.toString() to it.origin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast without a slot leaves a source saved as free, read back as the spell`() {
        // Given
        val expected = "spell:srd52:spell/hunter-s-mark:free" to ActiveEffect.Source.Origin.Entry(HUNTERS_MARK.id.content)

        // When
        val actual = ActiveEffect.Source.ofSpell(HUNTERS_MARK.id, free = true).let { it.toString() to it.origin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature leaves a source saved under the feature and its use, read back as the feature`() {
        // Given
        val expected = "feature:srd52:feature/rage:0" to ActiveEffect.Source.Origin.Entry(RAGE.id.content)

        // When
        val actual = ActiveEffect.Source.ofFeature(RAGE.id, 0).let { it.toString() to it.origin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature used in its second way leaves a source saved under that way`() {
        // Given
        val expected = "feature:srd52:feature/rage:1"

        // When
        val actual = featureSource(RAGE.id, 1).toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `help leaves a source saved under the tactic's word, read back as that word`() {
        // Given
        val expected = "tactic:help" to ActiveEffect.Source.Origin.Tactic("help")

        // When
        val actual = ActiveEffect.Source.ofTactic("help").let { it.toString() to it.origin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dash taken as a bonus action leaves a source saved under its option's word, read back as that word`() {
        // Given
        val expected = "tactic:bonus-dash" to ActiveEffect.Source.Origin.Tactic("bonus-dash")

        // When
        val actual = ActiveEffect.Source.ofTactic(TurnChoice.Spending.BonusAction.word(Tactic.Dash)).let { it.toString() to it.origin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon's mastery leaves a source saved under the mastery's word, read back as that word`() {
        // Given
        val expected = "mastery:sap" to ActiveEffect.Source.Origin.Mastery("sap")

        // When
        val actual = ActiveEffect.Source.ofMastery(Weapon.Mastery.Sap).let { it.toString() to it.origin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a source naming nothing the content holds, or a tactic with no word, is read as unnamed`() {
        // Given
        val sources = listOf("test:effect", "tactic:")
        val expected = listOf(ActiveEffect.Source.Origin.Unnamed, ActiveEffect.Source.Origin.Unnamed)

        // When
        val actual = sources.map { ActiveEffect.Source.of(it).origin }

        // Then
        assertEquals(expected, actual)
    }
}
