package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence

// Spending a Luck Point for Advantage on a D20 Test, or for Disadvantage on a foe's attack roll, chosen before the roll.

/** The first of [this] creature's features that lets it spend a Luck Point on a [test], with a point left; none otherwise. */
internal fun Actor.luckyAt(test: Passive.Lucky.Test, rulebook: Rulebook): Passive.Lucky? =
    build?.passives.orEmpty().filterIsInstance<Passive.Lucky>().firstOrNull { test in it.tests && hasUseLeft(it.spends, rulebook) }

/**
 * What comes before [bearer]'s [test] that [roll] makes, where the roll [matters] (a point would change its edge, and it
 * is made at all): the player is asked whether to spend a Luck Point; a companion spends one where it [spends] (on a
 * save, never on a check or its own attack). Nothing once [roll] has been asked, where the bearer has no point to
 * spend, or for a monster: the roll is then made as it is.
 */
internal fun Actor.beforeTheRoll(
    roll: DndFrame.Lucked,
    test: Passive.Lucky.Test,
    matters: Boolean,
    rulebook: Rulebook,
    spends: Boolean = test == Passive.Lucky.Test.Save,
): Next<DndFrame, DndResume>? {
    if (roll.luck != null || !matters) return null
    val lucky = luckyAt(test, rulebook) ?: return null
    return when {
        id == ActorId.PLAYER -> {
            val offer = LuckOffer(id, test, roll, usesLeft(lucky.spends, rulebook))
            Next.Ask(Decision("dnd5.5e:luck:player:${test.key}", id, offer.prompt, offer.options, offer))
        }
        side == Actor.Side.Party -> Next.Run(roll.lucked(if (spends) test.spent else Luck.Declined))
        else -> null
    }
}

/** The Luck Point [this] creature spends on a [test] it chose to spend one on: none for one that did not. */
internal fun Actor.luckSpent(luck: Luck?, test: Passive.Lucky.Test, rulebook: Rulebook): List<Occurrence<DndEvent>> = when (luck) {
    Luck.Spent, Luck.Imposed -> {
        val lucky = checkNotNull(luckyAt(test, rulebook)) { "${id.value} has no Luck Point to spend" }
        listOf(Occurrence.Own(DndEvent.ResourceSpent(id, Actor.Resource.of(lucky.spends.name), 1)))
    }
    Luck.Declined, null -> emptyList()
}

/** What a point spent on this test is: Disadvantage imposed on a foe's attack roll, or Advantage on the bearer's own roll. */
private val Passive.Lucky.Test.spent: Luck get() = if (this == Passive.Lucky.Test.Attacked) Luck.Imposed else Luck.Spent

private val Passive.Lucky.Test.key: String get() = when (this) {
    Passive.Lucky.Test.Save -> "save"
    Passive.Lucky.Test.Check -> "check"
    Passive.Lucky.Test.Attack -> "attack"
    Passive.Lucky.Test.Attacked -> "attacked"
}

private val LuckOffer.prompt: String get() = when (test) {
    Passive.Lucky.Test.Save -> "Spend a Luck Point for Advantage on this saving throw? $left left."
    Passive.Lucky.Test.Check -> "Spend a Luck Point for Advantage on this ability check? $left left."
    Passive.Lucky.Test.Attack -> "Spend a Luck Point for Advantage on this attack roll? $left left."
    Passive.Lucky.Test.Attacked -> "A foe makes an attack roll against you. Spend a Luck Point to give it Disadvantage? $left left."
}

/**
 * What comes before [frame]'s choice is taken, where it rolls a D20 Test a Luck Point may go on: a Death Saving Throw,
 * which a dying creature makes though it is Incapacitated, and the check to escape a grapple or break free of what
 * holds it, where it has no Advantage already. Nothing is paid until it is answered.
 */
internal fun DndState.luckBefore(frame: DndFrame.TakeAction, rulebook: Rulebook): Next<DndFrame, DndResume>? {
    val actor = actors.getValue(frame.actor)
    val choice = frame.choice
    if (choice == TurnChoice.DeathSave) return actor.beforeTheRoll(frame, Passive.Lucky.Test.Save, matters = true, rulebook)
    val breakingFree = choice as? TurnChoice.BreakFree
    val skill = breakingFree?.skill ?: if (choice is TurnChoice.Escape) actor.escapeSkill(rulebook) else return null
    return actor.beforeTheRoll(frame, Passive.Lucky.Test.Check, !actor.checksWithAdvantage(skill.ability, skill), rulebook)
}

/**
 * The policy's answer to a Luck Point: spent on a save, never on a check or the bearer's own attack, and on a foe's
 * attack roll only once it is worth it ([worthImposing]).
 */
internal fun luckPolicy(offer: LuckOffer, state: DndState, rulebook: Rulebook) = when (offer.test) {
    Passive.Lucky.Test.Save -> LuckOffer.SPEND.id
    Passive.Lucky.Test.Check, Passive.Lucky.Test.Attack -> LuckOffer.DECLINE.id
    Passive.Lucky.Test.Attacked -> {
        val attack = offer.roll as? DndFrame.AttackRoll
        val worth = attack != null && state.attackAimed(attack, rulebook)?.let { state.worthImposing(it, rulebook) } == true
        if (worth) LuckOffer.SPEND.id else LuckOffer.DECLINE.id
    }
}

/**
 * Whether a point is worth spending to give the [aimed] attack Disadvantage: its target is at half its Hit Points or
 * fewer, or the attacker has Advantage on it.
 */
internal fun DndState.worthImposing(aimed: AttackAimed, rulebook: Rulebook): Boolean =
    aimed.target.hp * 2 <= aimed.target.maxHp(rulebook) || EdgeRule.favoured(aimed.roll)

/**
 * What comes before [frame]'s attack roll, made as [aimed]: the attacker's Luck Point for Advantage where nothing gives
 * it Advantage already, then, where the attacker has none to spend, its target's to give it Disadvantage where nothing
 * gives it Disadvantage already, the attacker being a foe of it. One point at most is asked about for one roll.
 * shortcut: where the attacker spends or declines a point, its target is not asked as well (weaker; no fight has two
 * creatures with Lucky on either side of one roll).
 */
internal fun DndState.luckBefore(frame: DndFrame.AttackRoll, aimed: AttackAimed, rulebook: Rulebook): Next<DndFrame, DndResume>? {
    val attacker = aimed.attacking
    if (attacker.luckyAt(Passive.Lucky.Test.Attack, rulebook) != null) {
        return attacker.beforeTheRoll(frame, Passive.Lucky.Test.Attack, !EdgeRule.favoured(aimed.roll), rulebook, spends = false)
    }
    val target = aimed.target
    val matters = target.side != attacker.side && !target.isIncapacitated && !EdgeRule.hampered(aimed.roll)
    return target.beforeTheRoll(frame, Passive.Lucky.Test.Attacked, matters, rulebook, spends = worthImposing(aimed, rulebook))
}

/**
 * The Luck Point spent on an attack roll by [attacker] at [target]: the attacker's for Advantage ([Luck.Spent]), or the
 * target's for Disadvantage ([Luck.Imposed]); none where none was spent.
 */
internal fun DndState.luckSpentOn(luck: Luck?, attacker: ActorId, target: ActorId, rulebook: Rulebook): List<Occurrence<DndEvent>> = when (luck) {
    Luck.Spent -> actors.getValue(attacker).luckSpent(luck, Passive.Lucky.Test.Attack, rulebook)
    Luck.Imposed -> actors.getValue(target).luckSpent(luck, Passive.Lucky.Test.Attacked, rulebook)
    Luck.Declined, null -> emptyList()
}
