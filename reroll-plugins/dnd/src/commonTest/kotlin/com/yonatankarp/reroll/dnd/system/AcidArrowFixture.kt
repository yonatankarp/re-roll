package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Acid Arrow: the wizard's level 2 spell attack (+5 at level 3, +6 at level 5), 4d4 Acid on a hit and 2d4 more at the
// end of the target's next turn, half the 4d4 on a miss, 1d4 more to each for each slot level above 2. The wizard on
// 5,9, a goblin warrior (Armor Class 15) on 5,1, 40 feet off.

/** The [wizard], level 3 unless the test says otherwise, facing a goblin with [goblinHp] Hit Points on 5,1, and the [others]. */
fun theWizardAimingAcid(wizard: Actor = aWizard(3), goblinHp: Int = 10, vararg others: Pair<Actor, Square>): DndState =
    anArena(wizard to Square(5, 9), aGoblin(hp = goblinHp) to Square(5, 1), *others)

/** The player casting Acid Arrow at the goblin, with a slot of [slot] when one is named. */
fun castingAcidArrowAtTheGoblin(slot: Int? = null): DndFrame = casting(
    TurnChoice.Use(CAST_ACID_ARROW, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt), slot?.let(Spell.Level::of)),
)

/** What casting Acid Arrow with a slot of [slot] spends of the player's turn: its action, the slot and the turn's slot. */
fun acidArrowPaid(slot: Int = 2): List<Occurrence<DndEvent>> =
    listOf(Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), slotSpent(slot), THE_TURNS_SLOT)

/** The player's Acid Arrow rolled [natural] for [total] at the goblin, with [outcome]. */
fun acidArrowRolled(natural: Int, total: Int, outcome: AttackOutcome) =
    reported(ActorId.PLAYER, CAST_ACID_ARROW, natural, total, GOBLIN, 15, outcome)

/** The acid Acid Arrow leaves on the goblin, its [dice] at the end of its next turn. */
fun acidOnTheGoblin(dice: String = "2d4"): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.EffectAdded(GOBLIN, acidFrom(dice = dice)))
