package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.finding.Finding

/** What comes of putting an adventure together: the adventure, or everything that keeps it from being one. */
sealed interface AdventureResult<out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter> {
    class Built<out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter> internal constructor(
        val adventure: Adventure<E, P, C, N>,
    ) : AdventureResult<E, P, C, N>

    /** [findings] is never empty. */
    class Refused internal constructor(val findings: List<Finding>) :
        AdventureResult<Nothing, Nothing, Nothing, Nothing>
}
