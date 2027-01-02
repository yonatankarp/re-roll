package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next

// A hero with Uncanny Dodge (the fighter pregen, a made-up feature halving a hit on it with its Reaction) on 5,5, hit
// by a goblin warrior on 5,4 with its scimitar, 1d6 + 2 Slashing, as the SRD prints it.

val UNCANNY_DODGE: Feature.Id = featureId("uncanny-dodge")

private val DODGE = Feature(UNCANNY_DODGE, UNCANNY_DODGE.toString(), listOf(Passive.HalvesAHit), null, emptyList())

private val A_DODGER = fighterPregen(1, Species(srdSpecies("test-goliath"), 35, listOf(DODGE))).built()

private val NO_DODGER = fighterPregen(1, Species(srdSpecies("test-goliath"), 35, emptyList())).built()

/** The player with Uncanny Dodge, unless [dodges] is false, and [budget] left of its turn. */
fun aDodger(dodges: Boolean = true, budget: Actor.Budget = Actor.Budget.Whole, hp: Int = 12): Actor =
    thePlayerPlaying(if (dodges) A_DODGER else NO_DODGER).copy(budget = budget, hp = hp)

/** A companion with Uncanny Dodge. */
fun aDodgingCompanion(): Actor = aCompanion(build = A_DODGER)

/** [hero] on 5,5 and [goblin] on 5,4. */
fun theGoblinStriking(hero: Actor, goblin: Actor = aGoblin(hp = 30)): DndState = anArena(goblin to Square(5, 4), hero to Square(5, 5))

/** The goblin's scimitar hitting [target]. */
fun theScimitarHitting(target: ActorId = ActorId.PLAYER) = DndFrame.ApplyHit(GOBLIN, SCIMITAR, target, false, Edge.None)

/** A mark of 1d6 Force the goblin left on the one it hits, as Hunter's Mark leaves. */
val THE_GOBLINS_MARK = ActiveEffect(
    ActiveEffect.Source.of("test:mark"), GOBLIN,
    ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force)), ActiveEffect.Lasts.UntilEnded,
)

/** [frame] run in [this] fight on dice showing [faces], all of them drawn. */
fun DndState.dodging(frame: DndFrame, vararg faces: Int): Stepped {
    val dice = ScriptedDice(faces.toList())
    return RIDER_RULES.runFrame(frame, this, dice).also { check(dice.left.isEmpty()) { "Dice left undrawn: ${dice.left}" } }
}

/** The frame [this] step runs next, if one. */
val Stepped.ran: DndFrame? get() = next.filterIsInstance<Next.Run<DndFrame>>().singleOrNull()?.frame

/** The decision [this] step asks, if one. */
val Stepped.asked: Decision<DndFrame, DndResume>? get() = next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision

/** The damage [this] step dealt, by whom it struck, as much and of the type it took. */
val Stepped.dealt: List<Pair<Int, DamageType?>> get() = own.filterIsInstance<DndEvent.Damaged>().map { it.amount to it.type }
