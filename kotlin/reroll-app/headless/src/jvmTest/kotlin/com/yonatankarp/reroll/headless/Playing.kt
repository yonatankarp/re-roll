package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.AutosaveService
import com.yonatankarp.reroll.application.usecase.DeleteSaveService
import com.yonatankarp.reroll.application.usecase.ListSavesService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.blackbox.Command
import com.yonatankarp.reroll.blackbox.BlackBox
import com.yonatankarp.reroll.blackbox.Played
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.json.store.FileSaveStore
import java.nio.file.Files

/** The d6 packs as they ship, read from the repository. */
internal fun theD6Packs() = d6Adventures(repository, listOf(D6_PACKS))

/** The D&D adventures as they ship, read from the repository. */
internal fun theDndAdventures() = dndAdventures(repository, listOf(DND_PLUGINS))

/** The adventures of [pack] as they ship. */
internal fun adventuresOf(pack: String): ContentSource = when (pack) {
    "d6" -> theD6Packs()
    "dnd" -> theDndAdventures()
    else -> error("No pack: $pack")
}

/** What each command of this case shows, played by a black box over its pack with an empty folder of saves. */
internal fun Case.played(): List<Played> {
    val box = blackBox(adventuresOf(listed.pack), Files.createTempDirectory("saves"))
    return commands.map(box::play)
}

/**
 * What each of [commands], this case's own unless said, shows, played as [played] plays it, with the session on screen
 * after it: the one its start, last answer or load reached, none before a start.
 */
internal fun Case.playedWatched(commands: List<Command> = this.commands): List<Pair<Played, Session?>> {
    val content = adventuresOf(listed.pack)
    val store = FileSaveStore(Files.createTempDirectory("saves"))
    val watch = SessionWatch()
    val autosave = AutosaveService(store)
    val box = BlackBox(
        { WatchedStart(StartRunService(content, OneSeed(it.toString()), autosave), watch) },
        WatchedAnswers(AnswerDecisionService(autosave), watch),
        SaveRunService(store),
        WatchedLoads(LoadRunService(content, store), watch),
        ListSavesService(content, store),
        DeleteSaveService(store),
    )
    return commands.map { box.play(it) to watch.latest }
}

/** The cases of [pack] the corpus marks for [milestone], in its order, each as recorded. */
internal fun casesFor(pack: String, milestone: String): List<Case> =
    corpus.filter { it.pack == pack && it.milestone == milestone }.map { Case.of(it.pack, it.adventure, it.name) }
