package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class DamageTest {
    @Test
    fun `temporary hit points take the damage before hit points`() {
        // Given
        val fighter = aFighterAt(hp = 10, tempHp = 5)
        val expected = aFighterAt(hp = 10, tempHp = 2)

        // When
        val actual = fighter.after(damage(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points that exactly take the damage leave hit points untouched`() {
        // Given
        val fighter = aFighterAt(hp = 10, tempHp = 4)
        val expected = aFighterAt(hp = 10)

        // When
        val actual = fighter.after(damage(4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage past the temporary hit points comes off the hit points`() {
        // Given
        val fighter = aFighterAt(hp = 10, tempHp = 2)
        val expected = aFighterAt(hp = 8)

        // When
        val actual = fighter.after(damage(4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage changes nothing`() {
        // Given
        val fighter = aFighterAt(hp = 8)
        val expected = aFighterAt(hp = 8)

        // When
        val actual = fighter.after(damage(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage of exactly the hit points left drops a fighter to 0 with no failed death save`() {
        // Given
        val fighter = aFighterAt(hp = 8)
        val expected = aDyingFighter()

        // When
        val actual = fighter.after(damage(8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage past the hit points left stops at 0`() {
        // Given
        val fighter = aFighterAt(hp = 4)
        val expected = aDyingFighter()

        // When
        val actual = fighter.after(damage(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the largest damage there is takes all temporary hit points and hit points`() {
        // Given
        val fighter = aFighterAt(hp = 10, tempHp = 3)
        val expected = aDyingFighter()

        // When
        val actual = fighter.after(damage(Int.MAX_VALUE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dropped to 0 takes no failed death save`() {
        // Given
        val goblin = aGoblinAt(hp = 7)
        val expected = aGoblinAt(hp = 0)

        // When
        val actual = goblin.after(damage(7, to = GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage kills a fighter outright with three failed death saves`() {
        // Given
        val fighter = aFighterAt(hp = 5)
        val expected = aDeadFighter()

        // When
        val actual = fighter.after(massiveDamage(30))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage gives a goblin three failed death saves too`() {
        // Given
        val goblin = aGoblinAt(hp = 7)
        val expected = aGoblinAt(hp = 0, failures = 3)

        // When
        val actual = goblin.after(massiveDamage(30, to = GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage the temporary hit points take in full still fails three death saves`() {
        // Given
        val fighter = aFighterAt(hp = 10, tempHp = 5)
        val expected = aFighterAt(hp = 10, tempHp = 2, failures = 3)

        // When
        val actual = fighter.after(massiveDamage(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage fails three death saves even when hit points are left`() {
        // Given
        val fighter = aFighterAt(hp = 20)
        val expected = aFighterAt(hp = 17, failures = 3)

        // When
        val actual = fighter.after(massiveDamage(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with three failed death saves dies when damage drops it to 0`() {
        // Given
        val fighter = aFighterAt(hp = 17, failures = 3)
        val expected = aDeadFighter()

        // When
        val actual = fighter.after(damage(17))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage to a dying fighter keeps its successes and fails three`() {
        // Given
        val fighter = aDyingFighter(successes = 2, failures = 1)
        val expected = aDeadFighter(successes = 2)

        // When
        val actual = fighter.after(massiveDamage(2, critical = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage to a stable fighter takes its successes too`() {
        // Given
        val fighter = aStableFighter()
        val expected = aDeadFighter()

        // When
        val actual = fighter.after(massiveDamage(1))

        // Then
        assertEquals(expected, actual)
    }
}
