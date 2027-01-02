package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.kernel.content.ContentId

// Charged items made up: a humming wand of seven charges casting Magic Missile, regaining 1d6 + 1 at dawn, its last
// charge destroying it on a d20's 1, as a Wand of Magic Missiles; and a quiet wand the same but for its last charge,
// which does nothing.

/** The humming wand, whose last charge may destroy it. */
val A_HUMMING_WAND: ContentId = requireNotNull(ContentId.parse("a:item/humming-wand"))

/** The quiet wand, whose last charge does nothing. */
val A_QUIET_WAND: ContentId = requireNotNull(ContentId.parse("a:item/quiet-wand"))

/** What either wand regains at dawn: 1d6 + 1. */
private val ONE_D6_PLUS_ONE = Amount(Amount.Rolled(DiceExpression.of("1d6"), null), Formula(1, emptyList(), null))

private fun aWand(name: String, lastCharge: Item.Charges.LastCharge) =
    Item(name, null, null, spell = MAGIC_MISSILE, charges = Item.Charges(7, ONE_D6_PLUS_ONE, lastCharge))

/** The two wands, by their ids. */
val THE_WANDS: Map<ContentId, Item> = mapOf(
    A_HUMMING_WAND to aWand("Humming Wand", Item.Charges.LastCharge.Destroys),
    A_QUIET_WAND to aWand("Quiet Wand", Item.Charges.LastCharge.Nothing),
)

/** The book of [SCROLL_RULEBOOK] with the two wands. */
val WAND_RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
        SrdItems.catalogue + THE_WANDS,
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

/** The rules of [WAND_RULEBOOK]. */
val WAND_RULES = DndSystem(WAND_RULEBOOK)
