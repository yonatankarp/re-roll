package com.yonatankarp.reroll.ui.moment

import com.yonatankarp.reroll.application.port.input.shown.Shop

/** A tab of a merchant's stall, by its [label], also the word on each of its wares' buttons, saying so when it has nothing ([none]). */
enum class ShopTab(val label: String, val none: String) {
    /** What the merchant sells. */
    Buy("Buy", "Nothing left to buy."),

    /** What the merchant would buy of the party's. */
    Sell("Sell", "Nothing they'll buy."),
    ;

    /** The wares of [shop] under this tab. */
    fun waresOf(shop: Shop): List<Shop.Ware> = when (this) {
        Buy -> shop.buy
        Sell -> shop.sell
    }

    /** The other tab, which the arrow keys move to. */
    val other: ShopTab
        get() = when (this) {
            Buy -> Sell
            Sell -> Buy
        }
}
