package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept

/**
 * Where the stores' tokens are kept: the system's keychain, or where it has none the game can use, only until the game
 * closes. A desktop's is its keychain; a phone's, when it is ported, its own (Android's Keystore, iOS's Keychain).
 */
interface StoreTokens {
    /** Keeps [token] for [repo] in place of any kept, telling how it is kept; never [TokenKept.None]. */
    fun keep(repo: StoreRepo, token: String): TokenKept

    /** Forgets the token kept for [repo], if any. */
    fun forget(repo: StoreRepo)

    /** How the token for [repo] is kept, or [TokenKept.None] where none is. */
    fun kept(repo: StoreRepo): TokenKept

    /** The token kept for [repo], or null. */
    fun token(repo: StoreRepo): String?
}
