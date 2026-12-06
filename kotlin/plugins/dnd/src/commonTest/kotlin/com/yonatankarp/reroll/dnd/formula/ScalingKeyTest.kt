package com.yonatankarp.reroll.dnd.formula

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ScalingKeyTest {
    @Test
    fun readsEveryKeyTheShippedClassesWrite() {
        // Given: every scaling key in plugins/rules/srd52's classes, subclasses and features
        val keys = listOf(
            "actionSurge", "bardicDie", "cantrips", "channelDivinity", "choices", "divineSpark", "eldritchInvocations",
            "favoredEnemy", "focusPoints", "indomitable", "martialArtsDie", "preparedSpells", "pullOfDeathDie",
            "rageDamage", "rages", "secondWind", "sneakAttackD6", "sorceryPoints", "unarmoredMovement",
            "weaponMastery", "wildShape", "mod", "spellDc", "spellLevel", "x",
        )
        val expected = keys

        // When
        val actual = keys.map { ScalingKey.parse(it).toString() }

        // Then
        assertEquals(expected, actual)
    }

    // The TypeScript game takes any text as a key; one that is no class's key reads as missing there.
    @Test
    fun refusesWhatNoClassCouldWriteAsAKey() {
        // Given
        val refused = listOf(
            "", "SecondWind", "second-wind", "second_wind", "1d6", "6sneak", " rages", "rages ", "rages\n",
            "second wind", "räge", "sneakAttack-D6",
        )
        val expected = refused.map<String, ScalingKey?> { null }

        // When
        val actual = refused.map(ScalingKey::parse)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun askingOutrightForAKeyThatCannotBeReadFails() {
        // Given
        val expected = "Not a scaling key: \"second-wind\""

        // When
        val actual = assertFailsWith<IllegalArgumentException> { ScalingKey.of("second-wind") }.message

        // Then
        assertEquals(expected, actual)
    }
}
