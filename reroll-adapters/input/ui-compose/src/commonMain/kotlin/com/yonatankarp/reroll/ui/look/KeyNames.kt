package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.key.Key

/** How keys are named: [mac] says how a modifier is written, and is null until the desktop app tells. */
class KeyNames(private val mac: Boolean?) {
    /** Whether screen readers are told the keys too. */
    val spoken: Boolean get() = mac != null

    /** [letter] held with the platform's modifier, where that is known. */
    fun command(letter: String): String? = mac?.let { if (it) "⌘$letter" else "Ctrl+$letter" }

    /** The key that puts away what is open over the page, as every keyboard prints it. */
    val escape: String get() = "Esc"
}

/** The names before the desktop app gives its own: a bare key alone is printed. Null on phones and tablets. */
internal expect val platformKeyNames: KeyNames?

/** The key names controls print and say; null where no control names a key. */
val LocalKeyNames = staticCompositionLocalOf { platformKeyNames }

/** A shortcut held with Ctrl or Command, and the [letter] that names it beside its control. */
enum class FrameShortcut(val key: Key, val letter: String) {
    /** Saves the game. */
    Save(Key.S, "S"),

    /** Opens the saved games. */
    Saves(Key.L, "L"),

    /** Takes back the last choice. */
    Undo(Key.Z, "Z"),

    /** Opens the journal. */
    Journal(Key.J, "J"),

    /** Opens the party's sheets. */
    Party(Key.I, "I"),

    /** Makes the words larger. */
    Larger(Key.Plus, "+"),

    /** Makes the words smaller. */
    Smaller(Key.Minus, "-"),
}
