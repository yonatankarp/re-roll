package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A Reaction taken on being damaged or hit, to strike back at the creature that did it, is told by its trigger and left
// out: a trigger carries no creature that set it off, so it could not keep the strike to that creature (#347).
class StrikingBackToldTest {
    @Test
    fun `hellish rebuke is told by its damaged trigger and does not play`() {
        // Given
        val expected = null to listOf(NotPlayedYet("activation.trigger.damaged", "damaged"))

        // When
        val rebuke = shipped<SpellEntry>("srd52:spell/hellish-rebuke")
        val actual = rebuke.spell to rebuke.notPlayed.filter { it.at.startsWith("activation.trigger") }

        // Then
        assertEquals(expected, actual)
    }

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
