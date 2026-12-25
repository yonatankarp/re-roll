// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.kernel.plugin.PluginId
import it.krzeminski.snakeyaml.engine.kmp.api.Load
import kotlin.io.path.readText

// The unicorn's glade, a test adventure whose one fight fields the srd52 unicorn, played under D&D from the seed its
// view in testing/dnd-views/unicorn-glade was recorded from, and that view as recorded.

/** The test adventures beside the shipped plugins, the glade among them. */
internal const val LEGENDARY_ADVENTURES = "kotlin/testing/dnd-legendary"

/** The view recorded at the moment [name] of the unicorn's glade, its JSON read as the YAML it also is. */
internal fun recordedInTheGlade(name: String): Any? =
    Load().loadOne(repository.resolve("kotlin/testing/dnd-views/unicorn-glade/$name.json").readText())

/** The seed the glade's view was recorded from. */
internal const val GLADE_SEED = "glade-1"

/**
 * The glade from [GLADE_SEED]: the fighter pregen, then the fight, answered as the goblin ambush's runs answer theirs,
 * up to the first answer whose moment plays a Legendary Action.
 */
internal val theGlade: Session by lazy {
    val start = when (val run = StartRunService(dndAdventures(repository, listOf(DND_PLUGINS, LEGENDARY_ADVENTURES)), OneSeed(GLADE_SEED), autosave = null)(PluginId.of("unicorn-glade"), emptyMap())) {
        is Started.Playing -> run.session
        is Started.Refused -> error("Refused: ${run.issues}")
    }
    generateSequence(start.given("srd52:pregen/fighter").given("0")) { it.takeIf { session -> session.pending != null }?.let { session -> session.given(session.fightAnswer()) } }
        .take(MOST_ANSWERS).first { session -> session.cues.any { it is Cue.Legendary } }
}

// The most answers the fight is played for before the test gives up on a Legendary Action.
private const val MOST_ANSWERS = 60
