package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.Picture
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture

/** The old road's cover, a real picture, at whatever path is asked; every path asked for is kept, in order. */
class CoverAtEveryPath : ReadPicture {
    private val cover = Gallery().read(OLD_ROAD_COVER)

    val asked = mutableListOf<PicturePath>()

    override fun invoke(path: PicturePath): Picture = cover.also { asked += path }
}
