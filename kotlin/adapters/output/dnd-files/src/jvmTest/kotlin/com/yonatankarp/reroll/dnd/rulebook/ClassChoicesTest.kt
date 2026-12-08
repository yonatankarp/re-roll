package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.classId
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// What a level of a class asks beside what it states: its table's gains, each asked once, and a stated choice of the
// same id in its place.
class ClassChoicesTest {
    private val anyTwoSkills = CharacterClass.Choice.Skills(2, Skill.entries)

    // Features with variants of their own, following another's pick, and two fighting styles, one with variants.
    private val features = fileOf(
        "{ id: 'a:feature/own', name: Own, text: T, automation: full, variants: [{ id: one, name: One }, { id: two, name: Two }] }",
        "{ id: 'a:feature/following', name: Following, text: T, automation: full, " +
            "variants: [{ id: one, name: One }, { id: two, name: Two }], follows: 'a:feature/own' }",
        "{ id: 'a:feature/c-fighting-style', name: Styled, text: T, automation: full, " +
            "variants: [{ id: one, name: One }, { id: two, name: Two }] }",
        "{ id: 'a:feature/d-fighting-style', name: Plain, text: T, automation: full }",
    )

    private fun asked(levels: String, level: Int = 1): List<CharacterClass.Choice> {
        val rulebook = rulebookWith(mapOf("classes/c.yaml" to fileOf(aClass(levels)), "features/f.yaml" to features))
        return requireNotNull(rulebook.characterClass(classId("a:class/c"))).choicesAt(Level.of(level))
    }

    // A choice in words: a fighting style by its feats' ids, a variant by its feature's id.
    private fun words(choice: CharacterClass.Choice): String = when (choice) {
        is CharacterClass.Choice.FightingStyle -> "fighting style ${choice.feats.map { it.id.toString() }}"
        is CharacterClass.Choice.Variant -> "variant ${choice.feature.id}"
        is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.Cantrips,
        is CharacterClass.Choice.Spells, is CharacterClass.Choice.WeaponMastery, CharacterClass.Choice.Subclass,
        is CharacterClass.Choice.Invocations, is CharacterClass.Choice.SpellsFrom,
        -> choice.toString()
    }

    @Test
    fun `a first level stating no skills asks for any two`() {
        // Given
        val expected = listOf(anyTwoSkills)

        // When
        val actual = asked("[{ level: 1 }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stated choice comes first and one gained of another id is asked besides`() {
        // Given
        val expected = listOf(CharacterClass.Choice.WeaponMastery(1), anyTwoSkills, CharacterClass.Choice.WeaponMastery(2))

        // When
        val actual = asked("[{ level: 1, choices: [{ kind: weaponMastery, id: m, count: 1 }], scaling: { weaponMastery: 2 } }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stated choice takes the place of the one gained under its id`() {
        // Given
        val expected = listOf(CharacterClass.Choice.WeaponMastery(1), anyTwoSkills)

        // When
        val actual = asked(
            "[{ level: 1, choices: [{ kind: weaponMastery, id: weapon-mastery, count: 1 }], scaling: { weaponMastery: 2 } }]",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cantrips gained are asked and spells gained are not without a slot`() {
        // Given
        val expected = listOf(anyTwoSkills, CharacterClass.Choice.Cantrips(1))

        // When
        val actual = asked("[{ level: 1, scaling: { preparedSpells: 2, cantrips: 1 } }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells gained are asked once there is a slot`() {
        // Given
        val expected = listOf(anyTwoSkills, CharacterClass.Choice.Spells(2))

        // When
        val actual = asked("[{ level: 1, slots: [2], scaling: { preparedSpells: 2 } }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `masteries gained at the first level are asked and fewer later ask for none`() {
        // Given
        val expected = listOf(listOf(anyTwoSkills, CharacterClass.Choice.WeaponMastery(3)), emptyList())

        // When
        val levels = "[{ level: 1, scaling: { weaponMastery: 3 } }, { level: 2, scaling: { weaponMastery: 2 } }]"
        val actual = listOf(asked(levels, 1), asked(levels, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature granted with variants asks which unless it follows another's pick`() {
        // Given
        val expected = listOf(anyTwoSkills.toString(), "variant a:feature/own")

        // When
        val actual = asked("[{ level: 1, grants: ['a:feature/own', 'a:feature/following'] }]").map(::words)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighting style asks for a fighting style feat unless it has variants, which are asked instead`() {
        // Given
        val styles = listOf("archery", "defense", "great-weapon-fighting", "two-weapon-fighting").map { "srd52:feat/$it" }
        val expected = listOf(anyTwoSkills.toString(), "fighting style $styles", "variant a:feature/c-fighting-style")

        // When
        val actual = asked("[{ level: 1, grants: ['a:feature/c-fighting-style', 'a:feature/d-fighting-style'] }]").map(::words)

        // Then
        assertEquals(expected, actual)
    }
}
