package com.yonatankarp.reroll.application.port.input.store

/** How a store's token, which lets the game read a private store, is kept. */
enum class TokenKept {
    /** The store has no token. */
    None,

    /** In the system's keychain, until the player forgets it. */
    InKeychain,

    /** Only until the game closes, the system having no keychain the game can use. */
    UntilClosed,
}
