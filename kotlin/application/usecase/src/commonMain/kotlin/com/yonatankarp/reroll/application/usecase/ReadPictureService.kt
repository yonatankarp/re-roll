package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.Picture
import com.yonatankarp.reroll.application.port.input.content.PicturePath
import com.yonatankarp.reroll.application.port.input.content.ReadPicture
import com.yonatankarp.reroll.application.port.output.PictureSource

/** [ReadPicture] from [pictures]. */
class ReadPictureService(private val pictures: PictureSource) : ReadPicture {
    override operator fun invoke(path: PicturePath): Picture = pictures.read(path)
}
