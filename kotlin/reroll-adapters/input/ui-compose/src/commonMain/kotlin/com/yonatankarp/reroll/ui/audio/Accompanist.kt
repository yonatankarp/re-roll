package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.play.Session

/** What follows a run with sound as it is played: the place's ambience, the music, the moments and the narration. */
interface Accompanist {
    /** Follows the run on to [session]; one just begun, started again or taken up from a save is [begun]. */
    fun follow(session: Session, begun: Boolean)

    /**
     * The run last followed on to [session] is left, so everything falls silent at once; unless another run has been
     * followed since, as one loaded over it is before it is let go.
     */
    fun leave(session: Session?)
}
