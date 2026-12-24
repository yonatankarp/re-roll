package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The squares a decision asked in a fight is answered on, and how far picking targets or aiming an area has got: where
 * to walk, each square with what it costs; and while targets are picked, how many are chosen,
 * casting once it can be, and turning back.
 */
internal object Spots {
    /** The squares [resume] is answered on, each said in the words its option is listed in ([listed]), in the order offered. */
    // shortcut: no squares on the turn itself (Move, then the square), no share of the turn's movement a walk spends and
    // no Opportunity Attack in its cost, as the walkable squares, the turn's whole speed and the walks' provokers are the
    // rules' own; and no squares to aim an area at, as the board takes a square as aimed only with the squares the area
    // lands on, whose shapes are the rules' own too, so an area is aimed from the list. Read them once the rules show
    // them (#284 R1).
    fun of(resume: DndResume, listed: (Option.Id) -> String): List<Combat.Board.Spot> = when (resume) {
        is MoveTo -> resume.offered.mapNotNull { offering ->
            when (val step = offering.what) {
                is MoveTo.Step.Walking -> spot(step.walk.reach.square, offering.option.id, listed, "${step.walk.reach.feet} ft")
                MoveTo.Step.Stay -> null
            }
        }
        is TurnOf, is PickTargets, is AimArea, is InitiativeSwap, is MissedAttack, is ChooseCommand, is ChooseHindrance,
        is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer, is ChooseCharacter, is GearChoice, is LevelChoice, is MakeHero, is ShopChoice,
        is ShortRestChoice, is PrepareChoice,
        -> emptyList()
    }

    /** How far picking targets ([PickTargets]) or aiming an area ([AimArea]) has got; none for any other decision. */
    fun picking(resume: DndResume): Combat.Picking? = when (resume) {
        is PickTargets -> Combat.Picking(
            "${resume.picked.size} of ${resume.count} chosen",
            resume.offered.firstOrNull { it.what == PickTargets.Offered.Done }?.option?.id,
            resume.offered.first { it.what == PickTargets.Offered.Back }.option.id,
        )
        is AimArea -> Combat.Picking("Choose where it lands", null, resume.offered.first { it.what == AimArea.Aimed.Back }.option.id)
        is TurnOf, is MoveTo, is InitiativeSwap, is MissedAttack, is ChooseCommand, is ChooseHindrance,
        is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer, is ChooseCharacter, is GearChoice, is LevelChoice, is MakeHero, is ShopChoice,
        is ShortRestChoice, is PrepareChoice,
        -> null
    }

    /** How many times [fighter] is chosen so far while [resume] picks targets, 0 where none are picked. */
    fun chosen(resume: DndResume, fighter: ActorId): Int = when (resume) {
        is PickTargets -> resume.picked.count { it == fighter }
        is TurnOf, is MoveTo, is AimArea, is InitiativeSwap, is MissedAttack, is ChooseCommand, is ChooseHindrance,
        is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer, is ChooseCharacter, is GearChoice, is LevelChoice, is MakeHero, is ShopChoice,
        is ShortRestChoice, is PrepareChoice,
        -> 0
    }

    private fun spot(square: Square, answer: Option.Id, listed: (Option.Id) -> String, cost: String?) =
        Combat.Board.Spot(Combat.Square(square.x, square.y), listOf(answer), listed(answer), cost, route = emptyList())
}
