package com.yonatankarp.reroll.application.port.input.store

/** The stores the player added, in the order added, each with its token kept or not and what it offers. */
interface ListStores {
    operator fun invoke(): List<ListedStore>
}
