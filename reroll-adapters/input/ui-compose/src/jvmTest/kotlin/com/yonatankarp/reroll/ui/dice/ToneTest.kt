package com.yonatankarp.reroll.ui.dice

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The pill under a die, coloured and marked by how the roll came out for the party, as the rule system's view says:
// light paper with a gold tick for a roll gained, a gilt glow for a Critical Hit, grey for one lost, red for harm alone.
class ToneTest {
    @Test
    fun `only harm to one of the party is red`() {
        // Given
        val scheme = Scheme.Light
        val expected = listOf(Roll.Verdict.Harm)

        // When
        val actual = Roll.Verdict.entries.filter { it.pill(scheme).fill == scheme.danger || it.pill(scheme).rim == scheme.danger }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only a critical hit glows`() {
        // Given
        val expected = listOf(Roll.Verdict.Perfect)

        // When
        val actual = Roll.Verdict.entries.filter { it.pill(Scheme.Light).halo != null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll that went the party's way is light paper with a gold tick`() {
        // Given
        val scheme = Scheme.Light
        val expected = Triple(scheme.panel, scheme.edge, true)

        // When
        val pill = Roll.Verdict.Gained.pill(scheme)
        val actual = Triple(pill.fill, pill.mark, Roll.Verdict.Gained.glyph != null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss is grey and every outcome but a plain roll carries a mark beside its words`() {
        // Given
        val scheme = Scheme.Light
        val expected = scheme.muted to listOf(Roll.Verdict.Told)

        // When
        val actual = Roll.Verdict.Lost.pill(scheme).fill to Roll.Verdict.entries.filter { it.glyph == null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no pill's words are set in gold by day or by candlelight`() {
        // Given
        val golds = listOf(Scheme.Light, Scheme.Dark).flatMap { listOf(it.edge, it.foil, it.gold, it.gilt, it.giltLight, it.giltDeep, it.brass) }
        val expected = emptyList<Roll.Verdict>()

        // When
        val actual = listOf(Scheme.Light, Scheme.Dark).flatMap { scheme -> Roll.Verdict.entries.filter { it.pill(scheme).words in golds } }

        // Then
        assertEquals(expected, actual)
    }
}
