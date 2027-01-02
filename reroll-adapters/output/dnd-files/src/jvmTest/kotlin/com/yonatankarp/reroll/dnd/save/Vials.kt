package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.kernel.content.ContentId

/** A stinging vial made up: thrown at a creature within 20 feet, a Dexterity save of 13 or 2d6 Acid damage. */
val A_STINGING_VIAL: ContentId = requireNotNull(ContentId.parse("a:item/stinging-vial"))

/** The stinging vial, by its id. */
val THE_STINGING_VIAL: Pair<ContentId, Item> = A_STINGING_VIAL to Item(
    "Stinging Vial", null, null,
    thrown = Item.Thrown(
        Ability.Dexterity, Formula(13, emptyList(), null), Damage(Amount(Amount.Rolled(DiceExpression.of("2d6"), null), null), DamageType.Acid), 20,
        emptySet(),
    ),
)
