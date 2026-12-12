// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.usecase.ReplayRunService

/** The face a die fell on, one digit, where a save writes a die rolled: below how many faces it fell, then on which. */
private val FACE = Regex("(?<=\"below\":\\d{1,9},\"value\":)\\d")

/**
 * Plays a run again through [ReplayRunService], but the run it is given is first taken up again from a save whose
 * first die fell one face on, as hidden chance in the rules would make it: its log holds a roll its seed does not, so
 * the session's own comparison of the two logs finds the replay diverged.
 */
internal object RollsOneFaceOtherwise : ReplayRun {
    override fun invoke(session: Session): Replayed = ReplayRunService(oneFaceOn(session))

    private fun oneFaceOn(session: Session): Session {
        val text = session.saved().text
        val face = requireNotNull(FACE.find(text)) { "The run rolled no die" }
        val otherwise = SavedText(text.replaceRange(face.range, "${(face.value.toInt() + 1) % 10}"))
        val table = (theD6Packs().open(session.adventure) as? Opened.Ready)?.table ?: error("The adventure did not open")
        return (table.load(otherwise) as? Loaded.Playing)?.session ?: error("The save a face otherwise was not taken up")
    }
}
