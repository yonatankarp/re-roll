package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.blackbox.BlackBox
import com.yonatankarp.reroll.blackbox.Command
import com.yonatankarp.reroll.blackbox.Pick
import com.yonatankarp.reroll.blackbox.Played
import com.yonatankarp.reroll.fixtures.play.Answering

/** The saves a black box over [kept] keeps and takes up; it lists none and deletes any it is asked to. */
internal fun aBlackBox(
    opening: Opening,
    answering: AnswerDecision = Answering,
    kept: MutableMap<SaveName, Session> = mutableMapOf(),
    saving: SaveRun = Keeping(kept),
    loading: LoadRun = Fetching(kept),
    autosaving: Autosave = Autosaving(),
    listing: ListSaves = Listing(),
    deleting: DeleteSave = Deleting(),
): BlackBox = BlackBox(opening::from, answering, saving, loading, autosaving, listing, deleting)

/** The start of a run of the lands from [seed], with the options [settings] choose as written. */
internal fun aStart(seed: String = "gate-1", settings: Map<String, String> = emptyMap()): Command.Start =
    Command.Start(LANDS, seed, settings)

/** What each of [commands] shows, played in turn after a start. */
internal fun BlackBox.playedAfterAStart(vararg commands: Command): List<Played> = (listOf(aStart()) + commands).map(::play)

/** The choice at [place] on screen. */
internal fun place(place: Number): Command = Command.Choose(Pick.Place(place.toDouble()))

/** The choice [text] names, by its id or its label. */
internal fun named(text: String): Command = Command.Choose(Pick.Text(text))
