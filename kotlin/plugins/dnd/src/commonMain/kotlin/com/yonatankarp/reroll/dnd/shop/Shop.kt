package com.yonatankarp.reroll.dnd.shop

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A [merchant]'s wares: the [stock], in the order shown, at least one, and the [discount], a percent off every price
 * asked, 0 to 100, as from a friendly attitude the adventure checks.
 */
class Shop(val merchant: Merchant, stock: List<Stock>, val discount: Int = 0) {
    val stock: List<Stock> = stock.toList()

    init {
        require(this.stock.isNotEmpty()) { "$merchant has something to sell" }
        require(discount in 0..WHOLE) { "A discount is 0 to $WHOLE percent, not $discount" }
    }

    /**
     * What the merchant asks for [stock], which is [item]: its stock price, else the item's own cost, less the
     * discount, rounded to the nearest copper, a half up; null when neither gives a price.
     */
    fun priceOf(stock: Stock, item: Item): Coins? {
        val asked = stock.price ?: item.cost ?: return null
        return Coins.of(((asked.copper.toLong() * (WHOLE - discount) + WHOLE / 2) / WHOLE).toInt())
    }

    override fun equals(other: Any?): Boolean =
        other is Shop && other.merchant == merchant && other.stock == stock && other.discount == discount

    override fun hashCode(): Int = listOf(merchant, stock, discount).hashCode()

    override fun toString(): String = "Shop(merchant=$merchant, stock=$stock, discount=$discount)"

    /**
     * One [item] on sale: at its own cost unless a [price] is given, and with [quantity] the number the merchant has,
     * at least one; without, the merchant never runs out.
     */
    data class Stock(val item: ContentId, val price: Coins? = null, val quantity: Int? = null) {
        init {
            require(quantity == null || quantity >= 1) { "A merchant stocks at least 1 of $item, not $quantity" }
        }
    }

    private companion object {
        const val WHOLE = 100
    }
}
