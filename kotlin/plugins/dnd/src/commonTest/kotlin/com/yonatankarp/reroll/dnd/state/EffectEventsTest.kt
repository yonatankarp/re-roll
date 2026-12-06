package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals

class EffectEventsTest {
    @Test
    fun `an effect added to a creature is on it`() {
        // Given
        val state = DndState(listOf(hero()))
        val paralysed = conditionFrom(Condition.Paralyzed)
        val expected = listOf(paralysed)

        // When
        val actual = state.after(DndEvent.EffectAdded(HERO, paralysed)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect added joins those already on the creature after them`() {
        // Given
        val poisoned = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
        val state = DndState(listOf(hero(effects = listOf(poisoned))))
        val prone = conditionFrom(Condition.Prone, source = "mastery:topple")
        val expected = listOf(poisoned, prone)

        // When
        val actual = state.after(DndEvent.EffectAdded(HERO, prone)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same effect added twice is on the creature twice and ends at once`() {
        // Given
        val paralysed = conditionFrom(Condition.Paralyzed)
        val state = DndState(listOf(hero()))
        val expected = listOf(listOf(paralysed, paralysed), emptyList())

        // When
        val twice = state.after(DndEvent.EffectAdded(HERO, paralysed), DndEvent.EffectAdded(HERO, paralysed))
        val actual = listOf(twice.effectsOf(HERO), twice.after(effectEnded(HERO, "spell:hold-person")).effectsOf(HERO))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending a source ends the effect it left`() {
        // Given
        val state = DndState(listOf(hero(effects = listOf(conditionFrom(Condition.Paralyzed)))))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = state.after(effectEnded(HERO, "spell:hold-person")).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same condition from two sources stays until both have ended`() {
        // Given
        val web = conditionFrom(Condition.Restrained, source = "spell:web")
        val net = conditionFrom(Condition.Restrained, source = "item:net")
        val state = DndState(listOf(hero(effects = listOf(web, net))))
        val expected = listOf(true, false)

        // When
        val webGone = state.after(effectEnded(HERO, "spell:web"))
        val bothGone = webGone.after(effectEnded(HERO, "item:net"))
        val actual = listOf(webGone, bothGone).map { it.actors.getValue(HERO).has(Condition.Restrained) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending a source for one caster leaves another caster's effect from it`() {
        // Given
        val foesGrapple = conditionFrom(Condition.Grappled, source = "action:grapple", caster = FOE)
        val allysGrapple = conditionFrom(Condition.Grappled, source = "action:grapple", caster = ALLY)
        val state = DndState(listOf(hero(effects = listOf(foesGrapple, allysGrapple))))
        val expected = listOf(allysGrapple)

        // When
        val actual = state.after(effectEnded(HERO, "action:grapple", caster = FOE)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending a source for a caster who left nothing from it changes nothing`() {
        // Given
        val foesGrapple = conditionFrom(Condition.Grappled, source = "action:grapple", caster = FOE)
        val state = DndState(listOf(hero(effects = listOf(foesGrapple))))
        val expected = listOf(foesGrapple)

        // When
        val actual = state.after(effectEnded(HERO, "action:grapple", caster = ALLY)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending a source with no caster named ends every caster's effect from it`() {
        // Given
        val foesGrapple = conditionFrom(Condition.Grappled, source = "action:grapple", caster = FOE)
        val allysGrapple = conditionFrom(Condition.Grappled, source = "action:grapple", caster = ALLY)
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
        val state = DndState(listOf(hero(effects = listOf(foesGrapple, bane, allysGrapple))))
        val expected = listOf(bane)

        // When
        val actual = state.after(effectEnded(HERO, "action:grapple")).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending a source that left nothing on the creature changes nothing`() {
        // Given
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
        val state = DndState(listOf(hero(effects = listOf(bane))))
        val expected = listOf(bane)

        // When
        val actual = state.after(effectEnded(HERO, "spell:bless")).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a source that left a condition and a change ends both`() {
        // Given
        val frightened = conditionFrom(Condition.Frightened, source = "spell:chill-touch")
        val state = DndState(listOf(hero(effects = listOf(frightened, noHealingFrom()))))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = state.after(effectEnded(HERO, "spell:chill-touch")).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `removing a condition ends it whatever gave it and leaves every other effect`() {
        // Given
        val toppled = conditionFrom(Condition.Prone, source = "mastery:topple", caster = FOE)
        val tripped = conditionFrom(Condition.Prone, source = "monster:trip", caster = ALLY)
        val poisoned = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
        val chill = noHealingFrom()
        val state = DndState(listOf(hero(effects = listOf(toppled, poisoned, tripped, chill))))
        val expected = listOf(poisoned, chill)

        // When
        val actual = state.after(DndEvent.ConditionRemoved(HERO, Condition.Prone)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `removing a condition the creature does not have changes nothing`() {
        // Given
        val poisoned = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
        val state = DndState(listOf(hero(effects = listOf(poisoned, noHealingFrom()))))
        val expected = listOf(poisoned, noHealingFrom())

        // When
        val actual = state.after(DndEvent.ConditionRemoved(HERO, Condition.Prone)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect event leaves every other creature as it was`() {
        // Given
        val foesPoison = conditionFrom(Condition.Poisoned, source = "monster:poison-spray", caster = HERO)
        val state = DndState(listOf(hero(), foe(effects = listOf(foesPoison))))
        val expected = listOf(foesPoison)

        // When
        val actual = state.after(
            DndEvent.EffectAdded(HERO, conditionFrom(Condition.Prone)),
            effectEnded(HERO, "monster:poison-spray"),
            DndEvent.ConditionRemoved(HERO, Condition.Poisoned),
        ).effectsOf(FOE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect added to a creature dead of its failures is on it`() {
        // Given
        val state = DndState(listOf(aHeroDeadOfFailures()))
        val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
        val expected = listOf(toppled)

        // When
        val actual = state.after(DndEvent.EffectAdded(HERO, toppled)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending a source for another caster leaves the effect the creature gave itself`() {
        // Given
        val own = conditionFrom(Condition.Invisible, source = "spell:invisibility", caster = HERO)
        val foes = conditionFrom(Condition.Invisible, source = "spell:invisibility", caster = FOE)
        val state = DndState(listOf(hero(effects = listOf(own, foes))))
        val expected = listOf(own)

        // When
        val actual = state.after(effectEnded(HERO, "spell:invisibility", caster = FOE)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `removing a condition ends it when the creature gave it to itself`() {
        // Given
        val droppedProne = conditionFrom(Condition.Prone, source = "action:drop-prone", caster = HERO)
        val state = DndState(listOf(hero(effects = listOf(droppedProne))))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = state.after(DndEvent.ConditionRemoved(HERO, Condition.Prone)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending a source for a caster leaves that caster's effects from other sources`() {
        // Given
        val grapple = conditionFrom(Condition.Grappled, source = "action:grapple", caster = FOE)
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane", caster = FOE)
        val state = DndState(listOf(hero(effects = listOf(grapple, bane))))
        val expected = listOf(bane)

        // When
        val actual = state.after(effectEnded(HERO, "action:grapple", caster = FOE)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending a source for a caster ends every effect that caster left from it`() {
        // Given
        val grappled = conditionFrom(Condition.Grappled, source = "action:grapple", caster = FOE)
        val restrained = conditionFrom(Condition.Restrained, source = "action:grapple", caster = FOE)
        val state = DndState(listOf(hero(effects = listOf(grappled, restrained))))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = state.after(effectEnded(HERO, "action:grapple", caster = FOE)).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending a source keeps the other effects in their order`() {
        // Given
        val toppled = conditionFrom(Condition.Prone, source = "mastery:topple")
        val grapple = conditionFrom(Condition.Grappled, source = "action:grapple")
        val bane = conditionFrom(Condition.Frightened, source = "spell:bane")
        val poisoned = conditionFrom(Condition.Poisoned, source = "monster:poison-spray")
        val state = DndState(listOf(hero(effects = listOf(toppled, grapple, bane, poisoned))))
        val expected = listOf(toppled, bane, poisoned)

        // When
        val actual = state.after(effectEnded(HERO, "action:grapple")).effectsOf(HERO)

        // Then
        assertEquals(expected, actual)
    }
}
