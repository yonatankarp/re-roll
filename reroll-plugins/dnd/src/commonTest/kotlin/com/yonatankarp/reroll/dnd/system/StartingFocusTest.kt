package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A new character of a casting class sets out with a Spellcasting Focus of the kind its class casts with: the first such
// item the content lists. The content here lists a rope, an orb (an Arcane Focus) left out of its lists, then two Holy
// Symbols, the painted one first, beside the SRD's priced weapons, armour and tools. A kind's own entry, as a class
// names it, goes before the forms its table lists, priced or not, as a bard's Musical Instrument has no price of its own.

private val ROPE = requireNotNull(ContentId.parse("test:item/rope"))
private val ORB = requireNotNull(ContentId.parse("test:item/orb"))
private val PAINTED = requireNotNull(ContentId.parse("test:item/painted-symbol"))
private val SILVER = requireNotNull(ContentId.parse("test:item/silver-symbol"))

private val ITEMS = SRD_PRICES + mapOf(
    ROPE to Item("Rope", Coins.of(100), null),
    ORB to Item("Orb", Coins.of(2_000), null, focus = Item.Focus.Arcane),
    PAINTED to Item("Painted symbol", Coins.of(500), null, focus = Item.Focus.Holy),
    SILVER to Item("Silver symbol", Coins.of(2_500), null, focus = Item.Focus.Holy),
)

/** A cleric's rulebook with [items], the orb left out of its lists. */
private fun aRulebookWith(items: Map<ContentId, Item>): Rulebook = when (
    val result = Rulebook.of(listOf(SRD_CLERIC), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, items = items, unlisted = setOf(ORB))
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

private val RULEBOOK: Rulebook = aRulebookWith(ITEMS)

private val PRICELESS = requireNotNull(ContentId.parse("test:item/priceless-symbol"))

private val AMULET = requireNotNull(ContentId.parse("test:item/amulet"))
private val HOLY_SYMBOL = requireNotNull(ContentId.parse("test:item/holy-symbol"))

class StartingFocusTest {
    @Test
    fun `a cleric starts with the holy symbol the class names, not the amulet its table lists first`() {
        // Given
        val items = mapOf(
            AMULET to Item("Amulet (worn or held)", Coins.of(500), null, category = Item.Category.Focus, focus = Item.Focus.Holy),
            HOLY_SYMBOL to Item("Holy Symbol", Coins.of(500), null, category = Item.Category.Adventuring, focus = Item.Focus.Holy),
        )
        val rulebook = Rulebook.of(listOf(SRD_CLERIC), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, items = items)
            .let { (it as Rulebook.Result.Built).rulebook }
        val expected = HOLY_SYMBOL

        // When
        val actual = rulebook.startingFocus(CLERIC)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric starts with the first holy symbol the content lists`() {
        // Given
        val expected = PAINTED

        // When
        val actual = RULEBOOK.startingFocus(CLERIC)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter casts no spells and starts with no focus`() {
        // Given
        val expected: ContentId? = null

        // When
        val actual = RULEBOOK.startingFocus(FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard starts with no focus where the content lists no arcane focus`() {
        // Given
        val expected: ContentId? = null

        // When
        val actual = RULEBOOK.startingFocus(WIZARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a strong acolyte cleric sets out with its gear, its holy symbol, then its calligrapher's supplies`() {
        // Given
        val strong = abilityScores(17, 14, 15, 8, 12, 10)
        val gear = listOf("mace", "shortbow", "scale-mail", "shield").map(::srdItem)
        val expected = gear + PAINTED + srdItem("calligrapher-s-supplies")

        // When
        val actual = RULEBOOK.startingKit(CLERIC, ACOLYTE, strong)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric starts with the holy symbol the content lists first though it has no price`() {
        // Given
        val items = mapOf(PRICELESS to Item("Priceless symbol", null, null, focus = Item.Focus.Holy)) + ITEMS
        val rulebook = aRulebookWith(items)
        val expected = PRICELESS

        // When
        val actual = rulebook.startingFocus(CLERIC)

        // Then
        assertEquals(expected, actual)
    }
}
