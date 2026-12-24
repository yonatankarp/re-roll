package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.application.port.output.StoreTokens

/** Tokens held in memory, each kept as [keptAs] says, starting with [held]. */
internal class Keyring(
    private val keptAs: TokenKept = TokenKept.InKeychain,
    vararg held: Pair<StoreRepo, String>,
) : StoreTokens {
    var held: Map<StoreRepo, String> = held.toMap()
        private set

    override fun keep(repo: StoreRepo, token: String): TokenKept {
        held = held + (repo to token)
        return keptAs
    }

    override fun forget(repo: StoreRepo) {
        held = held - repo
    }

    override fun kept(repo: StoreRepo): TokenKept = if (repo in held) keptAs else TokenKept.None

    override fun token(repo: StoreRepo): String? = held[repo]
}
