package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An activation on a foe's attack roll hitting the one using it, at the cost of its Reaction and a use of one pool,
// making the foe roll again and nothing else, plays as the feature letting its bearer make the foe roll again, a foe
// it sees unless the trigger says `seen: false` (a trigger that does not say needs sight, the weaker reading); any
// other cost or effect then is told.
class FeatureRollAgainTest {
    private val aFoesHit = "trigger: { rolled: { rolls: [attack], by: foe, when: hit }, seen: true }"

    private val onTheFoe = "targeting: { creatures: 1, range: 120, side: enemy }"

    private val rollingAgain = "resolution: { kind: automatic, effects: [{ kind: reroll }] }"

    private fun activation(keys: String): FeatureEntry = aFeatureWith("activations: [{ $keys }]")

    private fun FeatureEntry.read() = Triple(passives, activations.size, notPlayed)

    @Test
    fun `second chance's roll again on a seen foe's hit plays as the feature letting its bearer make it roll again`() {
        // Given
        val expected = Triple(listOf<Passive>(Passive.RollAgain(Pool.of("second-chance"), seen = true)), 0, emptyList<NotPlayedYet>())

        // When
        val actual = activation("cost: [reaction, { resource: second-chance }], $aFoesHit, $onTheFoe, $rollingAgain").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger that does not say whether sight is needed makes only a seen foe roll again`() {
        // Given
        val expected = listOf<Passive>(Passive.RollAgain(Pool.of("second-chance"), seen = true))

        // When
        val actual = activation(
            "cost: [reaction, { resource: second-chance }], trigger: { rolled: { rolls: [attack], by: foe, when: hit } }, $onTheFoe, $rollingAgain",
        ).passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger that says sight is not needed lets an unseen foe be made to roll again`() {
        // Given
        val expected = listOf<Passive>(Passive.RollAgain(Pool.of("second-chance"), seen = false))

        // When
        val actual = activation(
            "cost: [reaction, { resource: second-chance }], trigger: { rolled: { rolls: [attack], by: foe, when: hit }, seen: false }, $onTheFoe, $rollingAgain",
        ).passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll again with no pool to spend is told by its cost`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.cost", "cost")))

        // When
        val actual = activation("cost: [reaction], $aFoesHit, $onTheFoe, $rollingAgain").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll again at the cost of the bonus action too is told at that cost`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.cost.1", "bonusAction")))

        // When
        val actual = activation("cost: [reaction, bonusAction, { resource: second-chance }], $aFoesHit, $onTheFoe, $rollingAgain").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing on a foe's hit is told by its resolution`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.resolution", "resolution")))

        // When
        val actual = activation(
            "cost: [reaction, { resource: second-chance }], $aFoesHit, targeting: { self: true }, " +
                "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll again with advantage is told at its effect`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.resolution.effects.0.advantage", "advantage")),
        )

        // When
        val actual = activation(
            "cost: [reaction, { resource: second-chance }], $aFoesHit, $onTheFoe, resolution: { kind: automatic, effects: [{ kind: reroll, advantage: true }] }",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe's hit on an ally is told as any activation on a reaction is`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(
                NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.cost.0", "reaction"),
                NotPlayedYet("activations.0.resolution", "resolution"),
            ),
        )

        // When
        val actual = activation(
            "cost: [reaction, { resource: second-chance }], trigger: { rolled: { rolls: [attack], by: foe, when: hit }, ally: true }, $onTheFoe, $rollingAgain",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll again on the user's own turn is told by its trigger and its resolution`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.resolution", "resolution")),
        )

        // When
        val actual = activation("cost: [bonusAction], trigger: { turnEnds: true }, targeting: { self: true }, $rollingAgain").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll again spending only a use, no reaction, is told by its cost`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.cost", "cost")))

        // When
        val actual = activation("cost: [{ resource: second-chance }], $aFoesHit, $onTheFoe, $rollingAgain").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll again on a foe's check is told as any activation on a reaction is`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(
                NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.cost.0", "reaction"),
                NotPlayedYet("activations.0.resolution", "resolution"),
            ),
        )

        // When
        val actual = activation(
            "cost: [reaction, { resource: second-chance }], trigger: { rolled: { rolls: [check], by: foe, when: hit }, seen: true }, $onTheFoe, $rollingAgain",
        ).read()

        // Then
        assertEquals(expected, actual)
    }
}
