package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.treasure.Coins

/** Coins as they are counted out: "12 gp, 5 sp", or "0 gp" for none. */
internal fun coins(coins: Coins): String {
    val copper = coins.copper
    val shown = listOf(copper / 100 to "gp", copper / 10 % 10 to "sp", copper % 10 to "cp").filter { it.first > 0 }
    return if (shown.isEmpty()) "0 gp" else shown.joinToString(", ") { (count, coin) -> "$count $coin" }
}
