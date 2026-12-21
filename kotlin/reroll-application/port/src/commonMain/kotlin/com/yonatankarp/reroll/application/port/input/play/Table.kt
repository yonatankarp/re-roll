package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed

/** One adventure set out under its rule system, ready to be played as often as anyone likes. */
interface Table {
    /** What the player chooses as a run starts, its rule system's settings, in the order the system asks. */
    val settings: List<SystemSetting>

    /** A run started from [seed] with the options [settings] chose for the rule system's settings. */
    fun start(seed: Seed, settings: Map<SystemSetting.Id, Option.Id>): Session

    /** The run [text] saved, taken up again where it stood, or why it cannot be. */
    fun load(text: SavedText): Loaded
}
