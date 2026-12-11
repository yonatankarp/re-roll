package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.Offered
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** Settings that throw what they [said] rather than say what an adventure offers, until [mended]; then [settings]'. */
class BrokenSettings(private val said: String, private val settings: SettingsFor = theSettings(PACE)) : SettingsFor {
    var mended = false

    override fun invoke(adventure: PluginId): Offered {
        if (!mended) throw IllegalStateException(said)
        return settings(adventure)
    }
}
