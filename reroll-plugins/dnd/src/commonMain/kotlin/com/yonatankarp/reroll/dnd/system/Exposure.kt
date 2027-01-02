package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.environment.Exposure
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.exhaustionEvents
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// A scene's environment: the party is in its effects from now on, and the time it spends in them asks their saves.

/** The party put in [environment]'s effects, then each effect's exposure for the time spent in it, effect by effect. */
internal fun DndState.environmentEntered(
    environment: DndEffect.Environment,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val entered = Occurrence.Own(DndEvent.EnvironmentEntered(environment.effects))
    return environment.effects.fold(listOf<Occurrence<DndEvent>>(entered)) { events, id ->
        val exposure = rulebook.environment(id).exposure ?: return@fold events
        val periods = when (exposure.every) {
            Exposure.Every.Hour -> environment.hours
            Exposure.Every.Minute -> environment.minutes
        }
        events + afterOwn(events).exposedTo(exposure, periods, rulebook, dice)
    }
}

/**
 * The saves of [periods] spent exposed: each living character of the party in turn, unless it resists or is immune to
 * the damage the exposure names, makes one for each period past its grace, as long as it has fewer levels of
 * Exhaustion than the exposure gives, each against the DC as it rises, and each on the character as the last left it.
 */
private fun DndState.exposedTo(exposure: Exposure, periods: Int, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> =
    actors.values.filter { it.side == Actor.Side.Party && it.monster == null && !it.isDead }.flatMap { member ->
        val resisted = exposure.resisted
        if (resisted != null && member.damageResponse(rulebook).resistsOrIsImmuneTo(resisted)) return@flatMap emptyList()
        val grace = if (exposure.constitutionGrace) member.constitutionScore(rulebook) else 0
        val events = mutableListOf<Occurrence<DndEvent>>()
        var now = member
        for (period in grace until periods) {
            if (now.exhaustion.levels >= exposure.mostExhaustion) break
            val dc = (exposure.dc.value + exposure.dcStep.toLong() * period).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val save = now.rollSave(exposure.ability, Dc.of(dc), this, rulebook, dice)
            events += save.events.map { Occurrence.Own(it) }
            if (!save.saved) {
                events += now.exhaustionEvents(1)
                now = afterOwn(events).actors.getValue(member.id)
            }
        }
        events
    }

// A character's Constitution score, its form's in a form; a creature with no character has none to count.
private fun Actor.constitutionScore(rulebook: Rulebook): Int =
    if (build == null) 0 else numbers(rulebook).abilities[Ability.Constitution].value
