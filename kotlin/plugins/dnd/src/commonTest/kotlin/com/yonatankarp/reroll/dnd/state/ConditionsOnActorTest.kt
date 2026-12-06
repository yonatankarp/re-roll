package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals

class ConditionsOnActorTest {
    @Test
    fun `a creature has a condition an effect gives it and none other`() {
        // Given
        val restrained = hero(effects = listOf(conditionFrom(Condition.Restrained, source = "spell:web")))
        val expected = setOf(Condition.Restrained)

        // When
        val actual = Condition.entries.filter { restrained.has(it) }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature has that condition and none other`() {
        // Given
        val asleep = hero(effects = listOf(conditionFrom(Condition.Unconscious, source = "spell:sleep")))
        val expected = setOf(Condition.Unconscious)

        // When
        val actual = Condition.entries.filter { asleep.has(it) }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralysed creature is incapacitated and held in place`() {
        // Given
        val paralysed = hero(effects = listOf(conditionFrom(Condition.Paralyzed)))
        val expected = listOf(true, true, false)

        // When
        val actual = listOf(paralysed.isIncapacitated, paralysed.isHeldInPlace, paralysed.isUnconscious)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled creature is held in place but not incapacitated`() {
        // Given
        val grappled = hero(effects = listOf(conditionFrom(Condition.Grappled, source = "action:grapple")))
        val expected = listOf(false, true)

        // When
        val actual = listOf(grappled.isIncapacitated, grappled.isHeldInPlace)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frightened creature that cannot heal is neither incapacitated nor held in place`() {
        // Given
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
        val frightened = hero(effects = listOf(bane, noHealingFrom()))
        val expected = listOf(false, false, false)

        // When
        val actual = listOf(frightened.isIncapacitated, frightened.isHeldInPlace, frightened.isUnconscious)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with the unconscious condition is unconscious incapacitated and held in place`() {
        // Given
        val asleep = hero(effects = listOf(conditionFrom(Condition.Unconscious, source = "spell:sleep")))
        val expected = listOf(true, true, true)

        // When
        val actual = listOf(asleep.isUnconscious, asleep.isIncapacitated, asleep.isHeldInPlace)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points is unconscious without the condition`() {
        // Given
        val dying = hero(hp = 0)
        val expected = listOf(true, false)

        // When
        val actual = listOf(dying.isUnconscious, dying.isIncapacitated)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under chill touch cannot heal until it ends`() {
        // Given
        val chilled = DndState(listOf(hero(effects = listOf(noHealingFrom()))))
        val expected = listOf(true, false)

        // When
        val ended = chilled.after(effectEnded(HERO, "spell:chill-touch"))
        val actual = listOf(chilled, ended).map { it.actors.getValue(HERO).cannotHeal }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with only conditions can heal`() {
        // Given
        val paralysed = hero(effects = listOf(conditionFrom(Condition.Paralyzed)))
        val expected = false

        // When
        val actual = paralysed.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature keeps its effects as they were given`() {
        // Given
        val effects = mutableListOf(conditionFrom(Condition.Prone))
        val expected = listOf(conditionFrom(Condition.Prone))

        // When
        val actor = hero(effects = effects)
        effects += noHealingFrom()
        val actual = actor.effects

        // Then
        assertEquals(expected, actual)
    }
}
