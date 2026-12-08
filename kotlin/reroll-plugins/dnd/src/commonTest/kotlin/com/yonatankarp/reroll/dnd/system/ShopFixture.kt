package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option

// Goblin-ambush's peddler (plugins/adventures/goblin-ambush/scenes.yaml), at the price Tam asks a stranger and at a
// friend's price.

val TAM = Merchant.of("Tam the Peddler")

/**
 * What Tam sells: three Potions of Healing, then as many as wanted of a dagger, a shortsword, a shortbow, leather armour
 * and a shield.
 */
val TAMS_STOCK = listOf(
    Shop.Stock(SrdItems.potionOfHealing, quantity = 3),
    Shop.Stock(SrdItems.dagger),
    Shop.Stock(SrdItems.shortsword),
    Shop.Stock(SrdItems.shortbow),
    Shop.Stock(SrdItems.leatherArmor),
    Shop.Stock(SrdItems.shield),
)

val TAMS_SHOP = Shop(TAM, TAMS_STOCK)

/** Tam's shop once the party has won Tam over: 20 percent off. */
val TAMS_FRIENDLY_SHOP = Shop(TAM, TAMS_STOCK, discount = 20)

/** The wares of [shop] as the player is shown them, after [step] trades. */
fun DndState.shownWares(shop: Shop = TAMS_SHOP, step: Int = 0): Decision<DndFrame, DndResume> =
    running(DndFrame.ShopStep(step, shop)).decisionAsked()

fun buy(item: ContentId, name: String, price: String) = Option(Option.Id("buy:$item"), "Buy $name ($price)")

fun sell(item: ContentId, name: String, price: String) = Option(Option.Id("sell:$item"), "Sell $name ($price)")

val LEAVE = Option(Option.Id("leave"), "Leave")

/** What the fighter's starting gear fetches, in the order it carries it. */
val THE_FIGHTERS_SALES = listOf(
    sell(SrdItems.longsword, "Longsword", "7 gp, 5 sp"),
    sell(SrdItems.shortbow, "Shortbow", "12 gp, 5 sp"),
    sell(SrdItems.chainMail, "Chain Mail", "37 gp, 5 sp"),
    sell(SrdItems.shield, "Shield", "5 gp"),
)
