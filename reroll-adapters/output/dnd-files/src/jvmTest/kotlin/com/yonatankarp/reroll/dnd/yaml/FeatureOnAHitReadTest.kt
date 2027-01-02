package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature used once its user's attack roll hits (`afterHit: attack`), for a use of one pool, at the foe hit within a
// range, dealing dice of one type, slowing it until the user's next turn starts or knocking it Prone, plays as a use on
// the hit, as a goliath's Fire's Burn, Frost's Chill and Hill's Tumble; any other cost, reach or effect is told.

private val GIANT_ANCESTRY = Pool.of("giant-ancestry")

private const val AFTER_A_HIT = "cost: [{ resource: giant-ancestry }], trigger: { afterHit: attack }"

private const val AT_THE_FOE = "targeting: { creatures: 1, range: 120, side: enemy }"

private const val FIRE = "resolution: { kind: automatic, damage: [{ amount: { dice: 1d10 }, type: fire }], effects: [] }"

private fun aRider(keys: String): FeatureEntry = aFeatureWith("activations: [{ $keys }]")

private fun FeatureEntry.read() = passives.map(::seen) to notPlayed

private fun seenRider(does: List<Passive.HitRider.Does>, largest: Size? = null, feet: Int = 120): Any =
    seen(Passive.HitRider(GIANT_ANCESTRY, does, largest, feet))

class FeatureOnAHitReadTest {
    @Test
    fun `the shipped fire's burn plays as its d10 of fire on a hit`() {
        // Given
        val expected = listOf(seenRider(listOf(Passive.HitRider.Does.Damage(DiceExpression(1, Die.D10), DamageType.Fire)))) to emptyList<NotPlayedYet>()

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/goliath-fire-giant-ancestry").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped frost's chill plays as its d6 of cold and the speed it takes away`() {
        // Given
        val cold = Passive.HitRider.Does.Damage(DiceExpression(1, Die.D6), DamageType.Cold)
        val expected = listOf(seenRider(listOf(cold, Passive.HitRider.Does.Slowed))) to emptyList<NotPlayedYet>()

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/goliath-frost-giant-ancestry").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped hill's tumble plays as knocking a large or smaller foe prone`() {
        // Given
        val expected = listOf(seenRider(listOf(Passive.HitRider.Does.Prone), Size.Large)) to emptyList<NotPlayedYet>()

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/goliath-hill-giant-ancestry").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider reaching a foe 30 feet off plays within those 30 feet`() {
        // Given
        val expected = listOf(seenRider(listOf(Passive.HitRider.Does.Damage(DiceExpression(1, Die.D10), DamageType.Fire)), feet = 30)) to
            emptyList<NotPlayedYet>()

        // When
        val actual = aRider("$AFTER_A_HIT, targeting: { creatures: 1, range: 30, side: enemy }, $FIRE").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider after a weapon's hit alone is told by its trigger, as an activation on a turn with its damage`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("activations.0.trigger", "trigger"), NotPlayedYet("activations.0.resolution.damage", "damage"))

        // When
        val actual = aRider("cost: [{ resource: giant-ancestry }], trigger: { afterHit: weapon }, $AT_THE_FOE, $FIRE").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider that also takes the reaction is told at its reaction`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("activations.0.cost.0", "reaction"))

        // When
        val actual = aRider("cost: [reaction, { resource: giant-ancestry }], trigger: { afterHit: attack }, $AT_THE_FOE, $FIRE").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider on an ally is told by its targeting`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("activations.0.targeting", "targeting"))

        // When
        val actual = aRider("$AFTER_A_HIT, targeting: { creatures: 1, range: 120, side: ally }, $FIRE").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider that frightens is told at its effect`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("activations.0.resolution.effects.0", "applyCondition"))

        // When
        val actual = aRider(
            "$AFTER_A_HIT, $AT_THE_FOE, resolution: { kind: automatic, damage: [], " +
                "effects: [{ kind: applyCondition, condition: frightened, duration: instantaneous }] }",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider taking 5 feet of speed rather than 10 is told at its effect`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("activations.0.resolution.effects.0", "modifier"))

        // When
        val actual = aRider(
            "$AFTER_A_HIT, $AT_THE_FOE, resolution: { kind: automatic, damage: [], effects: [{ kind: modifier, " +
                "modifier: { kind: bonus, to: speed, amount: { bonus: { base: 5 } }, subtract: true }, duration: { until: yourNextTurnStart } }] }",
        ).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider whose foe saves is told by its resolution's kind`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("activations.0.resolution.kind", "save"))

        // When
        val actual = aRider("$AFTER_A_HIT, $AT_THE_FOE, resolution: { kind: save, damage: [{ amount: { dice: 1d10 }, type: fire }], effects: [] }").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider that does nothing is told whole`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("activations.0.resolution", "nothing"))

        // When
        val actual = aRider("$AFTER_A_HIT, $AT_THE_FOE, resolution: { kind: automatic, damage: [], effects: [] }").read()

        // Then
        assertEquals(expected, actual)
    }
}
