package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore

/** [DeleteSave] from [saves]. */
class DeleteSaveService(private val saves: SaveStore) : DeleteSave {
    override operator fun invoke(name: SaveName): Deleted = saves.delete(name)
}
