package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_CLERIC
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_DRUID
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_WIZARD
import com.yonatankarp.reroll.dnd.feature.ORIGIN_FEATS
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import com.yonatankarp.reroll.dnd.feature.SKILLED
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped feat is read as the rules are tested with it: the feature it grants, what it asks, and whether it teaches
// spells; its category sorts it among the feats a choice offers.
class FeatsTest {
    @Test
    fun `a feat grants the feature the rules are tested with`() {
        // Given
        val feats = listOf(ALERT, DEFENSE, SAVAGE_ATTACKER)
        val expected = feats.map { listOfNotNull(it.grant?.id?.toString()) }

        // When
        val actual = feats.map { feat -> shipped<FeatEntry>(feat.id.toString()).grants.map { it.toString() } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the feature a feat grants does what the rules are tested with`() {
        // Given
        val feats = listOf(ALERT, DEFENSE, SAVAGE_ATTACKER)
        val expected = feats.map { feat -> feat.grant?.passives.orEmpty().map(::seen) }

        // When
        val actual = feats.map { feat -> shipped<FeatEntry>(feat.id.toString()).grants.flatMap { shippedPassives(it.toString()) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the origin feats are those the rules offer and magic initiate printed with its versions`() {
        // Given
        val expected = (ORIGIN_FEATS.map { it.id.toString() } + "srd52:feat/magic-initiate").toSet()

        // When
        val actual = shippedIds("feats").map { it.toString() }
            .filter { shipped<FeatEntry>(it).category == FeatEntry.Category.Origin }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defense is a fighting style and an epic boon is its own category`() {
        // Given
        val expected = listOf(FeatEntry.Category.FightingStyle, FeatEntry.Category.EpicBoon, FeatEntry.Category.General)

        // When
        val actual = listOf("srd52:feat/defense", "srd52:feat/boon-of-fate", "srd52:feat/grappler").map { shipped<FeatEntry>(it).category }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `skilled asks what the rules are tested with`() {
        // Given
        val expected = SKILLED.choices.map(::seen)

        // When
        val actual = shipped<FeatEntry>("srd52:feat/skilled").questions.map(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each version of magic initiate teaches spells and its spell choices are told`() {
        // Given
        val versions = listOf(MAGIC_INITIATE_CLERIC, MAGIC_INITIATE_DRUID, MAGIC_INITIATE_WIZARD)
        val expected = versions.map { it.teachesSpells to listOf(NotPlayedYet("choices.0", "spells"), NotPlayedYet("choices.1", "spells")) }

        // When
        val actual = versions.map { shipped<FeatEntry>(it.id.toString()) }.map { it.teachesSpells to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat teaches spells when any of its choices asks spells`() {
        // Given
        val skills = "{ kind: skills, id: s, count: 1, from: [arcana] }"
        val spells = "{ kind: spells, id: p, count: 1, maxLevel: 1 }"
        val table = listOf(
            listOf(spells, skills, skills) to true,
            listOf(skills, spells, skills) to true,
            listOf(skills, skills, spells) to true,
            listOf(skills, skills, skills) to false,
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (choices, _) ->
            readOf<FeatEntry>("feats/f.yaml", "a:feat/x", "{ id: 'a:feat/x', name: X, category: origin, text: T, choices: [${choices.joinToString()}] }")
                .teachesSpells
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ability score increase and a prerequisite are told`() {
        // Given
        val expected = listOf(NotPlayedYet("abilityIncrease", "abilityIncrease"), NotPlayedYet("prerequisite", "prerequisite"))

        // When
        val actual = shipped<FeatEntry>("srd52:feat/grappler").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat of another setting's category is told and has none`() {
        // Given
        val expected = null to listOf(NotPlayedYet("category", "darkGift"))

        // When
        val read = readOf<FeatEntry>("feats/f.yaml", "a:feat/x", "{ id: 'a:feat/x', name: X, category: darkGift, text: T }")
        val actual = read.category to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
