package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.FightReads
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.armorClass
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.view.choice.Choices
import com.yonatankarp.reroll.dnd.view.sheet.Sheets
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.likenessOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.dnd.state.Combat as Fight

/**
 * The fight going on, as the board shows it from the run alone: the round, everyone in it in the Initiative order but
 * the foes the party does not see now, the one whose turn it is, where each stands, how each stands (a party member by
 * its Hit Points, a foe by how hurt it looks, then how its sheet says it stands, but for the effects told by where
 * they came from), what is left of its Hit Points, the
 * conditions it is under, how far its melee reaches, the cover it has against the player, a foe's Armor Class with that
 * cover counted in, a monster's token picture and the kind of creature the party first sees it as, and whether it is
 * dying; and the ground it is fought on, on its battle map, with the squares the player's walk would give an
 * Opportunity Attack on, and what the party sees now; each as the rules read it ([reads]). While the player is asked
 * something, the board answers it too, and while asked whether to react to an attack that hits, it marks who makes it
 * and who is hit.
 */
internal class Fights(
    private val rulebook: Rulebook,
    private val names: Names,
    private val sheets: Sheets,
    private val words: ContentWords,
    private val choices: Choices,
    private val reads: FightReads,
) {
    private val walking = Walking(reads, names)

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
        val retargeting = decision?.resume is ChooseRetarget
        val labels by lazy {
            asked?.let { choices.of(it, state).flatMap { group -> group.choices }.associate { choice -> choice.option to choice.label } }.orEmpty()
        }
        val player = state.actors[ActorId.PLAYER]?.takeIf { fight.placement.positions[it.id] != null }
        val shown = fighters.map { actor ->
            val aimedAt = aims[actor.id].orEmpty()
            val whyNot = decision?.let { whyNot(actor, aimedAt, canStrike, retargeting, state) }
            val cover = player?.takeIf { it.id != actor.id }?.let { reads.coverAgainst(state, it, actor) } ?: Cover.None
            val chosen = decision?.let { Spots.chosen(it.resume, actor.id) } ?: 0
            fighterOf(actor, fight, state, Aimed(aimedAt, whyNot, chosen, decision?.let { Spots.strike(it.resume, actor.id) }), cover)
        }
        val spots = decision?.let { Spots.of(it.resume, state, walking, reads) { option -> labels.getValue(option) } }.orEmpty()
        Combat(
            "Initiative, round ${fight.round}",
            shown,
            Grounds.of(fight, state, fight.picture?.let(::battleMapOf), player?.let { riskyFor(it, fight, state) }.orEmpty(), spots, reads.seenNow(state)),
            picking = decision?.let { Spots.picking(it.resume) },
            turn = decision?.let { TurnHead.of(it.resume, state, walking) },
            endTurn = decision?.let(Aims::endTurn),
        )
    }

    /**
     * Why nothing can be aimed at [actor], a foe [aimedAt] by nothing: out of reach while the player [canStrike] at
     * another foe, out of the attack's own reach while a lost attack is [retargeting], as nobody moves before it goes,
     * or else with no attack left this turn; none for a party member or a foe something is aimed at.
     */
    private fun whyNot(actor: Actor, aimedAt: List<Option.Id>, canStrike: Boolean, retargeting: Boolean, state: DndState): String? = when {
        actor.side == Actor.Side.Party || aimedAt.isNotEmpty() -> null
        canStrike && retargeting -> "${names.of(actor.id, state)} is out of the attack's reach."
        canStrike -> "${names.of(actor.id, state)} is out of reach. Move closer first."
        else -> "You have no attack left this turn."
    }

    /** The squares the [player] could walk to on its own turn only by giving a foe it sees an Opportunity Attack. */
    private fun riskyFor(player: Actor, fight: Fight, state: DndState): Set<Square> =
        if (fight.current != player.id) emptySet()
        else walking.of(state, player).map { it.what }.filter { walking.risky(state, player, it) }.map { it.reach.square }.toSet()

    /** The battle map [picture] crops, as the content finds its image; none where it finds none. */
    private fun battleMapOf(picture: Picture): Combat.Board.BattleMap? = words.picture(picture.image)?.let {
        Combat.Board.BattleMap(it, picture.crop.let { crop -> Combat.Board.BattleMap.Crop(crop.x, crop.y, crop.width, crop.height) })
    }

    /**
     * What the decision asked aims at a fighter ([aimedAt]), why nothing can be ([whyNot]), how often it is [chosen], and
     * the part it has in the attack the decision asks whether to react to ([strike]).
     */
    private class Aimed(val aimedAt: List<Option.Id>, val whyNot: String?, val chosen: Int, val strike: Combat.Fighter.Strike?)

    private fun fighterOf(actor: Actor, fight: Fight, state: DndState, aimed: Aimed, cover: Cover): Combat.Fighter {
        val maxHp = actor.maxHp(rulebook)
        val ally = actor.side == Actor.Side.Party
        val looks = if (ally) "HP ${actor.hp} of $maxHp" else Wounds.of(actor.hp, maxHp).name
        val picture = words.likenessOf(actor)
        return Combat.Fighter(
            id = actor.id,
            name = names.of(actor.id, state),
            side = if (ally) Combat.Side.Ally else Combat.Side.Enemy,
            acting = actor.id == fight.current,
            details = listOf(looks) + sheets.standing(actor),
            square = fight.placement.positions[actor.id]?.let { Combat.Square(it.x, it.y) },
            picture = picture,
            aimedAt = aimed.aimedAt,
            reach = actor.takeUnless { it.isDown }?.let(reads::meleeReach)?.let { it / FEET_A_SQUARE }?.takeIf { it > 0 },
            cover = cover.shield,
            whyNot = aimed.whyNot,
            chosen = aimed.chosen,
            health = (actor.hp.toFloat() / maxHp).coerceIn(0f, 1f),
            conditions = actor.effects.mapNotNull { it.condition }.distinct().map { Combat.Condition(it.mark, it.name) },
            armour = if (ally) null else cover.armour(actor.armorClass(rulebook)),
            kind = words.kindOf(actor),
            dying = actor.isDown && !actor.isDead && !actor.isStable,
            strike = aimed.strike,
            silhouette = picture == null && words.borrowsNoPicture(actor.id),
        )
    }
}

/** The feet of a square of the board. */
private const val FEET_A_SQUARE = 5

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
