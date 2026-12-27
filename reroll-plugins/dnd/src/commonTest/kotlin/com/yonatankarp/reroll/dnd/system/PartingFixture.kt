package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

/** The same run with [member] set apart from the rest of the party. */
fun DndState.withApart(member: ActorId): DndState = apply(DndEvent.ApartChanged(member, apart = true))
