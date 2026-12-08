package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.finding.Finding

/** What comes of putting an adventure together: the adventure, or everything that keeps it from being one. */
sealed interface AdventureResult<out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter> {
    class Built<out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter> internal constructor(
        val adventure: Adventure<E, P, C, N>,
    ) : AdventureResult<E, P, C, N>

    /**
     * [findings] is never empty. [references] are the rule system's content the parts name all the same, as a built
     * adventure's `references` would be, so a run can tell what else is wrong in the same go.
     */
    class Refused internal constructor(val findings: List<Finding>, val references: List<ContentId>) :
        AdventureResult<Nothing, Nothing, Nothing, Nothing>
}
