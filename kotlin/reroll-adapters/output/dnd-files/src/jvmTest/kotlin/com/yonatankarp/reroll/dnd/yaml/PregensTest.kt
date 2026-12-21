package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_ROGUE
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped pregen is read as the rules are tested with it, its build by id, to be put together with the run's content.
class PregensTest {
    private val pregens = listOf(SRD_FIGHTER, SRD_ROGUE, SRD_CLERIC, SRD_WIZARD)

    private fun read(id: Any) = shipped<PregenEntry>(id.toString())

    @Test
    fun `each srd pregen is named and equipped as the rules are tested with`() {
        // Given
        val expected = pregens.map { it.name to it.equipment }

        // When
        val actual = pregens.map { read(it.id) }.map { it.name to it.equipment }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each srd pregen starts from the scores species background and increase the rules are tested with`() {
        // Given
        val expected = pregens.map { it.build }.map { listOf(it.base, it.species.id, it.background.id, it.backgroundIncrease) }

        // When
        val actual = pregens.map { read(it.id) }.map { listOf(it.base, it.species, it.background, it.backgroundIncrease) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each srd pregen takes its level in the class the rules are tested with`() {
        // Given
        val expected = pregens.map { pregen -> pregen.build.levels.map { it.characterClass.id.toString() } }

        // When
        val actual = pregens.map { read(it.id) }.map { pregen -> pregen.levels.map { it.characterClass.toString() } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each srd pregen keeps the hit points its file says its level gained`() {
        // Given
        val expected = listOf(listOf(10), listOf(8), listOf(8), listOf(6))

        // When
        val actual = pregens.map { read(it.id) }.map { pregen -> pregen.levels.map { it.hitPointGain } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter and the rogue pick what the rules are tested with`() {
        // Given
        val martial = listOf(SRD_FIGHTER, SRD_ROGUE)
        val expected = martial.map { pregen -> pregen.build.levels.single().answers.map(::seen) }

        // When
        val actual = martial.map { read(it.id) }.map { pregen -> pregen.levels.single().answers.map(::seen) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric picks every cantrip spell order and feat it is written with`() {
        // Given
        val expected = listOf(
            "skills [Medicine, Persuasion]",
            "spells [srd52:spell/sacred-flame, srd52:spell/guidance, srd52:spell/light]",
            "spells [srd52:spell/bless, srd52:spell/cure-wounds, srd52:spell/healing-word, srd52:spell/guiding-bolt]",
            "variant srd52:feature/divine-order thaumaturge",
            "spells [srd52:spell/spare-the-dying]",
            "skills [Perception]",
            "feats [srd52:feat/alert]",
        )

        // When
        val actual = read(SRD_CLERIC.id).levels.single().answers.map(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard picks every cantrip spell and feat it is written with`() {
        // Given
        val expected = listOf(
            "skills [Insight, Investigation]",
            "spells [srd52:spell/fire-bolt, srd52:spell/ray-of-frost, srd52:spell/light]",
            "spells [srd52:spell/magic-missile, srd52:spell/shield, srd52:spell/sleep, srd52:spell/mage-armor]",
            "skills [Perception]",
            "feats [srd52:feat/alert]",
        )

        // When
        val actual = read(SRD_WIZARD.id).levels.single().answers.map(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each srd pregen names the hero it is played as`() {
        // Given
        val expected = listOf("Hollis Brand", "Nell Tanner", "Dara Wynn", "Corin Vale")

        // When
        val actual = pregens.map { read(it.id).hero }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each srd pregen plays all it holds`() {
        // Given
        val expected = pregens.map { emptyList<NotPlayedYet>() }

        // When
        val actual = pregens.map { read(it.id).notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen names its species background class picks and equipment`() {
        // Given
        val expected = listOf(
            "srd52:species/human", "srd52:background/soldier", "srd52:class/fighter", "srd52:feat/alert", "srd52:item/longsword",
        )

        // When
        val actual = aPregenPicking("{ kind: skills, values: [insight] }, { kind: feats, values: ['srd52:feat/alert'] }")
            .references.map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background increase names only the abilities it raises`() {
        // Given
        val expected = mapOf(Ability.Strength to 2, Ability.Constitution to 1)

        // When
        val actual = aPregenPicking("").backgroundIncrease

        // Then
        assertEquals(expected, actual)
    }
}
