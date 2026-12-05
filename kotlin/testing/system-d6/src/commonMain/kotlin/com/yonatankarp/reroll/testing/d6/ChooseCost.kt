package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.EncounterId
import com.yonatankarp.reroll.kernel.system.Frame
import com.yonatankarp.reroll.kernel.system.OptionId
import com.yonatankarp.reroll.kernel.system.Resume

data class ChooseCost(val encounter: EncounterId, val remaining: List<ContentId>) : Resume {
    override fun answered(answer: OptionId): Frame {
        val cost = requireNotNull(Cost.entries.find { it.option == answer }) { "Not a cost: $answer" }
        return D6Frame.PayCost(encounter, remaining, cost)
    }
}
