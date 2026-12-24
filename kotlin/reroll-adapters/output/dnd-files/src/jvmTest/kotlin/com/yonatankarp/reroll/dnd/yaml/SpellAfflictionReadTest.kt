package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// Conditions a failed save gives, as Hideous Laughter's: several at once, each held with Concentration and saved against
// again at the end of each turn and, with Advantage, when damage hurts; Prone the creature cannot end by standing plays
// beside Incapacitated from the same save; one saved against again with nothing else ending it, as Hold Person's, plays
// too. One that ends with another the same save gives is tied to it; one tied to a condition the save doesn't give, or
// to itself, is told, as are conditions held or ended otherwise than each other.

/** A level 1 spell held for a minute, whose Wisdom save's failure gives the [onFail] conditions. */
private fun aSpellFailing(onFail: String): SpellEntry = aSpellWith(
    "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 30, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [$onFail] } }",
)

/** [condition] held for the minute and saved against again, at the end of each turn and with Advantage on damage, then [more]. */
private fun laughing(condition: String, more: String = ""): String =
    "{ kind: applyCondition, condition: $condition, duration: { concentration: true, minutes: 1 }, repeatSave: true, saveOnDamage: advantage$more }"

/** Prone held for the minute and saved against again at the end of each turn, then [more]. */
private fun holding(more: String): String =
    "{ kind: applyCondition, condition: prone, duration: { concentration: true, minutes: 1 }, repeatSave: true, $more }"

class SpellAfflictionReadTest {
    @Test
    fun `prone it cannot stand from and incapacitated, saved against again on damage, play together`() {
        // Given
        val expected = Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Prone, Condition.Incapacitated), savesOnDamage = true,
        )

        // When
        val actual = aSpellFailing("${laughing("prone", ", cantStand: true")}, ${laughing("incapacitated")}").spell
            ?.let { seen(it).resolves[3] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save again on damage without advantage is told where it is written`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activation.resolution.onFail.0.saveOnDamage", "saveOnDamage"),
            NotPlayedYet("activation.resolution.onFail.0", "applyCondition"),
        ) to null

        // When
        val actual = aSpellFailing(laughing("incapacitated").replace("advantage", "true")).let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition other than prone that the creature cannot end by standing is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0.cantStand", "cantStand")) to null

        // When
        val actual = aSpellFailing(laughing("incapacitated", ", cantStand: true")).let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `prone the creature cannot stand from with nothing incapacitating it is told at the failure`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "onFail")) to null

        // When
        val actual = aSpellFailing(laughing("prone", ", cantStand: true")).let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two conditions ended in different ways are told at the failure`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "onFail")) to null
        val asleep = "{ kind: applyCondition, condition: incapacitated, duration: { concentration: true, minutes: 1 }, repeatSave: true, shake: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true } }"

        // When
        val actual = aSpellFailing("${laughing("prone")}, $asleep").let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same condition given twice is told at the failure`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "onFail")) to null

        // When
        val actual = aSpellFailing("${laughing("prone")}, ${laughing("prone")}").let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition saved against again with nothing else ending it plays, as a hold`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Paralyzed))

        // When
        val actual = aSpellFailing(laughing("paralyzed").replace(", saveOnDamage: advantage", ""))
            .let { it.notPlayed.drop(1) to (it.spell?.resolves as? Spell.Resolution.Save)?.onFail }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition saved against again and ended some way a hold is not is told`() {
        // Given
        val rows = mapOf(
            "ended by damage alone" to holding("endsOnDamage: true"),
            "worse on a second failure alone" to
                holding("secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true }"),
            "prone the creature cannot stand from alone" to holding("cantStand: true"),
        )
        val expected = rows.mapValues { listOf(NotPlayedYet("activation.resolution.onFail.0", "applyCondition")) to null }

        // When
        val actual = rows.eachRead { row -> aSpellFailing(row).let { it.notPlayed.drop(1) to it.spell } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a condition saved against again that a shake ends but damage does not is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0", "applyCondition")) to null

        // When
        val actual = aSpellFailing(laughing("prone", ", shake: true").replace(", saveOnDamage: advantage", ""))
            .let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition saved against again on damage that a shake also ends is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0", "applyCondition")) to null

        // When
        val actual = aSpellFailing(laughing("prone", ", shake: true")).let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two conditions each worse on a second failure are told at the failure`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "onFail")) to null
        val asleep = { condition: String ->
            "{ kind: applyCondition, condition: $condition, duration: { concentration: true, minutes: 1 }, repeatSave: true, shake: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true } }"
        }

        // When
        val actual = aSpellFailing("${asleep("incapacitated")}, ${asleep("prone")}").let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition kept off by immunity to another plays beside it`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Poisoned, Condition.Unconscious), immuneWith = mapOf(Condition.Unconscious to Condition.Poisoned),
        )
        val held = { condition: String, more: String -> laughing(condition, more).replace(", saveOnDamage: advantage", "") }

        // When
        val actual = aSpellFailing("${held("poisoned", "")}, ${held("unconscious", ", immuneWith: poisoned")}")
            .let { it.notPlayed.drop(1) to (it.spell?.resolves as? Spell.Resolution.Save)?.onFail }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition that ends with another the same save gives plays tied to it`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Poisoned, Condition.Unconscious), endsWith = mapOf(Condition.Unconscious to Condition.Poisoned),
        )
        val held = { condition: String, more: String -> laughing(condition, more).replace(", saveOnDamage: advantage", "") }

        // When
        val actual = aSpellFailing("${held("poisoned", "")}, ${held("unconscious", ", endsWith: poisoned")}")
            .let { it.notPlayed.drop(1) to (it.spell?.resolves as? Spell.Resolution.Save)?.onFail }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition that ends with one the save does not give is told at the failure`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "onFail")) to null
        val held = { condition: String, more: String -> laughing(condition, more).replace(", saveOnDamage: advantage", "") }

        // When
        val actual = aSpellFailing("${held("blinded", "")}, ${held("unconscious", ", endsWith: poisoned")}")
            .let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition that ends with itself is told at the failure`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "onFail")) to null
        val held = { condition: String, more: String -> laughing(condition, more).replace(", saveOnDamage: advantage", "") }

        // When
        val actual = aSpellFailing("${held("poisoned", "")}, ${held("unconscious", ", endsWith: unconscious")}")
            .let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition that ends with Prone is told at the failure, since standing up ends Prone alone`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "onFail")) to null
        val held = { condition: String, more: String -> laughing(condition, more).replace(", saveOnDamage: advantage", "") }

        // When
        val actual = aSpellFailing("${held("prone", "")}, ${held("blinded", ", endsWith: prone")}")
            .let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
