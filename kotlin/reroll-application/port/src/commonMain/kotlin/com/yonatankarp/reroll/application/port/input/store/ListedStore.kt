package com.yonatankarp.reroll.application.port.input.store

/** A store the player added: its [repo], how its [token] is kept, and what it [offer]s, or why it could not be read. */
data class ListedStore(val repo: StoreRepo, val token: TokenKept, val offer: StoreOffer)
