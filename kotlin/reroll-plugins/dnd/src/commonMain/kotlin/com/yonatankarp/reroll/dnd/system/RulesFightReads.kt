package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.fog.partySight
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

/** A fight's reads answered by the rules of [rulebook]: each calls the function the fight itself plays by. */
internal class RulesFightReads(private val rulebook: Rulebook) : FightReads {
    override fun seenNow(state: DndState): Set<Square> = state.partySight(rulebook).squares

    override fun feetLeft(state: DndState, actor: Actor): Int = actor.feetLeft(state, rulebook)

    override fun squaresToMove(state: DndState, actor: Actor): List<Walk> = actor.squaresToMove(state, rulebook)

    override fun provokedBy(state: DndState, mover: Actor, walk: Walk): List<ActorId> =
        state.provokedByWalking(mover, walk, rulebook).map { it.foe.id }

    override fun coverAgainst(state: DndState, from: Actor, target: Actor): Cover = state.coverAgainst(from, target)

    override fun areaSquares(state: DndState, caster: Actor, spell: Spell.Id, square: Square): Set<Square> =
        state.areaSquares(caster, caster.areaSpell(spell).area, square)

    override fun meleeReach(actor: Actor): Int? = actor.opportunityActions(rulebook).maxOfOrNull { it.attack.range.feet }
}
