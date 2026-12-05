package com.yonatankarp.reroll.kernel.plugin

import com.yonatankarp.reroll.kernel.CaretRange
import com.yonatankarp.reroll.kernel.PluginId

/** Another plugin this one cannot load without, and the versions of it that will do. */
class PluginRequirement(val plugin: PluginId, val version: CaretRange)
