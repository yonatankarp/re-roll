package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.kernel.content.ContentId

/** A humming wand made up: seven charges casting Magic Missile, regaining 1d6 + 1 at dawn, its last destroying it. */
val A_HUMMING_WAND: ContentId = requireNotNull(ContentId.parse("a:item/humming-wand"))

/** The humming wand, by its id. */
val THE_HUMMING_WAND: Pair<ContentId, Item> = A_HUMMING_WAND to Item(
    "Humming Wand", null, null, spell = MAGIC_MISSILE,
    charges = Item.Charges(7, Amount(Amount.Rolled(DiceExpression.of("1d6"), null), Formula(1, emptyList(), null)), Item.Charges.LastCharge.Destroys),
)
