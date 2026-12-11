package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore

/** The saves in [chest], on a disk with no room left: a save is written again in its place, and no new one is kept. */
internal class CrampedChest(private val chest: SaveChest) : SaveStore by chest {
    override fun write(name: SaveName, text: SavedText, card: SaveCard): Saved =
        if (name in chest.names) chest.write(name, text, card) else Saved.NotKept("No room is left on the disk")
}
