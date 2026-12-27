package com.yonatankarp.reroll.ui.frame

/** What the player does from the game's bar and its Menu, sent up to whatever holds the game screen's state. */
interface BarIntents {
    /** Opens the camp, or puts it away, by the bar's Rest. */
    fun camp()

    /** Opens the party's drawer, or puts it away when it is open, by the Party button or Ctrl+I (⌘I on a Mac). */
    fun toggleParty()

    /** Opens the journal, or puts it away when it is open, by the Journal button or Ctrl+J (⌘J on a Mac). */
    fun toggleJournal()

    /** Saves the run as it stands, by the Save button or Ctrl+S (⌘S on a Mac). */
    fun save()

    /** Opens the bar's Menu, or puts it away when it is open. */
    fun toggleMenu()

    /** Opens the phone's More, or puts it away when it is open. */
    fun toggleMore()

    /** Takes back the last choice, by Undo or Ctrl+Z (⌘Z on a Mac), or tells why it cannot be. */
    fun undo()

    /** Asks whether to start the adventure again while the story goes on. */
    fun restart()

    /** Shows the fight's board alone, by the phone's Map, putting away whatever is open over the page. */
    fun showMap()

    /** Puts away whatever is open over the page, and the board shown alone, taking nothing. */
    fun close()
}
