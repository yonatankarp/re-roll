package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * A hit from within 5 feet on a Paralyzed or Unconscious target is a Critical Hit, asked of the roll as it is made
 * ([exact]) and as the judge weighs it before anyone moves ([estimate]), which takes a melee attack reaching 5 feet to
 * step beside the target.
 */
internal object CertainCritical {
    /** Whether a hit from [roll] is a Critical Hit whatever the d20 shows. */
    fun exact(roll: EdgeRule.Roll): Boolean = roll.beside && roll.target.isHelplessUpClose

    /** Whether a hit from [roll] is likely to be a Critical Hit whatever the d20 shows. */
    fun estimate(roll: EdgeRule.Roll): Boolean = roll.likelyBeside && roll.target.isHelplessUpClose

    /** Paralyzed, or Unconscious by the condition or at 0 Hit Points. */
    private val Actor.isHelplessUpClose: Boolean
        get() = has(Condition.Paralyzed) || isUnconscious
}
