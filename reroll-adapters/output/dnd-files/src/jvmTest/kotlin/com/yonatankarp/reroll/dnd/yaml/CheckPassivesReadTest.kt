package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

private const val THE_MODIFIER = "passives.0.modifier"

/** What a feature with the [modifier] all the time gives, and where its file is told as not played. */
private fun aFeatureWithTheModifier(modifier: String): Pair<List<Passive>, List<String>> =
    aFeatureWithPassives("{ kind: modifier, modifier: $modifier }").let { read -> read.passives to read.notPlayed.map { it.at } }

// What the SRD's features that change a D20 Test or an ability check read as, each as it ships.
class CheckPassivesReadTest {
    @Test
    fun `a halfling's luck as the srd ships it rolls a 1 again and tells nothing`() {
        // Given
        val expected = listOf<Passive>(Passive.RerollsAOne) to emptyList<NotPlayedYet>()

        // When
        val read = shipped<FeatureEntry>("srd52:feature/halfling-luck")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `jack of all trades as the srd ships it adds half the proficiency bonus and tells nothing`() {
        // Given
        val expected = listOf<Passive>(Passive.HalfProficiency) to emptyList<NotPlayedYet>()

        // When
        val read = shipped<FeatureEntry>("srd52:feature/jack-of-all-trades")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `reliable talent as the srd ships it counts a d20 as 10 and tells nothing`() {
        // Given
        val expected = listOf<Passive>(Passive.CheckFloor(D20Face.of(10))) to emptyList<NotPlayedYet>()

        // When
        val read = shipped<FeatureEntry>("srd52:feature/reliable-talent")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least d20 of 1 is refused, as every d20 shows it`() {
        // Given
        val expected = listOf("0.passives.0.modifier.value: must be at least 2")

        // When
        val actual = toldOfAFeatureWith("passives: [{ kind: modifier, modifier: { kind: checkFloor, value: 1, proficient: true } }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least d20 on every check is told and gives nothing`() {
        // Given
        val expected = emptyList<Passive>() to listOf(THE_MODIFIER)

        // When
        val actual = aFeatureWithTheModifier("{ kind: checkFloor, value: 10 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least d20 on one ability's checks is told and gives nothing`() {
        // Given
        val expected = emptyList<Passive>() to listOf("$THE_MODIFIER.ability")

        // When
        val actual = aFeatureWithTheModifier("{ kind: checkFloor, value: 15, ability: cha, proficient: true }")

        // Then
        assertEquals(expected, actual)
    }
}
