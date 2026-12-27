package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.ui.audio.Accompanist

/**
 * An accompanist that plays nothing and keeps what it heard: each scene followed, and whether its run was just begun,
 * and each cue the board played.
 */
class Ears : Accompanist {
    val followed = mutableListOf<Pair<String?, Boolean>>()
    val cues = mutableListOf<Cue>()
    var left = 0

    override fun follow(session: Session, begun: Boolean) {
        followed += session.scene to begun
    }

    override fun cue(cue: Cue) {
        cues += cue
    }

    override fun leave(session: Session?) {
        left += 1
    }
}
