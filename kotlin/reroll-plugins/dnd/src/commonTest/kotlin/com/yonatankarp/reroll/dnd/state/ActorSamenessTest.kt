package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ActorSamenessTest {
    @Test
    fun `two creatures alike in everything are the same`() {
        // Given
        val prone = listOf(conditionFrom(Condition.Prone))
        val expected = hero(hp = 3, effects = prone, exhaustion = 2)
        val expectedHash = expected.hashCode()

        // When
        val actual = hero(hp = 3, effects = prone, exhaustion = 2)
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `two creatures with different effects are not the same`() {
        // Given
        val expected = hero(effects = listOf(conditionFrom(Condition.Prone)))

        // When
        val actual = hero(effects = listOf(conditionFrom(Condition.Poisoned)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with different exhaustion are not the same`() {
        // Given
        val expected = hero(exhaustion = 1)

        // When
        val actual = hero(exhaustion = 2)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with different ids are not the same`() {
        // Given
        val expected = actor(id = HERO)

        // When
        val actual = actor(id = ALLY)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures on different sides are not the same`() {
        // Given
        val expected = actor(side = Actor.Side.Party)

        // When
        val actual = actor(side = Actor.Side.Enemy)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with different hit points are not the same`() {
        // Given
        val expected = hero(hp = 4)

        // When
        val actual = hero(hp = 5)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with different temporary hit points are not the same`() {
        // Given
        val expected = hero(tempHp = 1)

        // When
        val actual = hero(tempHp = 2)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with different death saves are not the same`() {
        // Given
        val expected = aDyingHero(successes = 1)

        // When
        val actual = aDyingHero(failures = 1)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with the same effects in another order are not the same`() {
        // Given
        val expected = hero(effects = listOf(conditionFrom(Condition.Prone), conditionFrom(Condition.Poisoned)))

        // When
        val actual = hero(effects = listOf(conditionFrom(Condition.Poisoned), conditionFrom(Condition.Prone)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with an effect once and twice are not the same`() {
        // Given
        val expected = hero(effects = listOf(conditionFrom(Condition.Prone)))

        // When
        val actual = hero(effects = listOf(conditionFrom(Condition.Prone), conditionFrom(Condition.Prone)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with different turns left are not the same`() {
        // Given
        val expected = hero()

        // When
        val actual = hero(budget = SPENT_TURN)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with different once-a-turn marks are not the same`() {
        // Given
        val expected = hero(usedThisTurn = listOf(mark("attack")))

        // When
        val actual = hero()

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures that spent different resources are not the same`() {
        // Given
        val expected = hero(spent = spent(HIT_DICE to 1))

        // When
        val actual = hero(spent = spent(HIT_DICE to 2))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures carrying different items are not the same`() {
        // Given
        val expected = hero(inventory = carrying(listOf(LONGSWORD)))

        // When
        val actual = hero(inventory = carrying(listOf(DAGGER)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures stowing different items are not the same`() {
        // Given
        val expected = hero(inventory = carrying(listOf(LONGSWORD), stowed = listOf(LONGSWORD)))

        // When
        val actual = hero(inventory = carrying(listOf(LONGSWORD)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures carrying the same items in another order are not the same`() {
        // Given
        val expected = hero(inventory = carrying(listOf(LONGSWORD, DAGGER)))

        // When
        val actual = hero(inventory = carrying(listOf(DAGGER, LONGSWORD)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures carrying an item once and twice are not the same`() {
        // Given
        val expected = hero(inventory = carrying(listOf(DAGGER)))

        // When
        val actual = hero(inventory = carrying(listOf(DAGGER, DAGGER)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with the same marks in another order are not the same`() {
        // Given
        val expected = hero(usedThisTurn = listOf(mark("attack"), mark("magic")))

        // When
        val actual = hero(usedThisTurn = listOf(mark("magic"), mark("attack")))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with a mark once and twice are not the same`() {
        // Given
        val expected = hero(usedThisTurn = listOf(mark("attack")))

        // When
        val actual = hero(usedThisTurn = listOf(mark("attack"), mark("attack")))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures stowing the same items in another order are not the same`() {
        // Given
        val expected = hero(inventory = carrying(listOf(SHIELD, DAGGER), stowed = listOf(SHIELD, DAGGER)))

        // When
        val actual = hero(inventory = carrying(listOf(SHIELD, DAGGER), stowed = listOf(DAGGER, SHIELD)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures stowing an item once and twice are not the same`() {
        // Given
        val expected = hero(inventory = carrying(listOf(DAGGER, DAGGER), stowed = listOf(DAGGER)))

        // When
        val actual = hero(inventory = carrying(listOf(DAGGER, DAGGER), stowed = listOf(DAGGER, DAGGER)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures chosen as different pregens are not the same`() {
        // Given
        val expected = hero().copy(pregen = Pregen.Id(requireNotNull(ContentId.parse("srd52:pregen/fighter"))))

        // When
        val actual = hero().copy(pregen = Pregen.Id(requireNotNull(ContentId.parse("srd52:pregen/rogue"))))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures attuned to the same items are the same, hash and all`() {
        // Given
        val expected = hero().copy(attuned = listOf(LONGSWORD, DAGGER))
        val expectedHash = expected.hashCode()

        // When
        val actual = hero().copy(attuned = listOf(LONGSWORD, DAGGER))
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected to expectedHash, actual to actualHash)
    }

    @Test
    fun `a creature attuned to an item is not the same as one attuned to none`() {
        // Given
        val expected = hero()

        // When
        val actual = hero().copy(attuned = listOf(LONGSWORD))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures attuned to the same items in another order are not the same`() {
        // Given
        val expected = hero().copy(attuned = listOf(LONGSWORD, DAGGER))

        // When
        val actual = hero().copy(attuned = listOf(DAGGER, LONGSWORD))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a creature attuned to an item hashes apart from one attuned to none`() {
        // Given
        val expected = hero().hashCode()

        // When
        val actual = hero().copy(attuned = listOf(LONGSWORD)).hashCode()

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a creature attuned to one more item is not the same`() {
        // Given
        val expected = hero().copy(attuned = listOf(LONGSWORD))

        // When
        val actual = hero().copy(attuned = listOf(LONGSWORD, DAGGER))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a creature attuned to an item prints apart from one attuned to none`() {
        // Given
        val expected = hero().toString()

        // When
        val actual = hero().copy(attuned = listOf(LONGSWORD)).toString()

        // Then
        assertNotEquals(expected, actual)
    }
}
