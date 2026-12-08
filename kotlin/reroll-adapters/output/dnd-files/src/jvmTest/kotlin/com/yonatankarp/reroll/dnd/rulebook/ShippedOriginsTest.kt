package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.INFERNAL_LEGACY
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.feature.ORIGIN_FEATS
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.SKILLED
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.EVERY_SRD_SPECIES
import com.yonatankarp.reroll.dnd.yaml.playedWithoutSpells
import com.yonatankarp.reroll.dnd.yaml.seen
import com.yonatankarp.reroll.dnd.yaml.traitPassives
import kotlin.test.Test
import kotlin.test.assertEquals

// The species and backgrounds of a run of the goblin ambush are those the rules are tested with, the content they name
// put together as the rules are tested with it.
class ShippedOriginsTest {
    // What a species does and asks: its speed, what its traits do all the time, and each choice, a lineage by what each
    // of its features does all the time but the spells it always has prepared.
    private fun given(species: Species): List<Any> = listOf(
        species.id,
        species.speed,
        traitPassives(species),
        species.choices.map { choice ->
            when (choice) {
                is OriginChoice.Lineage -> choice.lineages.map { playedWithoutSpells(it.passives) }
                is OriginChoice.Skills, is OriginChoice.SpellAbility, is OriginChoice.Feat -> seen(choice)
            }
        },
    )

    // What a background gives: its abilities, skills, feat, what the feat's feature does, and its tool.
    private fun given(background: Background): List<Any?> = listOf(
        background.id, background.abilities, background.skills, background.feat?.id,
        background.feat?.grant?.let { seen(it) }, background.tool,
    )

    @Test
    fun `every species does and asks what the rules are tested with it doing and asking`() {
        // Given
        val expected = EVERY_SRD_SPECIES.map(::given)

        // When
        val actual = goblinAmbushRulebook.species.map(::given)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each fiendish legacy always has prepared the cantrip of its first level that plays`() {
        // Given
        val expected = listOf(listOf("srd52:spell/poison-spray"), listOf("srd52:spell/chill-touch"), listOf("srd52:spell/fire-bolt"))

        // When
        val tiefling = goblinAmbushRulebook.species.single { it.id == id("srd52:species/tiefling") }
        val legacies = tiefling.choices.filterIsInstance<OriginChoice.Lineage>().single().lineages
        val actual = legacies.map { legacy -> legacy.passives.filterIsInstance<Passive.PreparedSpells>().flatMap { it.spells }.map { it.id.toString() } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the infernal legacy does what the rules are tested with it doing`() {
        // Given
        val expected = seen(INFERNAL_LEGACY)

        // When
        val tiefling = goblinAmbushRulebook.species.single { it.id == id("srd52:species/tiefling") }
        val actual = seen(tiefling.choices.filterIsInstance<OriginChoice.Lineage>().single().lineages.last())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `skilled asks what the rules are tested with it asking`() {
        // Given
        val expected = SKILLED.choices.map(::seen)

        // When
        val human = goblinAmbushRulebook.species.single { it.id == id("srd52:species/human") }
        val skilled = human.choices.filterIsInstance<OriginChoice.Feat>().single().feats.single { it.id == SKILLED.id }
        val actual = skilled.choices.map(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species asking for an origin feat offers those the rules are tested with and not a feat offered by its versions`() {
        // Given
        val expected = ORIGIN_FEATS.map { it.id }

        // When
        val human = goblinAmbushRulebook.species.single { it.id == id("srd52:species/human") }
        val actual = human.choices.filterIsInstance<OriginChoice.Feat>().single().feats.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every background gives what the rules are tested with it giving, its tool found by name`() {
        // Given
        val expected = listOf(ACOLYTE, CRIMINAL, SAGE, SOLDIER).map(::given)

        // When
        val actual = goblinAmbushRulebook.backgrounds.map(::given)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two weapon fighting, which grants no feature, plays its extra attack's damage from its name`() {
        // Given
        val expected = TWO_WEAPON_FIGHTING.grant?.let { seen(it) }

        // When
        val fighter = requireNotNull(goblinAmbushRulebook.characterClass(FIGHTER.id))
        val style = fighter.choicesAt(Level.of(1)).filterIsInstance<CharacterClass.Choice.FightingStyle>().single()
        val actual = style.feats.single { it.id == TWO_WEAPON_FIGHTING.id }.grant?.let { seen(it) }

        // Then
        assertEquals(expected, actual)
    }
}
