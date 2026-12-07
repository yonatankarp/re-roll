package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.content.Picture
import com.yonatankarp.reroll.application.port.input.content.PicturePath
import com.yonatankarp.reroll.application.port.input.content.ReadPicture
import org.jetbrains.compose.resources.decodeToImageBitmap

/** The picture at [path], ready to draw, or null when it is missing or its bytes are no picture this platform draws. */
internal fun ReadPicture.bitmap(path: PicturePath): ImageBitmap? = when (val picture = this(path)) {
    is Picture.Found -> runCatching { picture.bytes.decodeToImageBitmap() }.getOrNull()
    Picture.Missing -> null
}
