package com.yonatankarp.reroll.dnd.rulebook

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
        // Given
        val expected = listOf(
            requireNotNull(rulebook.armor(id("a:item/hide-coat"))),
            requireNotNull(rulebook.weapon(id("a:item/keen-dagger"))),
            requireNotNull(rulebook.shield(id("a:item/tower-shield"))),
        )

        // When
        val actual = listOf(
            rulebook.armor(id("srd52:item/leather-armor")),
            rulebook.weapon(id("srd52:item/dagger")),
            rulebook.shield(id("srd52:item/shield")),
        )

        // Then
        assertEquals(expected, actual)
    }
}
