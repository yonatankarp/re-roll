package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.store.StoreRepo

/** Where the stores the player added are kept between games. */
interface StoreList {
    /** The stores kept, in the order added; none where nothing is kept or it cannot be read. */
    fun repos(): List<StoreRepo>

    /** Keeps [repos] in place of the stores kept. */
    fun keep(repos: List<StoreRepo>)
}
