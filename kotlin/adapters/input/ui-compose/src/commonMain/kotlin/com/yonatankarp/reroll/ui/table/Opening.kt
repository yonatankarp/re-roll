package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting

/** How a run on the game screen begins. */
sealed interface Opening {
    /** A new run, with the options [settings] chose. */
    data class New(val settings: Map<SystemSetting.Id, Option.Id>) : Opening

    /** The run saved under [name], taken up again where it stood. */
    data class Load(val name: SaveName) : Opening
}
