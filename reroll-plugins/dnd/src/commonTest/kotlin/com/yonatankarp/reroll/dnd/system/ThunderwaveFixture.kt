package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardFirstLevelKnowing
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Thunderwave in the wizard pregen's hands, as its only levelled spell: a cube of 15 feet beside the wizard, its foes
// and friends in it each making a Constitution save against DC 13 (a goblin warrior adds 0, the fighter 4), taking 2d8
// Thunder and pushed 10 feet away on a failure, half on a success. The wizard stands on 5,5.

const val THUNDERWAVE_KEY = "spell:srd52:spell/thunderwave"

/** Where the wizard stands. */
val THE_WIZARDS_SQUARE = Square(5, 5)

/** The wizard pregen's build at [level] knowing Thunderwave as its only levelled spell. */
fun aThunderingWizardsBuild(level: Int = 1) = wizardPregen(level, levelled = listOf(THUNDERWAVE)).built()

/** The wizard pregen's build at level 1 knowing Thunderwave and, of the cantrips, Fire Bolt alone. */
fun aThunderingWizardsBuildWithFireBoltOnly() =
    buildOf(wizardScores, SAGE, wizardIncrease, listOf(wizardFirstLevelKnowing(listOf(THUNDERWAVE), cantrips = listOf(FIRE_BOLT)))).built()

/** The wizard pregen as the player at [level], knowing Thunderwave, having spent [spent]. */
fun aThunderingWizard(level: Int = 1, spent: Actor.Spent = Actor.Spent.Nothing): Actor =
    thePlayer(SRD_WIZARD).copy(build = aThunderingWizardsBuild(level), spent = spent)

/** The thundering wizard on 5,5 taking its turn first, among [others]. */
fun theThunderingWizardAmong(vararg others: Pair<Actor, Square>, wizard: Actor = aThunderingWizard()) =
    anArena(wizard to THE_WIZARDS_SQUARE, *others)

/** The player casting Thunderwave, its cube aimed next, with a higher [slot] when one is named. */
fun castingThunderwave(slot: Int? = null): DndFrame = castingSpell(THUNDERWAVE.id, TurnChoice.Cast.Aim.Area, slot)

/** The player's Thunderwave, with a higher [slot] when one is named, aimed at the neighbour [square]. */
fun thunderwaveAimedAt(square: Square, slot: Int? = null): DndFrame =
    DndFrame.CastInArea(ActorId.PLAYER, THUNDERWAVE.id, slot?.let(Spell.Level::of), square)

/** [creature]'s Constitution save against the wizard's Thunderwave, rolled [natural] for a [total]. */
fun savingAgainstThunder(creature: ActorId, natural: Int, total: Int = natural): Occurrence<DndEvent> =
    Occurrence.Own(aSave(creature, Ability.Constitution, 13, natural, total))

/** [creature] taking [amount] Thunder. */
fun thundered(creature: ActorId, amount: Int): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(creature, amount, critical = false, massive = false, type = DamageType.Thunder))

/** [creature] pushed to [square] through [path]. */
fun pushed(creature: ActorId, square: Square, path: List<Square>): Occurrence<DndEvent> = Occurrence.Own(DndEvent.Moved(creature, square, 0, path))

/** What casting Thunderwave with a slot of [level] spends of the player's turn: its action, the slot and the turn's slot. */
fun thunderwavePaid(level: Int = 1): List<Occurrence<DndEvent>> = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), slotSpent(level), THE_TURNS_SLOT,
)

/** What a cast of Thunderwave aimed at [square] on d8s and d20s showing [faces] does, each save, hit and push. */
fun DndState.thundering(square: Square, vararg faces: Int, slot: Int? = null): List<Occurrence<DndEvent>> =
    played(thunderwaveAimedAt(square, slot), *faces).events.filter {
        it is Occurrence.Own && (it.event is DndEvent.RollReported || it.event is DndEvent.Damaged || it.event is DndEvent.Moved)
    }
