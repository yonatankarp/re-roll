package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.decision.Option

/**
 * A merchant's stall, drawn in place of the choices of the decision waited on: who keeps it ([merchant]), what the
 * party has to spend ([purse]), what it can [buy] and [sell], and the option that ends the visit ([leave]). Its lists
 * are kept as they are now whatever becomes of those given.
 */
@ConsistentCopyVisibility
data class Shop private constructor(
    val merchant: String,
    val purse: String,
    val buy: List<Ware>,
    val sell: List<Ware>,
    val leave: Option.Id,
) {
    /**
     * One thing at the stall: its [name], a short line of what it does ([summary]), its [price], a word such as how
     * many are left or that the purse is short ([note]), and the [option] that trades it, none while it cannot be.
     */
    data class Ware(val name: String, val summary: String, val price: String, val note: String?, val option: Option.Id?)

    companion object {
        operator fun invoke(merchant: String, purse: String, buy: List<Ware>, sell: List<Ware>, leave: Option.Id): Shop =
            Shop(merchant, purse, buy.toList(), sell.toList(), leave)
    }
}
