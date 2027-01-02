package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseForm
import com.yonatankarp.reroll.dnd.system.ChooseGuidedSkill
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.FightReads
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.Offering
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.Trigger
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.dnd.view.choice.opportunityAttacks
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The squares a decision asked in a fight is answered on, and how far picking targets or aiming an area has got: where
 * to walk, each square with what it costs; where to aim an area, each with the squares it lands on; and while targets
 * are picked, how many are chosen, casting once it can be, and turning back.
 */
internal object Spots {
    /**
     * The squares [resume] is answered on in [state], each said in the words its option is listed in ([listed]), in the
     * order offered: on the turn, in reading order, each square [walking] says the one taking it can walk to, answering Move and then the
     * square, said by its feet and whether it gives an Opportunity Attack, with the way there; asked where to walk, each
     * square offered; each costing its feet and spending its share of the turn's whole movement, warning of the foes the
     * party sees whose reach its walk leaves, with the shorter way
     * there that gives more Opportunity Attacks, where the rules offer one, beside it; and aiming an area,
     * each square it can land on, with the squares the rules say it covers there ([reads]); and asked where a lost
     * attack goes, the square of each creature it may go to, the one square it lands on.
     */
    fun of(resume: DndResume, state: DndState, walking: Walking, reads: FightReads, listed: (Option.Id) -> String): List<Combat.Board.Spot> =
        when (resume) {
            is TurnOf -> state.actors[resume.actor]?.let { mover -> walksOnTheTurn(resume, mover, state, walking) }.orEmpty()
            is MoveTo -> state.actors[resume.actor]?.let { mover ->
                val whole = walking.whole(state, mover)
                val shorter = resume.offered.mapNotNull { offering ->
                    (offering.what as? MoveTo.Step.Walking)?.takeIf { it.shorter }?.let { Offering(it.walk, offering.option) }
                }.associateBy { it.what.reach.square }
                resume.offered.mapNotNull { offering ->
                    when (val step = offering.what) {
                        is MoveTo.Step.Walking -> step.walk.reach.takeUnless { step.shorter }?.let { reach ->
                            val way = shorter[reach.square]?.let { way(it, listOf(it.option.id), listed(it.option.id), mover, state, walking, whole) }
                            spot(
                                reach.square, listOf(offering.option.id), listed(offering.option.id), "${reach.feet} ft", reach.path,
                                spends = share(reach.feet, whole), shorter = way, warning = walking.warning(state, mover, step.walk),
                            )
                        }
                        MoveTo.Step.Stay -> null
                    }
                }
            }.orEmpty()
            is AimArea -> state.actors[resume.actor]?.let { caster ->
                resume.offered.mapNotNull { offering ->
                    when (val aimed = offering.what) {
                        is AimArea.Aimed.At -> spot(
                            aimed.aim.square, listOf(offering.option.id), listed(offering.option.id), cost = null,
                            area = reads.areaSquares(state, caster, resume.spell, aimed.aim.square),
                        )
                        AimArea.Aimed.Back -> null
                    }
                }
            }.orEmpty()
            // The attack lands on the creature it goes to, so its square is aimed at whoever stands on it: a click
            // takes it at once, and a first tap by touch shows where it goes.
            is ChooseRetarget -> resume.offered.mapNotNull { offering ->
                state.combat?.placement?.positions?.get(offering.what)?.let { square ->
                    spot(square, listOf(offering.option.id), listed(offering.option.id), cost = null, area = setOf(square))
                }
            }
            is PickTargets, is InitiativeSwap, is CastOn, is MissedAttack, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill,
            is ChooseOrbType, is ChooseLeap, is ReactionOffer, is LuckOffer, is HitOffer, is ChooseCharacter, is GearChoice, is LevelChoice, is HitPointsChoice, is MakeHero, is ShopChoice,
            is ShortRestChoice, is PrepareChoice,
            -> emptyList()
        }

    // Each square [mover] can walk to while its turn offers Move, in reading order as the old board listed them, answering
    // Move and then the square.
    private fun walksOnTheTurn(turn: TurnOf, mover: Actor, state: DndState, walking: Walking): List<Combat.Board.Spot> {
        val move = turn.choices.filterIsInstance<TurnChoice.Move>().firstOrNull()?.option?.id ?: return emptyList()
        val whole = walking.whole(state, mover)
        val shorter = walking.shorter(state, mover)
        return walking.of(state, mover).sortedWith(compareBy({ it.what.reach.square.y }, { it.what.reach.square.x })).map { (walk, option) ->
            val feet = "${walk.reach.feet} ft"
            val way = shorter[walk.reach.square]?.let {
                val said = "${it.what.reach.feet} ft, the shorter way, gives ${opportunityAttacks(walking.provokes(state, mover, it.what))}"
                way(it, listOf(move, it.option.id), said, mover, state, walking, whole)
            }
            val provokes = walking.provokes(state, mover, walk)
            val safer = if (way == null) "" else ", the safer way"
            val said = if (provokes > 0) "$feet$safer, gives ${if (way == null) "an Opportunity Attack" else opportunityAttacks(provokes)}" else "$feet$safer"
            spot(
                walk.reach.square, listOf(move, option.id), said, feet, walk.reach.path,
                spends = share(walk.reach.feet, whole), shorter = way, warning = walking.warning(state, mover, walk),
            )
        }
    }

