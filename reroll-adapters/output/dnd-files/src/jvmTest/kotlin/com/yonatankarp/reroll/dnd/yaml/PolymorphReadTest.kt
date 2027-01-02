package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Polymorphs
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A failed save's form, as Polymorph's: a Beast of the target's Challenge Rating or lower, held with Concentration,
// keeping its creature type, ending once its Temporary Hit Points are gone; or, as True Polymorph's creature into
// creature, of any creature type, keeping nothing and lasting on past them. Any other limit on the forms, word kept,
// amount of Temporary Hit Points, or way of ending is told, and the spell does not play.

/** The form a level 4 spell held for an hour gives a foe that fails its Wisdom save, [polymorph]'s keys after its kind and duration. */
private fun aSpellPolymorphing(polymorph: String, duration: String = "{ concentration: true, minutes: 60 }"): SpellEntry = aSpellWith(
    "level: 4, duration: { concentration: true, minutes: 60 }, activation: { cost: [action, slot], " +
        "targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, " +
        "willing: true, damage: [], onFail: [{ kind: polymorph, duration: $duration$polymorph }] } }",
)

private const val INTO_A_BEAST = ", forms: { types: [beast], maxCr: target }"

private const val AS_PRINTED = "$INTO_A_BEAST, keep: [type], untilNoTempHp: true"

private const val THE_FORM = "activation.resolution.onFail.0"

/** What the spell reads as: its form, and what is told of it beside its components. */
private fun read(entry: SpellEntry): Pair<Any?, List<NotPlayedYet>> =
    (entry.spell?.resolves as? Spell.Resolution.Save)?.onFail to entry.notPlayed

class PolymorphReadTest {
    @Test
    fun `a beast of the target's challenge rating, keeping its type, ending as its temporary hit points do, plays`() {
        // Given
        val expected = Polymorphs(setOf(CreatureType.Beast), setOf(Kept.Type)) to emptyList<NotPlayedYet>()

        // When
        val actual = read(aSpellPolymorphing(AS_PRINTED))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each form with no forms written, forms of any kind, a fixed challenge rating or another limit is told and does not play`() {
        // Given
        val expected = listOf(
            null to listOf(NotPlayedYet(THE_FORM, "forms")),
            null to listOf(NotPlayedYet("$THE_FORM.forms", "maxCr")),
            null to listOf(NotPlayedYet("$THE_FORM.forms.maxCr", "maxCr")),
            null to listOf(NotPlayedYet("$THE_FORM.forms.maxSize", "maxSize")),
        )

        // When
        val actual = listOf(
            ", keep: [type], untilNoTempHp: true",
            ", forms: {}, keep: [type], untilNoTempHp: true",
            ", forms: { types: [beast], maxCr: 4 }, keep: [type], untilNoTempHp: true",
            ", forms: { types: [beast], maxCr: target, maxSize: large }, keep: [type], untilNoTempHp: true",
        ).map { read(aSpellPolymorphing(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each form keeping its mind, ending on incapacitation or lasting minutes alone is told`() {
        // Given
        val expected = listOf(
            null to listOf(NotPlayedYet("$THE_FORM.keep.1", "mind")),
            null to listOf(NotPlayedYet("$THE_FORM.untilIncapacitated", "untilIncapacitated")),
            null to listOf(NotPlayedYet("$THE_FORM.duration", "duration")),
        )

        // When
        val actual = listOf(
            aSpellPolymorphing("$INTO_A_BEAST, keep: [type, mind], untilNoTempHp: true"),
            aSpellPolymorphing("$AS_PRINTED, untilIncapacitated: true"),
            aSpellPolymorphing(AS_PRINTED, duration = "{ minutes: 60 }"),
        ).map(::read)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a form of any creature type at the target's rating, keeping nothing and outlasting its temporary hit points, plays`() {
        // Given
        val expected = Polymorphs(emptySet(), emptySet(), untilNoTempHp = false) to emptyList<NotPlayedYet>()

        // When
        val actual = read(aSpellPolymorphing(", forms: { maxCr: target }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped true polymorph's forms, capped at the target's challenge rating, are read whole`() {
        // Given: the SRD caps a creature's new form at the target's Challenge Rating or level
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = shipped<SpellEntry>("srd52:spell/true-polymorph").notPlayed.filter { it.at.startsWith(THE_FORM) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a form beside another effect is told and does not play`() {
        // Given
        val expected = null

        // When
        val actual = aSpellWith(
            "level: 4, duration: { concentration: true, minutes: 60 }, activation: { cost: [action, slot], " +
                "targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, " +
                "damage: [], onFail: [{ kind: polymorph, duration: { concentration: true, minutes: 60 }$AS_PRINTED }, " +
                "{ kind: applyCondition, condition: prone, duration: instantaneous }] } }",
        ).spell

        // Then
        assertEquals(expected, actual)
    }
}
