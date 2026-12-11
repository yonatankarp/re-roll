package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/** What the player does at the shop of [step]: buy one of [buys], sell one of [sells], or leave. */
class ShopChoice(val step: DndFrame.ShopStep, buys: List<Offer>, sells: List<Offer>) : DndResume {
    val buys: List<Offer> = buys.toList()
    val sells: List<Offer> = sells.toList()

    /**
     * Leaving first, so a player that always takes the first option never trades for ever, then each purchase and each
     * sale, in the order given.
     */
    val options: List<Option> get() = listOf(LEAVE) + buys.map(::buying) + sells.map(::selling)

    override fun answered(answer: Option.Id): DndFrame {
        if (answer == LEAVE.id) return DndFrame.LeaveShop
        buys.find { buying(it).id == answer }?.let { return DndFrame.Buy(it.item, step) }
        val sale = sells.find { selling(it).id == answer } ?: throw Refusal("Not on offer: $answer")
        return DndFrame.Sell(sale.item, step)
    }

    override fun equals(other: Any?): Boolean =
        other is ShopChoice && other.step == step && other.buys == buys && other.sells == sells

    override fun hashCode(): Int = listOf(step, buys, sells).hashCode()

    override fun toString(): String = "ShopChoice(step=$step, buys=$buys, sells=$sells)"

    private fun buying(offer: Offer) = Option(Option.Id("buy:${offer.item}"), "Buy ${offer.name} (${offer.price})")

    private fun selling(offer: Offer) = Option(Option.Id("sell:${offer.item}"), "Sell ${offer.name} (${offer.price})")

    /** An [item], as its [name] is shown, for its [price]. */
    data class Offer(val item: ContentId, val name: String, val price: Coins)

    internal companion object {
        val LEAVE = Option(Option.Id("leave"), "Leave")
    }
}