    // The shorter way [offering] takes, answering [answers] and said as [said]; none where it gives no foe the party
    // sees an Opportunity Attack, as when only a foe the party can't see now makes it the longer one.
    private fun way(
        offering: Offering<Walk>,
        answers: List<Option.Id>,
        said: String,
        mover: Actor,
        state: DndState,
        walking: Walking,
        whole: Int,
    ): Combat.Board.Spot.Way? {
        val reach = offering.what.reach
        val provokes = walking.provokes(state, mover, offering.what)
        return if (provokes == 0) null
        else Combat.Board.Spot.Way(answers, said, "${reach.feet} ft", reach.path.map { it.shown }, share(reach.feet, whole), provokes)
    }

    /** How far picking targets ([PickTargets]) or aiming an area ([AimArea]) has got; none for any other decision. */
    fun picking(resume: DndResume): Combat.Picking? = when (resume) {
        is PickTargets -> Combat.Picking(
            "${resume.picked.size} of ${resume.count} chosen",
            resume.offered.firstOrNull { it.what == PickTargets.Offered.Done }?.option?.id,
            resume.offered.first { it.what == PickTargets.Offered.Back }.option.id,
        )
        is AimArea -> Combat.Picking("Choose where it lands", null, resume.offered.first { it.what == AimArea.Aimed.Back }.option.id)
        is TurnOf, is MoveTo, is InitiativeSwap, is CastOn, is MissedAttack, is ReactionOffer, is LuckOffer, is HitOffer, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill,
        is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ChooseCharacter, is GearChoice, is LevelChoice, is HitPointsChoice, is MakeHero, is ShopChoice,
        is ShortRestChoice, is PrepareChoice,
        -> null
    }

    /** How many times [fighter] is chosen so far while [resume] picks targets, 0 where none are picked. */
    fun chosen(resume: DndResume, fighter: ActorId): Int = when (resume) {
        is PickTargets -> resume.picked.count { it == fighter }
        is TurnOf, is MoveTo, is AimArea, is InitiativeSwap, is CastOn, is MissedAttack, is ReactionOffer, is LuckOffer, is HitOffer, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill,
        is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ChooseCharacter, is GearChoice, is LevelChoice, is HitPointsChoice, is MakeHero, is ShopChoice,
        is ShortRestChoice, is PrepareChoice,
        -> 0
    }

    /**
     * The part [fighter] has in the attack that hits while [resume] asks whether to react to it, such as by casting
     * Shield: making it, or being hit; none in any other attack, for any other trigger or decision.
     */
    fun strike(resume: DndResume, fighter: ActorId): Combat.Fighter.Strike? = when (resume) {
        is ReactionOffer -> when (val trigger = resume.trigger) {
            is Trigger.Hit -> when (fighter) {
                trigger.hit.attacker -> Combat.Fighter.Strike.Attacker
                trigger.hit.target -> Combat.Fighter.Strike.Target
                else -> null
            }
            is Trigger.Damaged -> null
            is Trigger.Targeted -> null
            is Trigger.DamageRolled -> null
        }
        is TurnOf, is MoveTo, is PickTargets, is AimArea, is InitiativeSwap, is CastOn, is MissedAttack, is LuckOffer, is HitOffer, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill,
        is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ChooseCharacter, is GearChoice, is LevelChoice, is HitPointsChoice, is MakeHero, is ShopChoice,
        is ShortRestChoice, is PrepareChoice,
        -> null
    }

    private fun spot(
        square: Square,
        answers: List<Option.Id>,
        said: String,
        cost: String?,
        route: List<Square> = emptyList(),
        area: Set<Square> = emptySet(),
        spends: Float? = null,
        shorter: Combat.Board.Spot.Way? = null,
        warning: String? = null,
    ) = Combat.Board.Spot(square.shown, answers, said, cost, route.map { it.shown }, area.inReadingOrder().map { it.shown }.toSet(), spends, shorter, warning)
}

/** [feet] as a share of a turn's [whole] movement, none where the turn has none to move. */
internal fun share(feet: Int, whole: Int): Float? = if (whole > 0) (feet.toFloat() / whole).coerceIn(0f, 1f) else null
