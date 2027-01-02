package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster.Save.Rider
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What a modifier a stat block's failed save leaves does, as the rules play it: damage once at the end of the target's
 * turn, until the end of the giver's next one (`lingeringDamage`, as [lingering] reads it). Any other time or end is
 * told.
 */
internal val LATER_DAMAGE: Reads<Rider> = Keys.map {
    required("kind", Values.text)
    val dealt = required("modifier", kinded(mapOf("lingeringDamage" to { lingering() }), KnownKinds.modifiers))
    val lasts = optional("duration", LASTS)
    notPlayed(*KnownKeys.modifierEffect.without("endsOnDamage"))
    notPlayedWhenTrue("endsOnDamage")
    if (lasts != Lasts.Until("yourNextTurnEnd")) tellAt("duration", "duration")
    if (dealt != null && allPlayed) Rider.DamageAtItsTurnEnd(dealt.dice, dealt.type) else null
}

/**
 * What hampers a creature a stat block's failed save leaves, as the rules play it (`actionLimit`): no Reactions
 * (`noReactions`), an action or a Bonus Action but not both (`oneAction`) and half its speed (`speed: half`), any of them
 * together, until the end of the target's next turn (`itsNextTurnEnd`), and only while it has a condition the same save
 * gives where it says so (`endsWith: <condition>`). Any other limit, time or end is told.
 */
internal val HAMPERED: Reads<Rider> = Keys.map {
    required("kind", Values.text)
    val by = required("modifier", kinded(mapOf("actionLimit" to { hindrances() }), KnownKinds.modifiers))
    val lasts = optional("duration", LASTS)
    val endsWith = optional("endsWith", Values.oneOf(Words.conditions))
    notPlayed(*KnownKeys.modifierEffect.without("endsOnDamage", "endsWith", "repeatSave"))
    notPlayedWhenTrue("endsOnDamage", "repeatSave")
    if (lasts != Lasts.Until("itsNextTurnEnd")) tellAt("duration", "duration")
    if (by != null && allPlayed) Rider.Hampers(by, endsWith) else null
}

private fun Keys.hindrances(): Set<Rider.Hampers.Hindrance>? {
    val halved = optional("speed", Values.oneOf(mapOf("half" to true), setOf("none", "double"))) == true
    val by = setOfNotNull(
        Rider.Hampers.Hindrance.NoReactions.takeIf { optional("noReactions", Values.trueOrFalse) == true },
        Rider.Hampers.Hindrance.OneActionOrBonusAction.takeIf { optional("oneAction", Values.trueOrFalse) == true },
        Rider.Hampers.Hindrance.HalfSpeed.takeIf { halved },
    )
    notPlayedWhenTrue(*KnownKeys.actionLimitWhenTrue.without("noReactions", "oneAction"))
    notPlayed(*KnownKeys.actionLimit.without("speed"))
    if (by.isEmpty() && allPlayed) tellWhole("actionLimit")
    return by.takeIf { it.isNotEmpty() && allPlayed }
}
