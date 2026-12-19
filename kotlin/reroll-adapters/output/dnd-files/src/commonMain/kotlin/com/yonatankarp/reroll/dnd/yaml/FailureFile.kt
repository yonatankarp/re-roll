package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.system.Reads

/** One piece of what a failed save does when it deals no damage, as the rules read it. */
internal sealed interface Failure

/**
 * A failed save's piece, by its `kind`: a condition it gives ([afflicted]) or the ground it roughens ([roughZone]). Any
 * other effect is told and does not play.
 */
internal val FAILURE: Reads<Failure> = kinded(
    mapOf("applyCondition" to { afflicted() }, "zone" to { roughZone() }),
    KnownKinds.effects,
)
