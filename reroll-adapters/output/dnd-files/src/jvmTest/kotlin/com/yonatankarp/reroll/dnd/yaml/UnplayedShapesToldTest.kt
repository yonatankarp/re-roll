package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// Passives and effects the rules play in one shape, written in another: each is told as not played yet and left out,
// never refused, so the feature still loads with that piece unplayed; a key written beside those the kind plays is told
// at itself, and a shape with none beside them told whole. Made-up features of the adventure a.

private val UNREAD = emptyList<Any>()

private fun passivesAndTold(read: FeatureEntry) = read.passives.map(::seen) to read.notPlayed

/** The first passive written left out, told whole as [kind]. */
private fun toldWhole(kind: String) = UNREAD to listOf(NotPlayedYet("passives.0", kind))

/** The first passive written left out, told at its [key]. */
private fun toldAt(key: String) = UNREAD to listOf(NotPlayedYet("passives.0.$key", key))

/** A feature giving a Bonus Action's Temporary Hit Points on itself, written as [effect]. */
private fun aFeatureGranting(effect: String) = aFeatureWith(
    "activations: [{ cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, effects: [$effect] } }]",
)

class UnplayedShapesToldTest {
    @Test
    fun `a death saving throw counted as at least a floor is told at its floor`() {
        // Given
        val expected = toldAt("floor")

        // When
        val actual = passivesAndTold(aFeatureWithPassives("{ kind: deathSaveRoll, floor: 10 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death saving throw counted as a 20 from a face and at least a floor is told at its floor`() {
        // Given
        val expected = toldAt("floor")

        // When
        val actual = passivesAndTold(aFeatureWithPassives("{ kind: deathSaveRoll, twentyFrom: 18, floor: 10 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `proficiency in the saves of the ability a feature increases is told at the ability increased`() {
        // Given
        val expected = toldAt("increased")

        // When
        val actual = passivesAndTold(aFeatureWithPassives("{ kind: saveProficiency, increased: true }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `proficiency in a save with another given where it is had already is told at the other`() {
        // Given
        val expected = toldAt("orElse")

        // When
        val actual = passivesAndTold(aFeatureWithPassives("{ kind: saveProficiency, abilities: [wis], orElse: [int, cha] }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `proficiency in the saves of no ability named is told whole`() {
        // Given
        val expected = toldWhole("saveProficiency")

        // When
        val actual = passivesAndTold(aFeatureWithPassives("{ kind: saveProficiency }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `death saving throws made worse are told at what makes them so`() {
        // Given
        val expected = toldAt("worse")

        // When
        val actual = passivesAndTold(aFeatureWithPassives("{ kind: deathSaveAdvantage, worse: true }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points regained written as a bare number are told whole`() {
        // Given
        val expected = toldWhole("regeneration")

        // When
        val actual = passivesAndTold(aFeatureWithPassives("{ kind: regeneration, hp: 10 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points regained while bloodied as some turn ends are told at the turn's end`() {
        // Given
        val expected = toldAt("turnEnd")

        // When
        val actual = passivesAndTold(aFeatureWithPassives("{ kind: regeneration, hp: { bonus: { base: 5 } }, bloodied: true, turnEnd: true }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a kind that plays with no key is told at one written beside it`() {
        // Given: each kind, written with a key it does not read
        val cases = listOf("restExhaustion", "turnInspiration")
        val expected = cases.map { toldAt("levels") }

        // When
        val actual = cases.map { passivesAndTold(aFeatureWithPassives("{ kind: $it, levels: 2 }")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points shared out are told at the sharing and the activation left out`() {
        // Given
        val expected = UNREAD to listOf(NotPlayedYet("activations.0.resolution.effects.0.divided", "divided"))

        // When
        val read = aFeatureGranting("{ kind: tempHp, amount: { dice: 1d8 }, divided: true }")
        val actual = seen(read).activations to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points of a bare number are told whole and the activation left out`() {
        // Given
        val expected = UNREAD to listOf(NotPlayedYet("activations.0.resolution.effects.0", "tempHp"))

        // When
        val read = aFeatureGranting("{ kind: tempHp, amount: 5 }")
        val actual = seen(read).activations to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to speed lost in light armour is told at the armour`() {
        // Given
        val expected = UNREAD to listOf(NotPlayedYet("passives.0.armor", "armor"))

        // When
        val actual = passivesAndTold(
            aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: speed, amount: { bonus: { base: 10 } } }, armor: light }"),
        )

        // Then
        assertEquals(expected, actual)
    }
}
