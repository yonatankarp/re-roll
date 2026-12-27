package com.yonatankarp.reroll.application.port.input.store

/** Whether a package a store offers is in the game: what its row offers the player. */
enum class PackageStatus {
    /** Not in the game: it can be installed. */
    Install,

    /** Installed from this store, which has packed a newer zip of it since. */
    Update,

    /** In the game, installed from this store as it is now, or its plugins all brought some other way. */
    Installed,
}
