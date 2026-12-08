package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.IMPROVED_CRITICAL
import com.yonatankarp.reroll.dnd.character.SECOND_STORY_WORK
import com.yonatankarp.reroll.dnd.feature.ACTION_SURGE
import com.yonatankarp.reroll.dnd.feature.ARCANE_RECOVERY
import com.yonatankarp.reroll.dnd.feature.CHANNEL_DIVINITY
import com.yonatankarp.reroll.dnd.feature.CUNNING_ACTION
import com.yonatankarp.reroll.dnd.feature.DISCIPLE_OF_LIFE
import com.yonatankarp.reroll.dnd.feature.DIVINE_ORDER
import com.yonatankarp.reroll.dnd.feature.LIFE_DOMAIN_SPELLS
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_CLERIC
import com.yonatankarp.reroll.dnd.feature.POTENT_CANTRIP
import com.yonatankarp.reroll.dnd.feature.PRESERVE_LIFE
import com.yonatankarp.reroll.dnd.feature.INNATE_SORCERY
import com.yonatankarp.reroll.dnd.feature.RAGE
import com.yonatankarp.reroll.dnd.feature.REMARKABLE_ATHLETE
import com.yonatankarp.reroll.dnd.feature.SECOND_WIND
import com.yonatankarp.reroll.dnd.feature.SNEAK_ATTACK
import com.yonatankarp.reroll.dnd.feature.STEADY_AIM
import com.yonatankarp.reroll.dnd.feature.TACTICAL_MIND
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped feature the rules are tested with is read to what they test: its passives, uses, activations and variants,
// compared through what each does for ACreature.
class FeaturesTest {
    @Test
    fun `second wind heals with a bonus action for a use that rests give back`() {
        // Given
        val expected = seen(SECOND_WIND)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/second-wind"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `action surge gives one more action for a use, all back on either rest`() {
        // Given
        val expected = seen(ACTION_SURGE)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/action-surge"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tactical mind rescues a failed check with a use of second wind`() {
        // Given
        val expected = seen(TACTICAL_MIND)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/tactical-mind"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `remarkable athlete gives advantage on initiative and on athletics checks`() {
        // Given
        val expected = seen(REMARKABLE_ATHLETE)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/remarkable-athlete"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `improved critical lands a critical hit from a 19`() {
        // Given
        val expected = seen(IMPROVED_CRITICAL)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/improved-critical"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sneak attack adds its dice as many as the rogue's scaling number says`() {
        // Given
        val expected = seen(SNEAK_ATTACK)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/sneak-attack"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cunning action dashes disengages and hides with the bonus action`() {
        // Given
        val expected = seen(CUNNING_ACTION)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/cunning-action"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `steady aim gives advantage and stands still before moving under the label its content writes`() {
        // Given
        val expected = seen(STEADY_AIM).let { it.copy(activations = it.activations.map { use -> use.copy(label = "Steady Aim") }) }

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/steady-aim"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `innate sorcery gives advantage on spell attacks and a higher spell save dc for a minute, two uses a long rest gives back`() {
        // Given
        val expected = seen(INNATE_SORCERY)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/innate-sorcery"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rage changes the barbarian for ten minutes with a bonus action for a use that rests give back`() {
        // Given
        val expected = seen(RAGE)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/rage"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `second-story work climbs at its speed and jumps by dexterity`() {
        // Given
        val expected = seen(SECOND_STORY_WORK)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/second-story-work"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `arcane recovery brings back slots up to half the wizard level for a use`() {
        // Given
        val expected = seen(ARCANE_RECOVERY)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/arcane-recovery"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `potent cantrip deals half on a missed cantrip`() {
        // Given
        val expected = seen(POTENT_CANTRIP)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/potent-cantrip"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine order offers protector and thaumaturge`() {
        // Given
        val expected = seen(DIVINE_ORDER)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/divine-order"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disciple of life heals two more and the slot's level`() {
        // Given
        val expected = seen(DISCIPLE_OF_LIFE)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/disciple-of-life"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `preserve life shares out five times the cleric level among bloodied allies`() {
        // Given
        val expected = seen(PRESERVE_LIFE)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/preserve-life"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `channel divinity's divine spark heals or harms within 30 feet as the rules are tested with`() {
        // Given
        val expected = seen(CHANNEL_DIVINITY).let { it.copy(activations = it.activations.take(DIVINE_SPARKS)) }

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/channel-divinity")).let { it.copy(activations = it.activations.take(DIVINE_SPARKS)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `channel divinity's turn undead is told and left out`() {
        // Given
        val expected = DIVINE_SPARKS to listOf(
            NotPlayedYet("activations.3.targeting", "area"),
            NotPlayedYet("activations.3.resolution", "save"),
            NotPlayedYet("activations.3.resolution.onSuccessDamage", "none"),
            NotPlayedYet("activations.3.resolution.onFail", "onFail"),
        )

        // When
        val read = shipped<FeatureEntry>("srd52:feature/channel-divinity")
        val actual = read.activations.size to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `life domain spells gives from the third level the spells the rules are tested with`() {
        // Given
        val expected = LIFE_DOMAIN_SPELLS.passives.map(::seen)

        // When
        val actual = listOf(shipped<FeatureEntry>("srd52:feature/life-domain-spells").spells.getValue(Level.of(3)).map { it.toString() })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic initiate's feature does nothing the rules play, as they are tested with`() {
        // Given
        val expected = MAGIC_INITIATE_CLERIC.grant?.let(::seen)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/magic-initiate"))

        // Then
        assertEquals(expected, actual)
    }
}

// Divine Spark's three ways: healing, then Radiant and Necrotic damage.
private const val DIVINE_SPARKS = 3
