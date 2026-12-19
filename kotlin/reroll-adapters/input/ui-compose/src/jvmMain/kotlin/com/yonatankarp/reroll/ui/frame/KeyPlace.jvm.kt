package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.awt.awtEventOrNull
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent

/**
 * The key at the X server's key code the event carries, its raw code, which is where the key is whatever the layout.
 * Linux names a key by its first layout's letter, so where that layout's letters are not Latin the key is unknown and
 * only its place tells which it is. A Mac names such a key by its place already and carries no raw code; Windows names
 * every letter by its place, and its raw codes for the keys it cannot name are none of these.
 */
// shortcut: the raw code is read from the event's public description, since AWT keeps the field itself private;
// read it directly if AWT ever makes it public.
internal actual val KeyEvent.place: Key?
    get() = awtEventOrNull?.paramString()?.let(RAW_CODE::find)?.groupValues?.get(1)?.toIntOrNull()?.let(X_KEYS::get)

private val RAW_CODE = Regex("""\brawCode=(\d+)""")

/** The X server's key codes (Linux's own key numbers, plus eight) of the shortcuts' letters on a US keyboard. */
private val X_KEYS = mapOf(31 to Key.I, 39 to Key.S, 44 to Key.J, 46 to Key.L, 52 to Key.Z)
