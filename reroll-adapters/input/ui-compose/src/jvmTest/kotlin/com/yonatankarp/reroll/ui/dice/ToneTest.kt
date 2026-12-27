package com.yonatankarp.reroll.ui.dice

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.fixtures.A_CRITICAL_DAGGER
import com.yonatankarp.reroll.ui.fixtures.A_FUMBLED_DAGGER
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The pill under a die, rimmed, worded and marked by how the roll came out for the party, as the rule system's view
// says, in the colours the journal gives the same outcome: the gold rule and mark for a roll gained, a gilt halo for a
// Critical Hit, muted for one lost, red for harm alone, and words never in gold.
class ToneTest {
    @Test
    fun `only harm to the party is red`() {
        // Given
        val scheme = Scheme.Light
        val expected = listOf(Roll.Verdict.Harm)

        // When
        val actual = Roll.Verdict.entries.filter { it.pill(scheme).rim == scheme.danger || it.pill(scheme).words == scheme.danger }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only a critical hit wears a halo`() {
        // Given
        val expected = listOf(Roll.Verdict.Perfect)

        // When
        val actual = Roll.Verdict.entries.filter { it.pill(Scheme.Light).halo != null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll gained is ruled and marked in gold with its words in ink`() {
        // Given
        val scheme = Scheme.Light
        val expected = Triple(scheme.edge, scheme.edge, scheme.ink)

        // When
        val pill = Roll.Verdict.Gained.pill(scheme)
        val actual = Triple(pill.rim, pill.mark, pill.words)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `harm to the party is worded and marked in danger's red as the journal marks a foe's success`() {
        // Given
        val scheme = Scheme.Light
        val expected = scheme.danger to scheme.danger

        // When
        val pill = Roll.Verdict.Harm.pill(scheme)
        val actual = pill.words to pill.mark

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll lost is muted as the journal mutes a failure`() {
        // Given
        val scheme = Scheme.Light
        val expected = scheme.muted to scheme.muted

        // When
        val pill = Roll.Verdict.Lost.pill(scheme)
        val actual = pill.words to pill.mark

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pill is marked as the journal marks the outcome, a critical hit with a star`() {
        // Given
        val expected = listOf(Glyph.Hit, Glyph.Star, Glyph.Miss, null)

        // When
        val actual = listOf(THE_DAGGER_THROWN, A_CRITICAL_DAGGER, A_FUMBLED_DAGGER, THE_DAGGER_THROWN.copy(outcome = Roll.Outcome.None, verdict = Roll.Verdict.Told)).map { it.glyph }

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
