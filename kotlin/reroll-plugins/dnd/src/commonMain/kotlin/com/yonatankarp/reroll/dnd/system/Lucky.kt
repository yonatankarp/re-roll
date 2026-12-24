package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence

// Spending a Luck Point for Advantage on a D20 Test, chosen before the roll.

/** The first of [this] creature's features that lets it spend a Luck Point on a [test], with a point left; none otherwise. */
internal fun Actor.luckyAt(test: Passive.Lucky.Test, rulebook: Rulebook): Passive.Lucky? =
    build?.passives.orEmpty().filterIsInstance<Passive.Lucky>().firstOrNull { test in it.tests && hasUseLeft(it.spends, rulebook) }

/**
 * What comes before [bearer]'s [test] that [roll] makes, where the roll [matters] (it has no Advantage already, and is
 * made at all): the player is asked whether to spend a Luck Point; a companion spends one on a save and never on a
 * check. Nothing once [roll] has been asked, where the bearer has no point to spend, or for a monster: the roll is then
 * made as it is.
 */
internal fun Actor.beforeTheRoll(roll: DndFrame.Lucked, test: Passive.Lucky.Test, matters: Boolean, rulebook: Rulebook): Next<DndFrame, DndResume>? {
    if (roll.luck != null || !matters) return null
    val lucky = luckyAt(test, rulebook) ?: return null
    return when {
        id == ActorId.PLAYER -> {
            val offer = LuckOffer(id, test, roll, usesLeft(lucky.spends, rulebook))
            Next.Ask(Decision("dnd5.5e:luck:player:${test.key}", id, offer.prompt, offer.options, offer))
        }
        side == Actor.Side.Party -> Next.Run(roll.lucked(if (test == Passive.Lucky.Test.Save) Luck.Spent else Luck.Declined))
        else -> null
    }
}

/**
 * Whether [this] creature spends a Luck Point on a [test] it chose [luck] for: only where it chose to spend one and has
 * one left for that test. A point chosen with none left (a save made after the last was spent, a step marked for a
 * creature without Lucky) is let pass and the roll is made as it is, as though declined.
 */
internal fun Actor.spendsLuck(luck: Luck?, test: Passive.Lucky.Test, rulebook: Rulebook): Boolean = when (luck) {
    Luck.Spent -> luckyAt(test, rulebook) != null
    Luck.Declined, null -> false
}

/** The Luck Point [this] creature spends on a [test] it chose [luck] for ([spendsLuck]): none for one it does not. */
internal fun Actor.luckSpent(luck: Luck?, test: Passive.Lucky.Test, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val lucky = luckyAt(test, rulebook)?.takeIf { spendsLuck(luck, test, rulebook) } ?: return emptyList()
    return listOf(Occurrence.Own(DndEvent.ResourceSpent(id, Actor.Resource.of(lucky.spends.name), 1)))
}

private val Passive.Lucky.Test.key: String get() = when (this) {
    Passive.Lucky.Test.Save -> "save"
    Passive.Lucky.Test.Check -> "check"
}

private val LuckOffer.prompt: String get() {
    val roll = when (test) {
        Passive.Lucky.Test.Save -> "saving throw"
        Passive.Lucky.Test.Check -> "ability check"
    }
    return "Spend a Luck Point for Advantage on this $roll? $left left."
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

/** The policy's answer to a Luck Point: spent on a save, never on a check. */
internal fun luckPolicy(offer: LuckOffer) = when (offer.test) {
    Passive.Lucky.Test.Save -> LuckOffer.SPEND.id
    Passive.Lucky.Test.Check -> LuckOffer.DECLINE.id
}
