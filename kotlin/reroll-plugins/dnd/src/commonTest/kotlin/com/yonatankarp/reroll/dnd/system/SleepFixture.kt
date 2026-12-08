package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Sleep: the wizard's level 1 spell, a sphere of 5 feet within 60 feet whose foes each make a Wisdom save against its
// spell save DC (13 at level 1; a goblin warrior adds -1) or are Incapacitated while it concentrates, a minute at most,
// until damage or a shake ends it; a second failed save, at the end of the sleeper's turn, leaves it Unconscious. The
// wizard on 5,9, a goblin on 5,1 and another on 6,1.

/** Sleep as the source of what it leaves. */
val SLEEPING: ActiveEffect.Source = ActiveEffect.Source.of(SLEEP_KEY)

/** The wizard, 40 feet south of a goblin on 5,1 with another goblin beside it on 6,1, on [terrain]. */
fun theWizardFacingTheSleepyGoblins(
    wizard: Actor = aWizard(1),
    goblin: Actor = aGoblin(),
    other: Pair<Actor, Square> = aGoblin(GOBLIN_2) to Square(6, 1),
    round: Int = 1,
    terrain: Terrain = openGround(30, 30),
): DndState = anArena(wizard to Square(5, 9), goblin to Square(5, 1), other, terrain = terrain).inRound(round)

/** The same fight in [round], still on the turn of the first in the order. */
fun DndState.inRound(round: Int): DndState = atTurnOf(checkNotNull(combat).order.first(), round)

/** The same fight on [actor]'s turn in [round]. */
fun DndState.atTurnOf(actor: ActorId, round: Int = 1): DndState {
    val combat = checkNotNull(combat)
    return DndState(actors.values.toList(), gold, difficulty, combat.at(combat.order.indexOf(actor), round), revealed = revealed)
}

/** The player casting Sleep, its area aimed next. */
val CASTING_SLEEP: DndFrame = castingSpell(SLEEP.id, TurnChoice.Cast.Aim.Area)

/** The player's Sleep aimed at [square]. */
fun sleepAimedAt(square: Square): DndFrame = DndFrame.CastInArea(ActorId.PLAYER, SLEEP.id, null, square)

/**
 * What a failed save against the level 1 wizard's Sleep leaves: Incapacitated until a minute on from the first round,
 * saving again against [dc] (13).
 */
fun putToSleep(caster: ActorId = ActorId.PLAYER, runsOut: ActiveEffect.RunsOut? = ActiveEffect.RunsOut(caster, 11), dc: Int = 13) =
    ActiveEffect(
        SLEEPING, caster, ActiveEffect.What.Has(Condition.Incapacitated), ActiveEffect.Lasts.WhileConcentrating, runsOut,
        endsOnDamage = true, shaken = true,
        repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(dc), Condition.Unconscious),
    )

/** What a second failed save leaves: Unconscious while the wizard concentrates, until damage or a shake ends it. */
fun sleepingSoundly(caster: ActorId = ActorId.PLAYER) = ActiveEffect(
    SLEEPING, caster, ActiveEffect.What.Has(Condition.Unconscious), ActiveEffect.Lasts.WhileConcentrating,
    endsOnDamage = true, shaken = true,
)

/** [goblin]'s Wisdom save against the wizard's Sleep, rolled [natural] for a [total]. */
fun aGoblinSavingAgainstSleep(goblin: ActorId, natural: Int, total: Int): Occurrence<DndEvent> =
    Occurrence.Own(aSave(goblin, Ability.Wisdom, 13, natural, total))

/** [goblin] put to sleep. */
fun fallingAsleep(goblin: ActorId, runsOut: ActiveEffect.RunsOut? = ActiveEffect.RunsOut(ActorId.PLAYER, 11)): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.EffectAdded(goblin, putToSleep(runsOut = runsOut)))

/** What casting Sleep with a level 1 slot spends of the player's turn: its action, the slot and the turn's slot. */
val SLEEP_PAID: List<Occurrence<DndEvent>> = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), slotSpent(1), THE_TURNS_SLOT,
)

/** The player beginning to concentrate on Sleep. */
val CONCENTRATING_ON_SLEEP: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, SLEEPING))
