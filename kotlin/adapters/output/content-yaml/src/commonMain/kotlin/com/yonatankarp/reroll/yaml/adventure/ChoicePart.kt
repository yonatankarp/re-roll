package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Effects

/** A choice put together, or, for a check choice, all of it but the check, which the rule system may not have read. */
internal sealed interface ChoicePart<out E : SystemEffect, out P : SystemPredicate, out C : Check> {
    class Direct<out E : SystemEffect, out P : SystemPredicate>(val choice: Choice.Direct<E, P>) :
        ChoicePart<E, P, Nothing>

    /** A check choice whose [check] is null when the system would not read it. */
    class Checked<out E : SystemEffect, out P : SystemPredicate, out C : Check>(
        val id: Choice.Id?,
        val label: String,
        val condition: Condition<P>?,
        val check: C?,
        val results: Map<Outcomes.Name, Effects<E>>,
    ) : ChoicePart<E, P, C>
}
