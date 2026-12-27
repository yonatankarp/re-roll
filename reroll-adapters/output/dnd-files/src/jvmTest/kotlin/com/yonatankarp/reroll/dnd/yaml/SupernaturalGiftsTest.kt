package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FILE = "supernatural-gifts/g.yaml"

private const val ID = "a:supernatural-gift/g"

/** The supernatural gift a:supernatural-gift/g, with [keys] as written beside its name, source and text. */
private fun aGift(keys: String = "") = "{ id: '$ID', name: G, source: Test, text: T${if (keys.isEmpty()) "" else ", $keys"} }"

// A supernatural gift is read so a story can grant it; what it does is told.
class SupernaturalGiftsTest {
    @Test
    fun `a gift with its page, library and how much of it plays reads with nothing told`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = readOf<SupernaturalGiftEntry>(FILE, ID, aGift("page: 5, library: ['b/0005'], automation: full")).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a gift does is told`() {
        // Given
        val expected = listOf(
            "passives", "activations", "resources", "spells", "freeCast", "castsOnly", "variants", "choices", "beasts",
            "underwater",
        ).map { NotPlayedYet(it, it) }

        // When
        val actual = readOf<SupernaturalGiftEntry>(
            FILE, ID,
            aGift(
                "passives: [{ kind: seesInDarkness, feet: 120 }], " +
                    "activations: [{ cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: endConcentration }] } }], " +
                    "resources: [{ id: r, max: { base: 1 }, recharge: [{ on: longRest, amount: all }] }], spells: { '1': [] , '2': ['x'] }, " +
                    "freeCast: { resource: r }, castsOnly: ['x'], variants: [{ id: v }], " +
                    "choices: [{ kind: spells, id: cantrip, count: 1, maxLevel: 0, list: 'srd52:class/cleric' }], " +
                    "beasts: ['srd52:monster/wolf'], underwater: true",
            ),
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gift names its source and carries its rules text`() {
        // Given
        val expected = listOf("0.source: missing, expected text", "0.text: missing, expected text")

        // When
        val actual = toldOf(FILE, "{ id: '$ID', name: G }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a gift does is held to a feature's shapes though it does not play`() {
        // Given
        val expected = listOf("0.beasts: must list at least 1 item", "0.underwater: must be \"true\"")

        // When
        val actual = toldOf(FILE, aGift("beasts: [], underwater: false"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick a gift asks is held to a feature's choices`() {
        // Given
        val expected = listOf("0.choices.0.kind")

        // When
        val actual = toldOf(FILE, aGift("passives: [{ kind: seesInDarkness, feet: 120 }], choices: [{ kind: x }]")).map { it.substringBefore(':') }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key no gift knows is refused`() {
        // Given
        val expected = listOf("0: unknown key \"zeta\"")

        // When
        val actual = toldOf(FILE, aGift("zeta: 1"))

        // Then
        assertEquals(expected, actual)
    }
}
