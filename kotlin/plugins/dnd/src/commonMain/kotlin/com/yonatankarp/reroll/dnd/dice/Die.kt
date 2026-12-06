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
    ;

    /** One size larger, as a Versatile weapon held in both hands rolls: a d12 and the d20 and d100 stay as they are. */
    val larger: Die get() = when (this) {
        D4 -> D6
        D6 -> D8
        D8 -> D10
        D10 -> D12
        D12 -> D12
        D20 -> D20
        D100 -> D100
    }
}
