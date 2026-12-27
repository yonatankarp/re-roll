package com.yonatankarp.reroll.application.port.input.store

/** A kind of content a store's package brings. */
enum class PackageKind {
    Adventure,
    Rules,
    World,

    /** Pictures, maps and sounds. */
    Art,

    /** A book's text to read. */
    Library,
}
