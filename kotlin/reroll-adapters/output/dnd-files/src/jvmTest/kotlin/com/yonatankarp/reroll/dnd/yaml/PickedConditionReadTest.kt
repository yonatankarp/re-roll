package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Afflicts
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Picked
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A failed save's conditions given as options its caster picks by name, as Blindness/Deafness's: each option one
// condition, read as any affliction is, held with Concentration or for whole minutes without it. An option the rules
// don't play is told where it is and left off, one of more than one condition under its name; a condition under no option, or
// options lasting differently, keep the spell from playing. These made-up spells print no components, told first.

/** A level 1 spell lasting [lasts], whose Constitution save's failure gives the [onFail] conditions. */
private fun aSpellPicking(onFail: String, lasts: String = "{ minutes: 1 }"): SpellEntry = aSpellWith(
    "level: 1, duration: $lasts, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, " +
        "resolution: { kind: save, ability: con, dc: { add: [{ kind: spellSaveDc }] }, onFail: [$onFail] } }",
)

/** [condition] under [option], lasting [lasts] and saved against again, with [more] keys. */
private fun option(option: String, condition: String, lasts: String = "{ minutes: 1 }", more: String = "") =
    "{ kind: applyCondition, condition: $condition, duration: $lasts, repeatSave: true, option: $option$more }"

private val BLINDED_OR_DEAFENED = "${option("Blinded", "blinded")}, ${option("Deafened", "deafened")}"

private fun forAMinute(condition: Condition) = Afflicts(listOf(condition), minutes = 1)

private fun SpellEntry.picked(): Any? = spell?.let { seen(it).resolves[3] }

class PickedConditionReadTest {
    @Test
    fun `srd52 blindness-deafness plays as blinded or deafened for a minute with no concentration, one more foe a slot level above 2`() {
        // Given
        val expected = listOf(
            Spell.Level.of(2), 120, Ability.Constitution, Picked(listOf(forAMinute(Condition.Blinded), forAMinute(Condition.Deafened))), null,
            1, 2,
        )

        // When
        val actual = shipped<SpellEntry>("srd52:spell/blindness-deafness").let { entry ->
            val spell = checkNotNull(entry.spell)
            val save = spell.resolves as Spell.Resolution.Save
            listOf(spell.level, spell.range, save.ability, save.onFail, spell.concentration, save.targetsAbove(0).count, save.targetsAbove(1).count)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `srd52 blindness-deafness is played whole, its components aside`() {
        // When
        val actual = shipped<SpellEntry>("srd52:spell/blindness-deafness").notPlayed.filterNot { it.piece == "components" }

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `srd52 eyebite stays told, none of its options played`() {
        // When
        val actual = shipped<SpellEntry>("srd52:spell/eyebite").spell

        // Then
        assertEquals(null, actual)
    }

    @Test
    fun `conditions held with concentration play picked in a spell held with it`() {
        // Given
        val held = "{ concentration: true, minutes: 1 }"
        val expected = Picked(listOf(Afflicts(listOf(Condition.Blinded)), Afflicts(listOf(Condition.Poisoned))))

        // When
        val actual = aSpellPicking("${option("A", "blinded", held)}, ${option("B", "poisoned", held)}", lasts = held).picked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option the rules don't play is told where it is and the rest plays`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.1.flee", "flee")) to
            Picked(listOf(forAMinute(Condition.Blinded)))

        // When
        val actual = aSpellPicking("${option("Blinded", "blinded")}, ${option("Deafened", "deafened", more = ", flee: { far: 60 }")}")
            .let { it.notPlayed.drop(1) to it.picked() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option of two conditions is told under its name`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "Both")) to Picked(listOf(forAMinute(Condition.Blinded)))

        // When
        val actual = aSpellPicking("${option("Blinded", "blinded")}, ${option("Both", "deafened")}, ${option("Both", "poisoned")}")
            .let { it.notPlayed.drop(1) to it.picked() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option ending with another condition is told under its name`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "Deafened")) to Picked(listOf(forAMinute(Condition.Blinded)))

        // When
        val actual = aSpellPicking("${option("Blinded", "blinded")}, ${option("Deafened", "deafened", more = ", endsWith: blinded")}")
            .let { it.notPlayed.drop(1) to it.picked() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition for minutes beside one held with concentration keeps the spell from playing`() {
        // Given
        val expected = true to null

        // When
        val actual = aSpellPicking(
            "{ kind: applyCondition, condition: blinded, duration: { minutes: 1 }, repeatSave: true }, " +
                "{ kind: applyCondition, condition: deafened, duration: { concentration: true, minutes: 1 }, repeatSave: true }",
        ).let { (NotPlayedYet("activation.resolution.onFail", "onFail") in it.notPlayed) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition under no option keeps the spell from playing`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "option")) to null

        // When
        val actual = aSpellPicking("$BLINDED_OR_DEAFENED, { kind: applyCondition, condition: prone, duration: { minutes: 1 }, repeatSave: true }")
            .let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `options lasting differently keep the spell from playing`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail", "duration")) to null

        // When
        val actual = aSpellPicking("${option("Blinded", "blinded")}, ${option("Deafened", "deafened", "{ minutes: 10 }")}")
            .let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `conditions held with concentration in a spell held without it are told at its duration`() {
        // Given
        val held = "{ concentration: true, minutes: 1 }"
        val expected = listOf(NotPlayedYet("duration", "duration")) to null

        // When
        val actual = aSpellPicking("${option("A", "blinded", held)}, ${option("B", "deafened", held)}").let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one condition for whole minutes with no concentration plays outside options too`() {
        // Given
        val expected = forAMinute(Condition.Blinded)

        // When
        val actual = aSpellPicking("{ kind: applyCondition, condition: blinded, duration: { minutes: 1 }, repeatSave: true }").picked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition for part of a minute is told at its duration`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0.duration", "duration"))

        // When
        val actual = aSpellPicking("{ kind: applyCondition, condition: blinded, duration: { minutes: 0.5 }, repeatSave: true }").notPlayed.drop(1)

        // Then
        assertEquals(expected, actual)
    }
}
