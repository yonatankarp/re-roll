package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// A feature's or a stat block's Reaction taken on being damaged or hit, to strike back at the creature that did it, is
// left out: neither reads such a trigger yet (#347). A spell's plays, at that creature alone (SpellTriggerReadTest).
class StrikingBackToldTest {
    @Test
    fun `retaliation and storm's thunder play no activation`() {
        // Given
        val expected = listOf(0, 0)

        // When
        val actual = listOf("srd52:feature/retaliation", "srd52:feature/goliath-storm-giant-ancestry")
            .map { shipped<FeatureEntry>(it).activations.size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pirate captain's riposte is not among the actions it plays`() {
        // Given
        val expected = false

        // When
        val actual = "Riposte" in shipped<MonsterEntry>("srd52:monster/pirate-captain").monster.actions.map { it.name }

        // Then
        assertEquals(expected, actual)
    }
}
