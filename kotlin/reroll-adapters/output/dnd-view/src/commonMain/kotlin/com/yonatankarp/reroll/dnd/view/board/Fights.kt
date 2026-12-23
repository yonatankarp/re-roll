package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.armorClass
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.view.sheet.Sheets
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.state.Combat as Fight

/**
 * The fight going on, as the board shows it from the run alone: the round, everyone in it in the Initiative order but
 * the foes the party does not see now, the one whose turn it is, where each stands, how each stands (a party member by
 * its Hit Points, a foe by how hurt it looks, then how its sheet says it stands, but for the effects told by where
 * they came from), what is left of its Hit Points, the
 * conditions it is under, a foe's Armor Class, a monster's token picture and the kind of creature the party first
 * sees it as, and whether it is dying; and the ground it is fought on.
 */
internal class Fights(
    private val rulebook: Rulebook,
    private val names: Names,
    private val sheets: Sheets,
    private val words: ContentWords,
) {
    // shortcut: no picking, turn or endTurn, since the view of a fight is not given the decision it waits on; fill them once it is (#284 S0, S3).
    fun of(state: DndState): Combat? = state.combat?.let { fight ->
        val fighters = fight.order.filterNot { names.unseen(it, state) }.mapNotNull { state.actors[it] }
        Combat("Initiative, round ${fight.round}", fighters.map { fighterOf(it, fight, state) }, Grounds.of(fight, state))
    }

    // shortcut: no aimedAt, whyNot or chosen until the decision is given (#284 S0, S3); no reach, cover, or cover in the
    // armour's words until the rules show them (#284 R1).
    private fun fighterOf(actor: Actor, fight: Fight, state: DndState): Combat.Fighter {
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
        is ActiveEffect.What.Changes, is ActiveEffect.What.Took, is ActiveEffect.What.Hidden, ActiveEffect.What.HoldingBreath,
        ActiveEffect.What.Suffocated,
        -> null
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
