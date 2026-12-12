package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/**
 * The game's shortcuts, the bar's keys, sent to the [game]'s intents: Ctrl, or ⌘ on a Mac, with S saves, with J opens
 * or puts away the journal, with I the party's sheets, with Z takes back the last choice, and with L opens the saved
 * games. Whether [event] was one of them. A key the platform could not name, as a letter of a layout whose letters are
 * not Latin, is read by its place on a US keyboard, so Ctrl+S saves on a Hebrew, Cyrillic or Greek keyboard too.
 */
internal fun barKeys(event: KeyEvent, game: GameBar): Boolean {
    if (event.type != KeyEventType.KeyDown || !(event.isCtrlPressed || event.isMetaPressed)) return false
    val intents = game.intents
    when (if (event.key == Key.Unknown) event.place else event.key) {
        Key.S -> intents.save()
        Key.J -> intents.toggleJournal()
        Key.I -> intents.toggleParty()
        Key.Z -> intents.undo()
        Key.L -> game.onSaves()
        else -> return false
    }
    return true
}
