package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import com.yonatankarp.reroll.ui.library.LibraryCases

// The library's books: the SRD's rules as the game ships them, and a book of the player's own.

const val SRD = "srd52"
const val SRD_TITLE = "System Reference Document 5.2.1"
const val HOMEBREW = "my-homebrew"
const val HOMEBREW_TITLE = "Hedge Notes"

val DROPPING_PRONE = LibraryBook.Section(listOf("Playing the Game", "Dropping Prone"), "0070-dropping-prone.md")
val PRONE = LibraryBook.Section(listOf("Rules Glossary", "Prone [Condition]"), "1081-prone-condition.md")
val GRAPPLED = LibraryBook.Section(listOf("Rules Glossary", "Grappled [Condition]"), "1037-grappled-condition.md")
val CRAWLING = LibraryBook.Section(listOf("Hedge Notes", "Movement", "Crawling"), "0001-crawling.md")

/** The homebrew's ruling on the SRD's Prone. */
val ON_PRONE = RulingRef(HOMEBREW, CRAWLING.file, "Crawling while Prone")

/** The SRD as the game ships it, under its licence. */
fun theSrd() = LibraryBook(SRD, SRD_TITLE, "CC BY 4.0", listOf(DROPPING_PRONE, GRAPPLED, PRONE))

/** A book of the player's own. */
fun aHomebrewBook() = LibraryBook(HOMEBREW, HOMEBREW_TITLE, null, listOf(CRAWLING))

/** A book of the player's that cannot be opened. */
fun aTornBook(id: String = "torn-tome") = ShelvedBook.Unopened(id, "Its index.json can't be read.")

/** The SRD's sections as its library has them. */
val SRD_SECTIONS = mapOf(
    "$SRD/${PRONE.file}" to """
        ### Prone [Condition]

        While you have the Prone condition, you experience the following effects.

        ***Restricted Movement.*** Your only movement options are to crawl or to spend an amount of movement equal to half your Speed (round down) to right yourself and thereby end the condition. If your Speed is 0, you can’t right yourself.

        ***Attacks Affected.*** You have Disadvantage on attack rolls. An attack roll against you has Advantage if the attacker is within 5 feet of you. Otherwise, that attack roll has Disadvantage.
    """.trimIndent(),
    "$SRD/${DROPPING_PRONE.file}" to """
        ### Dropping Prone

        On your turn, you can give yourself the Prone condition (see “Rules Glossary”) without using an action or any of your Speed, but you can’t do so if your Speed is 0.
    """.trimIndent(),
)

/** The library's cases over [stacks] and [sages]. */
fun theLibrary(stacks: Stacks = Stacks(), sages: Sages = Sages()) = LibraryCases(stacks, stacks, sages)
