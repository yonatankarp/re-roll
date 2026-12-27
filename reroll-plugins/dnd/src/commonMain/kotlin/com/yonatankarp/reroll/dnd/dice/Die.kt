package com.yonatankarp.reroll.dnd.dice

/** A die the rules roll. There is no other: a d7 cannot be named. */
enum class Die(val sides: Int) {
    D4(4),
    D6(6),
    D8(8),
    D10(10),
    D12(12),
    D20(20),
    D100(100),
}
