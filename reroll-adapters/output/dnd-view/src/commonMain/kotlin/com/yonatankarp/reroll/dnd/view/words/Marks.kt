package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier

/** How a condition reads on a creature: "prone". */
internal val Condition.reads: String get() = name.lowercase()

/** How a tactic taken reads on a creature: "dodging". */
internal val Tactic.reads: String
    get() = when (this) {
        Tactic.Dash -> "dashing"
        Tactic.Disengage -> "disengaging"
        Tactic.Dodge -> "dodging"
        Tactic.Hide -> HIDDEN
    }

/**
 * The word an effect marks its creature with: a tactic taken, having hidden, holding its breath or suffocating, being
 * slowed, a shape taken by the name its stat block prints it by ("in wolf form"), or a condition; null for any other change, which is told by where it came from.
 */
internal val ActiveEffect.mark: String?
    get() = when (val what = what) {
        is ActiveEffect.What.Took -> what.tactic.reads
        is ActiveEffect.What.Hidden -> HIDDEN
        ActiveEffect.What.HoldingBreath -> "holding its breath"
        ActiveEffect.What.Suffocated -> "suffocating"
        is ActiveEffect.What.Has -> what.condition.reads
        is ActiveEffect.What.Changes -> when (val modifier = what.modifier) {
            Modifier.Slowed -> "slowed"
            Modifier.Halted -> "halted"
            is Modifier.Shape -> "in ${modifier.name} form"
            Modifier.NoHealing, Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks,
            Modifier.NoOpportunityAttacks, Modifier.AdvantageOnItsNextAttack, Modifier.DisadvantageOnItsNextAttack, Modifier.Vexed,
            Modifier.CannotMove,
            is Modifier.Adds, is Modifier.ArmorClassBase, is Modifier.ArmorClassBonus, is Modifier.MaxHpBonus,
            is Modifier.DamageAtTurnEnd, is Modifier.Resists, is Modifier.Marked, is Modifier.DamageBonus, is Modifier.AdvantageOnChecksWith,
            is Modifier.AdvantageOnSavesWith, Modifier.NoSpells, is Modifier.AdvantageOnSpellAttacksOf, is Modifier.SpellSaveDcBonusFor,
            is Modifier.Favored, is Modifier.DisadvantageOnChecksWith, is Modifier.RoughGround, is Modifier.Lit, is Modifier.ImmuneAfterSave, is Modifier.Form,
            -> null
        }
    }

/** What an effect is called: by where it came from, with the skill it adds to checks with, if any: "Guidance (Stealth)". */
internal fun ActiveEffect.calledBy(names: Names): String {
    val skill = ((what as? ActiveEffect.What.Changes)?.modifier as? Modifier.Adds)?.bonus?.skill
    return names.sourceOf(source) + skill?.let { " (${it.words})" }.orEmpty()
}

/** What an effect leaves its creature: its mark, or affected by what it is called. */
internal fun ActiveEffect.reads(names: Names): String = mark ?: "affected by ${calledBy(names)}"

private const val HIDDEN = "hidden"
