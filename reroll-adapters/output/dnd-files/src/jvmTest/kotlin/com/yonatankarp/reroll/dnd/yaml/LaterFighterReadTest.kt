package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What the shipped Fighter's later features are read to, each whole; and the same kinds written otherwise, told whole.

private fun passivesAndTold(read: FeatureEntry) = read.passives.map(::seen) to read.notPlayed

private val UNREAD = emptyList<Any>()

private fun aMissLeaving(modifier: String, until: String = "yourNextTurnEnd") =
    "{ kind: missRider, effects: [{ kind: modifier, modifier: $modifier, duration: { until: $until } }] }"

private const val ONCE_FOR_IT_ALONE = "{ kind: advantage, on: attacksAgainst, once: true, casterOnly: true }"

class LaterFighterReadTest {
    @Test
    fun `studied attacks plays whole`() {
        // Given
        val expected = listOf<Any>(Passive.StudiedAttacks) to emptyList<NotPlayedYet>()

        // When
        val actual = passivesAndTold(shipped("srd52:feature/studied-attacks"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `heroic warrior plays whole`() {
        // Given
        val expected = listOf<Any>(Passive.TurnInspiration) to emptyList<NotPlayedYet>()

        // When
        val actual = passivesAndTold(shipped("srd52:feature/heroic-warrior"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `survivor plays its death saves and the hit points it regains, 5 and a constitution modifier of 2`() {
        // Given
        val expected = listOf(Passive.DeathSaveAdvantage, Passive.DeathSaveTwenty(D20Face.of(18)), "bloodied healing" to 7) to
            emptyList<NotPlayedYet>()

        // When
        val actual = passivesAndTold(shipped("srd52:feature/survivor"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider on a miss that opens the target to everyone, for every attack or until another time is told whole`() {
        // Given
        val expected = List(4) { UNREAD to listOf(NotPlayedYet("passives.0", "missRider")) }

        // When
        val actual = listOf(
            aMissLeaving("{ kind: advantage, on: attacksAgainst, once: true }"),
            aMissLeaving("{ kind: advantage, on: attacksAgainst, casterOnly: true }"),
            aMissLeaving(ONCE_FOR_IT_ALONE, until = "yourNextTurnStart"),
            "{ kind: missRider, damage: { dice: 1d6, type: fire } }",
        ).map { passivesAndTold(aFeatureWithPassives(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points regained each turn whatever is left are told whole`() {
        // Given
        val expected = UNREAD to listOf(NotPlayedYet("passives.0", "regeneration"))

        // When
        val actual = passivesAndTold(aFeatureWithPassives("{ kind: regeneration, hp: { bonus: { base: 5 } } }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points regained until some damage stops them are told and left out`() {
        // Given
        val expected = UNREAD to listOf("passives.0.stoppedBy")

        // When
        val read = aFeatureWithPassives("{ kind: regeneration, hp: { bonus: { base: 5 } }, bloodied: true, stoppedBy: [fire] }")
        val actual = read.passives to read.notPlayed.map { it.at }

        // Then
        assertEquals(expected, actual)
    }
}
