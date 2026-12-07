package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.content.Picture
import com.yonatankarp.reroll.application.port.input.content.PicturePath
import com.yonatankarp.reroll.application.port.output.PictureSource

/** Pictures held in memory, the bytes [hung] at each path; every path asked for is kept, in order. */
internal class Gallery(private val hung: Map<PicturePath, ByteArray>) : PictureSource {
    val asked = mutableListOf<PicturePath>()

    override fun read(path: PicturePath): Picture {
        asked += path
        return hung[path]?.let(Picture::Found) ?: Picture.Missing
    }
}
