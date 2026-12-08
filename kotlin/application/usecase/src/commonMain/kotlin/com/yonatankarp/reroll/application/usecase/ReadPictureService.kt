package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.picture.Picture
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.output.PictureSource

/** [ReadPicture] from [pictures]. */
class ReadPictureService(private val pictures: PictureSource) : ReadPicture {
    override operator fun invoke(path: PicturePath): Picture = pictures.read(path)
}
