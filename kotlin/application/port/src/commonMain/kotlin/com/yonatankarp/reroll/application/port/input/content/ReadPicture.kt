package com.yonatankarp.reroll.application.port.input.content

/** A picture of the content, such as an adventure's cover, read from where [invoke]'s path says it is. */
interface ReadPicture {
    operator fun invoke(path: PicturePath): Picture
}
