package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.frame.BarIntents
import com.yonatankarp.reroll.ui.frame.GameBar

/**
 * What the frame's bar shows of this screen and sends to [intents]: the player's sheet, the party's first; whether a
 * hero is being made, with its steps, each gone to by [onStep], and Back looking at every way in again ([toTheWaysIn])
 * from past them; whether a page is shown, the party has sheets, the scene offers rests and the last choice can be taken
 * back; whether the story goes on, and whether it ended in the hero's death; which of the bar's drawers or letters is open; the way to the saved games
 * ([onSaves]); the way back to the menu, [onLeave]; while a fight goes on, whether its board is shown alone; and the
 * credit the run's content asks to be given; and the player's portrait, from the pictures read.
 */
internal fun PlayScreen.bar(
    intents: BarIntents,
    onSaves: () -> Unit = {},
    onStep: (Option.Id) -> Unit = {},
    toTheWaysIn: () -> Unit = {},
    onLeave: () -> Unit,
): GameBar {
    val page = page
    val making = page?.making
    return GameBar(
        player = page?.party?.firstOrNull(),
        making = making != null,
        shown = page != null,
        party = page?.party?.isNotEmpty() == true,
        rests = page?.rests?.isNotEmpty() == true,
        undoable = page?.undoable == true,
        undoForbidden = page?.unforgiving == true && !page.undoable,
        underWay = underWay,
        fallen = page?.closing?.fallen == true,
        open = open.opened,
        intents = intents,
        onSaves = onSaves,
        onLeave = onLeave,
        steps = making?.steps.orEmpty(),
        onStep = onStep,
        lookBack = toTheWaysIn.takeIf { making?.doors?.isNotEmpty() == true && this.making != Making.AllWaysIn },
        map = mapped.takeIf { page?.combat != null },
        credits = page?.credits.orEmpty(),
        portrait = page?.party?.firstOrNull()?.picture?.let(pieces::get),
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
        null, PlayScreen.Open.FromTheBook, PlayScreen.Open.Leaving, PlayScreen.Open.Restarting, is PlayScreen.Open.Details, is PlayScreen.Open.EndingEarly -> null
    }
