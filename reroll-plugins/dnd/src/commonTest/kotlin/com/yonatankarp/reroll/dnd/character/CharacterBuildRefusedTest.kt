package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Answer.Abilities.Cap
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.IncreaseBeyondBackground
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.IncreaseOutOfRange
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.IncreaseOutsideBackground
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.NoLevelData
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.NoLevels
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.TooManyLevels
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import kotlin.test.Test
import kotlin.test.assertEquals

// What is found of a build that cannot be. The soldier's background lists Strength, Dexterity and Constitution.
class CharacterBuildRefusedTest {
    @Test
    fun `a build with no levels is refused`() {
        // Given
        val expected = listOf<Finding>(NoLevels)

        // When
        val actual = buildOf(levels = emptyList()).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a build of 21 levels is refused`() {
        // Given
        val expected = listOf<Finding>(TooManyLevels(21))

        // When
        val actual = buildOf(levels = levels(FIGHTER, 21)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `levels past the twentieth are counted but not looked at`() {
        // Given
        val expected = listOf(TooManyLevels(21)) + (2..20).map { NoLevelData(ONE_LEVEL.id, Level.of(it)) }

        // When
        val actual = buildOf(levels = levels(ONE_LEVEL, 21)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `too many levels are found before anything wrong with the background increase`() {
        // Given
        val expected = listOf(TooManyLevels(21), IncreaseOutOfRange(Constitution, 3))

        // When
        val actual = buildOf(increase = mapOf(Constitution to 3), levels = levels(FIGHTER, 21)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background increase of 0 is out of range`() {
        // Given
        val expected = listOf<Finding>(IncreaseOutOfRange(Strength, 0))

        // When
        val actual = buildOf(increase = mapOf(Strength to 0)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background increase of 3 is out of range`() {
        // Given
        val expected = listOf<Finding>(IncreaseOutOfRange(Constitution, 3))

        // When
        val actual = buildOf(increase = mapOf(Constitution to 3)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background increase to an ability the background does not list is refused`() {
        // Given
        val expected = listOf<Finding>(IncreaseOutsideBackground(Intelligence))

        // When
        val actual = buildOf(increase = mapOf(Intelligence to 2, Constitution to 1)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background increase of more than 3 in all is refused, whatever its shape`() {
        // Given
        val table = listOf(
            mapOf(Strength to 2, Dexterity to 1) to emptyList(),
            mapOf(Strength to 1, Dexterity to 1, Constitution to 1) to emptyList(),
            mapOf(Strength to 2, Dexterity to 2) to listOf(IncreaseBeyondBackground(4)),
            mapOf(Strength to 2, Dexterity to 1, Constitution to 1) to listOf<Finding>(IncreaseBeyondBackground(4)),
        )
        val expected = table.map { (_, findings) -> findings }

        // When
        val actual = table.map { (increase, _) -> buildOf(increase = increase).findings() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background increase wrong on its first, a middle and its last ability lists amounts then abilities`() {
        // Given
        val expected = listOf(
            IncreaseOutOfRange(Strength, 3), IncreaseOutOfRange(Charisma, -1),
            IncreaseOutsideBackground(Intelligence), IncreaseOutsideBackground(Wisdom),
            IncreaseOutsideBackground(Charisma),
        )

        // When
        val actual = buildOf(increase = mapOf(Charisma to -1, Strength to 3, Wisdom to 1, Intelligence to 2)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answered increases out of range at the first and the last level are both found`() {
        // Given
        val expected = listOf<Finding>(IncreaseOutOfRange(Dexterity, 3), IncreaseOutOfRange(Wisdom, 0))
        val build = buildOf(
            levels = listOf(
                level(FIGHTER, increase(Dexterity to 3)),
                level(FIGHTER),
                level(FIGHTER, skills(Arcana), increase(Wisdom to 0)),
            ),
        )

        // When
        val actual = build.findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last answer of a level is checked after one in range and a skills answer`() {
        // Given
        val expected = listOf<Finding>(IncreaseOutOfRange(Wisdom, 3))
        val answers = level(FIGHTER, increase(Dexterity to 1), skills(Arcana), increase(Wisdom to 3))
        val build = buildOf(levels = listOf(answers))

        // When
        val actual = build.findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one answered increase out of range on its first and last abilities lists both in ability order`() {
        // Given
        val expected = listOf<Finding>(IncreaseOutOfRange(Strength, 3), IncreaseOutOfRange(Charisma, 0))
        val build = buildOf(levels = listOf(level(FIGHTER, increase(Charisma to 0, Wisdom to 1, Strength to 3))))

        // When
        val actual = build.findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second level in a class with data for its first and third only is refused`() {
        // Given
        val expected = listOf<Finding>(NoLevelData(FIRST_AND_THIRD.id, Level.of(2)))

        // When
        val actual = buildOf(levels = listOf(level(FIRST_AND_THIRD), level(FIRST_AND_THIRD))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class level is counted across the levels of another class between`() {
        // Given
        val expected = listOf(NoLevelData(ONE_LEVEL.id, Level.of(2)), IncreaseOutOfRange(Charisma, 3))
        val build = buildOf(
            levels = listOf(level(ONE_LEVEL), level(FIGHTER), level(ONE_LEVEL, increase(Charisma to 3))),
        )

        // When
        val actual = build.findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `everything wrong is found at once, the background first and then level by level`() {
        // Given
        val expected = listOf(
            IncreaseOutOfRange(Intelligence, 3), IncreaseOutsideBackground(Intelligence),
            IncreaseOutOfRange(Strength, 5),
            NoLevelData(ONE_LEVEL.id, Level.of(2)),
        )
        val build = buildOf(
            increase = mapOf(Intelligence to 3),
            levels = listOf(level(FIGHTER, increase(Strength to 5)), level(ONE_LEVEL), level(ONE_LEVEL)),
        )

        // When
        val actual = build.findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `twenty levels of one class are nothing wrong`() {
        // Given
        val expected = emptyList<Finding>()

        // When
        val actual = buildOf(levels = levels(FIGHTER, 20)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `increases of 1 and 2 inside the background and up to 30 are nothing wrong`() {
        // Given
        val expected = emptyList<Finding>()
        val build = buildOf(
            increase = mapOf(Strength to 2, Dexterity to 1),
            levels = listOf(level(FIGHTER, increase(Intelligence to 1, Charisma to 2, cap = Cap.Thirty))),
        )

        // When
        val actual = build.findings()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val ONE_LEVEL = characterClass("test:class/one-level", levels = mapOf(Level.of(1) to SpellSlots.None))
        val FIRST_AND_THIRD = characterClass(
            "test:class/first-and-third",
            levels = mapOf(Level.of(1) to SpellSlots.None, Level.of(3) to SpellSlots.None),
        )
    }
}
