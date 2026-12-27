package com.yonatankarp.reroll.application.port.input.store

/** Takes the store [repo] from the player's and forgets its token; what was installed from it stays. */
interface RemoveStore {
    operator fun invoke(repo: StoreRepo)
}
