package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.kernel.plugin.PluginId

const val THE_OLD_ROAD = "the-old-road"
const val MERE_LANE = "mere-lane"
const val THE_LIGHTHOUSE = "the-lighthouse"

/** The game's own listing of the adventures on a bookcase holding [adventures]. */
fun aShelfOf(vararg adventures: String): ListAdventures = ListAdventuresService(Bookcase(adventures.map(PluginId::of)))
