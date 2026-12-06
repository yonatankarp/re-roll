package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.frame.Frame

data class ChooseCost(val encounter: Encounter.Id, val remaining: List<ContentId>) : Resume {
    override fun answered(answer: Option.Id): Frame {
        val cost = requireNotNull(Cost.entries.find { it.option == answer }) { "Not a cost: $answer" }
        return D6Frame.PayCost(encounter, remaining, cost)
    }
}
