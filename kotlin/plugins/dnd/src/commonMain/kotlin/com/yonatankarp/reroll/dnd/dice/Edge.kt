package com.yonatankarp.reroll.dnd.dice

/** What a d20 is rolled with: nothing, Advantage or Disadvantage. */
enum class Edge {
    None,
    Advantage,
    Disadvantage,
    ;

    companion object {
        /** Neither stacks, and one of each cancels out, however many apply. */
        fun of(advantage: Boolean, disadvantage: Boolean): Edge =
            if (advantage == disadvantage) None else if (advantage) Advantage else Disadvantage
    }
}
