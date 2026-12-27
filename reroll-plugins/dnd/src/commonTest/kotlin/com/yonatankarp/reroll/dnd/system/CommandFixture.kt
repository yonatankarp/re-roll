package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.COMMAND
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.event.Occurrence

// Command: a level 1 spell of 60 feet whose foe makes a Wisdom save against the caster's spell save DC (13 for the
// cleric at level 1; a goblin warrior adds -1) or follows the command its caster then picks on its next turn: to halt,
// taking no action or Bonus Action and not moving until that turn ends, or to grovel, falling Prone and then halting.
// The cleric knowing it and Bless on 5,5, a goblin 20 feet north on 5,1 and another on 9,1.

const val COMMAND_KEY = "spell:srd52:spell/command"

/** Command as the source of what it leaves. */
val COMMANDING: ActiveEffect.Source = ActiveEffect.Source.of(COMMAND_KEY)

val HALT = Spell.Resolution.Save.OnFail.Commanded.Command.Halt
val GROVEL = Spell.Resolution.Save.OnFail.Commanded.Command.Grovel

/** The cleric pregen at level 1 knowing Command and Bless for its levelled spells. */
fun aCommandingCleric(): Actor = thePlayer(SRD_CLERIC).copy(build = clericPregen(1, levelled = listOf(COMMAND, BLESS)).built())

/** The cleric on 5,5 facing a goblin on 5,1 and another on 9,1, in [order], on [whose] turn. */
fun theClericFacingAGoblin(
    goblin: Actor = aGoblin(),
    order: List<ActorId> = listOf(ActorId.PLAYER, GOBLIN, GOBLIN_2),
    whose: ActorId = ActorId.PLAYER,
): DndState {
    val placed = mapOf(
        ActorId.PLAYER to (aCommandingCleric() to Square(5, 5)),
        GOBLIN to (goblin to Square(5, 1)),
        GOBLIN_2 to (aGoblin(GOBLIN_2) to Square(9, 1)),
    )
    return anArena(*order.map(placed::getValue).toTypedArray()).atTurnOf(whose)
}

/** The player casting Command at the goblin. */
val COMMAND_AT_THE_GOBLIN: DndFrame = castingAt(COMMAND.id, GOBLIN)

/** The cleric's choice of command for the goblin, which failed its save. */
val CHOOSING_THE_GOBLINS_COMMAND = ChooseCommand(ActorId.PLAYER, COMMAND.id, GOBLIN, listOf(HALT, GROVEL))

/** The decision asking the cleric for the goblin's command. */
val THE_GOBLINS_COMMAND_ASKED: Decision<DndFrame, DndResume> = Decision(
    "dnd5.5e:option:goblin", ActorId.PLAYER, "Which effect on goblin?", CHOOSING_THE_GOBLINS_COMMAND.options,
    CHOOSING_THE_GOBLINS_COMMAND,
)

/** The goblin given [command] by the cleric. */
fun theGoblinGiven(command: Spell.Resolution.Save.OnFail.Commanded.Command): DndFrame =
    DndFrame.GiveCommand(ActorId.PLAYER, COMMAND.id, GOBLIN, command)

/** The goblin halted by the cleric until its turn in [round] ends. */
fun halted(round: Int = 1) = ActiveEffect(
    COMMANDING, ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Halted), ActiveEffect.Lasts.UntilEnded,
    ActiveEffect.RunsOut(GOBLIN, round, atItsTurnEnd = true),
)

/** The cleric's halt on the goblin ended, as its turn ends. */
val THE_HALT_ENDED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.HaltEnded(GOBLIN, ActorId.PLAYER))

/** The goblin grovelling, Prone until it stands. */
val GROVELLING = ActiveEffect(COMMANDING, ActorId.PLAYER, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded)

/** The goblin's Wisdom save against the cleric's Command, rolled [natural] for a [total]. */
fun theGoblinSavingAgainstCommand(natural: Int, total: Int): Occurrence<DndEvent> =
    Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 13, natural, total))

/** What casting Command spends of the player's turn, as any level 1 spell's: its action, the slot and the turn's slot. */
val COMMAND_PAID: List<Occurrence<DndEvent>> = SLEEP_PAID
