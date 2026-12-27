package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.application.port.output.StoreTokens
import java.util.concurrent.ConcurrentHashMap

/**
 * The stores' tokens, kept in [keychain]; where it fails to keep one (the system has no keychain the game can use, or
 * it refuses), held in memory until the game closes instead. A token held so is the one read, until it is kept in the
 * keychain or forgotten. Forgetting one forgets it in both; one the keychain cannot forget, and still holds, is thrown.
 * A keychain whose native library cannot be loaded (a `LinkageError`) is taken as none.
 */
class KeptTokens(private val keychain: Keychain) : StoreTokens {
    private val held = ConcurrentHashMap<StoreRepo, String>()

    override fun keep(repo: StoreRepo, token: String): TokenKept {
        val inKeychain = try {
            keychain.write(repo.value, token)
            true
        } catch (_: Exception) {
            false
        } catch (_: LinkageError) {
            false
        }
        return if (inKeychain) {
            held.remove(repo)
            TokenKept.InKeychain
        } else {
            held[repo] = token
            TokenKept.UntilClosed
        }
    }

    override fun forget(repo: StoreRepo) {
        held.remove(repo)
        try {
            keychain.delete(repo.value)
        } catch (failed: Exception) {
            // A keychain with nothing kept under the name, or none at all, has nothing to forget.
            if (fromKeychain(repo) != null) throw failed
        } catch (_: LinkageError) {
            // A keychain that cannot be loaded holds nothing to forget.
        }
    }

    override fun kept(repo: StoreRepo): TokenKept = when {
        held.containsKey(repo) -> TokenKept.UntilClosed
        fromKeychain(repo) != null -> TokenKept.InKeychain
        else -> TokenKept.None
    }

    override fun token(repo: StoreRepo): String? = held[repo] ?: fromKeychain(repo)

    private fun fromKeychain(repo: StoreRepo): String? = try {
        keychain.read(repo.value)
    } catch (_: Exception) {
        null
    } catch (_: LinkageError) {
        null
    }
}
