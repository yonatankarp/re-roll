package com.yonatankarp.reroll.ui.store

import com.yonatankarp.reroll.application.port.input.store.StoreRepo

/** What the Store shows beside its list on a desktop, or in its place on a phone. */
sealed interface StorePage {
    /** The store [repo]: what it offers, or why it could not be read, its token and the way to remove it. */
    data class Opened(val repo: StoreRepo) : StorePage

    /** The form a store is added with. */
    data object Adding : StorePage
}
