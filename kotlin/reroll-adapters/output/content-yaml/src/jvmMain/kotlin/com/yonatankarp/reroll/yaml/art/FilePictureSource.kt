package com.yonatankarp.reroll.yaml.art

import com.yonatankarp.reroll.application.port.input.picture.Picture
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.output.PictureSource
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.fileText

/**
 * The application's [PictureSource] over the files of [storage], the folder the content is read from: a picture is
 * the bytes of the file its path names there. One that is not there, cannot be read, or is reached through a symlink
 * that leads out of the storage is missing.
 */
class FilePictureSource(private val storage: Folders) : PictureSource {
    override fun read(path: PicturePath): Picture = when (val read = fileText(storage, path.value)) {
        FileText.Missing, is FileText.Failed -> Picture.Missing
        is FileText.Read -> Picture.Found(read.bytes)
    }
}
