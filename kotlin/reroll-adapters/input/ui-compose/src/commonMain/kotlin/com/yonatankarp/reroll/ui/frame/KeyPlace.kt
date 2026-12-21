package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent

/**
 * The key in [this] event's place on a US keyboard, where the platform names a key by its place and not by what it
 * types: the one way to read a shortcut's letter where the platform could not name the key at all, as on a layout
 * whose first letters are not Latin (Hebrew, Cyrillic, Greek). None where the platform tells no place, or the place
 * is not one of the shortcuts' letters.
 */
internal expect val KeyEvent.place: Key?
