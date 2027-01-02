package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster.Save.Rider
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What a modifier a stat block's failed save leaves does, as the rules play it: damage once at the end of the target's
 * turn, until the end of the giver's next one (`lingeringDamage`, as [lingering] reads it), or a Speed of 0 alone
 * (`actionLimit` with `speed: none`) for as long as the target has the condition it `endsWith`, its own time and end by
 * damage being that one's, as it ends with it. Any other limit, time or tie is told.
 */
internal val LEFT_MODIFIER: Reads<Rider> = Keys.map {
    required("kind", Values.text)
    val modifier = required("modifier", MODIFIER_LEFT)
    val lasts = optional("duration", LASTS)
    val endsWith = optional("endsWith", Values.oneOf(Words.conditions))
    optional("endsOnDamage", Values.trueOrFalse)
    notPlayed(*KnownKeys.modifierEffect.without("endsWith", "endsOnDamage"))
    val rider = when (modifier) {
        is Later -> if (endsWith == null && lasts == Lasts.Until("yourNextTurnEnd")) {
            Rider.DamageAtItsTurnEnd(modifier.dealt.dice, modifier.dealt.type)
        } else {
            tellAt("duration", "duration")
        }
        Still -> endsWith?.let { Rider.HeldStill(it) } ?: tellAt("modifier", "actionLimit")
        null -> null
    }
    rider?.takeIf { allPlayed }
}

// A modifier a failed save leaves, before its time and tie are read.
private sealed interface LeftModifier

private class Later(val dealt: DiceDamage) : LeftModifier

private data object Still : LeftModifier

private val MODIFIER_LEFT: Reads<LeftModifier> = kinded(
    mapOf("lingeringDamage" to { lingering()?.let(::Later) }, "actionLimit" to { heldStill() }),
    KnownKinds.modifiers,
)

// A Speed of 0 and no other limit.
private fun Keys.heldStill(): LeftModifier? {
    val none = optional("speed", Values.oneOf(mapOf("none" to Unit), setOf("half", "double")))
    if (!has("speed")) tellWhole("actionLimit")
    val other = tells {
        notPlayed(*KnownKeys.actionLimit.without("speed"))
        notPlayedWhenTrue(*KnownKeys.actionLimitWhenTrue)
    }
    return if (none != null && !other) Still else null
}
