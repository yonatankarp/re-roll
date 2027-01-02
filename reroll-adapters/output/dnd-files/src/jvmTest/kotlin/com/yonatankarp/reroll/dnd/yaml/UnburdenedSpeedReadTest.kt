package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A bonus to Speed lost in some armour, read whole or told: the shipped Fast Movement, Roving and Unarmored Movement,
// whose scaling number is 4 for ACreature.

/** A bonus to speed of [amount], with [beside] written beside it and [outside] outside its modifier. */
private fun aSpeedBonusOf(amount: String, outside: String, beside: String = "") =
    aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: speed, amount: $amount $beside }, $outside }")

class UnburdenedSpeedReadTest {
    @Test
    fun `fast movement plays as 10 feet lost in heavy armour`() {
        // Given
        val expected = listOf("unburdened speed" to (10 to Passive.UnburdenedSpeed.LostIn.HeavyArmour)) to emptyList<NotPlayedYet>()

        // When
        val read = shipped<FeatureEntry>("srd52:feature/fast-movement")
        val actual = read.passives.map(::seen) to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `unarmored movement plays as its table's feet lost in armour or a shield`() {
        // Given
        val expected = listOf("unburdened speed" to (4 to Passive.UnburdenedSpeed.LostIn.ArmourOrShield)) to emptyList<NotPlayedYet>()

        // When
        val read = shipped<FeatureEntry>("srd52:feature/unarmored-movement")
        val actual = read.passives.map(::seen) to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `roving plays as 10 feet lost in heavy armour, a climb speed and a swim speed`() {
        // Given
        val expected = listOf(
            "unburdened speed" to (10 to Passive.UnburdenedSpeed.LostIn.HeavyArmour), Passive.ClimbSpeed, Passive.SwimSpeed,
        ) to emptyList<NotPlayedYet>()

        // When
        val read = shipped<FeatureEntry>("srd52:feature/roving")
        val actual = read.passives.map(::seen) to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acrobatic movement is told and left out, both on walls and across liquids`() {
        // Given
        val expected = emptyList<Passive>() to listOf("passives.0.armor", "passives.1.modifier", "passives.1.armor")

        // When
        val read = shipped<FeatureEntry>("srd52:feature/acrobatic-movement")
        val actual = read.passives to read.notPlayed.map { it.at }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to speed that rolls dice is told and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf("passives.0.modifier.amount.dice")

        // When
        val read = aSpeedBonusOf("{ dice: 1d4, bonus: { base: 10 } }", "armor: none")
        val actual = read.passives to read.notPlayed.map { it.at }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to speed while bloodied is told and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf("passives.0.bloodied")

        // When
        val read = aSpeedBonusOf("{ bonus: { base: 10 } }", "armor: none, bloodied: true")
        val actual = read.passives to read.notPlayed.map { it.at }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to speed given once is told and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf("passives.0.modifier.once")

        // When
        val read = aSpeedBonusOf("{ bonus: { base: 10 } }", "armor: noHeavy", beside = ", once: true")
        val actual = read.passives to read.notPlayed.map { it.at }

        // Then
        assertEquals(expected, actual)
    }
}
