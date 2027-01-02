package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// Magic armour and a magic shield that need attunement give their bonus to Armor Class only to a wearer attuned to them,
// and are attuned to at rest as a magic item is. The fighter in its plain chain mail and shield is the oracle.
private val HUMMING_MAIL = checkNotNull(ContentId.parse("a:item/humming-mail"))
private val HUMMING_SHIELD = checkNotNull(ContentId.parse("a:item/humming-shield"))
private val HUMMING_BLADE = checkNotNull(ContentId.parse("a:item/humming-blade"))
private val PLAIN_BLADE = SrdEquipment.longsword

private val RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_FIGHTER),
        SRD_ARMOUR + (HUMMING_MAIL to Armor(Armor.Type.Heavy, 17, Armor.Dexterity.Ignored, true, Ability.Score.of(13), plus = 1)),
        SRD_WEAPONS + (
            HUMMING_BLADE to Weapon(PLAIN_BLADE.category, PLAIN_BLADE.baseDamage, PLAIN_BLADE.properties, null, PLAIN_BLADE.mastery, true, Weapon.Plus(1, 1))
            ),
        SRD_SHIELDS + (HUMMING_SHIELD to Shield(4, plus = 2)), SRD_MONSTERS,
        SrdItems.catalogue + mapOf(
            HUMMING_MAIL to Item("Humming Mail", null, null, attunement = true),
            HUMMING_SHIELD to Item("Humming Shield", null, null, attunement = true),
            HUMMING_BLADE to Item("Humming Blade", null, null, attunement = true),
        ),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

// The fighter with the humming mail and shield in place of its chain mail and shield, attuned to [attuned].
private fun theFighterInHummingGear(vararg attuned: ContentId): Actor = aRunInHummingGear(*attuned).player

private fun aRunInHummingGear(vararg attuned: ContentId): DndState = aRunAs(SRD_FIGHTER).withPlayer { fighter ->
    val items = fighter.inventory.items.map {
        when (it) {
            SrdItems.chainMail -> HUMMING_MAIL
            SrdItems.shield -> HUMMING_SHIELD
            SrdItems.longsword -> HUMMING_BLADE
            else -> it
        }
    }
    fighter.copy(inventory = Actor.Inventory(items, fighter.inventory.stowed), attuned = attuned.toList())
}

// The bonus to hit of the fighter's swing with [item].
private fun Actor.swingBonus(item: ContentId): Int = knownActions(RULEBOOK).single { it.id == KnownAction.Id.Wielded(item) }.attack.bonus

private val plain: Int get() = aRunAs(SRD_FIGHTER).player.armorClass(RULEBOOK)

class AttunedArmourTest {
    @Test
    fun `unattuned the humming mail and shield give the armor class of plain chain mail and a plain shield`() {
        // Given
        val expected = plain

        // When
        val actual = theFighterInHummingGear().armorClass(RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attuned to the humming mail alone the fighter gains its one`() {
        // Given
        val expected = plain + 1

        // When
        val actual = theFighterInHummingGear(HUMMING_MAIL).armorClass(RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attuned to the humming shield alone the fighter gains its two`() {
        // Given
        val expected = plain + 2

        // When
        val actual = theFighterInHummingGear(HUMMING_SHIELD).armorClass(RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the humming blade hits at one better than a plain longsword only once attuned to`() {
        // Given
        val plainSwing = aRunAs(SRD_FIGHTER).player.swingBonus(SrdItems.longsword)
        val expected = plainSwing to plainSwing + 1

        // When
        val actual = theFighterInHummingGear().swingBonus(HUMMING_BLADE) to theFighterInHummingGear(HUMMING_BLADE).swingBonus(HUMMING_BLADE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at rest the humming mail is offered to attune to`() {
        // Given
        val expected = true

        // When
        val asked = aRunInHummingGear().running(DndFrame.GearAtRest(0), rules = DndSystem(RULEBOOK)).decisionAsked()
        val actual = asked.options.any { it.id == GearChoice.attuning(HUMMING_MAIL) }

        // Then
        assertEquals(expected, actual)
    }
}
