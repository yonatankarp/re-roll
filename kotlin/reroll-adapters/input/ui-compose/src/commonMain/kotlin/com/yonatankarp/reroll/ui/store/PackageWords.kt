package com.yonatankarp.reroll.ui.store

import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.TokenKept

/** What a package brings and its size, as its row says under its title: "Adventure, Art · 14 MB". */
internal fun OfferedPackage.words(): String = (listOf(kinds.joinToString(", ") { it.word }).filter(String::isNotEmpty) + megabytes(size)).joinToString(" · ")

/** What a store's row says under its name: how many packages it offers and its token kept, or that it couldn't be read. */
internal fun ListedStore.summary(): String = when (val offer = offer) {
    is StoreOffer.Read -> listOfNotNull(packages(offer.packages.size), token.short).joinToString(" · ")
    is StoreOffer.Unread -> UNREAD
}

/** The words for a store that couldn't be read, on its row. */
internal const val UNREAD = "Couldn't be read"

private fun packages(count: Int): String = when (count) {
    0 -> "No packages yet"
    1 -> "1 package"
    else -> "$count packages"
}

private val TokenKept.short: String?
    get() = when (this) {
        TokenKept.None -> null
        TokenKept.InKeychain -> "Token kept"
        TokenKept.UntilClosed -> "Token kept until the game closes"
    }

private val PackageKind.word: String
    get() = when (this) {
        PackageKind.Adventure -> "Adventure"
        PackageKind.Rules -> "Rules"
        PackageKind.World -> "World"
        PackageKind.Art -> "Art"
        PackageKind.Library -> "Library"
    }

// A size in megabytes of 1024 squared bytes, rounded: to a tenth below ten, whole from there.
private fun megabytes(size: Long): String {
    val tenths = (size * TENTHS + MEGABYTE / 2) / MEGABYTE
    return if (tenths < SMALL) "${tenths / TENTHS}.${tenths % TENTHS} MB" else "${(tenths + TENTHS / 2) / TENTHS} MB"
}

private const val MEGABYTE = 1024L * 1024L
private const val TENTHS = 10L
private const val SMALL = 100L
