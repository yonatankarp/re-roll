package com.yonatankarp.reroll.application.port.input.store

/** What a store offers, as its list of packages says, or why that could not be read. */
sealed interface StoreOffer {
    /** The [packages] the store offers, in its own order. */
    data class Read(val packages: List<OfferedPackage>) : StoreOffer

    /**
     * The store could not be read, for what [said] tells whoever can fix it; [tokenRefused] where GitHub refused its
     * token, so a new one is wanted.
     */
    data class Unread(val said: String, val tokenRefused: Boolean) : StoreOffer
}
