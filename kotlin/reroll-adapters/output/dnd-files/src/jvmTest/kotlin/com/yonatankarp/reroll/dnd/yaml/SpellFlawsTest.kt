package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// What is wrong with a spell is told to the author at its place, and nothing the content knows of is refused.
class SpellFlawsTest {
    @Test
    fun `a level above nine is refused`() {
        // Given
        val expected = listOf("0.level: Too big: expected number to be <=9")

        // When
        val actual = toldOfASpellWith("level: 10, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level of part of one is refused`() {
        // Given
        val expected = listOf("0.level: Invalid input: expected int, received number")

        // When
        val actual = toldOfASpellWith("level: 1.5, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key no spell knows of is refused`() {
        // Given
        val expected = listOf("0: Unrecognized key: \"glow\"")

        // When
        val actual = toldOfASpellWith("level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }, glow: true")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell with no classes is refused`() {
        // Given
        val expected = listOf("0.classes: Invalid input: expected array, received undefined")

        // When
        val actual = toldOf("spells/s.yaml", "{ id: 'a:spell/x', name: X, school: evocation, castingTime: Action, range: 60 feet, components: V, text: T, automation: full, level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a duration that is no word the content knows is refused`() {
        // Given
        val expected = listOf("0.duration: Invalid option: expected one of \"instantaneous\"")

        // When
        val actual = toldOfASpellWith("level: 0, duration: forever, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `concentration written false is refused`() {
        // Given
        val expected = listOf("0.duration.concentration: Invalid option: expected one of \"true\"")

        // When
        val actual = toldOfASpellWith("level: 0, duration: { concentration: false, minutes: 1 }, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part of a cost nobody knows of is refused`() {
        // Given
        val expected = listOf("0.activation.cost.0: Invalid option: expected one of \"action\"|\"bonusAction\"|\"reaction\"|\"slot\"")

        // When
        val actual = toldOfASpellWith("level: 0, duration: instantaneous, activation: { cost: [ritual], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a range of a word nobody knows of is refused`() {
        // Given
        val expected = listOf("0.activation.targeting.range: Invalid option: expected one of \"touch\"|\"self\"")

        // When
        val actual = toldOfASpellWith("level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: far, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage of a type nobody knows of is refused`() {
        // Given
        val expected = listOf(
            "0.activation.resolution.damage.0.type: Invalid option: expected one of " +
                "\"acid\"|\"bludgeoning\"|\"cold\"|\"fire\"|\"force\"|\"lightning\"|\"necrotic\"|\"piercing\"|\"poison\"|\"psychic\"|\"radiant\"|\"slashing\"|\"thunder\"",
        )

        // When
        val actual = toldOfASpellWith("level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: sunlight }] } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage with no type is refused`() {
        // Given
        val expected = 1

        // When
        val actual = toldOfASpellWith(
            "level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, " +
                "resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 } }] } }",
        ).count { it.startsWith("0.activation.resolution.damage.0.type: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cure that ends no condition is refused`() {
        // Given
        val expected = listOf("0.activation.resolution.effects.0.conditions: Too small: expected array to have >=1 items")

        // When
        val actual = toldOfASpellWith(
            "level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 5, side: ally }, " +
                "resolution: { kind: automatic, effects: [{ kind: cure, conditions: [] }] } }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an upcast of nothing it knows is refused`() {
        // Given
        val expected = listOf("0.upcast.perSlotLevel: Unrecognized key: \"addLuck\"")

        // When
        val actual = toldOfASpellWith("level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }, upcast: { perSlotLevel: { addLuck: 1 } }")

        // Then
        assertEquals(expected, actual)
    }
}
