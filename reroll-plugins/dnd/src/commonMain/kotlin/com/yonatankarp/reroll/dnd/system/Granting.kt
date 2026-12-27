package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence

/** The player's character granted [option]; nothing before the player has a character. */
internal fun DndState.optionGranted(option: ContentId): List<Occurrence<DndEvent>> =
    listOfNotNull(actors[ActorId.PLAYER]?.takeIf { it.build != null })
        .map { Occurrence.Own(DndEvent.OptionGranted(it.id, option)) }
