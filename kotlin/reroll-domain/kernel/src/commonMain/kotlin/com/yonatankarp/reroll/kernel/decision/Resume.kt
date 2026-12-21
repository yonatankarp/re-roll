package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.frame.Frame

/** What a decision turns into once answered: a frame of whoever asked, so the run carries on with their own step. */
fun interface Resume<out F : Frame> {
    /** A [Decision] calls this with an answer it accepts. A resume refuses an answer it has no frame for. */
    fun answered(answer: Option.Id): F
}
