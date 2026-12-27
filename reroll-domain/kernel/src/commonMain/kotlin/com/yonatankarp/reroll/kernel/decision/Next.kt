package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.frame.Frame

/** One thing a handler wants done next: a frame of its own run, or the run stopped until a decision is answered. */
sealed interface Next<out F : Frame, out R : Resume<F>> {
    data class Run<out F : Frame>(val frame: F) : Next<F, Nothing>

    data class Ask<out F : Frame, out R : Resume<F>>(val decision: Decision<F, R>) : Next<F, R>
}
