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

    @Test
    fun `a paralysed creature is incapacitated`() {
        // Given
        val paralysed = hero(effects = listOf(conditionFrom(Condition.Paralyzed)))
        val expected = true

        // When
        val actual = paralysed.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralysed creature is held in place`() {
        // Given
        val paralysed = hero(effects = listOf(conditionFrom(Condition.Paralyzed)))
        val expected = true

        // When
        val actual = paralysed.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralysed creature is not unconscious`() {
        // Given
        val paralysed = hero(effects = listOf(conditionFrom(Condition.Paralyzed)))
        val expected = false

        // When
        val actual = paralysed.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled creature is held in place`() {
        // Given
        val grappled = hero(effects = listOf(conditionFrom(Condition.Grappled, source = "action:grapple")))
        val expected = true

        // When
        val actual = grappled.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled creature is not incapacitated`() {
        // Given
        val grappled = hero(effects = listOf(conditionFrom(Condition.Grappled, source = "action:grapple")))
        val expected = false

        // When
        val actual = grappled.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frightened creature is not incapacitated`() {
        // Given
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
        val frightened = hero(effects = listOf(bane, noHealingFrom()))
        val expected = false

        // When
        val actual = frightened.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frightened creature is not held in place`() {
        // Given
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
        val frightened = hero(effects = listOf(bane, noHealingFrom()))
        val expected = false

        // When
        val actual = frightened.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with the unconscious condition is unconscious`() {
        // Given
        val asleep = hero(effects = listOf(conditionFrom(Condition.Unconscious, source = "spell:sleep")))
        val expected = true

        // When
        val actual = asleep.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with the unconscious condition is incapacitated`() {
        // Given
        val asleep = hero(effects = listOf(conditionFrom(Condition.Unconscious, source = "spell:sleep")))
        val expected = true

        // When
        val actual = asleep.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with the unconscious condition is held in place`() {
        // Given
        val asleep = hero(effects = listOf(conditionFrom(Condition.Unconscious, source = "spell:sleep")))
        val expected = true

        // When
        val actual = asleep.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points is unconscious without the condition`() {
        // Given
        val dying = hero(hp = 0)
        val expected = true

        // When
        val actual = dying.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points without a condition is not incapacitated`() {
        // Given
        val dying = hero(hp = 0)
        val expected = false

        // When
        val actual = dying.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature has a condition given between two others`() {
        // Given
        val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
        val blinded = conditionFrom(Condition.Blinded, source = "spell:blindness")
        val poisoned = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
        val creature = hero(effects = listOf(toppled, poisoned, blinded))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature is held in place by a condition after one that does not hold it`() {
        // Given
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
        val web = conditionFrom(Condition.Restrained, source = "spell:web")
        val creature = hero(effects = listOf(bane, web, noHealingFrom()))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature is incapacitated by a condition after one that does not incapacitate it`() {
        // Given
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
        val creature = hero(effects = listOf(bane, conditionFrom(Condition.Stunned), noHealingFrom()))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy at 0 hit points is unconscious`() {
        // Given
        val downed = foe(hp = 0)
        val expected = true

        // When
        val actual = downed.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable creature at 0 hit points is unconscious`() {
        // Given
        val stable = aStableHero()
        val expected = true

        // When
        val actual = stable.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature cannot heal when the hold on healing came before another effect`() {
        // Given
        val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
        val creature = hero(effects = listOf(noHealingFrom(), toppled))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature is incapacitated by a condition before one that does not incapacitate it`() {
        // Given
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
        val creature = hero(effects = listOf(conditionFrom(Condition.Stunned), bane))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }
}
