package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.Offered
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** [SettingsFor] the adventures [content] opens: the settings of the table each is set out at. */
class SettingsForService(private val content: ContentSource) : SettingsFor {
    override operator fun invoke(adventure: PluginId): Offered = when (val opened = content.open(adventure)) {
        is Opened.Ready -> Offered.Settings(opened.table.settings)
        is Opened.Refused -> Offered.Refused(opened.issues)
    }
}
