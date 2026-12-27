package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell's costly Material components: what they are worth (`costGp`) and what the spell consumes of it (`consumedGp`),
// in gold pieces beside the components that name a price. A spell whose components name one plays only with them written;
// what keeps one from playing is told among its pieces not played, as is a component the spell consumes with no worth
// written, which no Component Pouch or focus stands in for.

private const val A_COSTLY_SPELL = "id: 'a:spell/x', name: X, school: abjuration, classes: ['srd52:class/cleric'], " +
    "castingTime: Action, range: Touch, text: T, automation: full, level: 1, duration: instantaneous"

private const val HEALING = "activation: { cost: [action, slot], targeting: { creatures: 1, range: touch, side: ally }, " +
    "resolution: { kind: automatic, damage: [], effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] } }, " +
    "upcast: { perSlotLevel: { addDice: 2d8 } }"

private const val CONSUMED = "components: 'V, S, M (a diamond worth 300+ GP, which the spell consumes)'"

/** The spell a:spell/x with [keys] written after the rest. */
private fun aCostlySpellWith(keys: String): SpellEntry = readOf("spells/s.yaml", "a:spell/x", "{ $A_COSTLY_SPELL, $keys }")

/** What the author is told of the spell a:spell/x with [keys] written after the rest. */
private fun toldOfACostlySpellWith(keys: String): List<String> = toldOf("spells/s.yaml", "{ $A_COSTLY_SPELL, $keys }")

class SpellMaterialReadTest {
    @Test
    fun `components worth 300 GP that the spell consumes play with their worth and what is consumed`() {
        // Given
        val expected = Spell.Material(Coins.of(30_000), Coins.of(30_000))

        // When
        val actual = aCostlySpellWith("$CONSUMED, material: { costGp: 300, consumedGp: 300 }, $HEALING").spell?.material

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `components with nothing consumed written are kept`() {
        // Given
        val expected = Spell.Material(Coins.of(5_000))

        // When
        val actual = aCostlySpellWith("components: 'V, S, M (a diamond worth 50+ GP)', material: { costGp: 50 }, $HEALING").spell?.material

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a worth of a copper piece is read in part of a gold piece`() {
        // Given
        val expected = Spell.Material(Coins.of(1))

        // When
        val actual = aCostlySpellWith("components: 'S, M (a trinket worth 1+ CP)', material: { costGp: 0.01 }, $HEALING").spell?.material

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `components naming a price with no worth written are told and the spell does not play`() {
        // Given
        val expected = true to null

        // When
        val actual = aCostlySpellWith("$CONSUMED, $HEALING").let { (NotPlayedYet("components", "material") in it.notPlayed) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `components the spell consumes with no worth written are told and the spell does not play`() {
        // Given: a consumed component, which no Component Pouch or focus stands in for (#238)
        val expected = true to null

        // When
        val actual = aCostlySpellWith("components: 'V, S, M (a pinch of salt, which the spell consumes)', $HEALING")
            .let { (NotPlayedYet("components", "material") in it.notPlayed) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a price written in small letters is a price too`() {
        // Given
        val expected = true to null

        // When
        val actual = aCostlySpellWith("components: 'V, S, M (incense worth 25 gp)', $HEALING").let { (NotPlayedYet("components", "material") in it.notPlayed) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `components bought for each target are told and the spell does not play`() {
        // Given
        val expected = true to null

        // When
        val actual = aCostlySpellWith("$CONSUMED, material: { costGp: 300, consumedGp: 300, perTarget: true }, $HEALING")
            .let { (NotPlayedYet("material.perTarget", "perTarget") in it.notPlayed) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack that consumes its components is told and does not play`() {
        // Given
        val expected = true to null

        // When
        val actual = aCostlySpellWith(
            "$CONSUMED, material: { costGp: 300, consumedGp: 300 }, activation: { cost: [action, slot], $ONE_FOE, $A_SPELL_ATTACK }",
        ).let { (NotPlayedYet("material.consumedGp", "consumedGp") in it.notPlayed) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `consuming more than the components are worth is refused`() {
        // Given
        val expected = listOf("0.material.consumedGp: must be at most 300")

        // When
        val actual = toldOfACostlySpellWith("$CONSUMED, material: { costGp: 300, consumedGp: 301 }, $HEALING")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `components worth nothing are refused`() {
        // Given
        val expected = listOf("0.material.costGp: must be more than 0")

        // When
        val actual = toldOfACostlySpellWith("$CONSUMED, material: { costGp: 0 }, $HEALING")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless's holy symbol of 5 GP and chromatic orb's diamond of 50 GP are kept`() {
        // Given
        val expected = listOf(Coins.of(500) to Coins.None, Coins.of(5_000) to Coins.None)

        // When
        val actual = listOf("bless", "chromatic-orb").map { shipped<SpellEntry>("srd52:spell/$it").spell?.material?.let { m -> m.worth to m.consumes } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no shipped spell is told for components without their worth`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = shippedIds("spells").map { shipped<SpellEntry>(it.toString()) }
            .filter { NotPlayedYet("components", "material") in it.notPlayed }.map { it.id.toString() }

        // Then
        assertEquals(expected, actual)
    }
}
