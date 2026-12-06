package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.finding.Finding

/** What comes of putting an adventure together: the adventure, or everything that keeps it from being one. */
sealed interface AdventureResult<out E : SystemEffect, out P : SystemPredicate> {
    class Built<out E : SystemEffect, out P : SystemPredicate> internal constructor(val adventure: Adventure<E, P>) :
        AdventureResult<E, P>

    /** [findings] is never empty. */
    class Refused internal constructor(val findings: List<Finding>) : AdventureResult<Nothing, Nothing>
}
