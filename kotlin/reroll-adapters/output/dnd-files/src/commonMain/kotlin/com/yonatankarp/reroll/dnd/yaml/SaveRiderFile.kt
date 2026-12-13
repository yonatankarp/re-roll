package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val ITS_NEXT_TURN_END = Lasts.Until("itsNextTurnEnd")

/**
 * What a failed save against a damaging spell leaves on the creature besides the damage, as the rules play it: its next
 * attack roll before the end of its own next turn has Disadvantage. Any other effect is told and left off, and the
 * spell plays without it.
 */
internal val SAVE_RIDER: Reads<Rider> = kinded(mapOf("modifier" to { modifierEffect(FAIL_MODIFIER) }), KnownKinds.effects)

private val FAIL_MODIFIER: Reads<(Lasts) -> Rider?> = kinded(mapOf("disadvantage" to { hampered() }), KnownKinds.modifiers)

// Disadvantage on its next attack roll alone; on any other roll, on every attack, or only on some, it is told.
private fun Keys.hampered(): ((Lasts) -> Rider?)? {
    val attacks = required("on", Values.oneOf(mapOf("attacks" to Unit), setOf("saves", "checks", "attacksAgainst")))
    val once = optional("once", Values.trueOrFalse) == true
    val other = tells {
        notPlayed("ability", "attackers", "skills", "except")
        notPlayedWhenTrue("spells", "casterOnly", "ranged", "spellAttacks", "weapon", "concentration", "casterSpells", "opportunity")
    }
    if (attacks != null && !once) tellWhole("disadvantage")
    return if (attacks != null && once && !other) {
        { lasts -> Rider.DisadvantageOnItsNextAttack.takeIf { lasts == ITS_NEXT_TURN_END } }
    } else {
        null
    }
}
