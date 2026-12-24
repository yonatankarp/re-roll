package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An activation before the one using it rolls one of the rolls it names, at the cost of a use of one pool and nothing
// else, on itself, with no effect written, plays as spending a Luck Point for Advantage on that roll, a save, a check
// or an attack roll; one before a creature's attack roll against it, the same way, for Disadvantage on that roll. Any
// other cost, reach or effect is told.
class FeatureLuckyTest {
    private val beforeOwnRolls = "trigger: { rolled: { rolls: [attack, save, check], by: self }, before: true }"

    private val noEffect = "resolution: { kind: automatic, effects: [] }"

    private fun activation(keys: String): FeatureEntry = aFeatureWith("activations: [{ $keys }]")

    private fun FeatureEntry.read() = Triple(passives, activations.size, notPlayed)

    private val luck = Pool.of("luck")

    @Test
    fun `lucky's points play on attack rolls, saves and checks`() {
        // Given
        val expected = Triple(
            listOf<Passive>(Passive.Lucky(luck, setOf(Passive.Lucky.Test.Attack, Passive.Lucky.Test.Save, Passive.Lucky.Test.Check))),
            0,
            emptyList<NotPlayedYet>(),
        )

        // When
        val actual = activation("cost: [{ resource: luck }], $beforeOwnRolls, targeting: { self: true }, $noEffect").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `points only on saves play on saves alone, with nothing told`() {
        // Given
        val expected = Triple(listOf<Passive>(Passive.Lucky(luck, setOf(Passive.Lucky.Test.Save))), 0, emptyList<NotPlayedYet>())

        // When
        val actual = activation(
            "cost: [{ resource: luck }], trigger: { rolled: { rolls: [save], by: self }, before: true }, targeting: { self: true }, $noEffect",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `points only on attack rolls play on attack rolls alone`() {
        // Given
        val expected = Triple(listOf<Passive>(Passive.Lucky(luck, setOf(Passive.Lucky.Test.Attack))), 0, emptyList<NotPlayedYet>())

        // When
        val actual = activation(
            "cost: [{ resource: luck }], trigger: { rolled: { rolls: [attack], by: self }, before: true }, targeting: { self: true }, $noEffect",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point spent with the bonus action is told by its cost`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.cost", "cost")),
        )

        // When
        val actual = activation("cost: [bonusAction, { resource: luck }], $beforeOwnRolls, targeting: { self: true }, $noEffect").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point spent on an ally is told by its reach`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.targeting", "targeting")),
        )

        // When
        val actual = activation(
            "cost: [{ resource: luck }], $beforeOwnRolls, targeting: { creatures: 1, range: 30, side: ally }, $noEffect",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point that heals too is told by its resolution`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.resolution", "resolution")),
        )

        // When
        val actual = activation(
            "cost: [{ resource: luck }], $beforeOwnRolls, targeting: { self: true }, " +
                "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll by a foe before it is rolled is told as any other trigger is`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.resolution", "resolution")),
        )

        // When
        val actual = activation(
            "cost: [{ resource: luck }], trigger: { rolled: { rolls: [save], by: foe }, before: true }, targeting: { self: true }, $noEffect",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll after it is rolled is told as any other trigger is`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.resolution", "resolution")),
        )

        // When
        val actual = activation(
            "cost: [{ resource: luck }], trigger: { rolled: { rolls: [save], by: self, when: failed } }, targeting: { self: true }, $noEffect",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll not before it is rolled is told as any other trigger is`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.resolution", "resolution")),
        )

        // When
        val actual = activation(
            "cost: [{ resource: luck }], trigger: { rolled: { rolls: [save], by: self }, before: false }, targeting: { self: true }, $noEffect",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point before a creature's attack roll against its user plays as giving it disadvantage`() {
        // Given
        val expected = Triple(listOf<Passive>(Passive.Lucky(luck, setOf(Passive.Lucky.Test.Attacked))), 0, emptyList<NotPlayedYet>())

        // When
        val actual = activation("cost: [{ resource: luck }], trigger: { attacked: true }, targeting: { self: true }, $noEffect").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point before an attack roll that heals too is told by its resolution`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.resolution", "resolution")))

        // When
        val actual = activation(
            "cost: [{ resource: luck }], trigger: { attacked: true }, targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point before an attack roll spent on an ally is told by its reach`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.targeting", "targeting")))

        // When
        val actual = activation(
            "cost: [{ resource: luck }], trigger: { attacked: true }, targeting: { creatures: 1, range: 30, side: ally }, $noEffect",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction before an attack roll against its user is told at its trigger, as any other trigger is`() {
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
        val actual = activation("cost: [reaction], trigger: { attacked: true }, targeting: { self: true }, $noEffect").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point before an attack roll without advantage only is not read as a luck point`() {
        // Given
        val expected = emptyList<Passive>()

        // When
        val actual = activation(
            "cost: [{ resource: luck }], trigger: { attacked: true, noAdvantage: true }, targeting: { self: true }, $noEffect",
        ).passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a price in gold before an attack roll against its user is told at its trigger, as any other trigger is`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(
                NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.cost.0.gold", "gold"),
                NotPlayedYet("activations.0.resolution", "resolution"),
            ),
        )

        // When
        val actual = activation("cost: [{ gold: 50 }], trigger: { attacked: true }, targeting: { self: true }, $noEffect").read()

        // Then
        assertEquals(expected, actual)
    }
}
