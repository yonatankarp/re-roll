package com.yonatankarp.reroll.kernel.system

/** What a decision turns into once answered. */
fun interface Resume {
    /** Only a [Decision] calls this, with an answer it accepts. */
    fun answered(answer: Option.Id): Frame
}
