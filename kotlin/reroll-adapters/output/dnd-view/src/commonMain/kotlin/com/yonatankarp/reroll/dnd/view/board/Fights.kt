package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.armorClass
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.view.choice.Choices
import com.yonatankarp.reroll.dnd.view.sheet.Sheets
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.dnd.state.Combat as Fight

/**
 * The fight going on, as the board shows it from the run alone: the round, everyone in it in the Initiative order but
 * the foes the party does not see now, the one whose turn it is, where each stands, how each stands (a party member by
 * its Hit Points, a foe by how hurt it looks, then how its sheet says it stands, but for the effects told by where
 * they came from), what is left of its Hit Points, the
 * conditions it is under, a foe's Armor Class, a monster's token picture and the kind of creature the party first
 * sees it as, and whether it is dying; and the ground it is fought on. While the player is asked something, the board
 * answers it too.
 */
internal class Fights(
    private val rulebook: Rulebook,
    private val names: Names,
    private val sheets: Sheets,
    private val words: ContentWords,
    private val choices: Choices,
) {
    /** The fight at [state] with nothing asked of the player in it. */
    fun of(state: DndState): Combat? = of(state, asked = null)

    /**
     * The fight at [state] while [pending] is asked, which its board answers: the options aimed at each fighter and,
     * where none is, why not, the squares that answer it, how far picking targets has got, what the turn has left and the
     * option that ends it. A scene's decision is answered in its list alone.
     */
    fun of(pending: Pending<DndFrame, DndResume>, state: DndState): Combat? = of(
        state,
        when (pending) {
            is Pending.OfStory -> null
            is Pending.OfSystem -> pending
        },
    )

    private fun of(state: DndState, asked: Pending.OfSystem<DndFrame, DndResume>?): Combat? = state.combat?.let { fight ->
        val fighters = fight.order.filterNot { names.unseen(it, state) }.mapNotNull { state.actors[it] }
        val decision = asked?.decision
        val aims = decision?.let(Aims::of).orEmpty()
        val targets = decision?.let(Aims::targets).orEmpty()
        val canStrike = targets.any { state.actors[it]?.side?.let { side -> side != Actor.Side.Party } == true }
        val labels by lazy {
            asked?.let { choices.of(it, state).flatMap { group -> group.choices }.associate { choice -> choice.option to choice.label } }.orEmpty()
        }
        val shown = fighters.map { actor ->
            val aimedAt = aims[actor.id].orEmpty()
            val whyNot = decision?.let { whyNot(actor, aimedAt, canStrike, state) }
            fighterOf(actor, fight, state, aimedAt, whyNot, decision?.let { Spots.chosen(it.resume, actor.id) } ?: 0)
        }
        Combat(
            "Initiative, round ${fight.round}",
            shown,
            Grounds.of(fight, state, decision?.let { Spots.of(it.resume) { option -> labels.getValue(option) } }.orEmpty()),
            picking = decision?.let { Spots.picking(it.resume) },
            turn = decision?.let { TurnHead.of(it.resume, state) },
            endTurn = decision?.let(Aims::endTurn),
        )
    }

    /**
     * Why nothing can be aimed at [actor], a foe [aimedAt] by nothing: out of reach while the player [canStrike] at
     * another foe, or else with no attack left this turn; none for a party member or a foe something is aimed at.
     */
    private fun whyNot(actor: Actor, aimedAt: List<Option.Id>, canStrike: Boolean, state: DndState): String? = when {
        actor.side == Actor.Side.Party || aimedAt.isNotEmpty() -> null
        canStrike -> "${names.of(actor.id, state)} is out of reach. Move closer first."
        else -> "You have no attack left this turn."
    }

    // shortcut: no reach, cover, or cover in the armour's words until the rules show them (#284 R1); a covered foe
    // shows its plain Armor Class until then (Q3 A).
    private fun fighterOf(
        actor: Actor,
        fight: Fight,
        state: DndState,
        aimedAt: List<Option.Id>,
        whyNot: String?,
        chosen: Int,
    ): Combat.Fighter {
        val maxHp = actor.maxHp(rulebook)
        val ally = actor.side == Actor.Side.Party
        val looks = if (ally) "HP ${actor.hp} of $maxHp" else Wounds.of(actor.hp, maxHp).name
        return Combat.Fighter(
            id = actor.id,
            name = names.of(actor.id, state),
            side = if (ally) Combat.Side.Ally else Combat.Side.Enemy,
            acting = actor.id == fight.current,
            details = listOf(looks) + sheets.standing(actor),
            square = fight.placement.positions[actor.id]?.let { Combat.Square(it.x, it.y) },
            picture = words.tokenOf(actor),
            aimedAt = aimedAt,
            whyNot = whyNot,
            chosen = chosen,
            health = (actor.hp.toFloat() / maxHp).coerceIn(0f, 1f),
            conditions = actor.effects.mapNotNull { it.condition }.distinct().map { Combat.Condition(it.mark, it.name) },
            armour = if (ally) null else "Armor Class ${actor.armorClass(rulebook)}",
            kind = words.kindOf(actor),
            dying = actor.isDown && !actor.isDead && !actor.isStable,
        )
    }
}

/** The condition this effect gives, none for any other. */
private val ActiveEffect.condition: Condition?
    get() = when (val what = what) {
        is ActiveEffect.What.Has -> what.condition
        is ActiveEffect.What.Changes, is ActiveEffect.What.Took, is ActiveEffect.What.Hidden -> null
    }

/** A condition's two letters on a token, told apart from every other's: Incapacitated "In", Invisible "Iv". */
private val Condition.mark: String
    get() = when (this) {
        Condition.Blinded -> "Bl"
        Condition.Charmed -> "Ch"
        Condition.Deafened -> "De"
        Condition.Frightened -> "Fr"
        Condition.Grappled -> "Gr"
        Condition.Incapacitated -> "In"
        Condition.Invisible -> "Iv"
        Condition.Paralyzed -> "Pa"
        Condition.Petrified -> "Pe"
        Condition.Poisoned -> "Po"
        Condition.Prone -> "Pr"
        Condition.Restrained -> "Re"
        Condition.Stunned -> "St"
        Condition.Unconscious -> "Un"
    }
