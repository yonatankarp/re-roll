package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/**
 * The game's shortcuts, the bar's keys, sent to [intents]: Ctrl, or ⌘ on a Mac, with S saves, with J opens or puts away
 * the journal, with I the party's sheets, and with Z takes back the last choice. Whether [event] was one of them.
 */
internal fun barKeys(event: KeyEvent, intents: BarIntents): Boolean {
    if (event.type != KeyEventType.KeyDown || !(event.isCtrlPressed || event.isMetaPressed)) return false
    when (event.key) {
        Key.S -> intents.save()
        Key.J -> intents.toggleJournal()
        Key.I -> intents.toggleParty()
        Key.Z -> intents.undo()
        else -> return false
    }
    return true
}
