package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.DISSONANT_WHISPERS
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Dissonant Whispers in the wizard pregen's hands, as its only levelled spell: a foe within 60 feet makes a Wisdom save
// against DC 13 (a goblin warrior adds -1), taking 3d6 Psychic and fleeing from the wizard with its Reaction, as far
// away as its 30 feet take it, on a failure, half on a success.

const val DISSONANT_WHISPERS_KEY = "spell:srd52:spell/dissonant-whispers"

/** The wizard pregen as the player at [level], knowing Dissonant Whispers as its only levelled spell. */
fun aWhisperingWizard(level: Int = 1): Actor =
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(level, levelled = listOf(DISSONANT_WHISPERS)).built())

/** The whispering wizard on [at] taking its turn first, among [others]. */
fun theWhisperingWizardOn(at: Square, vararg others: Pair<Actor, Square>, wizard: Actor = aWhisperingWizard()): DndState =
    anArena(wizard to at, *others)

/** A goblin warrior of 30 Hit Points, which 3d6 does not drop. */
fun aSturdyGoblin(id: ActorId = GOBLIN): Actor = aGoblin(id, hp = 30)

/** The player casting Dissonant Whispers at the goblin, with a higher [slot] when one is named. */
fun whispersAtTheGoblin(slot: Int? = null): DndFrame = castingAt(DISSONANT_WHISPERS.id, GOBLIN, slot)

/** The goblin's Wisdom save against the wizard's Dissonant Whispers, rolled [natural] for a [total]. */
fun theGoblinSavingAgainstWhispers(natural: Int, total: Int): Occurrence<DndEvent> =
    Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 13, natural, total))

/** The goblin taking [amount] Psychic. */
fun theGoblinTakingPsychic(amount: Int): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(GOBLIN, amount, critical = false, massive = false, type = DamageType.Psychic))

/** The goblin spending its Reaction. */
val THE_GOBLINS_REACTION_SPENT: DndEvent = DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Reaction)

/** The goblin spending its Reaction and fleeing to [square] through [path]. */
fun theGoblinFleeingTo(square: Square, path: List<Square>): List<Occurrence<DndEvent>> =
    listOf(Occurrence.Own(THE_GOBLINS_REACTION_SPENT), Occurrence.Own(DndEvent.Moved(GOBLIN, square, 0, path)))

/** What a cast of Dissonant Whispers at the goblin does on dice showing [faces]: each save, the damage, and any flight. */
fun DndState.whispering(vararg faces: Int, slot: Int? = null): List<Occurrence<DndEvent>> =
    played(whispersAtTheGoblin(slot), *faces).events.filter { occurrence ->
        val event = (occurrence as? Occurrence.Own)?.event
        event is DndEvent.RollReported || event is DndEvent.Damaged || event is DndEvent.Moved || event == THE_GOBLINS_REACTION_SPENT
    }

/** Where the goblin flees to, if anywhere, and the Reaction it spends to. */
fun DndState.fleeingOf(vararg faces: Int): List<Occurrence<DndEvent>> =
    whispering(*faces).filter { occurrence ->
        val event = (occurrence as? Occurrence.Own)?.event
        event is DndEvent.Moved || event == THE_GOBLINS_REACTION_SPENT
    }
