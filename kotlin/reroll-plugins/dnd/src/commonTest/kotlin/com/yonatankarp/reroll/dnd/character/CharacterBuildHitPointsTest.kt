package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.character.CharacterBuild.LevelEntry
import kotlin.test.Test
import kotlin.test.assertEquals

// Hit points of an acolyte with a Constitution of 14 unless the test says otherwise.
class CharacterBuildHitPointsTest {
    @Test
    fun `a level 1 character has its hit die maximum and its constitution modifier`() {
        // Given
        val expected = 10

        // When
        val actual = anAcolyte(levels(CLERIC, 1)).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each level after the first adds the hit die fixed value and the constitution modifier`() {
        // Given
        val expected = 143

        // When
        val actual = anAcolyte(levels(CLERIC, 20)).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a negative constitution modifier counts at every level, each level adding at least one`() {
        // Given: Constitution 3 (-4) on a d6: 6 - 4 at level 1, then 4 - 4 at levels 2 and 3, raised to 1 each
        val expected = 4

        // When
        val actual = anAcolyte(levels(WIZARD, 3), constitution = 3).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level adds at least one hit point, however low the constitution`() {
        // Given: a d6 wizard with a Constitution of 1, whose fixed 4 less 5 would be -1 at levels 2 and 3
        val expected = 3

        // When
        val actual = anAcolyte(levels(WIZARD, 3), constitution = 1).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a constitution of 20 adds five at every level`() {
        // Given
        val expected = 26

        // When
        val actual = anAcolyte(levels(FIGHTER, 2), constitution = 20).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a constitution raised at level 2 counts for level 1 too`() {
        // Given
        val expected = 22
        val build = anAcolyte(listOf(level(FIGHTER), level(FIGHTER, increase(Constitution to 2))), constitution = 14)

        // When
        val actual = build.built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character takes the die maximum at its first level only and each class fixed value after`() {
        // Given
        val table = listOf(
            levelsIn(CLERIC to 1, WIZARD to 2) to 22,
            levelsIn(CLERIC to 1, FIGHTER to 1, CLERIC to 1) to 25,
            levelsIn(CLERIC to 1, FIGHTER to 1, WIZARD to 1) to 24,
            levelsIn(CLERIC to 2, FIGHTER to 1) to 25,
            levelsIn(CLERIC to 1, PALADIN to 3) to 34,
            levelsIn(PALADIN to 2, RANGER to 2) to 36,
            levelsIn(ROGUE to 1, WIZARD to 1) to 16,
            levelsIn(CLERIC to 1, WARLOCK to 2) to 24,
            levelsIn(WARLOCK to 2, CLERIC to 1) to 24,
            levelsIn(CLERIC to 1, WIZARD to 1, WARLOCK to 2) to 30,
            levelsIn(CLERIC to 1, WARLOCK to 3) to 31,
            levelsIn(PALADIN to 2, WARLOCK to 1) to 27,
            levelsIn(SORCERER to 1, WARLOCK to 5) to 43,
            levelsIn(CLERIC to 10, PALADIN to 10) to 153,
            levelsIn(WARLOCK to 1) to 10,
            levelsIn(WARLOCK to 3) to 24,
        )
        val expected = table.map { (_, hitPoints) -> hitPoints }

        // When
        val actual = table.map { (levels, _) -> anAcolyte(levels).built().maxHp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rolled level adds the face of its hit die in place of the fixed value`() {
        // Given: a cleric's d8, a 7 and a 2 rolled at levels 2 and 3, Constitution +2 at each
        val levels = listOf(level(CLERIC), LevelEntry(CLERIC, emptyList(), hitDie = 7), LevelEntry(CLERIC, emptyList(), hitDie = 2))
        val expected = 10 + 9 + 4

        // When
        val actual = anAcolyte(levels).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rolled level adds at least one hit point`() {
        // Given: a 1 on a wizard's d6 with a Constitution of 8 (-1) gives 0, which becomes 1
        val levels = listOf(level(WIZARD), LevelEntry(WIZARD, emptyList(), hitDie = 1))
        val expected = 5 + 1

        // When
        val actual = anAcolyte(levels, constitution = 8).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rolled face counts its constitution as the constitution goes up later`() {
        // Given: a 3 rolled at level 2, then Constitution raised from 14 to 16 at level 3
        val levels = listOf(level(FIGHTER), LevelEntry(FIGHTER, emptyList(), hitDie = 3), level(FIGHTER, increase(Constitution to 2)))
        val expected = (10 + 3) + (3 + 3) + (6 + 3)

        // When
        val actual = anAcolyte(levels).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a face on the first level, or one the die can't show, is refused`() {
        // Given
        val table = listOf(
            listOf(LevelEntry(FIGHTER, emptyList(), hitDie = 10)) to listOf(CharacterBuild.Finding.HitDieFace(0, 10)),
            listOf(level(FIGHTER), LevelEntry(FIGHTER, emptyList(), hitDie = 11)) to listOf(CharacterBuild.Finding.HitDieFace(1, 11)),
            listOf(level(FIGHTER), LevelEntry(FIGHTER, emptyList(), hitDie = 0)) to listOf(CharacterBuild.Finding.HitDieFace(1, 0)),
            listOf(level(WIZARD), LevelEntry(WIZARD, emptyList(), hitDie = 7)) to listOf(CharacterBuild.Finding.HitDieFace(1, 7)),
            listOf(level(WIZARD), LevelEntry(WIZARD, emptyList(), hitDie = 6)) to emptyList(),
            // each level's face is held to its own class's die, not the first class's
            listOf(level(FIGHTER), LevelEntry(WIZARD, emptyList(), hitDie = 7)) to listOf(CharacterBuild.Finding.HitDieFace(1, 7)),
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (levels, _) ->
            when (val result = anAcolyte(levels)) {
                is CharacterBuild.Result.Built -> emptyList()
                is CharacterBuild.Result.Refused -> result.findings
            }
        }

        // Then
        assertEquals(expected, actual)
    }
}
