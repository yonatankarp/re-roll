package com.yonatankarp.reroll.yaml.sound

import com.yonatankarp.reroll.application.port.input.sound.Sound
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.application.port.output.SoundSource
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.fileText

/**
 * The application's [SoundSource] over the files of [storage], the folder the content is read from: a sound is the
 * bytes of the file its path names there. One that is not there, cannot be read, or is reached through a symlink that
 * leads out of the storage is missing.
 */
class FileSoundSource(private val storage: Folders) : SoundSource {
    override fun read(path: SoundPath): Sound = when (val read = fileText(storage, path.value)) {
        FileText.Missing, is FileText.Failed -> Sound.Missing
        is FileText.Read -> Sound.Found(read.bytes)
    }
}
