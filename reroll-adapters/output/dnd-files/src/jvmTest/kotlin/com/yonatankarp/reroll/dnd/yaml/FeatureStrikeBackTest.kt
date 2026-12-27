package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An activation on taking damage, at the cost of the Reaction and a use of one pool or none, at one foe within range,
// dealing dice of one type or making one melee attack, plays as the feature striking back at the creature that dealt
// the damage, no farther than the trigger's `within` and the targeting's range; damage about to land (`before`) and any
// other cost, reach or resolution then is told.
class FeatureStrikeBackTest {
    private val thunder = "resolution: { kind: automatic, damage: [{ amount: { dice: 1d8 }, type: thunder }], effects: [] }"

    private val strike = "resolution: { kind: automatic, effects: [{ kind: strike }] }"

    private val onTheFoe = "targeting: { creatures: 1, range: 60, side: enemy }"

    private fun activation(keys: String): FeatureEntry = aFeatureWith("activations: [{ $keys }]")

    private fun FeatureEntry.read() = Triple(passives, activations.size, notPlayed)

    @Test
    fun `storm's thunder plays as dealing its dice to the creature that dealt the damage within its range`() {
        // Given
        val thunders = Passive.StrikeBack.Does.Damage(DiceExpression(1, Die.D8), DamageType.Thunder)
        val expected = Triple(listOf<Passive>(Passive.StrikeBack(Pool.of("giant-ancestry"), 60, seen = false, thunders)), 0, emptyList<NotPlayedYet>())

        // When
        val actual = activation("cost: [reaction, { resource: giant-ancestry }], trigger: { damaged: true }, $onTheFoe, $thunder").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `retaliation plays as one melee attack at the creature that dealt the damage within the trigger's 5 feet`() {
        // Given
        val expected = Triple(listOf<Passive>(Passive.StrikeBack(null, 5, seen = false, Passive.StrikeBack.Does.Attack)), 0, emptyList<NotPlayedYet>())

        // When
        val actual = activation("cost: [reaction], trigger: { damaged: true, within: 5 }, $onTheFoe, $strike").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a targeting that asks for sight strikes back only at a seen creature`() {
        // Given
        val expected = listOf<Passive>(Passive.StrikeBack(null, 60, seen = true, Passive.StrikeBack.Does.Attack))

        // When
        val actual = activation("cost: [reaction], trigger: { damaged: true }, targeting: { creatures: 1, range: 60, side: enemy, seen: true }, $strike").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a targeting of up to two foes is told and the feature does not strike back, as only a stat block's plays at one`() {
        // Given
        val expected = emptyList<Passive>()

        // When
        val actual = activation("cost: [reaction], trigger: { damaged: true }, targeting: { creatures: 2, range: 60, side: enemy }, $strike").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a targeting that keeps its creatures within some feet of the first is told, as only a stat block's save plays it`() {
        // Given
        val expected = emptyList<Passive>()

        // When
        val actual = activation("cost: [reaction], trigger: { damaged: true }, targeting: { creatures: 1, range: 60, side: enemy, within: 10 }, $strike").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage about to land is told by its trigger and the feature does not strike back`() {
        // Given
        val expected = emptyList<Passive>() to NotPlayedYet("activations.0.trigger", "trigger")

        // When
        val read = activation("cost: [reaction], trigger: { damaged: true, before: true }, $onTheFoe, $strike")
        val actual = read.passives to read.notPlayed.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `striking back without the reaction is told by its cost`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.cost", "cost")))

        // When
        val actual = activation("cost: [{ resource: giant-ancestry }], trigger: { damaged: true }, $onTheFoe, $thunder").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `striking back with two pools is told by its cost`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.cost", "cost")))

        // When
        val actual = activation("cost: [reaction, { resource: a }, { resource: b }], trigger: { damaged: true }, $onTheFoe, $thunder").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `striking back at an ally is told by its targeting`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.targeting", "targeting")))

        // When
        val actual = activation("cost: [reaction], trigger: { damaged: true }, targeting: { creatures: 1, range: 60, side: ally }, $thunder").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage with a bonus is told and the feature does not strike back`() {
        // Given
        val bonus = "resolution: { kind: automatic, damage: [{ amount: { dice: 1d8, bonus: { base: 2 } }, type: thunder }] }"

        // When
        val actual = activation("cost: [reaction], trigger: { damaged: true }, $onTheFoe, $bonus")

        // Then
        assertEquals(emptyList<Passive>() to true, actual.passives to actual.notPlayed.isNotEmpty())
    }

    @Test
    fun `an effect besides the strike is told by the resolution`() {
        // Given
        val more = "resolution: { kind: automatic, effects: [{ kind: strike }, { kind: reroll }] }"

        // When
        val actual = activation("cost: [reaction], trigger: { damaged: true }, $onTheFoe, $more")

        // Then
        assertEquals(emptyList<Passive>() to NotPlayedYet("activations.0.resolution", "resolution"), actual.passives to actual.notPlayed.last())
    }

    @Test
    fun `damage with an effect besides is told and the feature does not strike back`() {
        // Given
        val more = "resolution: { kind: automatic, damage: [{ amount: { dice: 1d8 }, type: thunder }], effects: [{ kind: swapInitiative }] }"

        // When
        val actual = activation("cost: [reaction], trigger: { damaged: true }, $onTheFoe, $more")

        // Then
        assertEquals(emptyList<Passive>() to true, actual.passives to actual.notPlayed.isNotEmpty())
    }

    @Test
    fun `a trigger of damage written false is told and the feature does not strike back`() {
        // When
        val actual = activation("cost: [reaction], trigger: { damaged: false }, $onTheFoe, $thunder")

        // Then
        assertEquals(emptyList<Passive>() to true, actual.passives to actual.notPlayed.isNotEmpty())
    }
}
