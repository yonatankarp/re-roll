package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What an effect came from, read from the name its source is written with.
class EffectSourceOriginTest {
    @Test
    fun `a tactic's source is read as the tactic's word, taken with the action or the bonus action`() {
        // Given
        val sources = listOf("tactic:help", "tactic:bonus-dash")
        val expected = listOf(ActiveEffect.Source.Origin.Tactic("help"), ActiveEffect.Source.Origin.Tactic("bonus-dash"))

        // When
        val actual = sources.map { ActiveEffect.Source.of(it).origin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon mastery's source is read as the mastery's word`() {
        // Given
        val source = ActiveEffect.Source.of("mastery:sap")
        val expected = ActiveEffect.Source.Origin.Mastery("sap")

        // When
        val actual = source.origin

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's source is read as the spell, cast with a slot or without one`() {
        // Given
        val sources = listOf("spell:srd52:spell/hunter-s-mark", "spell:srd52:spell/hunter-s-mark:free")
        val huntersMark = ActiveEffect.Source.Origin.Entry(checkNotNull(ContentId.parse("srd52:spell/hunter-s-mark")))
        val expected = listOf(huntersMark, huntersMark)

        // When
        val actual = sources.map { ActiveEffect.Source.of(it).origin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's source is read as the feature, whichever of its uses left it`() {
        // Given
        val source = ActiveEffect.Source.of("feature:srd52:feature/rage:0")
        val expected = ActiveEffect.Source.Origin.Entry(checkNotNull(ContentId.parse("srd52:feature/rage")))

        // When
        val actual = source.origin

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
