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
 * attack roll against it has Advantage, it regains no Hit Points, or it has a condition; damage of dice alone once, at
 * the end of its next turn; or no Opportunity Attacks until its own next turn starts. Any other effect is told and left off, and the spell
 * plays without it.
 */
internal val ON_HIT: Reads<OnHit> = kinded(
    mapOf("modifier" to { modifierEffect(HIT_MODIFIER) }, "applyCondition" to { afflicting() }),
    KnownKinds.effects,
)

// A condition given until the caster's next turn ends, with nothing else to how it lasts or ends; else it is told.
private fun Keys.afflicting(): OnHit? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val lasts = optional("duration", LASTS)
    val other = tells {
        notPlayed(
            "repeatSave", "shake", "endsOnDamage", "saveOnDamage", "cantStand", "secondFailure", "endSave", "hpAtMost",
            "hpAbove", "option", "flee", "actionSave", "escape", "failExhaustion", "clings", "web", "maxSize", "endsOnSpell",
            "endsOn", "endsInLight", "untilIncapacitated", "casterIncapacitated", "banish", "immuneWith", "endsWith", "escapeDc",
        )
    }
    if (!has("duration")) tellWhole("applyCondition")
    if (lasts != null && lasts != NEXT_TURN_END) tellAt("duration", "duration")
    return if (condition != null && lasts == NEXT_TURN_END && !other) OnHit.Afflicts(condition) else null
}

private val HIT_MODIFIER: Reads<(Lasts) -> OnHit?> = kinded(
    mapOf(
        "advantage" to { openToTheNextAttack() },
        "lingeringDamage" to { damageAtItsTurnEnd() },
        "noHealing" to { untilItsNextTurnEnds(OnHit.NoHealing) },
        "actionLimit" to { noOpportunityAttacks() },
    ),
    KnownKinds.modifiers,
)

private fun Keys.openToTheNextAttack(): ((Lasts) -> OnHit?)? = if (opensOnce()) untilItsNextTurnEnds(OnHit.OpenToTheNextAttack) else null

private fun Keys.damageAtItsTurnEnd(): ((Lasts) -> OnHit?)? =
    lingering()?.let { dealt -> untilItsNextTurnEnds(OnHit.DamageAtItsTurnEnd(dealt.dice, dealt.type)) }

/**
 * Whether an `advantage` modifier is on the next attack roll against the creature alone (`on: attacksAgainst`, `once`),
 * as the rules play it; on its own rolls, on every attack against it, or with any other piece, it is told.
 */
internal fun Keys.opensOnce(): Boolean {
    val against = required("on", Values.oneOf(mapOf("attacksAgainst" to Unit), setOf("attacks", "saves", "checks")))
    val once = optional("once", Values.trueOrFalse) == true
    val other = tells {
        notPlayed(*KnownKeys.advantage)
        notPlayedWhenTrue(*KnownKeys.advantageWhenTrue.without("once"))
    }
    if (against != null && !once) tellWhole("advantage")
    return against != null && once && !other
}

/**
 * The damage of a `lingeringDamage` modifier, as the rules play it: one damage of dice alone, dealt once at the end of the
 * creature's turn. Damage at the start of its turn, every turn, near it or with a save, is told, and there is none.
 */
internal fun Keys.lingering(): DiceDamage? {
    val atTheEnd = required("when", Values.oneOf(mapOf("turnEnd" to Unit), setOf("turnStart")))
    val damage = required("damage", every(DICE_DAMAGE))
    val once = optional("once", Values.trueOrFalse) == true
    val other = tells { notPlayed("near", "save") }
    if (damage != null && damage.size != 1) tellAt("damage", "damage")
    if (atTheEnd != null && !once) tellWhole("lingeringDamage")
    return damage?.singleOrNull()?.takeIf { atTheEnd != null && once && !other }
}

// A limit on its actions read as no Opportunity Attacks, with every other limit told; one with none is told whole.
private fun Keys.noOpportunityAttacks(): ((Lasts) -> OnHit?)? {
    val barred = optional("noOpportunityAttacks", Values.trueOrFalse)
    if (barred == false) refuse("noOpportunityAttacks", Problem.NotOneOf(listOf("true")))
    if (barred == null) tellWhole("actionLimit")
    val other = tells {
        notPlayed(*KnownKeys.actionLimit)
        notPlayedWhenTrue(*KnownKeys.actionLimitWhenTrue.without("noOpportunityAttacks"))
    }
    return if (barred == true && !other) { lasts -> OnHit.NoOpportunityAttacks.takeIf { lasts == ITS_NEXT_TURN_START } } else null
}

// What a hit leaves, which lasts until its caster's next turn ends, and nothing for any other duration.
private fun untilItsNextTurnEnds(onHit: OnHit): (Lasts) -> OnHit? = { lasts -> onHit.takeIf { lasts == NEXT_TURN_END } }
