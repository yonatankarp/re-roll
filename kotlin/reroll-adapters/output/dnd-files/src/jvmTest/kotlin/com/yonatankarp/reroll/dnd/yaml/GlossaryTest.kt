package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals

// The rules terms the game's words explain from a book's glossary, the books looked in, and the glossary's folders.
class GlossaryTest {
    @Test
    fun `the glossary explains 115 terms each under its own id`() {
        // Given
        val expected = 115 to 115

        // When
        val actual = GLOSSARY_TERMS.size to GLOSSARY_TERMS.map { it.id }.toSet().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every condition and kind of damage the rules know has its term`() {
        // Given
        val expected = emptyList<String>()

        // When
        val ids = GLOSSARY_TERMS.map { it.id }.toSet()
        val actual = (Condition.entries.map { "condition:${it.name.lowercase()}" } + DamageType.entries.map { "damage:${it.name.lowercase()}" })
            .filter { it !in ids }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the terms are the conditions damage types actions weapon words rules creature types and skills`() {
        // Given
        val expected = mapOf(
            "condition" to 14, "damage" to 13, "action" to 12, "mastery" to 7, "property" to 6, "rule" to 31,
            "creature-type" to 14, "skill" to 18,
        )

        // When
        val actual = GLOSSARY_TERMS.groupingBy { it.id.substringBefore(':') }.eachCount()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a term is explained by its entity in the words the game writes for it`() {
        // Given
        val cases = listOf(
            "condition:prone" to GlossaryTerm("condition:prone", "condition/prone", listOf("prone", "Prone")),
            "action:shove" to
                GlossaryTerm("action:shove", "rule-term/unarmed-strike", listOf("Shove", "Unarmed Strike")),
            "action:dodge" to GlossaryTerm("action:dodge", "action/dodge", listOf("Dodge", "dodging", "Dodging")),
            "mastery:slow" to GlossaryTerm("mastery:slow", "weapon-mastery/slow", listOf("slowed", "Slowed")),
            "damage:fire" to GlossaryTerm("damage:fire", "rule-term/damage-types", listOf("fire")),
            "property:two-handed" to
                GlossaryTerm("property:two-handed", "weapon-property/two-handed", listOf("Two Handed", "Two-Handed")),
            "skill:sleightOfHand" to
                GlossaryTerm("skill:sleightOfHand", "skill/sleight-of-hand", listOf("Sleight of Hand")),
            "rule:exhaustion" to GlossaryTerm(
                "rule:exhaustion", "condition/exhaustion", listOf("exhaustion", "Exhaustion", "exhausted", "Exhausted"),
            ),
            "creature-type:fey" to
                GlossaryTerm("creature-type:fey", "rule-term/creature-type", listOf("Fey"), listOf("monster-manual")),
            "creature-type:monstrosity" to GlossaryTerm(
                "creature-type:monstrosity", "rule-term/creature-type", listOf("Monstrosity", "Monstrosities"),
                listOf("monster-manual"),
            ),
        )
        val expected = cases.map { (_, term) -> term }

        // When
        val actual = cases.map { (id, _) -> GLOSSARY_TERMS.single { it.id == id } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the creature types look in a book of their own the monster manual`() {
        // Given
        val creatureTypes = GLOSSARY_TERMS.filter { it.id.startsWith("creature-type:") }
        val expected = creatureTypes.map { it.id to listOf("monster-manual") }

        // When
        val actual = GLOSSARY_TERMS.mapNotNull { term -> term.books?.let { term.id to it } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every term is explained by an entity of a glossary kind`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = GLOSSARY_TERMS.map { it.entity }.filter { it.substringBefore('/') !in GLOSSARY_KINDS.values }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the whole table of ids entities books and words is the one ported`() {
        // Given
        val expected = "506b81a567a3012f5e9021979af29f84b70c6e0c3d5783494648b9e27db33358"

        // When
        val table = GLOSSARY_TERMS.joinToString("\n") {
            "${it.id}|${it.entity}|${it.books.orEmpty().joinToString(",")}|${it.words.joinToString(",")}"
        }
        val actual = MessageDigest.getInstance("SHA-256").digest(table.toByteArray())
            .joinToString("") { "%02x".format(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the books looked in are the handbook the guide the basic rules and the srd best first`() {
        // Given
        val expected = listOf("phb", "dmg", "basic-rules", "srd52")

        // When
        val actual = GLOSSARY_BOOKS

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a glossary has ten folders each of its own kind`() {
        // Given
        val expected = mapOf(
            "rule-terms" to "rule-term", "conditions" to "condition", "actions" to "action", "senses" to "sense",
            "skills" to "skill", "creature-types" to "creature-type", "areas-of-effect" to "area-of-effect",
            "weapon-properties" to "weapon-property", "weapon-masteries" to "weapon-mastery", "attitudes" to "attitude",
        )

        // When
        val actual = GLOSSARY_KINDS

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every glossary folder but the conditions is of a kind not played`() {
        // Given
        val expected = GLOSSARY_KINDS - "conditions"

        // When
        val actual = UNPLAYED_KINDS.filterKeys { it in GLOSSARY_KINDS }

        // Then
        assertEquals(expected, actual)
    }
}
