package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook

/** A book that opens, titled [title], kept as [id], shipped under [licence] or the player's own where it is null. */
internal fun anOpenedBook(id: String, title: String, licence: String? = null): ShelvedBook.Opened =
    ShelvedBook.Opened(LibraryBook(id, title, licence, listOf(LibraryBook.Section(listOf(title), "0001-intro.md"))))

/** A book kept as [id] whose index cannot be read. */
internal fun aTornBook(id: String): ShelvedBook.Unopened = ShelvedBook.Unopened(id, "Its index.json can't be read.")
