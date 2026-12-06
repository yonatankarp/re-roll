package com.yonatankarp.reroll.dnd.formula

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ScalingKeyTest {
    @Test
    fun readsEveryKeyTheShippedContentWritesButTheAbilityModifiers() {
        // Given: every key of a class's or subclass's scaling table in plugins/rules/srd52, and the keys its
        // companions read that no table holds (scratchpad keys-dnd-d5.mjs)
        val keys = listOf(
            "actionSurge", "bardicDie", "cantrips", "channelDivinity", "divineSpark", "eldritchInvocations",
            "favoredEnemy", "focusPoints", "indomitable", "martialArtsDie", "preparedSpells", "pullOfDeathDie",
            "rageDamage", "rages", "secondWind", "sneakAttackD6", "sorceryPoints", "unarmoredMovement",
            "weaponMastery", "wildShape", "spellDc", "spellLevel",
        )
        val expected = keys

        // When
        val actual = keys.map { ScalingKey.parse(it).toString() }

        // Then
        assertEquals(expected, actual)
    }

    // The TypeScript game takes any text as a key; one that no class writes reads as missing there. Sear Undead's
    // "mod:wis" (TS fills a "mod:<ability>" key for each ability) is refused until the slice that reads it.
    @Test
    fun refusesWhatNoClassWritesAsAKey() {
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
    fun askingOutrightForAKeyThatCannotBeReadFails() {
        // Given
        val expected = "Not a scaling key: \"second-wind\""

        // When
        val actual = assertFailsWith<IllegalArgumentException> { ScalingKey.of("second-wind") }.message

        // Then
        assertEquals(expected, actual)
    }
}
