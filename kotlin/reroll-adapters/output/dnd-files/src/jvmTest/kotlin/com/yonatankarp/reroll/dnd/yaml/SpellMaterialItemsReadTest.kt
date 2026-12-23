package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// The items that are a spell's costly Material component when its caster carries one worth as much (`items`, beside
// `costGp`): read for components kept or consumed whole, told for a spell consuming only part of them.

private const val A_COSTLY_SPELL = "id: 'a:spell/x', name: X, school: abjuration, classes: ['srd52:class/cleric'], " +
    "castingTime: Action, range: Touch, text: T, automation: full, level: 1, duration: instantaneous"

private const val HEALING = "activation: { cost: [action, slot], targeting: { creatures: 1, range: touch, side: ally }, " +
    "resolution: { kind: automatic, damage: [], effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] } }, " +
    "upcast: { perSlotLevel: { addDice: 2d8 } }"

private const val PRICED = "components: 'V, S, M (a trinket worth 300+ GP)'"

private fun id(text: String) = requireNotNull(ContentId.parse(text))

private fun anItemsSpellWith(keys: String): SpellEntry = readOf("spells/s.yaml", "a:spell/x", "{ $A_COSTLY_SPELL, $keys }")

class SpellMaterialItemsReadTest {
    @Test
    fun `the items that are a kept component are read with its worth`() {
        // Given
        val expected = Spell.Material(Coins.of(30_000), items = setOf(id("a:item/one"), id("a:item/two")))

        // When
        val actual = anItemsSpellWith("$PRICED, material: { costGp: 300, items: ['a:item/one', 'a:item/two'] }, $HEALING").spell?.material

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item that is a component consumed whole is read`() {
        // Given
        val expected = Spell.Material(Coins.of(30_000), Coins.of(30_000), setOf(id("a:item/one")))

        // When
        val actual = anItemsSpellWith("$PRICED, material: { costGp: 300, consumedGp: 300, items: ['a:item/one'] }, $HEALING").spell?.material

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `items for a spell consuming only part of its components are told and the spell does not play`() {
        // Given
        val expected = true to null

        // When
        val actual = anItemsSpellWith("$PRICED, material: { costGp: 300, consumedGp: 100, items: ['a:item/one'] }, $HEALING")
            .let { (NotPlayedYet("material.items", "items") in it.notPlayed) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shipped bless is cast with any of the srd's holy symbols`() {
        // Given
        val expected = listOf("holy-symbol", "amulet", "emblem", "reliquary").map { id("srd52:item/$it") }.toSet()

        // When
        val actual = shipped<SpellEntry>("srd52:spell/bless").spell?.material?.items

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shipped true strike, whose component is the weapon wielded, stays told at its weapon attack`() {
        // Given
        val expected = true to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/true-strike").let { entry -> entry.notPlayed.any { it.piece == "weaponAttack" } to entry.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell consuming part of its components with no items written plays`() {
        // Given
        val expected = Spell.Material(Coins.of(30_000), Coins.of(10_000))

        // When
        val actual = anItemsSpellWith("$PRICED, material: { costGp: 300, consumedGp: 100 }, $HEALING").spell?.material

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each shipped holy symbol bless names costs the 5 GP it asks`() {
        // Given
        val bless = checkNotNull(shipped<SpellEntry>("srd52:spell/bless").spell?.material)
        val expected = bless.items.associateWith { Coins.of(500) }

        // When
        val actual = bless.items.associateWith { shipped<EquipmentEntry>(it.toString()).item.cost }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped cleric pregen carries a holy symbol`() {
        // Given
        val expected = true

        // When
        val actual = id("srd52:item/holy-symbol") in shipped<PregenEntry>("srd52:pregen/cleric").equipment

        // Then
        assertEquals(expected, actual)
    }
}
