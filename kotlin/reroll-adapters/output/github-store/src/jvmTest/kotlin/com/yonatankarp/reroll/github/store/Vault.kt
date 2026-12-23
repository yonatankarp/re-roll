package com.yonatankarp.reroll.github.store

/** A keychain held in memory, starting with [kept]; where it is [locked], every call throws, as a system with none. */
internal class Vault(private val locked: Boolean = false, vararg kept: Pair<String, String>) : Keychain {
    var kept: Map<String, String> = kept.toMap()
        private set

    override fun read(name: String): String? = opened { kept[name] }

    override fun write(name: String, token: String) = opened { kept = kept + (name to token) }

    override fun delete(name: String) = opened {
        if (name !in kept) throw IllegalStateException("nothing kept under $name")
        kept = kept - name
    }

    private fun <T> opened(call: () -> T): T = if (locked) throw IllegalStateException("no keychain") else call()
}
