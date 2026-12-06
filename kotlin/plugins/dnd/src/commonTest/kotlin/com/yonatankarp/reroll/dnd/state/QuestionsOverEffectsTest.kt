package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Each question over a creature's effects finds the effect wherever it comes among them, when two give it, whoever
 * gave it, and whatever the creature's Hit Points.
 */
class QuestionsOverEffectsTest {
    private val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
    private val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
    private val asleep = conditionFrom(Condition.Unconscious, source = "spell:sleep")
    private val asleepAgain = conditionFrom(Condition.Unconscious, source = "spell:sleep", caster = ALLY)
    private val chilled = noHealingFrom()
    private val chilledAgain = noHealingFrom(caster = ALLY)
    private val poisoned = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
    private val poisonedAgain = conditionFrom(Condition.Poisoned, source = "spell:ray-of-sickness", caster = ALLY)
    private val restrained = conditionFrom(Condition.Restrained, source = "spell:web")
    private val restrainedAgain = conditionFrom(Condition.Restrained, source = "item:net", caster = ALLY)
    private val stunned = conditionFrom(Condition.Stunned)
    private val stunnedAgain = conditionFrom(Condition.Stunned, source = "spell:contagion", caster = ALLY)

    @Test
    fun `a poisoned creature has the condition when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(poisoned, toppled, bane))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature has the condition when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, poisoned, bane))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature has the condition when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, poisoned))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature has the condition when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(poisoned, poisonedAgain))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(stunned, toppled, bane))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, stunned, bane))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, stunned))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature is incapacitated when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(stunned, stunnedAgain))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(restrained, toppled, bane))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, restrained, bane))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, restrained))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature is held in place when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(restrained, restrainedAgain))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(chilled, toppled, bane))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, chilled, bane))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, chilled))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing cannot heal when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(chilled, chilledAgain))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature is unconscious when that effect comes first`() {
        // Given
        val creature = hero(effects = listOf(asleep, toppled, bane))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature is unconscious when that effect comes between two others`() {
        // Given
        val creature = hero(effects = listOf(toppled, asleep, bane))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature is unconscious when that effect comes last`() {
        // Given
        val creature = hero(effects = listOf(toppled, bane, asleep))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature is unconscious when two effects give it`() {
        // Given
        val creature = hero(effects = listOf(asleep, asleepAgain))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points with temporary hit points is unconscious`() {
        // Given
        val creature = hero(hp = 0, effects = listOf(toppled))
        val expected = true

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 5)).isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature at 0 hit points has the condition`() {
        // Given
        val creature = aDyingHero().withEffects(conditionFrom(Condition.Poisoned, source = "monster:poison-spray"))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature that is stable has the condition`() {
        // Given
        val creature = aStableHero().withEffects(conditionFrom(Condition.Poisoned, source = "monster:poison-spray"))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature dead of its failures has the condition`() {
        // Given
        val effect = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
        val creature = aHeroDeadOfFailures().withEffects(effect)
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature that gave itself the effect has the condition`() {
        // Given
        val effect = conditionFrom(Condition.Poisoned, source = "monster:poison-spray", caster = HERO)
        val creature = hero(effects = listOf(effect))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned creature given the effect by another caster alone has the condition`() {
        // Given
        val effect = conditionFrom(Condition.Poisoned, source = "monster:poison-spray", caster = ALLY)
        val creature = hero(effects = listOf(effect))
        val expected = true

        // When
        val actual = creature.has(Condition.Poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature at 0 hit points is incapacitated`() {
        // Given
        val creature = aDyingHero().withEffects(conditionFrom(Condition.Stunned))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature that is stable is incapacitated`() {
        // Given
        val creature = aStableHero().withEffects(conditionFrom(Condition.Stunned))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature dead of its failures is incapacitated`() {
        // Given
        val creature = aHeroDeadOfFailures().withEffects(conditionFrom(Condition.Stunned))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature that gave itself the effect is incapacitated`() {
        // Given
        val creature = hero(effects = listOf(conditionFrom(Condition.Stunned, caster = HERO)))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature given the effect by another caster alone is incapacitated`() {
        // Given
        val creature = hero(effects = listOf(conditionFrom(Condition.Stunned, caster = ALLY)))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature at 0 hit points is held in place`() {
        // Given
        val creature = aDyingHero().withEffects(conditionFrom(Condition.Restrained, source = "spell:web"))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature that is stable is held in place`() {
        // Given
        val creature = aStableHero().withEffects(conditionFrom(Condition.Restrained, source = "spell:web"))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature dead of its failures is held in place`() {
        // Given
        val creature = aHeroDeadOfFailures().withEffects(conditionFrom(Condition.Restrained, source = "spell:web"))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature that gave itself the effect is held in place`() {
        // Given
        val creature = hero(effects = listOf(conditionFrom(Condition.Restrained, source = "spell:web", caster = HERO)))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature given the effect by another caster alone is held in place`() {
        // Given
        val creature = hero(effects = listOf(conditionFrom(Condition.Restrained, source = "spell:web", caster = ALLY)))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing at 0 hit points cannot heal`() {
        // Given
        val creature = aDyingHero().withEffects(noHealingFrom())
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing that is stable cannot heal`() {
        // Given
        val creature = aStableHero().withEffects(noHealingFrom())
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing dead of its failures cannot heal`() {
        // Given
        val creature = aHeroDeadOfFailures().withEffects(noHealingFrom())
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing that gave itself the effect cannot heal`() {
        // Given
        val creature = hero(effects = listOf(noHealingFrom(caster = HERO)))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature under a hold on healing given the effect by another caster alone cannot heal`() {
        // Given
        val creature = hero(effects = listOf(noHealingFrom(caster = ALLY)))
        val expected = true

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature at 0 hit points is unconscious`() {
        // Given
        val creature = aDyingHero().withEffects(conditionFrom(Condition.Unconscious, source = "spell:sleep"))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature that is stable is unconscious`() {
        // Given
        val creature = aStableHero().withEffects(conditionFrom(Condition.Unconscious, source = "spell:sleep"))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature dead of its failures is unconscious`() {
        // Given
        val creature = aHeroDeadOfFailures().withEffects(conditionFrom(Condition.Unconscious, source = "spell:sleep"))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature that gave itself the effect is unconscious`() {
        // Given
        val effect = conditionFrom(Condition.Unconscious, source = "spell:sleep", caster = HERO)
        val creature = hero(effects = listOf(effect))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious creature given the effect by another caster alone is unconscious`() {
        // Given
        val effect = conditionFrom(Condition.Unconscious, source = "spell:sleep", caster = ALLY)
        val creature = hero(effects = listOf(effect))
        val expected = true

        // When
        val actual = creature.isUnconscious

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature stunned and paralyzed is incapacitated`() {
        // Given
        val first = conditionFrom(Condition.Stunned)
        val second = conditionFrom(Condition.Paralyzed, source = "spell:hold-monster")
        val creature = hero(effects = listOf(first, second))
        val expected = true

        // When
        val actual = creature.isIncapacitated

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature grappled and restrained is held in place`() {
        // Given
        val first = conditionFrom(Condition.Grappled, source = "action:grapple")
        val second = conditionFrom(Condition.Restrained, source = "spell:web")
        val creature = hero(effects = listOf(first, second))
        val expected = true

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points without the condition does not have it`() {
        // Given
        val creature = aDyingHero()
        val expected = false

        // When
        val actual = creature.has(Condition.Unconscious)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points without a condition is not held in place`() {
        // Given
        val creature = aDyingHero()
        val expected = false

        // When
        val actual = creature.isHeldInPlace

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature at 0 hit points without a hold on healing can heal`() {
        // Given
        val creature = aDyingHero()
        val expected = false

        // When
        val actual = creature.cannotHeal

        // Then
        assertEquals(expected, actual)
    }
}
