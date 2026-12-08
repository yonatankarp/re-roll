package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.formula.Amount

/** Damage an attack deals: how much, rolled when it hits, and of what type. */
class Damage(val amount: Amount, val type: DamageType)
