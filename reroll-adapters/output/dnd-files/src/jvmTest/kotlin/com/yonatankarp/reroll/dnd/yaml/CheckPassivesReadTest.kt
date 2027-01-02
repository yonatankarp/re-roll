package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
