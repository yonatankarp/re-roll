package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.encounter.Encounter

/** The foes of a d6 fight, by their content ids. */
internal fun foes(vararg ids: String): List<ContentId> = ids.map { requireNotNull(ContentId.parse(it)) }

/** The d6 system asking the player what winning through [encounter] against the first of [remaining] costs. */
internal fun cost(encounter: String, vararg remaining: String) = Decision(
    "d6:cost:$encounter:${remaining.first()}",
    ActorId.PLAYER,
    "You win through, but at what cost?",
    listOf(Option(Cost.SpendLuck.option, "Spend your luck"), Option(Cost.TakeTime.option, "Take your time")),
    ChooseCost(Encounter.Id(encounter), foes(*remaining)),
)
