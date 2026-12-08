package com.yonatankarp.reroll.kernel.decision

/** A resume that says which [round]'s turn order an answer settles; two for the same round are equal. */
internal data class Turn(val round: Int) : Resume<Picked> {
    override fun answered(answer: Option.Id) = Picked(answer)
}
