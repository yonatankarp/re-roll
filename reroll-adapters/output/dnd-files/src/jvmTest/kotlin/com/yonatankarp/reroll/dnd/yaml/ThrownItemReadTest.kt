package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A vial thrown as gear's activation is read, a stinging vial made up as the SRD writes Acid: with the action, at one
// foe within 20 feet, a Dexterity save against 8 plus the thrower's Dexterity modifier and Proficiency Bonus or 2d6
// Acid damage. An activation of any other shape is told whole, and the gear throws nothing. The DC is worked out for
// ACreature (Dexterity 16, +3, Proficiency Bonus +3): 14.

private const val FILE = "equipment/e.yaml"

private const val AT_A_FOE = "targeting: { creatures: 1, range: 20, side: enemy }"

private const val ITS_SAVE = "kind: save, ability: dex, dc: { base: 8, add: [{ kind: abilityMod, ability: dex }, { kind: proficiency }] }, " +
    "damage: [{ amount: { dice: 2d6 }, type: acid }]"

private const val ITS_SAVE_BY_LEVEL = "kind: save, ability: dex, dc: { base: 8, add: [{ kind: level }] }, damage: [{ amount: { dice: 2d6 }, type: acid }]"

private fun anActivation(targeting: String = AT_A_FOE, resolution: String = "$ITS_SAVE, onFail: [], onSuccess: []", cost: String = "[action]") =
    "{ cost: $cost, $targeting, resolution: { $resolution } }"

private fun aVial(activation: String): EquipmentEntry =
    readOf(FILE, "a:item/stinging-vial", "{ id: 'a:item/stinging-vial', name: Stinging Vial, type: gear, category: adventuring, activation: $activation }")

private val THE_ACTIVATION_TOLD = NotPlayedYet("activation", "activation")

class ThrownItemReadTest {
    @Test
    fun `the vial is thrown within twenty feet for a dexterity save or two dice of acid damage`() {
        // Given
        val expected = listOf("Dexterity", 14, "Acid", 20, emptySet<Any>(), emptyList<Any>())

        // When
        val vial = aVial(anActivation())
        val thrown = checkNotNull(vial.item.thrown)
        val actual = listOf(thrown.save.name, thrown.dc.evaluate(ACreature), thrown.damage.type.name, thrown.feet, thrown.creatureTypes, vial.notPlayed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flask thrown only at fiends and undead is read with those types`() {
        // Given
        val expected = listOf("Fiend", "Undead")

        // When
        val actual = checkNotNull(aVial(anActivation(targeting = "targeting: { creatures: 1, range: 20, side: enemy, creatureTypes: [fiend, undead] }")).item.thrown)
            .creatureTypes.map { it.name }.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an activation of another shape is told whole, and the gear throws nothing`() {
        // Given
        val activations = listOf(
            anActivation(cost = "[bonusAction]"),
            anActivation(cost = "[action, bonusAction]"),
            anActivation(targeting = "targeting: { creatures: 2, range: 20, side: enemy }"),
            anActivation(targeting = "targeting: { creatures: 1, range: 20, side: ally }"),
            anActivation(targeting = "targeting: { creatures: 1, range: 20, side: enemy, seen: true }"),
            anActivation(resolution = "$ITS_SAVE, onFail: [{ kind: condition, condition: prone }], onSuccess: []"),
            anActivation(resolution = "$ITS_SAVE, onSuccessDamage: half"),
            anActivation(resolution = "kind: automatic, effects: []"),
            "{ cost: [action], $AT_A_FOE, resolution: { $ITS_SAVE }, label: Throw }",
        )
        val expected = activations.map { null to listOf(THE_ACTIVATION_TOLD) }

        // When
        val actual = activations.map { aVial(it).let { vial -> vial.item.thrown to vial.notPlayed } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vial whose dc adds a number not played is told, and throws nothing`() {
        // Given
        val expected = null to listOf(NotPlayedYet("activation.resolution.dc.add.0", "level"))

        // When
        val vial = aVial(anActivation(resolution = ITS_SAVE_BY_LEVEL))
        val actual = vial.item.thrown to vial.notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
