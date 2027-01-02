package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An invented spell whose failed save blinds for some minutes, held with no Concentration: one written to blind longer
// than the spell lasts would play longer than printed, so its `duration` is told and the spell doesn't play; one that
// lasts as long as the spell, or less, plays. The same holds for conditions its caster picks among.

/** A level 1 spell lasting [lasts] minutes, whose Constitution save's failure gives the [onFail] conditions. */
private fun aSpellLasting(lasts: Int, onFail: String): SpellEntry = aSpellOfDuration("{ minutes: $lasts }", onFail)

/** The same spell, its `duration` written as [duration]. */
private fun aSpellOfDuration(duration: String, onFail: String): SpellEntry = aSpellWith(
    "level: 1, duration: $duration, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, " +
        "resolution: { kind: save, ability: con, dc: { add: [{ kind: spellSaveDc }] }, onFail: [$onFail] } }",
)

/** [condition] for [minutes], saved against again, with [more] keys. */
private fun afflicted(condition: String, minutes: Int, more: String = "") =
    "{ kind: applyCondition, condition: $condition, duration: { minutes: $minutes }, repeatSave: true$more }"

/** Whether the spell read plays, and what is told of its `duration`. */
private fun SpellEntry.playsOrTellsItsDuration(): Pair<Boolean, List<NotPlayedYet>> = (spell != null) to notPlayed.filter { it.at == "duration" }

private val PLAYS = true to emptyList<NotPlayedYet>()
private val TOLD = false to listOf(NotPlayedYet("duration", "duration"))

class ConditionOutlastsSpellReadTest {
    @Test
    fun `a condition of more minutes than its spell is told at the spell's duration, and one of as many or fewer plays`() {
        // Given: the spell's minutes, then the condition's
        val expected = mapOf((1 to 10) to TOLD, (9 to 10) to TOLD, (10 to 10) to PLAYS, (10 to 1) to PLAYS)

        // When
        val actual = expected.mapValues { (minutes, _) ->
            aSpellLasting(minutes.first, afflicted("blinded", minutes.second)).playsOrTellsItsDuration()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `conditions picked among of more minutes than their spell are told, and of as many play`() {
        // Given: each option lasting 10 minutes, as the reader needs them alike
        val options = "${afflicted("blinded", 10, ", option: A")}, ${afflicted("deafened", 10, ", option: B")}"
        val expected = mapOf(1 to TOLD, 10 to PLAYS)

        // When
        val actual = expected.mapValues { (minutes, _) -> aSpellLasting(minutes, options).playsOrTellsItsDuration() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an instantaneous spell's condition lasts its own minutes`() {
        // Given
        val expected = PLAYS

        // When
        val actual = aSpellOfDuration("instantaneous", afflicted("blinded", 10)).playsOrTellsItsDuration()

        // Then
        assertEquals(expected, actual)
    }
}
