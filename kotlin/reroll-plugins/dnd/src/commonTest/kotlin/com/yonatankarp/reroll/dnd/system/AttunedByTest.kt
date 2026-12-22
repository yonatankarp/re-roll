package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.DWARF
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

private fun madeUp(name: String) = requireNotNull(ContentId.parse("made-up:item/$name"))

private val WARD = Item.Bonus(Item.Bonus.To.ArmorClass, 2)

private fun warding(name: String, by: Item.AttunedBy?) =
    Item(name, null, null, attunement = true, bonuses = listOf(WARD), attunedBy = by)

// A staff only a wizard may attune to, a girdle only a dwarf, a crown for one attuned to the girdle or a version of it,
// and an orb whose requirement the rules can't check.
private val STAFF = madeUp("scholars-staff")
private val GIRDLE = madeUp("stone-girdle")
private val CROWN = madeUp("stone-crown")
private val ORB = madeUp("veiled-orb")
private val NOBODY = Item.AttunedBy(emptySet(), emptySet(), emptySet())

private val DWARF_FIGHTER = pregen("dwarf-fighter", "Dwarf Fighter", fighterPregen(1, DWARF).built(), "longsword")

private val RULEBOOK = when (
    val result = Rulebook.of(
        listOf(SRD_FIGHTER, SRD_WIZARD, DWARF_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
        SrdItems.catalogue + mapOf(
            STAFF to warding("Scholar's Staff", Item.AttunedBy(setOf("sorcerer", "wizard"), emptySet(), emptySet())),
            GIRDLE to warding("Stone Girdle", Item.AttunedBy(emptySet(), setOf("dwarf"), emptySet())),
            CROWN to warding("Stone Crown", Item.AttunedBy(emptySet(), emptySet(), setOf(GIRDLE))),
            ORB to warding("Veiled Orb", NOBODY),
        ),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

private val RULES = DndSystem(RULEBOOK)

/** A run as [pregen], carrying [item] at hand. */
private fun carrying(pregen: Pregen, item: ContentId): DndState = aRunAs(pregen, RULES).withFound(listOf(item))

/** Whether [pregen], carrying [item] at hand, is offered to attune to it at rest. */
private fun offered(pregen: Pregen, item: ContentId): Boolean =
    carrying(pregen, item).player.changes(RULEBOOK, found = null).any { it is GearChoice.Change.Attune && it.item == item }

/** What being attuned to [item] adds to the Armor Class of [pregen] carrying it, with [alsoAttuned] before it. */
private fun raised(pregen: Pregen, item: ContentId, vararg alsoAttuned: ContentId): Int {
    val run = carrying(pregen, item)
    val attuned = run.withPlayer { it.copy(attuned = alsoAttuned.toList() + item) }
    return attuned.player.armorClass(RULEBOOK) - run.player.armorClass(RULEBOOK)
}

// Attunement prerequisites (SRD 5.2.1, Magic Item Rules): a creature must meet what an item asks of those who attune
// to it, a member of the class it names, to attune and so to have its benefits. A requirement the rules can't check
// is met by no one.
class AttunedByTest {
    @Test
    fun `a wizard is offered to attune to a staff a wizard may attune to, a fighter is not`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(SRD_WIZARD, SRD_FIGHTER).map { offered(it, STAFF) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the staff raises the armor class of an attuned wizard by 2, and of a fighter attuned to it by nothing`() {
        // Given
        val expected = listOf(2, 0)

        // When
        val actual = listOf(SRD_WIZARD, SRD_FIGHTER).map { raised(it, STAFF) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dwarf may attune to an item for dwarves and has its benefit, a human may not`() {
        // Given
        val expected = listOf(true to 2, false to 0)

        // When
        val actual = listOf(DWARF_FIGHTER, SRD_FIGHTER).map { offered(it, GIRDLE) to raised(it, GIRDLE) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one attuned to the item another names, or to a version of it, has the other's benefit`() {
        // Given
        val version = madeUp("stone-girdle--1")
        val expected = listOf(2, 2, 0)

        // When
        val actual = listOf(raised(SRD_FIGHTER, CROWN, GIRDLE), raised(SRD_FIGHTER, CROWN, version), raised(SRD_FIGHTER, CROWN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one attuned to an item whose id merely starts with the named one has no benefit`() {
        // Given
        val lookalike = madeUp("stone-girdle-x")
        val expected = 0

        // When
        val actual = raised(SRD_FIGHTER, CROWN, lookalike)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item whose requirement the rules can't check is offered to no one and benefits no one`() {
        // Given
        val expected = listOf(false to 0, false to 0)

        // When
        val actual = listOf(SRD_WIZARD, DWARF_FIGHTER).map { offered(it, ORB) to raised(it, ORB) }

        // Then
        assertEquals(expected, actual)
    }
}
