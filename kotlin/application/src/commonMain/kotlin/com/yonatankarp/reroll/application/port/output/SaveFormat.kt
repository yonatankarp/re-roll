package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.Save

/** How saves of runs under one rule system, typed by its classes, are written as text and read back. */
interface SaveFormat<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> {
    /** [save], written as text. */
    fun write(save: Save<S, F, R, E, V>): SavedText

    /** The save [text] holds, as it was written; none when the text cannot be read as one. */
    fun read(text: SavedText): Save<S, F, R, E, V>?
}
