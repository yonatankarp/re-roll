package com.yonatankarp.reroll.application.port.input.store

/** Forgets the token kept for the store [repo], which stays among the player's. */
interface ForgetToken {
    operator fun invoke(repo: StoreRepo)
}
