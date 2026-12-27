package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// Alert's activation, right after Initiative is rolled at no cost on the one using it, swapping Initiative and nothing
// else, plays as the feature letting its bearer swap; any other activation at that moment, and a swap at any other, is
// told.
class FeatureInitiativeSwapTest {
    private val swapping = "resolution: { kind: automatic, effects: [{ kind: swapInitiative }] }"

    private fun activation(keys: String): FeatureEntry = aFeatureWith("activations: [{ $keys }]")

    private fun FeatureEntry.read() = Triple(passives, activations.size, notPlayed)

    @Test
    fun `alert's swap right after initiative plays as the feature letting its bearer swap`() {
        // Given
        val expected = Triple(listOf<Passive>(Passive.InitiativeSwap), 0, emptyList<NotPlayedYet>())

        // When
        val actual = activation("cost: [], trigger: { initiative: true }, targeting: { self: true }, $swapping").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the swap comes after the feature's own passives`() {
        // Given
        val expected = listOf(Passive.ProficiencyToInitiative, Passive.InitiativeSwap)

        // When
        val actual = aFeatureWith(
            "passives: [{ kind: modifier, modifier: { kind: bonus, to: initiative, amount: { bonus: { add: [{ kind: proficiency }] } } } }], " +
                "activations: [{ cost: [], trigger: { initiative: true }, targeting: { self: true }, $swapping }]",
        ).passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swap at the cost of the bonus action is told by its trigger`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.trigger", "trigger")))

        // When
        val actual = activation("cost: [bonusAction], trigger: { initiative: true }, targeting: { self: true }, $swapping").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swap reaching an ally is told by its trigger`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.trigger", "trigger")))

        // When
        val actual = activation("cost: [], trigger: { initiative: true }, targeting: { creatures: 1, range: 30, side: ally }, $swapping").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing right after initiative is told by its trigger`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.trigger", "trigger")))

        // When
        val actual = activation(
            "cost: [], trigger: { initiative: true }, targeting: { self: true }, " +
                "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swap on another trigger is told by that trigger and its effect`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.resolution", "resolution")),
        )

        // When
        val actual = activation("cost: [], trigger: { turnEnds: true }, targeting: { self: true }, $swapping").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `right after initiative with more to the trigger is told`() {
        // Given
        val expected = Triple(
            emptyList<Passive>(),
            0,
            listOf(NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.resolution", "resolution")),
        )

        // When
        val actual = activation("cost: [], trigger: { initiative: true, within: 30 }, targeting: { self: true }, $swapping").read()

        // Then
        assertEquals(expected, actual)
    }
}
