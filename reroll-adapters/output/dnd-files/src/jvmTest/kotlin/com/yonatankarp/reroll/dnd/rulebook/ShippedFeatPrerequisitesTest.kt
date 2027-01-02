package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.offered
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.FeatEntry
import com.yonatankarp.reroll.dnd.yaml.shippedIds
import com.yonatankarp.reroll.dnd.yaml.shippedLibrary
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every entry the SRD 5.2 ships, as D&D reads it. */
private val srdEntries: List<DndEntry> by lazy {
    listOf("backgrounds", "classes", "equipment", "feats", "features", "species", "spells", "subclasses")
        .flatMap(::shippedIds).mapNotNull { shippedLibrary.entry(it) }.filterIsInstance<DndEntry>()
}

/** Scores of 10 but [strength]. */
private fun scores(strength: Int = 10): AbilityScores {
    val ten = Ability.Score.of(10)
    return AbilityScores(Ability.Score.of(strength), ten, ten, ten, ten, ten)
}

// Which of the SRD's feats a character may take by their prerequisites, as the rules query them by category, General
// feats and Epic Boons not offered by any choice yet; and the Fighting Style feats a shipped fighter is offered.
class ShippedFeatPrerequisitesTest {
    private val feats = Feats(Shelf(srdEntries, emptyMap()))

    private fun FeatEntry.Category.takenBy(level: Int, scores: AbilityScores, casts: Boolean) =
        feats.ofCategory(this).filter { it.prerequisite.metBy(Level.of(level), scores, casts) }.map { it.id.toString() }

    @Test
    fun `a general feat needs level 4 and grappler strength 13 besides`() {
        // Given
        val table = listOf(
            Pair(3, 13) to emptyList(),
            Pair(4, 12) to listOf("srd52:feat/ability-score-improvement"),
            Pair(4, 13) to listOf("srd52:feat/ability-score-improvement", "srd52:feat/grappler"),
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (asked, _) -> FeatEntry.Category.General.takenBy(asked.first, scores(asked.second), casts = false) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an epic boon needs level 19 and spell recall spells besides`() {
        // Given
        val boons = listOf(
            "boon-of-combat-prowess", "boon-of-dimensional-travel", "boon-of-fate", "boon-of-irresistible-offense",
            "boon-of-spell-recall", "boon-of-the-night-spirit", "boon-of-truesight",
        ).map { "srd52:feat/$it" }
        val expected = listOf(emptyList(), boons - "srd52:feat/boon-of-spell-recall", boons)

        // When
        val actual = listOf(18 to true, 19 to false, 19 to true).map { (level, casts) ->
            FeatEntry.Category.EpicBoon.takenBy(level, scores(), casts)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped fighter is offered every fighting style but its own defense, each requiring the fighting style it has`() {
        // Given
        val fighter = goblinAmbushRulebook.pregens.single { it.id.toString() == "srd52:pregen/fighter" }.build
        val ownClass = fighter.levels.first().characterClass
        val styles = ownClass.choicesAt(Level.of(1)).filterIsInstance<CharacterClass.Choice.FightingStyle>().single()
        val expected = listOf("archery", "great-weapon-fighting", "two-weapon-fighting").map { "srd52:feat/$it" }

        // When
        val actual = fighter.offered(styles, ownClass, Level.of(1), emptyMap()).filterIsInstance<Pick.FightingStyle>()
            .map { it.feat.id.toString() }

        // Then
        assertEquals(expected, actual)
    }
}
