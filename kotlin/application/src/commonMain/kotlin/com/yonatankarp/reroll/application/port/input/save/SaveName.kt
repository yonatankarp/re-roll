package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** What a run of [adventure] is saved under: its [name], one of that adventure's saves. Two alike are equal. */
data class SaveName(val adventure: PluginId, val name: String)
