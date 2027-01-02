package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val ITS_NEXT_TURN_END = Lasts.Until("itsNextTurnEnd")

/**
 * What a failed save against a damaging spell leaves on the creature besides the damage, as the rules play it: its next
 * attack roll before the end of its own next turn has Disadvantage, it is pushed straight away from the caster, it
 * flees from the caster with its Reaction, or it returns to its true form (`revertShape`). Any other effect is told and
 * left off, and the spell plays without it.
 */
internal val SAVE_RIDER: Reads<Rider> = kinded(
    mapOf(
        "modifier" to { modifierEffect(FAIL_MODIFIER) },
        "forcedMove" to { pushed() },
        "reactionMove" to { fled() },
        "revertShape" to { Rider.RevertsShape },
    ),
    KnownKinds.effects,
)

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

private val FAIL_MODIFIER: Reads<(Lasts) -> Rider?> = kinded(
    mapOf(
        "disadvantage" to {
            if (hampersOnce()) { lasts -> Rider.DisadvantageOnItsNextAttack.takeIf { lasts == ITS_NEXT_TURN_END } } else null
        },
    ),
    KnownKinds.modifiers,
)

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
