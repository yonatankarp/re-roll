// A test plays the session it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * Ash's sheet as D&D itself shows it: the goblin ambush begun from the shipped plugins with the SRD's ready wizard,
 * named Ash, the sheet the party's drawer would print.
 */
fun aReadyWizardsSheet(): Sheet {
    // One seed, as a random one sometimes deals Ash a companion whose spells add a section (2 seeds in 40 did).
    val started = StartRunService(dndAdventures(repository, listOf(DND_PLUGINS)), OneSeed("00000000"), autosave = null)(PluginId.of("goblin-ambush"), emptyMap())
    val session = when (started) {
        is Started.Playing -> started.session
        is Started.Refused -> error("Refused: ${started.issues}")
    }
    val named = listOf("ready:srd52:class/wizard", "name:Ash", "accept").fold(session) { now, option ->
        when (val answered = now.answer(Option.Id(option))) {
            is Answered.Next -> answered.session
            is Answered.Refused -> error("Refused: ${answered.reason}")
        }
    }
    return named.party.first()
}
