package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/**
 * A new run of an [adventure][invoke], with the options chosen for its rule system's settings: the adventure is
 * opened, and only once it opens is the next seed taken, so an adventure that cannot be played uses up none.
 */
interface StartRun {
    operator fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started
}
