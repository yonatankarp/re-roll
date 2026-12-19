package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// The words of each closed set are those the readers read: each word of a set is read where the content names one of
// that set, and a word outside it is refused with the set's every word named.
class DndWordsTest {
    @Test
    fun `the abilities are the six, Strength first`() {
        // Given
        val expected = listOf("str", "dex", "con", "int", "wis", "cha")

        // When
        val actual = DndWords.abilities

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the damage types are the thirteen, alphabetically`() {
        // Given
        val expected = listOf(
            "acid", "bludgeoning", "cold", "fire", "force", "lightning", "necrotic",
            "piercing", "poison", "psychic", "radiant", "slashing", "thunder",
        )

        // When
        val actual = DndWords.damageTypes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the conditions are the fourteen, alphabetically`() {
        // Given
        val expected = listOf(
            "blinded", "charmed", "deafened", "frightened", "grappled", "incapacitated", "invisible",
            "paralyzed", "petrified", "poisoned", "prone", "restrained", "stunned", "unconscious",
        )

        // When
        val actual = DndWords.conditions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the schools are the eight, alphabetically`() {
        // Given
        val expected = listOf(
            "abjuration", "conjuration", "divination", "enchantment", "evocation", "illusion", "necromancy", "transmutation",
        )

        // When
        val actual = DndWords.spellSchools

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the creature types are the fourteen, alphabetically`() {
        // Given
        val expected = listOf(
            "aberration", "beast", "celestial", "construct", "dragon", "elemental", "fey",
            "fiend", "giant", "humanoid", "monstrosity", "ooze", "plant", "undead",
        )

        // When
        val actual = DndWords.creatureTypes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ability is read as a background's ability`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOf(
            "backgrounds/b.yaml",
            *DndWords.abilities.chunked(3).mapIndexed { place, three -> aBackground("x$place", three.joinToString()) }.toTypedArray(),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background's ability outside the abilities is refused with every ability named`() {
        // Given
        val expected = DndWords.abilities

        // When
        val actual = namedBy(toldOf("backgrounds/b.yaml", aBackground("x", "str, dex, luck")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each damage type is read as an attack's damage`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOfMonsters(DndWords.damageTypes) { aStatBlock("actions: [${A_CLAW.replace("type: slashing", "type: $it")}]") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage type outside the damage types is refused with every damage type named`() {
        // Given
        val expected = DndWords.damageTypes

        // When
        val actual = namedBy(toldOfAMonsterWith("actions: [${A_CLAW.replace("type: slashing", "type: sonic")}]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each condition is read as one a spell's hit gives`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOf("spells/s.yaml", *DndWords.conditions.mapIndexed { place, condition -> aSpell("x$place", condition = condition) }.toTypedArray())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition outside the conditions is refused with every condition named`() {
        // Given
        val expected = DndWords.conditions

        // When
        val actual = namedBy(toldOf("spells/s.yaml", aSpell("x", condition = "exhaustion")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each school is read as a spell's school`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOf("spells/s.yaml", *DndWords.spellSchools.mapIndexed { place, school -> aSpell("x$place", school = school) }.toTypedArray())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a school outside the schools is refused with every school named`() {
        // Given
        val expected = DndWords.spellSchools

        // When
        val actual = namedBy(toldOf("spells/s.yaml", aSpell("x", school = "hedge")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each size is read as a stat block's size`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOfMonsters(DndWords.sizes) { aStatBlock("size: $it") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sizes run from Tiny to Gargantuan`() {
        // Given
        val expected = listOf("tiny", "small", "medium", "large", "huge", "gargantuan")

        // When
        val actual = DndWords.sizes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's size outside the sizes is refused with every size named, those the rules play first`() {
        // Given
        val expected = DndWords.sizes.slice(1..3) + DndWords.sizes.first() + DndWords.sizes.drop(4)

        // When
        val actual = namedBy(toldOfAMonsterWith("size: colossal"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species' size outside Tiny to Large is refused with those four named`() {
        // Given
        val expected = DndWords.sizes.take(4)

        // When
        val actual = namedBy(toldOf("species/s.yaml", "{ id: 'a:species/x', name: X, text: T, size: huge, speed: 25 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each creature type is read as a stat block's creature type`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOfMonsters(DndWords.creatureTypes) { aStatBlock(creatureType = it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature type outside the creature types is refused with every creature type named`() {
        // Given
        val expected = DndWords.creatureTypes

        // When
        val actual = namedBy(toldOfAMonsterWith(creatureType = "dinosaur"))

        // Then
        assertEquals(expected, actual)
    }
}

// What the author of the adventure a is told of one stat block for each of [words], each written by [statBlock] and
// given an id of its own.
private fun toldOfMonsters(words: List<String>, statBlock: (String) -> String): List<String> =
    toldOf("monsters/m.yaml", *words.mapIndexed { place, word -> statBlock(word).replace("'a:monster/x'", "'a:monster/x$place'") }.toTypedArray())

// The words the one refusal of [told] that names a set's words names, in order.
private fun namedBy(told: List<String>): List<String> =
    QUOTED.findAll(told.single { "must be one of" in it }.substringAfter("must be one of")).map { it.groupValues[1] }.toList()

private val QUOTED = Regex("\"([^\"]*)\"")

// A spell under the id a:spell/[name] of the [school] written, whose attack's hit gives the [condition] written until
// the end of the caster's next turn.
private fun aSpell(name: String, school: String = "evocation", condition: String = "poisoned") =
    "{ id: 'a:spell/$name', name: X, school: $school, classes: ['srd52:class/wizard'], castingTime: Action, range: 60 feet, " +
        "components: V, text: T, automation: full, level: 1, duration: instantaneous, activation: { cost: [action, slot], " +
        "targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, " +
        "damage: [{ amount: { dice: 2d8 }, type: poison }], onHit: [{ kind: applyCondition, condition: $condition, " +
        "duration: { until: yourNextTurnEnd } }] } } }"

// A background under the id a:background/[name], of the [abilities] written.
private fun aBackground(name: String, abilities: String) =
    "{ id: 'a:background/$name', name: X, abilities: [$abilities], skills: [] }"
