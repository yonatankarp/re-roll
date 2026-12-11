package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Attack.OnHit
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val NEXT_TURN_END = Lasts.Until("yourNextTurnEnd")

private val ITS_NEXT_TURN_START = Lasts.Until("itsNextTurnStart")

/**
 * What a hit of a spell attack leaves on its target, as the rules play it: until its caster's next turn ends, the next
 * attack roll against it has Advantage, or it regains no Hit Points; damage of dice alone once, at the end of its next
 * turn; or no Opportunity Attacks until its own next turn starts. Any other effect is told and left off, and the spell
 * plays without it.
 */
internal val ON_HIT: Reads<OnHit> = kinded(mapOf("modifier" to { modifierEffect(HIT_MODIFIER) }), KnownKinds.effects)

private val HIT_MODIFIER: Reads<(Lasts) -> OnHit?> = kinded(
    mapOf(
        "advantage" to { openToTheNextAttack() },
        "lingeringDamage" to { damageAtItsTurnEnd() },
        "noHealing" to { untilItsNextTurnEnds(OnHit.NoHealing) },
        "actionLimit" to { noOpportunityAttacks() },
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

// A limit on its actions read as no Opportunity Attacks, with every other limit told; one with none is told whole.
private fun Keys.noOpportunityAttacks(): ((Lasts) -> OnHit?)? {
    val barred = optional("noOpportunityAttacks", Values.trueOrFalse)
    if (barred == false) refuse("noOpportunityAttacks", Problem.NotOneOf(listOf("true")))
    if (barred == null) tellWhole("actionLimit")
    val other = tells {
        notPlayed("speed", "spellFailure", "speedMax")
        notPlayedWhenTrue(
            "oneAction", "noActions", "noReactions", "noDisengage", "noDash", "oneAttack", "noSpells", "noAttacks", "dodgeOnly",
            "cantripsOnly", "oneThing",
        )
    }
    return if (barred == true && !other) { lasts -> OnHit.NoOpportunityAttacks.takeIf { lasts == ITS_NEXT_TURN_START } } else null
}

// What a hit leaves, which lasts until its caster's next turn ends, and nothing for any other duration.
private fun untilItsNextTurnEnds(onHit: OnHit): (Lasts) -> OnHit? = { lasts -> onHit.takeIf { lasts == NEXT_TURN_END } }
