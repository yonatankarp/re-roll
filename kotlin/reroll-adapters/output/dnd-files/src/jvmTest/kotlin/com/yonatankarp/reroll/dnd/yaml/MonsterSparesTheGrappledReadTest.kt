package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's attack printed not to target the creature its monster grapples (`notGrappledByUser` on its
// targeting), as a giant crocodile's Tail spares the one its Bite holds: it plays, sparing that one. Reaching only
// creatures in the monster's own space (`inOwnSpace`), as a swarm's, is read and told, and the action left out. Not
// the monster itself (`notSelf`) plays (#345), though a unicorn's Blessing is still left out for its healing.

/** What is told of a claw whose targeting also writes [keys], and whether each action that plays spares the grappled. */
private fun aClawTargeting(keys: String): Pair<List<NotPlayedYet>, List<Boolean>> =
    aMonsterWith("actions: [${A_CLAW.replace("side: enemy }", "side: enemy, $keys }")}]").let { entry ->
        entry.notPlayed to entry.monster.actions.map { it.sparesItsGrappled }
    }

class MonsterSparesTheGrappledReadTest {
    @Test
    fun `an attack printed not to target the creature its monster grapples plays, sparing it`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(true)

        // When
        val actual = aClawTargeting("notGrappledByUser: true")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack written false targets the creature its monster grapples`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(false)

        // When
        val actual = aClawTargeting("notGrappledByUser: false")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack sparing the grappled written as anything but true or false is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.targeting.notGrappledByUser: expected true or false, found a number")

        // When
        val actual = toldOfAMonsterWith("actions: [${A_CLAW.replace("side: enemy }", "side: enemy, notGrappledByUser: 3 }")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack reaching only creatures in its monster's own space is told and left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.targeting.inOwnSpace", "inOwnSpace"), NotPlayedYet("", "monster")) to
            emptyList<Boolean>()

        // When
        val actual = aClawTargeting("inOwnSpace: true")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a healing of a creature other than its monster is told by its kind and its targeting`() {
        // Given
        val expected = listOf("activation.resolution", "activation.targeting")

        // When
        val actual = aMonsterWith(
            "actions: [{ name: Blessing, activation: { cost: [action], targeting: { creatures: 1, range: 5, side: ally, notSelf: true }, " +
                "resolution: { kind: automatic, damage: [], effects: [{ kind: heal, amount: { dice: 2d8, bonus: { base: 2 } } }] } } }]",
        ).notPlayed.map { it.at.removePrefix("actions.0.") }.filter { it.startsWith("activation.") }

        // Then
        assertEquals(expected, actual)
    }
}
