package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Fights set up by hand for judging how dangerous each side is: the fighter on 5,5 and whoever else, on open ground of
// 30 by 30, at Normal unless the test says otherwise.

/**
 * The rules' book with the SRD's pregens, monsters and gear, the goblins made up for tactics and defences, and the
 * Avatar of Death.
 */
val JUDGE_RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
        SRD_MONSTERS + TACTIC_GOBLINS + MADE_UP_GOBLINS + (Monster.Id(AVATAR_OF_DEATH) to SrdMonsters.avatarOfDeath),
        items = emptyMap(),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

/** The fighter on 5,5 with [effects] on it, and [others] where given. */
fun theFighterFacing(vararg others: Pair<Actor, Square>, effects: List<ActiveEffect> = emptyList()): DndState =
    anArena(thePlayer(SRD_FIGHTER, effects) to Square(5, 5), *others)

/** A goblin warrior far off on 5,15, with [effects] on it. */
fun aFarGoblin(vararg effects: ActiveEffect): Pair<Actor, Square> = aGoblin(effects = effects.toList()) to Square(5, 15)

/** The damage a round [actor] is likely to deal in this fight. */
fun DndState.threatOf(actor: ActorId = ActorId.PLAYER): Double = threat(actors.getValue(actor), JUDGE_RULEBOOK)

/** The same fight at [difficulty]. */
fun DndState.at(difficulty: Difficulty): DndState = DndState(actors.values.toList(), gold, difficulty, combat, revealed = revealed)

/** The same fight weighed at its start at [share] of the party's damage. */
fun DndState.weighedAt(share: PartyShare): DndState {
    val combat = checkNotNull(combat)
    return DndState(
        actors.values.toList(), gold, difficulty,
        Combat(
            combat.encounter, combat.order, combat.index, combat.round, combat.placement, combat.terrain,
            combat.options, combat.loot, combat.calmRounds, emptyMap(), share, combat.dropped, combat.picture,
        ),
    )
}
