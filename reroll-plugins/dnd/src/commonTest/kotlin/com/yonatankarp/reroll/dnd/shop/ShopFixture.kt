package com.yonatankarp.reroll.dnd.shop

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId

fun item(name: String) = requireNotNull(ContentId.parse("srd52:item/$name"))

val TAM = Merchant.of("Tam the Peddler")

val LONGSWORD = Item("Longsword", Coins.of(1500), null)
val DAGGER = Item("Dagger", Coins.of(200), null)
val RING_OF_PROTECTION = Item("Ring of Protection", null, null)

/** Tam's shop selling one [stock] entry, at [discount] percent off. */
fun tamSelling(stock: Shop.Stock, discount: Int = 0) = Shop(TAM, listOf(stock), discount)
