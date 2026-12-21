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
    val offered: List<Offering<Trade>>
        get() = listOf(Offering(Trade.Leave, LEAVE)) + buys.map { Offering(Trade.Buy(it), buying(it)) } +
            sells.map { Offering(Trade.Sell(it), selling(it)) }

    val options: List<Option> get() = offered.map { it.option }

    override fun answered(answer: Option.Id): DndFrame {
        val trade = offered.find { it.option.id == answer }?.what ?: throw Refusal("Not on offer: $answer")
        return when (trade) {
            Trade.Leave -> DndFrame.LeaveShop
            is Trade.Buy -> DndFrame.Buy(trade.offer.item, step)
            is Trade.Sell -> DndFrame.Sell(trade.offer.item, step)
        }
    }

    override fun equals(other: Any?): Boolean =
        other is ShopChoice && other.step == step && other.buys == buys && other.sells == sells

    override fun hashCode(): Int = listOf(step, buys, sells).hashCode()

    override fun toString(): String = "ShopChoice(step=$step, buys=$buys, sells=$sells)"

    private fun buying(offer: Offer) = Option(Option.Id("buy:${offer.item}"), "Buy ${offer.name} (${offer.price})")

    private fun selling(offer: Offer) = Option(Option.Id("sell:${offer.item}"), "Sell ${offer.name} (${offer.price})")

    /** What an option at the shop does: leave, buy what [Buy.offer] is, or sell what [Sell.offer] is. */
    sealed interface Trade {
        data object Leave : Trade

        data class Buy(val offer: Offer) : Trade

        data class Sell(val offer: Offer) : Trade
    }

    /** An [item], as its [name] is shown, for its [price]. */
    data class Offer(val item: ContentId, val name: String, val price: Coins)

    internal companion object {
        val LEAVE = Option(Option.Id("leave"), "Leave")
    }
}
