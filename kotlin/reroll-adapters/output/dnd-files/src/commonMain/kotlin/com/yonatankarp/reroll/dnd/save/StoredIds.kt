package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.kernel.actor.ActorId

// A decision's option ids join creatures and effect sources with `|`, so a saved one holding `|` could make two options
// one id: such a name is not read, and the save is refused as damaged.

/** The creature a save names by [text], or null when it is blank or holds `|`. */
internal fun storedActorId(text: String): ActorId? = text.takeIf { it.isNotBlank() && '|' !in it }?.let(::ActorId)

/** The effect source a save names by [text], or null when it is blank or holds `|`. */
internal fun storedSource(text: String): ActiveEffect.Source? = text.takeIf { '|' !in it }?.let(ActiveEffect.Source::parse)
