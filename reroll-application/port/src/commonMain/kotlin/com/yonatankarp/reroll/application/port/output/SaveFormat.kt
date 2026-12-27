package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.Save

/** How saves of runs under one rule system, typed by its classes, are written as text and read back. */
interface SaveFormat<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> {
    /** [save], written as text with the [plugins] its run is played with. */
    fun write(save: Save<S, F, R, E, V>, plugins: List<PluginStamp> = emptyList()): SavedText

    /** The save [text] holds and the plugins it records, as it was written, or why the text cannot be read as one. */
    fun read(text: SavedText): Read<S, F, R, E, V>

    /** What reading a text as a save gave. */
    sealed interface Read<
        out S : SystemState,
        out F : SystemFrame,
        out R : Resume<F>,
        out E : SystemEffect,
        out V : SystemEvent,
        > {
        /** The text holds [save], played with the [plugins] it records, none for a save that records none. */
        data class Saved<
            out S : SystemState,
            out F : SystemFrame,
            out R : Resume<F>,
            out E : SystemEffect,
            out V : SystemEvent,
            >(val save: Save<S, F, R, E, V>, val plugins: List<PluginStamp> = emptyList()) : Read<S, F, R, E, V>

        /** The text cannot be read as a save, for [flaw]. */
        data class Unreadable(val flaw: SaveFlaw) : Read<Nothing, Nothing, Nothing, Nothing, Nothing>
    }
}
