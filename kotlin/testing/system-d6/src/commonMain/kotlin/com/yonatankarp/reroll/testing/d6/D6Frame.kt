package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.EncounterId
import com.yonatankarp.reroll.kernel.system.SystemFrame

sealed interface D6Frame : SystemFrame {
    /** One roll against the first of the foes still [remaining]. */
    data class Round(val encounter: EncounterId, val remaining: List<ContentId>) : D6Frame

    data class PayCost(val encounter: EncounterId, val remaining: List<ContentId>, val cost: Cost) : D6Frame
}
