package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import com.yonatankarp.reroll.yaml.system.Found
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// An amount's `min`, beside its `dice` and `bonus`, is the least its whole total comes to. A healing amount is compared
// as its doubled average, worked out for ACreature (Dexterity 16, +3).
class AmountLeastReadTest {
    private val file = "equipment/e.yaml"

    private fun healingOf(amount: String) = "{ id: 'a:item/x', name: X, type: gear, healing: $amount }"

    private fun healing(amount: String): Int? = readOf<EquipmentEntry>(file, "a:item/x", healingOf(amount)).item.healing?.doubledAverage(ACreature)

    /** ACreature with Wisdom 8, a modifier of -1. */
    private val wisdom8 = object : Numbers by ACreature {
        override val abilities = AbilityScores(
            Ability.Score.of(12), Ability.Score.of(16), Ability.Score.of(14), Ability.Score.of(8), Ability.Score.of(8), Ability.Score.of(10),
        )
    }

    private fun amountOf(node: Yaml?) = requireNotNull(AMOUNT(node, "amount", Found())) { "No amount" }

    private fun amountOf(text: String) = amountOf(readYaml(text))

    /** The amount of the first effect of the first activation of the srd52 feature [id], in [file] of its features. */
    private fun shippedAmount(file: String, id: String) = amountOf(
        readYaml(SRD52.resolve("features/$file").readText()).items.single { it["id"].text == id }["activations"]
            .items.first()["resolution"]["effects"].items.first()["amount"],
    )

    @Test
    fun `srd52 wholeness of body and tireless rolling a 1 at wisdom 8 come to 1 not 2`() {
        // Given
        val expected = listOf(1, 1)

        // When
        val actual = listOf(
            shippedAmount("monk.yaml", "srd52:feature/wholeness-of-body"),
            shippedAmount("ranger.yaml", "srd52:feature/tireless"),
        ).map { it.roll(wisdom8, LowestDice(), 1) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least on a bonus-only amount floors its total`() {
        // Given
        val expected = 1

        // When
        val actual = amountOf("{ bonus: { base: -2 }, min: 1 }").roll(ACreature, LowestDice(), 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least of 0 keeps the total from going below 0`() {
        // Given
        val expected = Triple(0, 0.0, 0)

        // When
        val amount = amountOf("{ dice: 1d4, bonus: { base: -10 }, min: 0 }")
        val actual = Triple(amount.doubledAverage(ACreature), amount.averageAt(ACreature, 1), amount.roll(ACreature, LowestDice(), 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least on the total floors dice and bonus together`() {
        // Given
        val expected = listOf(6, 1)

        // When
        val actual = listOf("{ dice: 1d4, bonus: { base: -2 }, min: 3 }", "{ dice: 1d4, bonus: { base: -2 } }").map(::healing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least on the total below the amount changes nothing`() {
        // Given
        val expected = 11

        // When
        val actual = healing("{ dice: 1d4, bonus: { add: [{ kind: abilityMod, ability: dex }] }, min: 1 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least on the bonus still floors the bonus alone`() {
        // Given
        val expected = 7

        // When
        val actual = healing("{ dice: 1d4, bonus: { base: -2, min: 1 } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least of 0 is read`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOf(file, healingOf("{ dice: 1d4, bonus: { base: -10 }, min: 0 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a negative least is refused`() {
        // Given
        val expected = listOf("0.healing.min: must be at least 0")

        // When
        val actual = toldOf(file, healingOf("{ dice: 1d4, min: -1 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least that is text or not whole is refused`() {
        // Given
        val expected = listOf("0.healing.min: expected a number, found text", "1.healing.min: must be a whole number")

        // When
        val actual = toldOf(file, healingOf("{ dice: 1d4, min: one }"), healingOf("{ dice: 1d4, min: 1.5 }").replace("a:item/x", "a:item/y"))

        // Then
        assertEquals(expected, actual)
    }
}
