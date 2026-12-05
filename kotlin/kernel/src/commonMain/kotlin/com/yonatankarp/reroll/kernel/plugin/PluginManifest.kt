package com.yonatankarp.reroll.kernel.plugin

import com.yonatankarp.reroll.kernel.CaretRange
import com.yonatankarp.reroll.kernel.PluginId
import com.yonatankarp.reroll.kernel.Version

/**
 * What a data plugin says about itself. [sdk] is the seam version it was written for, and [edition] the edition of
 * its system it follows, where each system says what an unset one means.
 */
class PluginManifest(
    val id: PluginId,
    val version: Version,
    val sdk: CaretRange,
    val kind: PluginKind,
    val distribution: Distribution,
    requires: List<PluginRequirement>,
    val edition: String?,
    val attribution: String?,
) {
    val requires: List<PluginRequirement> = requires.toList()
}
