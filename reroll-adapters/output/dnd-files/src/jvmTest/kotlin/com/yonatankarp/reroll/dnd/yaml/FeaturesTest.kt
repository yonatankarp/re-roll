package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.IMPROVED_CRITICAL
import com.yonatankarp.reroll.dnd.character.SECOND_STORY_WORK
import com.yonatankarp.reroll.dnd.feature.ACTION_SURGE
import com.yonatankarp.reroll.dnd.feature.ARCANE_RECOVERY
import com.yonatankarp.reroll.dnd.feature.CHANNEL_DIVINITY
import com.yonatankarp.reroll.dnd.feature.CUNNING_ACTION
import com.yonatankarp.reroll.dnd.feature.DISCIPLE_OF_LIFE
import com.yonatankarp.reroll.dnd.feature.DIVINE_ORDER
import com.yonatankarp.reroll.dnd.feature.INNATE_SORCERY
import com.yonatankarp.reroll.dnd.feature.LIFE_DOMAIN_SPELLS
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_CLERIC
import com.yonatankarp.reroll.dnd.feature.POTENT_CANTRIP
import com.yonatankarp.reroll.dnd.feature.PRESERVE_LIFE
import com.yonatankarp.reroll.dnd.feature.RAGE
import com.yonatankarp.reroll.dnd.feature.RECKLESS_ATTACK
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
    fun `each shipped feature plays as the rules read it`() {
        // Given
        val rows = mapOf(
            "second wind heals with a bonus action for a use that rests give back" to ("srd52:feature/second-wind" to seen(SECOND_WIND)),
            "action surge gives one more action for a use, all back on either rest" to ("srd52:feature/action-surge" to seen(ACTION_SURGE)),
            "tactical mind rescues a failed check with a use of second wind" to ("srd52:feature/tactical-mind" to seen(TACTICAL_MIND)),
            "remarkable athlete gives advantage on initiative and on athletics checks" to ("srd52:feature/remarkable-athlete" to seen(REMARKABLE_ATHLETE)),
            "improved critical lands a critical hit from a 19" to ("srd52:feature/improved-critical" to seen(IMPROVED_CRITICAL)),
            "sneak attack adds its dice as many as the rogue's scaling number says" to ("srd52:feature/sneak-attack" to seen(SNEAK_ATTACK)),
            "cunning action dashes disengages and hides with the bonus action" to ("srd52:feature/cunning-action" to seen(CUNNING_ACTION)),
            "steady aim gives advantage and stands still before moving under the label its content writes" to ("srd52:feature/steady-aim" to seen(STEADY_AIM).let { it.copy(activations = it.activations.map { use -> use.copy(label = "Steady Aim") }) }),
            "innate sorcery gives advantage on spell attacks and a higher spell save dc for a minute, two uses a long rest gives back" to ("srd52:feature/innate-sorcery" to seen(INNATE_SORCERY)),
            "rage changes the barbarian for ten minutes with a bonus action for a use that rests give back" to ("srd52:feature/rage" to seen(RAGE)),
            "reckless attack is decided free before the action and lasts until the next turn starts" to ("srd52:feature/reckless-attack" to seen(RECKLESS_ATTACK)),
            "second-story work climbs at its speed and jumps by dexterity" to ("srd52:feature/second-story-work" to seen(SECOND_STORY_WORK)),
            "arcane recovery brings back slots up to half the wizard level for a use" to ("srd52:feature/arcane-recovery" to seen(ARCANE_RECOVERY)),
            "potent cantrip deals half on a missed cantrip" to ("srd52:feature/potent-cantrip" to seen(POTENT_CANTRIP)),
            "divine order offers protector and thaumaturge" to ("srd52:feature/divine-order" to seen(DIVINE_ORDER)),
            "disciple of life heals two more and the slot's level" to ("srd52:feature/disciple-of-life" to seen(DISCIPLE_OF_LIFE)),
            "preserve life shares out five times the cleric level among bloodied allies" to ("srd52:feature/preserve-life" to seen(PRESERVE_LIFE)),
            "magic initiate's feature does nothing the rules play, as they are tested with" to ("srd52:feature/magic-initiate" to MAGIC_INITIATE_CLERIC.grant?.let(::seen)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> seen(shipped<FeatureEntry>(row.first)) }

        // Then
        assertRows(expected, actual)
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
}

// Divine Spark's three ways: healing, then Radiant and Necrotic damage.
private const val DIVINE_SPARKS = 3
