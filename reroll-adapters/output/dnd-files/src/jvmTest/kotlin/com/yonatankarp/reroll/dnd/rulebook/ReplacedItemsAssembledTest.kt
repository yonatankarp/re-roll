package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.Rulebook
import kotlin.test.Test
import kotlin.test.assertEquals

/** The adventure a's own gear, each piece replacing one of the SRD's. */
private val REPLACING_GEAR = mapOf(
    "equipment/e.yaml" to fileOf(
        "{ id: 'a:item/keen-dagger', replaces: 'srd52:item/dagger', name: Keen Dagger, type: weapon, category: simple, " +
            "damage: { dice: 1d6, type: piercing }, properties: [finesse, light, thrown], mastery: nick, range: { normal: 20, long: 60 } }",
        "{ id: 'a:item/hide-coat', replaces: 'srd52:item/leather-armor', name: Hide Coat, type: armor, armorType: light, base: 12, addDex: true }",
        "{ id: 'a:item/tower-shield', replaces: 'srd52:item/shield', name: Tower Shield, type: shield, bonus: 2 }",
        "{ id: 'a:item/elixir', replaces: 'srd52:item/potion-of-healing', name: Elixir, type: magicItem, category: potion, " +
            "rarity: common, attunement: false, text: T, healing: { dice: 4d4, bonus: { base: 4 } } }",
    ),
)

/** The replacing gear, with a treasure at the adventure's start naming the SRD's pieces it replaces. */
private val REPLACING = REPLACING_GEAR + mapOf(
    "scenes.yaml" to "- id: start\n  text: S\n  choices:\n" +
        "    - { id: take, label: Take, effects: [{ kind: system, effect: \"dnd5.5e:treasure\", args: { items: " +
        "['srd52:item/dagger', 'srd52:item/leather-armor', 'srd52:item/shield', 'srd52:item/potion-of-healing'] } }, { kind: goto, scene: end }] }\n" +
        "- { id: end, text: E }\n",
)

private val rulebook: Rulebook by lazy { rulebookWith(REPLACING) }

/**
 * The adventure a's own foci, in place of the SRD's Arcane Focus and Holy Symbol, which the SRD's pregens name, so each
 * is found by both ids.
 */
private val REPLACING_FOCI = mapOf(
    "equipment/e.yaml" to fileOf(
        "{ id: 'a:item/runed-staff', replaces: 'srd52:item/arcane-focus', name: Runed Staff, type: gear, focus: arcane, " +
            "category: adventuring, costCp: 1000 }",
        "{ id: 'a:item/sun-disc', replaces: 'srd52:item/holy-symbol', name: Sun Disc, type: gear, focus: holy, " +
            "category: adventuring, costCp: 500 }",
    ),
)

// An item the adventure names that another entry replaces is found by the id it names as the entry replacing it, so
// nothing that plays has to know it was replaced.
class ReplacedItemsAssembledTest {
    @Test
    fun `the srd's pregens play carrying gear that others replace`() {
        // Given
        val expected = emptyList<Assembled.Finding>()

        // When
        val actual = findingsWith(REPLACING_GEAR)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item named that another replaces is the one replacing it`() {
        // Given
        val expected = "Elixir"

        // When
        val actual = rulebook.item(id("srd52:item/potion-of-healing"))?.name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour a weapon and a shield named that others replace are worn and wielded as those replacing them`() {
        // Given: the hide coat's base 12, the keen dagger's 1d6 and the tower shield's bonus 2
        val expected = listOf<Any>(12, DiceExpression.of("1d6"), 2)

        // When
        val dagger = rulebook.weapon(id("srd52:item/dagger"))?.baseDamage as? Weapon.BaseDamage.Rolled
        val actual = listOf(rulebook.armor(id("srd52:item/leather-armor"))?.base, dagger?.dice, rulebook.shield(id("srd52:item/shield"))?.bonus)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new character's spellcasting focus is the one replacing the srd's by its own id`() {
        // Given
        val rules = DndSystem(rulebookWith(REPLACING_FOCI))
        val expected = Pair(false, true)

        // When
        val carried = companionKits(rules).flatten().toSet()
        val actual = Pair(
            id("srd52:item/arcane-focus") in carried || id("srd52:item/holy-symbol") in carried,
            id("a:item/runed-staff") in carried || id("a:item/sun-disc") in carried,
        )

        // Then
        assertEquals(expected, actual)
    }
}
