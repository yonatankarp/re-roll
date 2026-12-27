package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.decision.Option

/** What would come of answering a scene's decision with one option. */
enum class Trial { Ends, GoesOn, Rejected }

/** Tries an option of the scene's decision, with the dice the real answer would see, and leaves the run as it was. */
fun interface TryChoice {
    /** What [option] would come to, or none where the decision waited on is not a scene's. */
    operator fun invoke(session: Session, option: Option.Id): Trial?
}
