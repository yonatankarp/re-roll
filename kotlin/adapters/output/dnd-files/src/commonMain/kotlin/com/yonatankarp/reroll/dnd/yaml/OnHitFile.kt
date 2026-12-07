package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Attack.OnHit

private val NEXT_TURN_END = Lasts.Until("yourNextTurnEnd")

/**
 * What a hit of a spell attack leaves on its target, as the rules play it: the next attack roll against it before its
 * caster's next turn ends has Advantage, or damage of dice alone once, at the end of its next turn. Any other effect is
 * told and left off, and the spell plays without it.
 */
internal val ON_HIT: Reads<OnHit> = kinded(mapOf("modifier" to { modifierEffect(HIT_MODIFIER) }), KnownKinds.effects)

private val HIT_MODIFIER: Reads<(Lasts) -> OnHit?> = kinded(
    mapOf(
        "advantage" to { openToTheNextAttack() },
        "lingeringDamage" to { damageAtItsTurnEnd() },
    ),
    KnownKinds.modifiers,
)

private fun Keys.openToTheNextAttack(): ((Lasts) -> OnHit?)? {
    val against = required("on", Values.oneOf(mapOf("attacksAgainst" to Unit), setOf("attacks", "saves", "checks")))
    val once = optional("once", Values.trueOrFalse) == true
    val other = tells {
        notPlayed("ability", "conditions", "skills", "with")
        notPlayedWhenTrue("magical", "casterOnly", "spellAttacks", "halfMove")
    }
    if (against != null && !once) tellWhole("advantage")
    return if (against != null && once && !other) untilItsNextTurnEnds(OnHit.OpenToTheNextAttack) else null
}

private fun Keys.damageAtItsTurnEnd(): ((Lasts) -> OnHit?)? {
    val atTheEnd = required("when", Values.oneOf(mapOf("turnEnd" to Unit), setOf("turnStart")))
    val damage = required("damage", every(DICE_DAMAGE))
    val once = optional("once", Values.trueOrFalse) == true
    val other = tells { notPlayed("near", "save") }
    if (damage != null && damage.size != 1) tellAt("damage", "damage")
    if (atTheEnd != null && !once) tellWhole("lingeringDamage")
    val dealt = damage?.singleOrNull()
    return if (atTheEnd != null && dealt != null && once && !other) {
        untilItsNextTurnEnds(OnHit.DamageAtItsTurnEnd(dealt.dice, dealt.type))
    } else {
        null
    }
}

// What a hit leaves, which lasts until its caster's next turn ends, and nothing for any other duration.
private fun untilItsNextTurnEnds(onHit: OnHit): (Lasts) -> OnHit? = { lasts -> onHit.takeIf { lasts == NEXT_TURN_END } }
