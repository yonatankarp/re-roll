package com.yonatankarp.reroll.github.store

/** A keychain the stores' tokens may be kept in, one for each store's name; each of its calls may throw. */
interface Keychain {
    /** The token kept under [name], or null where none is. */
    fun read(name: String): String?

    /** Keeps [token] under [name], in place of any kept. */
    fun write(name: String, token: String)

    /** Forgets the token kept under [name]. */
    fun delete(name: String)
}
