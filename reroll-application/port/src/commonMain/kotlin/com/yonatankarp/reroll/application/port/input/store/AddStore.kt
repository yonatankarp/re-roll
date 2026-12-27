package com.yonatankarp.reroll.application.port.input.store

/**
 * Adds the store [repo] names, as `owner/name` or a link to it on GitHub, keeping [token] for it where one is written;
 * adding a store already there only keeps its new token.
 */
interface AddStore {
    operator fun invoke(repo: String, token: String): StoreAdded
}
