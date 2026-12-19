package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.OpenContentFolder
import com.yonatankarp.reroll.application.port.output.ContentFolder

/** [OpenContentFolder]: [folder] shown as the player's system shows it. */
class OpenContentFolderService(private val folder: ContentFolder) : OpenContentFolder {
    override operator fun invoke() = folder.open()
}
