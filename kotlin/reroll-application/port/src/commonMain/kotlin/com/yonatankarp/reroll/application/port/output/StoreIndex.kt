package com.yonatankarp.reroll.application.port.output

/** What a store's store.json lists, or why it could not be read. */
sealed interface StoreIndex {
    /** The [packages] the store lists, in its own order. */
    data class Read(val packages: List<IndexedPackage>) : StoreIndex

    /**
     * The store could not be read, for what [said] tells whoever can fix it; [tokenRefused] where GitHub refused its
     * token, so a new one is wanted.
     */
    data class Unread(val said: String, val tokenRefused: Boolean) : StoreIndex
}
