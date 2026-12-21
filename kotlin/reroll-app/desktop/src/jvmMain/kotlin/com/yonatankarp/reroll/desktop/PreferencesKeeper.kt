package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.ui.preferences.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * The player's preferences as the game holds them, from [starting]. Each change is written through [write], on
 * [scope], once the preferences have stayed the same for a moment, not at every step of a slider or a drag. Leaving
 * the game writes them once more, after any write under way, and nothing is written after that.
 */
class PreferencesKeeper(
    starting: Preferences,
    private val write: (Preferences) -> Unit,
    private val scope: CoroutineScope,
) {
    /** The preferences held now. */
    @Volatile
    var kept: Preferences = starting
        private set

    private val writing = Any()
    private var left = false
    private var settling: Job? = null

    /** The player changed the game's preferences; the window's size is the window's to tell, and stays. */
    fun chosen(preferences: Preferences) = keep(preferences.copy(window = kept.window))

    /** The player made the window [width] by [height], kept within the least and the most a window may be. */
    fun resized(width: Int, height: Int) = keep(kept.copy(window = Preferences.Window.within(width, height)))

    /** Writes the preferences held, as the game is left, then leaves through [exit]. */
    fun quit(exit: () -> Unit) {
        synchronized(writing) {
            left = true
            write(kept)
        }
        exit()
    }

    private fun keep(preferences: Preferences) {
        kept = preferences
        settling?.cancel()
        settling = scope.launch {
            delay(SETTLED)
            synchronized(writing) { if (!left) write(kept) }
        }
    }
}

/** How long the preferences stay the same before they are written. */
internal val SETTLED = 500.milliseconds
