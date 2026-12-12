package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.log.Save

/** The run taken up again, or a failure naming why it was not. */
internal val Restored.session: Session
    get() = when (this) {
        is Restored.Playing -> session
        Restored.NoSuchSave -> error("Nothing is saved under that name")
        is Restored.NotRead -> error("The save cannot be read: $said")
        is Restored.Unplayable -> error("The adventure cannot be opened: ${issues.joinToString()}")
        is Restored.Refused -> error("The save is refused: ${findings.joinToString()}")
    }

/** Why the save was refused, or none when it was not. */
internal val Restored.refusal: List<Loaded.Finding>?
    get() = when (this) {
        is Restored.Refused -> findings
        is Restored.Playing, Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable -> null
    }

/** Why the adventure the save is of cannot be opened, or none when it was. */
internal val Restored.unplayable: List<Issue>?
    get() = when (this) {
        is Restored.Unplayable -> issues
        is Restored.Playing, Restored.NoSuchSave, is Restored.NotRead, is Restored.Refused -> null
    }

/**
 * A shelf whose runs under d6 are written in [saves], and a [chest] to keep them in. A run started here, saved and
 * loaded again is played at the same table, so it can be compared with the run that never stopped.
 */
internal class Keeping {
    val saves = D6Saves()
    val shelf = theShelf(saves)
    val chest = SaveChest()

    /** A run of [adventure] from this shelf, started from [seed] with the options [settings] chose. */
    fun aRunOf(adventure: PluginId, seed: String, settings: Map<SystemSetting.Id, Option.Id> = emptyMap()): Session =
        StartRunService(shelf, FixedSeeds(seed), autosave = null)(adventure, settings).session

    /** What [session] holds as a save. */
    fun saveOf(session: Session): Save<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged> = saveOf(session.saved())

    /** The save [text] holds, as this shelf's format reads it. */
    fun saveOf(text: SavedText): Save<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged> =
        when (val read = saves.read(text)) {
            is SaveFormat.Read.Saved -> read.save
            is SaveFormat.Read.Unreadable -> error("Not a save of this shelf: ${read.flaw.said}")
        }

    /** [save] written in this shelf's format and kept in the chest under [name]. */
    fun keep(name: SaveName, save: Save<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>) =
        chest.write(name, saves.write(save), aPlayersCard())
}
