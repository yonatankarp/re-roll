package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/** The same run with [member] set apart from the rest of the party. */
fun DndState.withApart(member: ActorId): DndState = apply(DndEvent.ApartChanged(member, apart = true))

/** [ROADSIDE_FIGHT] as a fight for those the story set apart alone. */
val ROADSIDE_APART = encounterOf("roadside", ROADSIDE_FIGHT.battlemap, *ROADSIDE_FIGHT.fielded.toTypedArray(), apart = true)

/** [REARGUARD_FIGHT], with its loot, as a fight for those the story set apart alone. */
val REARGUARD_APART =
    encounterOf("rearguard", REARGUARD_FIGHT.battlemap, *REARGUARD_FIGHT.fielded.toTypedArray(), loot = REARGUARD_LOOT, apart = true)

/** The story's plan for a fight it carries on from when the party loses it, with no way out mid-fight. */
val LOST_GOES_ON = Encounter.Options(canFlee = false, standOffWins = false, defeatContinues = true)
