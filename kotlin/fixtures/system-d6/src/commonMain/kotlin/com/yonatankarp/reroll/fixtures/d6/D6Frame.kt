package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.frame.SystemFrame

sealed interface D6Frame : SystemFrame {
    /** One roll against the first of the foes still [remaining]. */
    data class Round(val encounter: Encounter.Id, val remaining: List<ContentId>) : D6Frame

    data class PayCost(val encounter: Encounter.Id, val remaining: List<ContentId>, val cost: Cost) : D6Frame
}
