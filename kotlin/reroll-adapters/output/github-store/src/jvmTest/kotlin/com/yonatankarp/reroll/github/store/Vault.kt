package com.yonatankarp.reroll.github.store

/**
 * A keychain held in memory, starting with [kept]. While it is [locked], every call throws, as a system with none; while
 * it is [unlinked], every call fails as a keychain whose native library cannot be loaded.
 */
internal class Vault(var locked: Boolean = false, vararg kept: Pair<String, String>, var unlinked: Boolean = false) : Keychain {
    var kept: Map<String, String> = kept.toMap()
        private set

    override fun read(name: String): String? = opened { kept[name] }

    override fun write(name: String, token: String) = opened { kept = kept + (name to token) }

    override fun delete(name: String) = opened {
        if (name !in kept) throw IllegalStateException("nothing kept under $name")
        kept = kept - name
    }

    private fun <T> opened(call: () -> T): T = when {
        unlinked -> throw UnsatisfiedLinkError("no native keychain library")
        locked -> throw IllegalStateException("no keychain")
        else -> call()
    }
}
