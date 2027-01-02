package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD's Use Magic Device (srd52:feature/use-magic-device) as read: which of its three passives play.
class UseMagicDeviceReadTest {
    @Test
    fun `its attunement to four items and its scrolls play, and its charges are told`() {
        // Given
        val expected = listOf(Passive.AttunementSlots(4), Passive.AnyScroll) to listOf(NotPlayedYet("passives.1", "chargeSaver"))

        // When
        val feature = shipped<FeatureEntry>("srd52:feature/use-magic-device")
        val actual = feature.passives to feature.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any scroll with an ability nobody knows is refused`() {
        // Given
        val expected = listOf("0.passives.0.ability: must be one of \"str\", \"dex\", \"con\", \"int\", \"wis\", \"cha\"")

        // When
        val actual = toldOf("features/f.yaml", "{ id: 'a:feature/x', name: X, text: T, automation: full, passives: [{ kind: anyScroll, ability: luck }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attunement to no items is refused`() {
        // Given
        val expected = listOf("0.passives.0.count: must be at least 1")

        // When
        val actual = toldOf("features/f.yaml", "{ id: 'a:feature/x', name: X, text: T, automation: full, passives: [{ kind: attunementSlots, count: 0 }] }")

        // Then
        assertEquals(expected, actual)
    }
}
