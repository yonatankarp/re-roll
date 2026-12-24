package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId

/** The sheet of a hero of the party, [name], with its hit points kept in view. */
internal fun aHerosSheet(name: String = "Ash"): Sheet =
    Sheet(ActorId(name.lowercase()), name, "Level 2 fighter", listOf(Sheet.Row("Hit Points", "14")), emptyList())
