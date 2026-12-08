package com.yonatankarp.reroll.dnd.damage

/** Half of [amount], rounded down. */
fun halved(amount: Int): Int = amount.floorDiv(2)
