package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore

/** The saves in [chest], where nothing can be written under [bad], as on a disk with a bad sector there. */
internal class ChestWithABadPlace(private val chest: SaveChest, private val bad: SaveName) : SaveStore by chest {
    override fun write(name: SaveName, text: SavedText, card: SaveCard): Saved =
        if (name == bad) Saved.NotKept("The disk could not be written there") else chest.write(name, text, card)
}
