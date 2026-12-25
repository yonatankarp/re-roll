package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Trading at a shop: the player is shown the wares again after every purchase and sale, until leaving.

/** The wares of the shop at [step] as the player is shown them, with the party's gold, and the choice of what to do. */
internal fun shopStep(step: DndFrame.ShopStep, state: DndState, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val choice = offers(step, state, rulebook)
    return Decision(
        "dnd5.5e:shop:${step.step}",
        ActorId.PLAYER,
        "${step.shop.merchant} shows you the wares. You have ${state.gold}.",
        choice.options,
        choice,
    )
}

/** The player buys [buy]'s item, when it is still on offer: bought gear goes in the pack, as found gear does. */
internal fun bought(
    buy: DndFrame.Buy,
    state: DndState,
    rulebook: Rulebook,
): SystemResult<DndEvent, DndFrame, DndResume> {
    val offer = checkNotNull(offers(buy.step, state, rulebook).buys.find { it.item == buy.item }) {
        "${buy.item} isn't on offer"
    }
    val merchant = buy.step.shop.merchant
    val traded =
        DndEvent.Traded(ActorId.PLAYER, merchant, buy.item, offer.price, bought = true, stowed = rulebook.isGear(buy.item))
    return SystemResult(events = listOf(Occurrence.Own(traded)), next = listOf(Next.Run(buy.step.again())))
}

/** The player sells [sell]'s item, when it is still on offer: the light it holds burning goes out with the last item that sheds it. */
internal fun sold(
    sell: DndFrame.Sell,
    state: DndState,
    rulebook: Rulebook,
): SystemResult<DndEvent, DndFrame, DndResume> {
    val offer = checkNotNull(offers(sell.step, state, rulebook).sells.find { it.item == sell.item }) {
        "${sell.item} isn't on offer"
    }
    val merchant = sell.step.shop.merchant
    val traded = DndEvent.Traded(ActorId.PLAYER, merchant, sell.item, offer.price, bought = false, stowed = false)
    val out = state.actors[ActorId.PLAYER]?.lightGoneWith(sell.item, rulebook)
    return SystemResult(events = listOfNotNull(traded, out).map { Occurrence.Own(it) }, next = listOf(Next.Run(sell.step.again())))
}

/**
 * What the player can do at the shop of [step]: buy what the merchant still has and the party's gold pays for, in the
 * order stocked, and sell, once each, what it carries that fetches anything, in the order it came by it. Limited stock
 * counts what the merchant has sold the party on any visit.
 */
private fun offers(step: DndFrame.ShopStep, state: DndState, rulebook: Rulebook): ShopChoice {
    val shop = step.shop
    val sold = state.shopBought[shop.merchant].orEmpty()
    val buys = shop.stock.mapNotNull { stock ->
        val item = rulebook.itemNamed(stock.item)
        val price = checkNotNull(shop.priceOf(stock, item)) {
            "${stock.item} has no cost; give it a price in the stock"
        }
        val left = stock.quantity?.let { quantity -> quantity - sold.count { it == stock.item } }
        ShopChoice.Offer(stock.item, item.name, price).takeIf { (left == null || left > 0) && price <= state.gold }
    }
    val carried = state.actors[ActorId.PLAYER]?.inventory?.items.orEmpty().distinct()
    val sells = carried.mapNotNull { id ->
        val item = rulebook.itemNamed(id)
        item.resale?.let { ShopChoice.Offer(id, item.name, it) }
    }
    return ShopChoice(step, buys, sells)
}

private fun DndFrame.ShopStep.again() = DndFrame.ShopStep(step + 1, shop)
