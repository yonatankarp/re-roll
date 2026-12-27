package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent

/** None: Android names a hardware key by its place whatever the layout, so its key is never unknown for a letter. */
internal actual val KeyEvent.place: Key? get() = null
