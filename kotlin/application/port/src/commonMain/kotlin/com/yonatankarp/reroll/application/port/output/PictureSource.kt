package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.content.Picture
import com.yonatankarp.reroll.application.port.input.content.PicturePath

/** Where the content's pictures are read from. */
interface PictureSource {
    /** The picture at [path], or [Picture.Missing] when there is none there or it cannot be read. */
    fun read(path: PicturePath): Picture
}
