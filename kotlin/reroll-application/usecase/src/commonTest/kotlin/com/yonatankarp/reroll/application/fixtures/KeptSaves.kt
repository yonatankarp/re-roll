package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.PluginStamp
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.Save

/**
 * A save format that writes nothing out: it keeps each save as it was handed over, with the plugins it was played with,
 * under a text of its own that names it, and reads that text back as exactly that save and those plugins. Text it never wrote cannot be read, as nothing readable at the
 * text itself. It counts its writes and reads.
 */
internal class KeptSaves<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> :
    SaveFormat<S, F, R, E, V> {
    private val kept = mutableMapOf<SavedText, SaveFormat.Read.Saved<S, F, R, E, V>>()
    var written = 0
        private set
    var read = 0
        private set

    override fun write(save: Save<S, F, R, E, V>, plugins: List<PluginStamp>): SavedText {
        written++
        val text = SavedText("save ${kept.size + 1}")
        kept[text] = SaveFormat.Read.Saved(save, plugins)
        return text
    }

    override fun read(text: SavedText): SaveFormat.Read<S, F, R, E, V> {
        read++
        return kept[text] ?: SaveFormat.Read.Unreadable(SaveFlaw.Malformed(text.text))
    }
}
