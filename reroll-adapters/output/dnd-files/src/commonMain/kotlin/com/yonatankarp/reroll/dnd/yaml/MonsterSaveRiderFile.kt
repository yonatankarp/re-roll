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
