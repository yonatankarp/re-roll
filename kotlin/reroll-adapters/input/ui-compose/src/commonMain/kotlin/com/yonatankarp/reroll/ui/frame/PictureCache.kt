package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Room for a shelf of a few dozen covers and the last few scenes' paintings, each megabytes once decoded.
internal const val PICTURES_KEPT = 32

/**
 * The pictures read through [read], each decoded once and kept, the [PICTURES_KEPT] most recently asked for, so
 * the screens that show the same cover or painting share it. A picture that is missing or cannot be drawn is not
 * kept, so one that appears later is still found. Safe to ask from any thread.
 */
class PictureCache(private val read: ReadPicture) {
    private val lock = Mutex()
    private val kept = LinkedHashMap<PicturePath, ImageBitmap>()

    /** The picture at [path], ready to draw, or null as [ReadPicture.bitmap] has it. */
    suspend fun bitmap(path: PicturePath): ImageBitmap? = lock.withLock {
        kept.remove(path)?.also { kept[path] = it }
            ?: read.bitmap(path)?.also { decoded ->
                kept[path] = decoded
                if (kept.size > PICTURES_KEPT) kept.remove(kept.keys.first())
            }
    }
}
