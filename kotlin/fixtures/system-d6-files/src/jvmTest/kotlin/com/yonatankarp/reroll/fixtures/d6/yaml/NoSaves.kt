package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.run.log.Save

/** A save format for runs of d6 that are only played here, never saved or loaded. */
internal object NoSaves : SaveFormat<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged> {
    override fun write(save: Save<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>): SavedText = error("Not saved here")

    override fun read(text: SavedText): Save<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>? = error("Not loaded here")
}
