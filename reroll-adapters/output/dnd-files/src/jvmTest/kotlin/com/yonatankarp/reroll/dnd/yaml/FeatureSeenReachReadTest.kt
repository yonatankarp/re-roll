package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// `seen` on a feature's targeting of creatures (#380): "a creature you can see". It is read on a reach of one creature
// of the user's side, of one foe and of Bloodied creatures of its side, and a stat block's attack printed with it is
// made only at a creature its monster sees (#285). On a reach of its user alone it is told, so a stat block's action on itself with it is not refused (#387).

private const val HEAL = "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d8 } }] }"

private fun aReach(targeting: String) = aFeatureWith("activations: [{ cost: [action], targeting: { $targeting }, $HEAL }]")
    .let { it.activations.map { activation -> activation.reaches } to it.notPlayed.map { told -> told.at } }

class FeatureSeenReachReadTest {
    @Test
    fun `seen is read on each reach of creatures`() {
        // Given
        val rows = mapOf(
            "another ally it sees" to ("creatures: 1, range: 30, side: ally, notSelf: true, seen: true" to (listOf(Feature.Activation.Reach.Ally(30, notSelf = true, seen = true)) to emptyList<String>())),
            "a foe it sees" to ("creatures: 1, range: 30, side: enemy, seen: true" to (listOf(Feature.Activation.Reach.Foe(30, seen = true)) to emptyList<String>())),
            "bloodied allies it sees" to ("creatures: 5, range: 30, side: ally, bloodied: true, seen: true" to (listOf(Feature.Activation.Reach.BloodiedAllies(30, 5, seen = true)) to emptyList<String>())),
            "seen false is the same as none" to ("creatures: 1, range: 30, side: enemy, seen: false" to (listOf(Feature.Activation.Reach.Foe(30)) to emptyList<String>())),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aReach(row.first) }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a stat block's attack only at a creature its user sees plays, made only at one it sees`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(true)

        // When
        val actual = aMonsterWith("actions: [${A_CLAW.replace("side: enemy", "side: enemy, seen: true")}]").let { entry ->
            entry.notPlayed to entry.monster.actions.map { it.seen }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's attack with seen false or none is made at any creature`() {
        // Given
        val expected = listOf(false, false)

        // When
        val actual = aMonsterWith("actions: [$A_CLAW, ${A_CLAW.replace("side: enemy", "side: enemy, seen: false")}]").monster.actions.map { it.seen }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's reach of up to two foes is told by its creatures, not played at one of them as a stat block's is`() {
        // Given
        val expected = listOf("activations.0.targeting")

        // When
        val actual = aReach("creatures: 2, range: 30, side: enemy").second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's action on itself only that its user sees is told, not refused`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.targeting.seen", "seen"))

        // When
        val actual = aMonsterWith("actions: [${A_CLAW.replace("creatures: 1, range: 5, side: enemy", "self: true, seen: true")}]").notPlayed.take(1)

        // Then
        assertEquals(expected, actual)
    }
}
