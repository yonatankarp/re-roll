package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.Refusal

data class ChooseCost(val encounter: Encounter.Id, val remaining: List<ContentId>) : Resume<D6Frame> {
    override fun answered(answer: Option.Id): D6Frame {
        val cost = Cost.entries.find { it.option == answer } ?: throw Refusal("Not a cost: $answer")
        return D6Frame.PayCost(encounter, remaining, cost)
    }
}
