package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.picture.Picture
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * The picture at [path], ready to draw, or null when it is missing, its bytes are no picture this platform draws, or
 * reading it fails: a cover that cannot be had leaves its screen without one, never stops the screen.
 */
internal fun ReadPicture.bitmap(path: PicturePath): ImageBitmap? = runCatching {
    when (val picture = this(path)) {
        is Picture.Found -> picture.bytes.decodeToImageBitmap()
        Picture.Missing -> null
    }
}.getOrNull()
