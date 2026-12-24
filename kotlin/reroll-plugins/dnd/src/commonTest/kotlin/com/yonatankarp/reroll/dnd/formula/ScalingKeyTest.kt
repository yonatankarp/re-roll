package com.yonatankarp.reroll.dnd.formula

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ScalingKeyTest {
    @Test
    fun `reads every key the shipped content writes but the ability modifiers`() {
        // Given: every key of a class's or subclass's scaling table in plugins/rules/srd52, and the keys its
        // companions read that no table holds
        val keys = listOf(
            "actionSurge", "bardicDie", "cantrips", "channelDivinity", "divineSpark", "eldritchInvocations",
            "favoredEnemy", "focusPoints", "indomitable", "martialArtsDie", "preparedSpells", "pullOfDeathDie",
            "rageDamage", "rages", "secondWind", "sneakAttackD6", "sorceryPoints", "spellbook", "unarmoredMovement",
            "weaponMastery", "wildShape", "spellDc", "spellLevel",
        )
        val expected = keys

        // When
        val actual = keys.map { ScalingKey.parse(it).toString() }

        // Then
        assertEquals(expected, actual)
    }

    // A key is one a class writes. Sear Undead's "mod:wis", an ability modifier written as a key, is refused until
    // the slice that reads it.
    @Test
    fun `refuses what no class writes as a key`() {
        // Given
        val refused = listOf(
            "", "SecondWind", "second-wind", "second_wind", "1d6", "6sneak", " rages", "rages ", "rages\n",
            "second wind", "räge", "sneakAttack-D6", "mod:wis",
        )
        val expected = refused.map<String, ScalingKey?> { null }

        // When
        val actual = refused.map(ScalingKey::parse)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking outright for a key that cannot be read fails`() {
        // Given
        val expected = "Not a scaling key: \"second-wind\""

        // When
        val actual = assertFailsWith<IllegalArgumentException> { ScalingKey.of("second-wind") }.message

        // Then
        assertEquals(expected, actual)
    }
}
