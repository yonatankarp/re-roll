package com.yonatankarp.reroll.fixtures.d6.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

private const val RISK = "start.check.risk: Invalid option: expected one of \"low\"|\"high\""

// d6's parts of an adventure: a check of a risk, low or high; luck gained, a whole amount of 1 or more; and whether
// the player has luck, at least a whole number of 1 or more. Each is a map of its one key and no other, and is told
// each thing wrong with it at its place in the scene that holds it.
class StoryPartsTest {
    @Test
    fun `a checks risk is low or high`() {
        // Given
        val expected: List<Pair<String, List<String>>> = listOf(
            "{ risk: medium }" to listOf(RISK),
            "{}" to listOf(RISK),
            "{ risk: 3 }" to listOf(RISK),
            "{ risk: LOW }" to listOf(RISK),
            "{ risk: high }" to emptyList(),
            "{ risk: low }" to emptyList(),
        )

        // When
        val actual = expected.map { (check, _) -> check to checking(check).told().map { it.message } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check is a map of its risk and no other key`() {
        // Given
        val expected: List<Pair<String, List<String>>> = listOf(
            "{ risk: low, zeta: 1, alpha: 2 }" to listOf("start.check: Unrecognized keys: \"zeta\", \"alpha\""),
            "{ zeta: 1, risk: x }" to listOf(RISK, "start.check: Unrecognized key: \"zeta\""),
            "low" to listOf("start.check: Invalid input: expected object, received string"),
            "~" to listOf("start.check: Invalid input: expected object, received null"),
            "[low]" to listOf("start.check: Invalid input: expected object, received array"),
        )

        // When
        val actual = expected.map { (check, _) -> check to checking(check).told().map { it.message } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `luck is gained a whole amount of one or more at a time`() {
        // Given
        val expected: List<Pair<String, List<String>>> = listOf(
            "{ amount: 0 }" to listOf("d6:gainLuck.amount: Too small: expected number to be >=1"),
            "{ amount: -2 }" to listOf("d6:gainLuck.amount: Too small: expected number to be >=1"),
            "{ amount: -3000000000 }" to listOf("d6:gainLuck.amount: Too small: expected number to be >=1"),
            "{ amount: 1.5 }" to listOf("d6:gainLuck.amount: Invalid input: expected int, received number"),
            "{ amount: 0.5 }" to listOf("d6:gainLuck.amount: Invalid input: expected int, received number"),
            "{ amount: -1.5 }" to listOf("d6:gainLuck.amount: Invalid input: expected int, received number"),
            "{ amount: '1' }" to listOf("d6:gainLuck.amount: Invalid input: expected number, received string"),
            "{ amount: .nan }" to listOf("d6:gainLuck.amount: Invalid input: expected number, received NaN"),
            "{}" to listOf("d6:gainLuck.amount: Invalid input: expected number, received undefined"),
            "{ amount: 3 }" to emptyList(),
            "{ amount: 2147483647 }" to emptyList(),
        )

        // When
        val actual = expected.map { (args, _) -> args to gainingLuck(args).told().map { it.message } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `luck gained is a map of its amount and no other key`() {
        // Given
        val expected: List<Pair<String, List<String>>> = listOf(
            "{ amount: 2, zeta: 1, alpha: 2 }" to listOf("d6:gainLuck: Unrecognized keys: \"zeta\", \"alpha\""),
            "{ zeta: 1, amount: 0 }" to listOf(
                "d6:gainLuck.amount: Too small: expected number to be >=1",
                "d6:gainLuck: Unrecognized key: \"zeta\"",
            ),
            "x" to listOf("d6:gainLuck: Invalid input: expected object, received string"),
            "~" to listOf("d6:gainLuck: Invalid input: expected object, received null"),
            "[1]" to listOf("d6:gainLuck: Invalid input: expected object, received array"),
        )

        // When
        val actual = expected.map { (args, _) -> args to gainingLuck(args).told().map { it.message } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player is asked for luck of at least a whole number of one or more`() {
        // Given
        val expected: List<Pair<String, List<String>>> = listOf(
            "{ atLeast: 0 }" to listOf("d6:hasLuck.atLeast: Too small: expected number to be >=1"),
            "{ atLeast: 1.5 }" to listOf("d6:hasLuck.atLeast: Invalid input: expected int, received number"),
            "{ atLeast: x }" to listOf("d6:hasLuck.atLeast: Invalid input: expected number, received string"),
            "{ atLeast: true }" to listOf("d6:hasLuck.atLeast: Invalid input: expected number, received boolean"),
            "{}" to listOf("d6:hasLuck.atLeast: Invalid input: expected number, received undefined"),
            "{ atLeast: 2 }" to emptyList(),
        )

        // When
        val actual = expected.map { (args, _) -> args to askingLuck(args).told().map { it.message } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking for luck is a map of its least and no other key`() {
        // Given
        val expected: List<Pair<String, List<String>>> = listOf(
            "{ atLeast: 1, amount: 2 }" to listOf("d6:hasLuck: Unrecognized key: \"amount\""),
            "x" to listOf("d6:hasLuck: Invalid input: expected object, received string"),
        )

        // When
        val actual = expected.map { (args, _) -> args to askingLuck(args).told().map { it.message } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect or a predicate d6 does not have is told by its name`() {
        // Given
        val expected = inAdventure("scenes.yaml", "system d6 has no story effect \"d6:loseLuck\"") +
            inAdventure("scenes.yaml", "system d6 has no predicate \"d6:hasGold\"")

        // When
        val actual = gainingLuck("{ amount: 1 }", name = "d6:loseLuck").told() +
            askingLuck("{ atLeast: 1 }", name = "d6:hasGold").told()

        // Then
        assertEquals(expected, actual)
    }
}
