package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

/** Scores of 10 but [strength] and [dexterity]. */
private fun scores(strength: Int = 10, dexterity: Int = 10): AbilityScores {
    val ten = Ability.Score.of(10)
    return AbilityScores(Ability.Score.of(strength), Ability.Score.of(dexterity), ten, ten, ten, ten)
}

/** A feat of the adventure a whose prerequisite is written as [prerequisite]. */
private fun aFeatNeeding(prerequisite: String) =
    readOf<FeatEntry>("feats/f.yaml", "a:feat/x", "{ id: 'a:feat/x', name: X, category: general, text: T, prerequisite: $prerequisite }")

// A feat's prerequisite as its file writes it: a character level, a least score in any one of some abilities and
// Spellcasting are read and checked; armor training and a campaign are told, and leave the feat to no one.
class FeatPrerequisiteReadTest {
    @Test
    fun `the shipped feats a first level character cannot take are the nine the srd prints a prerequisite for`() {
        // Given
        val expected = (listOf("ability-score-improvement", "grappler") + SRD_EPIC_BOONS).map { "srd52:feat/$it" }.toSet()

        // When
        val actual = shippedIds("feats").map { it.toString() }
            .filterNot { shipped<FeatEntry>(it).prerequisite.metBy(Level.of(1), scores(), casts = false) }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappler is read as level 4 and strength or dexterity 13`() {
        // Given
        val table = listOf(
            Triple(4, scores(dexterity = 13), true),
            Triple(4, scores(strength = 12, dexterity = 12), false),
            Triple(3, scores(dexterity = 13), false),
        )
        val expected = table.map { it.third }

        // When
        val grappler = shipped<FeatEntry>("srd52:feat/grappler").prerequisite
        val actual = table.map { (level, scores, _) -> grappler.metBy(Level.of(level), scores, casts = false) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spell recall is read as level 19 and casting spells`() {
        // Given
        val table = listOf((19 to true) to true, (19 to false) to false, (18 to true) to false)
        val expected = table.map { it.second }

        // When
        val recall = shipped<FeatEntry>("srd52:feat/boon-of-spell-recall").prerequisite
        val actual = table.map { (asked, _) -> recall.metBy(Level.of(asked.first), scores(), asked.second) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prerequisite needing armor training or a campaign is told and met by no one`() {
        // Given
        val table = listOf(
            "{ armor: shield }" to NotPlayedYet("prerequisite.armor", "armor"),
            "{ level: 1, campaign: a-world }" to NotPlayedYet("prerequisite.campaign", "campaign"),
        )
        val expected = table.map { (_, told) -> listOf(told) to false }

        // When
        val actual = table.map { (written, _) ->
            val feat = aFeatNeeding(written)
            feat.notPlayed to feat.prerequisite.metBy(Level.of(20), scores(30, 30), casts = true)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prerequisite of spellcasting written false asks for no spells`() {
        // Given
        val expected = true

        // When
        val actual = aFeatNeeding("{ level: 4, spellcasting: false }").prerequisite.metBy(Level.of(4), scores(), casts = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `abilities without a least score, a least score without abilities, and a key no prerequisite has refuse the feat`() {
        // Given
        val table = listOf(
            "{ abilities: [str] }" to "0.prerequisite.min: missing, expected a number",
            "{ min: 13 }" to "0.prerequisite.abilities: missing, expected a list",
            "{ level: 4, tool: thieves-tools }" to "0.prerequisite: unknown key \"tool\"",
        )
        val expected = table.map { (_, refused) -> listOf(refused) }

        // When
        val actual = table.map { (written, _) ->
            toldOf("feats/f.yaml", "{ id: 'a:feat/x', name: X, category: general, text: T, prerequisite: $written }")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level past the twentieth or below the first, and a least score past 30 or below 1, refuse the feat`() {
        // Given
        val table = listOf(
            "{ level: 21 }" to "0.prerequisite.level: must be at most 20",
            "{ level: 0 }" to "0.prerequisite.level: must be at least 1",
            "{ abilities: [str], min: 31 }" to "0.prerequisite.min: must be at most 30",
            "{ abilities: [str], min: 0 }" to "0.prerequisite.min: must be at least 1",
        )
        val expected = table.map { (_, refused) -> listOf(refused) }

        // When
        val actual = table.map { (written, _) ->
            toldOf("feats/f.yaml", "{ id: 'a:feat/x', name: X, category: general, text: T, prerequisite: $written }")
        }

        // Then
        assertEquals(expected, actual)
    }
}

// The SRD's Epic Boon feats, each needing level 19.
private val SRD_EPIC_BOONS = listOf(
    "boon-of-combat-prowess", "boon-of-dimensional-travel", "boon-of-fate", "boon-of-irresistible-offense",
    "boon-of-spell-recall", "boon-of-the-night-spirit", "boon-of-truesight",
)
