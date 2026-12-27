package com.yonatankarp.reroll.github.store

import com.github.javakeyring.Keyring
import com.github.javakeyring.PasswordAccessException

/**
 * The system's own keychain, through java-keyring: macOS's Keychain, Windows' Credential Manager, and the Secret
 * Service (GNOME Keyring, KWallet) on Linux, each token under the game's [SERVICE] and the store's name. Reached the
 * first time it is asked, so a system with none fails only then.
 */
class SystemKeychain : Keychain {
    private val keyring: Keyring by lazy { Keyring.create() }

    override fun read(name: String): String? = try {
        keyring.getPassword(SERVICE, name)
    } catch (_: PasswordAccessException) {
        null
    }

    override fun write(name: String, token: String) {
        keyring.setPassword(SERVICE, name, token)
    }

    override fun delete(name: String) {
        keyring.deletePassword(SERVICE, name)
    }
}

/** The name the game's tokens are kept under in the keychain, the same on every system. */
private const val SERVICE = "app.re-roll.desktop.store"
