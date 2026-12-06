package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.frame.Frame

/** What a decision turns into once answered. */
fun interface Resume {
    /** Only a [Decision] calls this, with an answer it accepts. */
    fun answered(answer: Option.Id): Frame
}
