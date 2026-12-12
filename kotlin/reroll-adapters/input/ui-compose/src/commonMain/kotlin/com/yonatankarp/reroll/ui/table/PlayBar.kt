package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.ui.frame.BarIntents
import com.yonatankarp.reroll.ui.frame.GameBar

/**
 * What the frame's bar shows of this screen and sends to [intents]: the player's sheet, the party's first; whether a
 * hero is being made, a page is shown, the party has sheets, the scene offers rests and the last choice can be taken
 * back; whether the story goes on; which of the bar's drawers or letters is open; the way to the saved games
 * ([onSaves]); and the way back to the menu, [onLeave].
 */
internal fun PlayScreen.bar(intents: BarIntents, onSaves: () -> Unit = {}, onLeave: () -> Unit): GameBar {
    val page = page
    return GameBar(
        player = page?.party?.firstOrNull(),
        making = page?.making != null,
        shown = page != null,
        party = page?.party?.isNotEmpty() == true,
        rests = page?.rests?.isNotEmpty() == true,
        undoable = page?.undoable == true,
        underWay = underWay,
        open = open.opened,
        intents = intents,
        onSaves = onSaves,
        onLeave = onLeave,
    )
}

/** What of the bar's is open over the page, if any. */
private val PlayScreen.Open?.opened: GameBar.Opened?
    get() = when (this) {
        PlayScreen.Open.Camp -> GameBar.Opened.Camp
        PlayScreen.Open.Party -> GameBar.Opened.Party
        PlayScreen.Open.Journal -> GameBar.Opened.Journal
        PlayScreen.Open.Menu -> GameBar.Opened.Menu
        PlayScreen.Open.More -> GameBar.Opened.More
        null, PlayScreen.Open.Leaving, PlayScreen.Open.Restarting, is PlayScreen.Open.Details, is PlayScreen.Open.EndingEarly -> null
    }
