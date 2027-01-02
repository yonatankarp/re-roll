package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val ITS_NEXT_TURN_END = Lasts.Until("itsNextTurnEnd")

private val YOUR_NEXT_TURN_END = Lasts.Until("yourNextTurnEnd")

/**
 * What a failed save against a damaging spell leaves on the creature besides the damage, as the rules play it: its next
 * attack roll before the end of its own next turn has Disadvantage, it is pushed straight away from the caster, it
 * flees from the caster with its Reaction, it takes damage once at the end of its next turn, its Hit Point maximum falls
 * by the damage (`drainMaxHp`), or it has a condition for minutes ([given]). Any other effect is told and left off, and the spell plays without it.
 */
internal val SAVE_RIDER: Reads<Rider> = kinded<Rider>(
    mapOf(
        "modifier" to { modifierEffect(FAIL_MODIFIER) },
        "forcedMove" to { pushed() },
        "reactionMove" to { fled() },
        "drainMaxHp" to { Rider.LowersItsMaxHp },
        "applyCondition" to { given() },
    ),
    KnownKinds.effects,
).toldIfMisreadAs("drainMaxHp", "applyCondition")

// A condition but Grappled and Prone kept for whole minutes without Concentration, saved against again at the end of each of its
// turns, with no other end; any other way it is given, lasts or ends is told.
private fun Keys.given(): Rider.Gives? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val minutes = (optional("duration", LASTS) as? Lasts.Minutes)?.let { wholeMinutes(it.minutes) }
    val again = optional("repeatSave", Values.trueOrFalse) == true
    val other = tells {
        notPlayedWhenTrue("endsOnDamage", "shake", "cantStand")
        notPlayed(
            "secondFailure", "saveOnDamage", "escape", "escapeDc", "immuneWith", "endSave", "hpAtMost", "hpAbove", "option", "flee",
            "actionSave", "failExhaustion", "clings", "web", "maxSize", "endsOnSpell", "endsOn", "endsInLight", "endsWith",
            "untilIncapacitated", "casterIncapacitated", "banish",
        )
    }
    if (minutes == null) tellAt("duration", "duration")
    val kept = condition != Condition.Grappled && condition != Condition.Prone
    if (condition != null && !(kept && again)) tellWhole("applyCondition")
    return if (condition != null && kept && again && minutes != null && !other) Rider.Gives(condition, minutes) else null
}

// A move with the creature's Reaction as far away from the caster as its Speed takes it; a move toward its nearest foe,
// or of only half its Speed, is told.
private fun Keys.fled(): Rider? {
    val away = optional("away", Values.trueOrFalse) == true
    val other = tells { notPlayedWhenTrue("half") }
    if (!away) tellWhole("reactionMove")
    return Rider.FleesWithItsReaction.takeIf { away && !other }
}

/**
 * A push of a whole number of feet, at least 5, straight away from the caster, of a creature no larger than its `maxSize`
 * where one is written; a pull, a push limited by the caster's size, from an object or picked as an option, is told.
 */
internal fun Keys.pushed(): Rider.PushedAway? {
    val feet = required("feet", Values.whole(least = PUSH_LEAST))
    val away = required("direction", Values.oneOf(mapOf("away" to Unit), setOf("toward", "random")))
    val largest = optional("maxSize", Values.oneOf(Words.sizeOf))
    val other = tells {
        notPlayed("largerBy", "option")
        notPlayedWhenTrue("fromObject")
    }
    return if (feet != null && away != null && !other) Rider.PushedAway(feet, largest) else null
}

private const val PUSH_LEAST = 5

private val FAIL_MODIFIER: Reads<(Lasts) -> Rider?> = kinded<(Lasts) -> Rider?>(
    mapOf(
        "disadvantage" to {
            if (hampersOnce()) { lasts -> Rider.DisadvantageOnItsNextAttack.takeIf { lasts == ITS_NEXT_TURN_END } } else null
        },
        "lingeringDamage" to {
            lingering()?.let { later -> { lasts -> Rider.DamageAtItsTurnEnd(later.dice, later.type).takeIf { lasts == YOUR_NEXT_TURN_END } } }
        },
    ),
    KnownKinds.modifiers,
).toldIfMisreadAs("lingeringDamage")

/**
 * Whether a `disadvantage` modifier is on the creature's next attack roll alone (`on: attacks`, `once`), as the rules play
 * it; on any other roll, on every attack, or only on some, it is told.
 */
internal fun Keys.hampersOnce(): Boolean {
    val attacks = required("on", Values.oneOf(mapOf("attacks" to Unit), setOf("saves", "checks", "attacksAgainst")))
    val once = optional("once", Values.trueOrFalse) == true
    val other = tells {
        notPlayed("ability", "attackers", "skills", "except")
        notPlayedWhenTrue("spells", "casterOnly", "ranged", "spellAttacks", "weapon", "concentration", "casterSpells", "opportunity")
    }
    if (attacks != null && !once) tellWhole("disadvantage")
    return attacks != null && once && !other
}
