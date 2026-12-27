package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent

// The effects a creature's own deeds end on it, as Invisibility ends right after it makes an attack roll.

/** What [deeds] of [this] creature's end: each effect on it that any of them ends ([com.yonatankarp.reroll.dnd.state.ActiveEffect.endedBy]), once. */
internal fun Actor.endedByItsDeeds(vararg deeds: Deed): List<DndEvent> =
    effects.filter { effect -> deeds.any { it in effect.endedBy } }.distinct().map { DndEvent.EffectRanOut(id, it) }
