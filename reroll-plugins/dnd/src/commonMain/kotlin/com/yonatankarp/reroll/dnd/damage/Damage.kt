package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.formula.Amount

/**
 * Damage an attack deals: how much, rolled when it hits, and of what type; or, where a stat block prints [types], of
 * whichever of them its creature picks on each use, [type] being one of them as written beside them.
 */
class Damage(val amount: Amount, val type: DamageType, val types: List<DamageType> = emptyList()) {
    /** The same kind of damage, [amount] of it. */
    fun dealing(amount: Amount): Damage = Damage(amount, type, types)
}
