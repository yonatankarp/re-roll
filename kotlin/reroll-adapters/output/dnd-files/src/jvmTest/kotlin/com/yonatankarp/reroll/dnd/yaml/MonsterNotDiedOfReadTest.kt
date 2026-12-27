package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// `notDiedOf` on a stat block's or feature's targeting (#387): the causes of death a raising of the dead is kept from.
// Read as a spell's targeting reads it, only `oldAge`, and told, since no stat block or feature reaches the dead yet.

private const val DEAD_ALLY = "creatures: 1, range: 5, side: ally, dead: true, diedWithinRounds: 10"

private fun aRaisingAction(targeting: String) = "{ name: Raise, activation: { cost: [action], targeting: { $targeting }, " +
    "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d8 } }] } } }"

class MonsterNotDiedOfReadTest {
    @Test
    fun `a stat block's action kept from those dead of old age reads, with the cause of death told`() {
        // Given
        val expected = true

        // When
        val actual = aMonsterWith("actions: [${aRaisingAction("$DEAD_ALLY, notDiedOf: [oldAge]")}]").notPlayed
            .contains(NotPlayedYet("actions.0.activation.targeting.notDiedOf", "notDiedOf"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's attack kept from those dead of old age is told`() {
        // Given
        val expected = NotPlayedYet("actions.0.activation.targeting.notDiedOf", "notDiedOf")

        // When
        val actual = aMonsterWith("actions: [${A_CLAW.replace("side: enemy", "side: enemy, notDiedOf: [oldAge]")}]").notPlayed.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cause of death other than old age on a stat block's action is refused`() {
        // Given
        val expected = true

        // When
        val actual = toldOfAMonsterWith("actions: [${aRaisingAction("$DEAD_ALLY, notDiedOf: [youth]")}]").single()
            .let { it.contains("notDiedOf") && it.contains("oldAge") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty list of causes of death on a stat block's action is refused`() {
        // Given
        val expected = true

        // When
        val actual = toldOfAMonsterWith("actions: [${aRaisingAction("$DEAD_ALLY, notDiedOf: []")}]").single().contains("notDiedOf")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's reach kept from those dead of old age is told`() {
        // Given
        val expected = NotPlayedYet("activations.0.targeting.notDiedOf", "notDiedOf")

        // When
        val actual = aFeatureWith(
            "activations: [{ cost: [action], targeting: { creatures: 1, range: 30, side: enemy, notDiedOf: [oldAge] }, " +
                "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d8 } }] } }]",
        ).notPlayed.single()

        // Then
        assertEquals(expected, actual)
    }
}
