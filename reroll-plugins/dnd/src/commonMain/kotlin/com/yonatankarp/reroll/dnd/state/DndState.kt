package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.health.DeathSave
import com.yonatankarp.reroll.dnd.progression.LevelUpHp
import com.yonatankarp.reroll.dnd.progression.Xp
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.state.Actor.DeathSaves.Companion.MOST
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemState

/**
 * What the D&D rules keep about a run: its actors, each under its own id, the party's [gold], the [difficulty] the
 * player chose, the [combat] going on, if any, what each merchant has sold the party, how long since it last had a
 * Long Rest, the player's [xp], the environmental effects the story put the party in, what each encounter's
 * monsters were as the party last ran from its fight, how each companion thinks of the player's choices, the
 * members of the party the story set apart from the rest, and the loot [held] for the player's character while the party is split.
 */
// The defaults keep the states built before a difficulty was chosen or a fight began as they were.
class DndState(
    actors: List<Actor>,
    val gold: Coins = Coins.None,
    val difficulty: Difficulty = Difficulty.Normal,
    val combat: Combat? = null,
    shopBought: Map<Merchant, List<ContentId>> = emptyMap(),
    /** The hours since the party's last Long Rest ended: null before its first. */
    val sinceLongRest: Int? = null,
    /** The side the story caught unaware in the next fight: null when neither. */
    val surprise: Actor.Side? = null,
    revealed: Map<Picture.Id, Set<Square>> = emptyMap(),
    /** The Experience Points the player's character has earned. */
    val xp: Xp = Xp.of(0),
    ambient: List<ContentId> = emptyList(),
    pending: List<PendingCondition> = emptyList(),
    retreats: Map<Encounter.Id, Retreat> = emptyMap(),
    /** How the party's Hit Points go up at each level after the first, as the player chose for the run. */
    val levelUpHp: LevelUpHp = LevelUpHp.Average,
    /**
     * Whether a fight has ended since the hour of the last scene gone on to passed ([DndEvent.TimePassed]): the log's
     * own, worked out as it is folded and never saved, as a save is its log played again.
     */
    val foughtSinceSceneStep: Boolean = false,
    apart: Set<ActorId> = emptySet(),
    approval: Map<ActorId, Int> = emptyMap(),
    /**
     * The loot of the fights won without the player's character while the party was split, which lies where it was won
     * until no living member is left set apart; none while nothing is.
     */
    val held: Held? = null,
) : SystemState {
    val actors: Map<ActorId, Actor> = actors.associateBy { it.id }

    /** How much better each companion thinks of the player's choices than worse, for each the story has moved. */
    val approval: Map<ActorId, Int> = approval.toMap()

    /** The conditions the story left on the party for its next fight, in the order left: neither a rest nor time ends them. */
    val pending: List<PendingCondition> = pending.toList()

    /** The environmental effects the story last put the party in, which it stays in until the story says otherwise. */
    val ambient: List<ContentId> = ambient.toList()

    /** What each encounter's monsters were as the party ran from its fight, until that fight ends another way; a Long Rest freshens those standing. */
    val retreats: Map<Encounter.Id, Retreat> = retreats.toMap()

    /**
     * The members of the party the story set apart from the rest, in the order set apart, until each rejoins it: none
     * of them is placed in the party's fights while another is not, caught by a scene's damage or resting with it.
     */
    val apart: Set<ActorId> = apart.toSet()

    /** The cells of each battle map picture the party has ever seen, kept from fight to fight. */
    val revealed: Map<Picture.Id, Set<Square>> = revealed.mapValues { it.value.toSet() }

    /** What each merchant has sold the party, in the order bought, each time it was bought. */
    val shopBought: Map<Merchant, List<ContentId>> = shopBought.mapValues { it.value.toList() }

    init {
        require(this.actors.size == actors.size) { "Two actors share an id" }
    }

    /**
     * The loot of the fights won without the player's character while the party was split: the [gold] and the [items], the
     * [stowed] of them to go in its pack. Never nothing, as a fight's loot of nothing is not held.
     */
    class Held(val gold: Coins, items: List<ContentId>, stowed: List<ContentId>) {
        val items: List<ContentId> = items.toList()
        val stowed: List<ContentId> = stowed.toList()

        init {
            require(gold != Coins.None || this.items.isNotEmpty()) { "Loot held holds something" }
        }

        override fun equals(other: Any?): Boolean =
            other is Held && other.gold == gold && other.items == items && other.stowed == stowed

        override fun hashCode(): Int = listOf(gold, items, stowed).hashCode()

        override fun toString(): String = "Held(gold=$gold, items=$items, stowed=$stowed)"
    }

    // Everyone rolls Initiative as a fight begins and no one joins later, so its order names each creature there once:
    // every monster and every member of the party, but one already dead when it began, who never rolled, and the living
    // members on one side of the split the story made: those set apart, from the party's fight, or every one not, from
    // a fight for those apart, which holds at least one of them and no living member not apart.

    /** Whether the fight's order names everyone in it once; true out of a fight. */
    val ordersEveryoneInItsFight: Boolean
        get() = combat?.order?.let { order ->
            val leftOut = actors.values.filter { it.id !in order }
            val living = actors.values.filter { it.side == Actor.Side.Party && !it.isDead }
            val leftOutNotApart = living.any { it.id !in order && it.id !in apart }
            val forThoseApart = living.none { it.id !in order && it.id in apart } &&
                living.none { it.id in order && it.id !in apart } && order.any { it in apart }
            order.distinct() == order && order.all(actors::containsKey) && leftOut.all { it.side == Actor.Side.Party } &&
                (!leftOutNotApart || forThoseApart)
        } ?: true

    /**
     * Whether a fight's plan names only its own monsters: none still to arrive is there yet, and each that may give up
     * or whose fall ends the fight, and the one whose lair it is, is a monster in the fight or one still to arrive; true
     * out of a fight.
     */
    val plansOnlyItsMonsters: Boolean
        get() = combat?.plan?.let { plan ->
            val arriving = plan.arrivals.map { it.actor }.toSet()
            val itsOwn = { actor: ActorId -> actor in arriving || actors[actor]?.side == Actor.Side.Enemy }
            arriving.none(actors::containsKey) && plan.breaks.keys.all(itsOwn) &&
                plan.endings.all { it.actors.all(itsOwn) } && combat.lair.let { it == null || itsOwn(it) }
        } ?: true

    // A creature's numbers come from its character or its stat block, and an enemy's from its stat block alone, so one
    // without them cannot take a turn, be targeted, look around or hold a grapple; the player chooses its character
    // before any fight. A member of the party dead before a fight began has no place in its order but is still there.

    /** Whether loot is held only while some member of the party, living or dead, is set apart. */
    val holdsOnlyWhileApart: Boolean
        get() = held == null || apart.isNotEmpty()

    /** Whether only members of the party are set apart. */
    val apartOnlyTheParty: Boolean
        get() = apart.all { actors[it]?.side == Actor.Side.Party }

    /** Whether a fight keeps the round of death of dead members of the party only; true out of one. */
    val diedOnlyTheDead: Boolean
        get() = combat?.died?.keys?.all { actors[it]?.let { dead -> dead.side == Actor.Side.Party && dead.isDead } == true } ?: true

    /** Whether, in a fight, every enemy is a monster and everyone else a character or a monster; true out of one. */
    val fightsOnlyCharactersAndMonsters: Boolean
        get() = combat == null ||
            actors.values.all { it.monster != null || (it.side == Actor.Side.Party && it.build != null) }

    /** Whether only the player's companions have an approval kept, living or dead since. */
    val approvesOnlyCompanions: Boolean
        get() = approval.keys.all { actors[it]?.isCompanion == true }

    /** The state after [event]. */
    fun apply(event: DndEvent): DndState = applied(event).deathsKept(event, this).attunementEndedByDeath().chargesKeptByCopy()

    private fun chargesKeptByCopy(): DndState =
        if (actors.values.all { it.chargesSpent.isEmpty() }) this else copy(actors = actors.values.map { it.chargesFollowCopies() })

    // Attunement ends if you die (SRD "Ending Attunement"), by whatever way death came; coming back doesn't restore it,
    // so Revived leaves it ended.
    private fun attunementEndedByDeath(): DndState =
        if (actors.values.none { it.isDead && it.attuned.isNotEmpty() }) this
        else copy(actors = actors.values.map { if (it.isDead) it.copy(attuned = emptyList()) else it })

    // A member of the party who dies in a fight is kept with the round it died in, until it lives again.
    private fun deathsKept(event: DndEvent, before: DndState): DndState {
        val fight = combat ?: return this
        if (event !is DndEvent.ToActor) return this
        val was = before.actors[event.actor] ?: return this
        val now = actors[event.actor] ?: return this
        if (now.side != Actor.Side.Party || was.isDead == now.isDead) return this
        return copy(combat = fight.deathOf(now.id, now.isDead))
    }

    private fun applied(event: DndEvent): DndState = when (event) {
        is DndEvent.GoldSpent -> copy(gold = gold lessUpTo event.gold)
        // Rests are all that passes time, so they are the clock a Long Rest a day is counted by; what lingers runs down
        // by the rest's hours.
        is DndEvent.RestFinished -> when (event.rest) {
            // A Long Rest is the monsters' too: those still standing in each fight the party ran from come to it fresh,
            // and the gone stay gone.
            Rest.Long -> copy(
                sinceLongRest = event.hours,
                actors = lingeredLess(event.hours),
                retreats = retreats.mapValues { (_, it) -> Retreat(emptyMap(), it.toArrive + it.standing.keys) },
            )
            Rest.Short -> copy(
                sinceLongRest = sinceLongRest?.plus(Rest.Short.hours),
                actors = lingeredLess(event.hours),
                retreats = retreatsLingeredLess(event.hours),
            )
        }
        is DndEvent.TimePassed ->
            copy(actors = lingeredLess(event.hours), retreats = retreatsLingeredLess(event.hours), foughtSinceSceneStep = false)
        is DndEvent.RollReported -> this
        is DndEvent.XpAwarded -> {
            if (event.amount > Int.MAX_VALUE - xp.value) throw Refusal("Experience Points can't go past ${Int.MAX_VALUE}")
            copy(xp = xp + event.amount)
        }
        is DndEvent.SurpriseSet -> copy(surprise = event.caught)
        // The story parts the party only between fights, so a member set apart or brought back mid-fight is a log refused.
        is DndEvent.ApartChanged -> {
            if (combat != null) throw Refusal("No one is set apart from the party or rejoins it during a fight")
            if (actorNamedBy(event).side != Actor.Side.Party) throw Refusal("Only a member of the party is set apart from it")
            if (event.apart) copy(apart = apart + event.actor) else copy(apart = apart - event.actor).released()
        }
        is DndEvent.Approved -> {
            val companion = actors[event.companion] ?: throw Refusal("Unknown actor ${event.companion.value}")
            if (!companion.isCompanion || companion.isDead) {
                throw Refusal("Only a living companion approves, not ${event.companion.value}")
            }
            val now = (approval[event.companion] ?: 0).toLong() + event.by
            if (now !in Int.MIN_VALUE..Int.MAX_VALUE) throw Refusal("A companion's approval can't go past ${Int.MAX_VALUE} either way")
            copy(approval = approval + (event.companion to now.toInt()))
        }
        is DndEvent.ConditionPending -> copy(pending = pending + event.pending).also { actorNamedBy(event) }
        is DndEvent.EnvironmentEntered -> copy(ambient = event.effects)
        // The surprise and the conditions the story left were for this fight, so they are spent as the fight begins, but
        // those left on a living member not in it, on the other side of the party's split, which wait for its own next fight.
        is DndEvent.CombatStarted -> {
            val fielded = event.monsters.map { it.id }
            if (fielded.distinct() != fielded || fielded.any(actors::containsKey)) {
                throw Refusal("A fight's monsters share an id with each other or with someone already there")
            }
            copy(
                surprise = null,
                // A living member left out of the order is on the other side of the split, as the order's check below holds.
                pending = pending.filter { it.actor !in event.order && actors[it.actor]?.isDead == false },
                actors = actors.values.toList() + event.monsters,
                combat = Combat(
                    encounter = event.encounter,
                    order = event.order,
                    index = 0,
                    round = 1,
                    placement = event.placement,
                    terrain = event.terrain,
                    options = event.options,
                    loot = event.loot,
                    calmRounds = 0,
                    moved = emptyMap(),
                    partyShare = event.partyShare,
                    dropped = emptyList(),
                    picture = event.picture,
                    plan = event.plan,
                    objects = event.objects.map { Combat.Thing(it, it.maxHp) },
                    underwater = event.underwater,
                    lair = event.lair,
                ),
            ).also {
                if (!it.ordersEveryoneInItsFight) throw Refusal("A fight's order is not everyone in it once")
                if (!it.fightsOnlyCharactersAndMonsters) {
                    throw Refusal("A fight holds someone the rules have no numbers for")
                }
                if (!it.plansOnlyItsMonsters) throw Refusal("A fight's plan or lair names someone not among its monsters")
            }
        }
        is DndEvent.SquaresSeen ->
            copy(revealed = revealed + (event.picture to revealed[event.picture].orEmpty() + event.cells))
        is DndEvent.DamageShareLowered -> copy(combat = combat?.sharing(event.share))
        is DndEvent.CombatEnded -> ended()
        is DndEvent.Retreated -> copy(retreats = retreats + (event.encounter to event.retreat))
        is DndEvent.LeftFight -> left(event)
        is DndEvent.MonstersArrived -> arrived(event)
        is DndEvent.TurnAdvanced -> combat?.let {
            if (it.round == Int.MAX_VALUE || it.calmRounds == Int.MAX_VALUE) {
                throw Refusal("A fight can't go past ${Int.MAX_VALUE} rounds")
            }
            advanced(it)
        } ?: this
        is DndEvent.InitiativeSwapped -> {
            if (combat != null && (event.actor !in combat.order || event.ally !in combat.order)) {
                throw Refusal("Only two in the fight's order swap places in it")
            }
            copy(combat = combat?.swapped(event.actor, event.ally))
        }
        is DndEvent.Moved -> {
            if (combat != null && event.feet > Int.MAX_VALUE - combat.moved(event.actor)) {
                throw Refusal("A creature can't move past ${Int.MAX_VALUE} feet in a turn")
            }
            if (combat != null && event.to !in combat.placement.grid) throw Refusal("A creature can't move off the fight's grid")
            copy(combat = combat?.movedTo(event.actor, event.to, event.feet))
        }
        is DndEvent.AttackLost, is DndEvent.DieRolled, is DndEvent.SearchedBlind, is DndEvent.Warded -> this
        is DndEvent.WeaponThrown -> copy(
            actors = actors.values.map { if (it.id == event.by) it.without(event.item) else it },
            combat = combat?.landed(event.item, event.at, event.by),
        )
        is DndEvent.ItemPickedUp -> pickedUp(event)
        is DndEvent.ObjectDamaged -> {
            if (combat?.thing(event.thing) == null) throw Refusal("Only an object on the fight's map takes damage")
            copy(combat = combat.damaged(event.thing, event.amount))
        }
        is DndEvent.ObjectDestroyed -> {
            val thing = combat?.thing(event.thing)
            if (thing == null || event.opened != (if (thing.of.fills) thing.of.at else emptySet())) {
                throw Refusal("Only an object on the fight's map is destroyed, opening only the squares it filled")
            }
            copy(combat = combat.destroyed(event.thing, event.opened))
        }
        is DndEvent.DoorChanged -> {
            val door = combat?.thing(event.thing)
            if (door?.door == null || door.destroyed || door.door == event.to) {
                throw Refusal("Only a door still standing on the fight's map opens or shuts, and only to change")
            }
            if (event.to != MapObject.Door.Open && combat.placement.positions.values.any { it in door.of.at }) {
                throw Refusal("A door is not shut on someone standing in the doorway")
            }
            copy(combat = combat.doorChanged(event.thing, event.to))
        }
        is DndEvent.TreasureFound -> if (event.held) heldMore(event) else copy(actors = actorsAfter(event), gold = earned(event.gold))
        is DndEvent.Traded -> if (event.bought) {
            copy(
                actors = actorsAfter(event),
                gold = gold lessUpTo event.price,
                shopBought = shopBought + (event.merchant to shopBought[event.merchant].orEmpty() + event.item),
            )
        } else {
            copy(actors = actorsAfter(event), gold = earned(event.price))
        }
        // Damage beyond what Temporary Hit Points take breaks a fight's calm.
        is DndEvent.Damaged -> copy(
            actors = actorsAfter(event),
            combat = combat?.takeIf { event.amount <= actorNamedBy(event).tempHp } ?: combat?.hurt(),
        )
        is DndEvent.ConcentrationEnded -> copy(actors = actors.values.map { it.concentrationEnded(event.actor) })
        is DndEvent.ToActor -> copy(actors = actorsAfter(event))
    }

    /** The same state with its fight's share of damage the difficulty's own, as it is before the fight weighs it. */
    internal fun unweighed(): DndState = copy(combat = combat?.sharing(null))

    private fun copy(
        actors: List<Actor> = this.actors.values.toList(),
        gold: Coins = this.gold,
        combat: Combat? = this.combat,
        shopBought: Map<Merchant, List<ContentId>> = this.shopBought,
        sinceLongRest: Int? = this.sinceLongRest,
        surprise: Actor.Side? = this.surprise,
        revealed: Map<Picture.Id, Set<Square>> = this.revealed,
        xp: Xp = this.xp,
        ambient: List<ContentId> = this.ambient,
        retreats: Map<Encounter.Id, Retreat> = this.retreats,
        pending: List<PendingCondition> = this.pending,
        foughtSinceSceneStep: Boolean = this.foughtSinceSceneStep,
        apart: Set<ActorId> = this.apart,
        approval: Map<ActorId, Int> = this.approval,
        held: Held? = this.held,
    ) = DndState(
        actors = actors,
        gold = gold,
        difficulty = difficulty,
        combat = combat,
        shopBought = shopBought,
        sinceLongRest = sinceLongRest,
        surprise = surprise,
        revealed = revealed,
        xp = xp,
        ambient = ambient,
        retreats = retreats,
        pending = pending,
        levelUpHp = levelUpHp,
        foughtSinceSceneStep = foughtSinceSceneStep,
        apart = apart,
        approval = approval,
        held = held,
    )

    // The loot of a fight won without the player's character while the party is split is held for it, adding up over
    // each such fight.
    private fun heldMore(event: DndEvent.TreasureFound): DndState {
        if (event.actor != ActorId.PLAYER || apart.isEmpty()) {
            throw Refusal("Loot is held only for the player's character while a member of the party is set apart")
        }
        if (event.gold == Coins.None && event.items.isEmpty()) return this
        val before = held
        if (before != null && event.gold.copper > Int.MAX_VALUE - before.gold.copper) {
            throw Refusal("The gold held can't go past ${Int.MAX_VALUE} copper")
        }
        return copy(
            held = Held(
                (before?.gold ?: Coins.None) + event.gold,
                before?.items.orEmpty() + event.items,
                before?.stowed.orEmpty() + event.stowed,
            ),
        )
    }

    // The player's character takes up all the loot held for it, once, at the rejoin that leaves no living member apart;
    // a member dead apart keeps no one from it.
    private fun released(): DndState {
        val loot = held?.takeIf { apart.none { actors[it]?.isDead == false } } ?: return this
        val taken = DndEvent.TreasureFound(ActorId.PLAYER, loot.gold, loot.items, loot.stowed)
        return copy(actors = actorsAfter(taken), gold = earned(loot.gold), held = null)
    }

    // The turn goes to the next in the order who is neither dead nor Stable, at most once round; whoever's turn it is
    // has its whole turn to spend. Theirs start too, though they can do nothing on them, so what each one passed over was
    // marked to have done since its last turn is over. What runs out as the turn passes is the rules' to log, never worked out here.
    private fun advanced(combat: Combat): DndState {
        val count = combat.order.size
        var index = combat.index
        var round = combat.round
        val passedOver = mutableSetOf<ActorId>()
        for (step in 0 until count) {
            index += 1
            if (index >= count) {
                index = 0
                round += 1
            }
            val next = actors[combat.order[index]]
            if (next != null && !next.isDead && !next.isStable) break
            passedOver += combat.order[index]
        }
        val turn = combat.at(index, round)
        return copy(
            actors = actors.values.map {
                when (it.id) {
                    turn.current -> it.copy(budget = Actor.Budget.Whole, usedThisTurn = emptyList())
                    in passedOver -> it.copy(usedThisTurn = emptyList())
                    else -> it
                }
            },
            combat = turn,
        )
    }

    // A weapon picked up goes to hand, and the turn is marked; one no longer lying there changes nothing.
    private fun pickedUp(event: DndEvent.ItemPickedUp): DndState {
        val combat = combat ?: return this
        val found = combat.dropped.getOrNull(event.place) ?: return this
        return copy(
            actors = actors.values.map {
                if (it.id != event.actor) return@map it
                it.copy(
                    inventory = Actor.Inventory(it.inventory.items + found.item, it.inventory.stowed),
                    usedThisTurn = it.usedThisTurn + DndEvent.ItemPickedUp.MARK,
                )
            },
            combat = combat.pickedUp(event.place),
        )
    }

    // Only monsters a fight keeps for later arrive in it, each once, on a square only if it is one of them, and ahead of
    // someone only if that one is in the order.
    private fun arrived(event: DndEvent.MonstersArrived): DndState {
        val arriving = event.monsters.map { it.id }
        val kept = combat?.plan?.arrivals?.map { it.actor }.orEmpty()
        if (combat == null || arriving.isEmpty() || arriving.distinct() != arriving || !kept.containsAll(arriving) ||
            arriving.any(actors::containsKey) || event.monsters.any { it.side != Actor.Side.Enemy } ||
            !arriving.containsAll(event.at.keys) || (event.aheadOf != null && event.aheadOf !in combat.order)
        ) {
            throw Refusal("Only monsters a fight keeps for later arrive in it")
        }
        return copy(actors = actors.values + event.monsters, combat = combat.joinedBy(arriving, event.at, event.aheadOf))
    }

    // Only a monster in a fight leaves it.
    private fun left(event: DndEvent.LeftFight): DndState {
        val leaving = actors[event.actor]
        if (combat == null || leaving == null || leaving.side != Actor.Side.Enemy) {
            throw Refusal("Only a monster in a fight leaves it")
        }
        return copy(actors = actors.values.filter { it.id != event.actor }, combat = combat.without(event.actor))
    }

    // Only the party stays once a fight is over, with what it threw back: the downed get up, the dead stay dead, and
    // nothing lasts past it, Concentration included, but what lingers. What its monsters were kept as goes with them.
    private fun ended(): DndState = copy(
        retreats = combat?.let { retreats - it.encounter } ?: retreats,
        actors = gatheredUp().filter { it.side == Actor.Side.Party }.map {
            // A living member not in the fight, on either side of the party's split, keeps its Hit Points, its death
            // saves, its Concentration and its effects; one dead before the fight began loses what does not outlast it,
            // as one in it does.
            if (combat?.order?.contains(it.id) == false && !it.isDead) return@map it
            it.copy(
                hp = if (it.isDown && !it.isDead) 1 else it.hp,
                deathSaves = if (it.isDead) it.deathSaves else Actor.DeathSaves.None,
                effects = it.effects.filter { effect -> outlasts(effect, it) },
                concentratingOn = null,
                budget = Actor.Budget.Whole,
                usedThisTurn = emptyList(),
            )
        },
        combat = null,
        foughtSinceSceneStep = true,
    )

    // An effect that lingers for hours outlasts the fight when a creature of the other side left it, and one that
    // lingers until cured, or lasts for hours whoever left it, always does; a light burning fuel burns on past it.
    internal fun outlasts(effect: ActiveEffect, bearer: Actor): Boolean = when (effect.lingers) {
        null -> effect.burning != null
        is ActiveEffect.Lingers.Hours -> actors[effect.caster]?.let { it.side != bearer.side } ?: false
        ActiveEffect.Lingers.UntilCured, is ActiveEffect.Lingers.Lasting -> true
    }

    // Every effect that lingers for hours has [hours] fewer, and every light burning fuel as much less fuel, each ending
    // once it has none left.
    private fun lingeredLess(hours: Int): List<Actor> = actors.values.map { actor ->
        if (actor.effects.none { it.runsDownByTheHour }) return@map actor
        actor.copy(effects = actor.effects.lingeredLess(hours))
    }

    // The same for the monsters each fight the party ran from keeps.
    private fun retreatsLingeredLess(hours: Int): Map<Encounter.Id, Retreat> =
        retreats.mapValues { (_, retreat) -> retreat.withEffects { it.lingeredLess(hours) } }

    // Each weapon lying where it landed goes back to whoever threw it, while it is still in the run.
    private fun gatheredUp(): List<Actor> = actors.values.map { actor ->
        val back = combat?.dropped.orEmpty().filter { it.by == actor.id }.map { it.item }
        if (back.isEmpty()) return@map actor
        actor.copy(inventory = Actor.Inventory(actor.inventory.items + back, actor.inventory.stowed))
    }

    // Every event about an actor is about one in the state: the rules made it for one, so one about anyone else is
    // a log that cannot have happened.
    private fun actorsAfter(event: DndEvent.ToActor): List<Actor> {
        val actor = actorNamedBy(event)
        val changed = when (event) {
            is DndEvent.Damaged -> actor.damaged(event)
            is DndEvent.Healed -> actor.healed(event.amount)
            is DndEvent.OptionGranted -> actor.copy(granted = actor.granted + event.option)
            // Told only: a check not even tried changes nothing.
            is DndEvent.ToolMissing -> actor
            // Held by the state until the next fight, not by the actor.
            is DndEvent.ConditionPending -> actor
            // Held by the state, not by the actor.
            is DndEvent.ApartChanged -> actor
            is DndEvent.DiseaseCaught -> actor.copy(diseases = actor.diseases.with(event.infection))
            is DndEvent.DiseaseChanged -> actor.copy(diseases = actor.diseases.with(event.infection))
            is DndEvent.DiseaseCured -> actor.copy(
                diseases = actor.diseases.without(event.disease),
                effects = actor.effects.filterNot { it.source == ActiveEffect.Source.ofDisease(event.disease) },
            )
            is DndEvent.TempHpGained -> actor.copy(tempHp = maxOf(actor.tempHp, event.amount))
            is DndEvent.DeathSaveRolled -> actor.deathSaveRolled(DeathSave.of(event.counts, event.total))
            is DndEvent.Stabilized -> actor.copy(deathSaves = Actor.DeathSaves.Stable)
            is DndEvent.EffectAdded -> actor.copy(effects = actor.effects + event.effect)
            is DndEvent.EffectEnded -> actor.without { it.source == event.source && (event.caster == null || it.caster == event.caster) }
            is DndEvent.EffectRanOut -> actor.without { it == event.effect }
            is DndEvent.EffectNarrowed -> actor.copy(
                effects = actor.effects.map {
                    if (it == event.effect) it.copy(lasts = ActiveEffect.Lasts.UntilCastersTurnEnds) else it
                },
            )
            is DndEvent.HaltEnded -> actor.copy(
                effects = actor.effects.filterNot {
                    it.caster == event.caster && it.what == ActiveEffect.What.Changes(Modifier.Halted)
                },
            )
            is DndEvent.EffectExtended -> actor.copy(
                effects = actor.effects.map {
                    val extended = it.source == event.source && it.caster == actor.id && it.extendable
                    if (extended) it.copy(lasts = ActiveEffect.Lasts.UntilCastersNextTurnEnds) else it
                },
            )
            is DndEvent.ConcentrationStarted -> actor.copy(concentratingOn = event.source)
            is DndEvent.ConditionRemoved ->
                actor.copy(effects = actor.effects.filterNot { it.what == ActiveEffect.What.Has(event.condition) })
            is DndEvent.ExhaustionChanged -> actor.copy(exhaustion = actor.exhaustion + event.levels)
            is DndEvent.HitPointsLowered -> {
                if (event.hp > actor.hp) throw Refusal("${actor.id.value}'s Hit Points can't be lowered to more")
                actor.copy(hp = event.hp)
            }
            is DndEvent.OrdealChanged -> actor.copy(ordeal = event.penalty)
            is DndEvent.Revived -> actor.copy(hp = event.hp, deathSaves = Actor.DeathSaves.None)
            is DndEvent.ExhaustedToDeath ->
                actor.copy(hp = 0, tempHp = 0, deathSaves = Actor.DeathSaves(0, MOST))
            is DndEvent.BudgetSpent -> actor.copy(budget = actor.budget.without(event.part))
            is DndEvent.ActionRegained -> actor.copy(budget = actor.budget.copy(action = true))
            is DndEvent.ReactionRegained -> actor.copy(budget = actor.budget.copy(reaction = true))
            is DndEvent.OncePerTurnUsed -> actor.copy(usedThisTurn = actor.usedThisTurn + event.mark)
            is DndEvent.ResourceSpent -> actor.copy(spent = actor.spent.plus(event.resource, event.amount))
            is DndEvent.ResourceRestored -> actor.copy(spent = actor.spent.restored(event.resource, event.restoring))
            is DndEvent.TreasureFound -> event.stowed.fold(actor) { it, item -> it.stowedFresh(item) }.copy(
                inventory = Actor.Inventory(actor.inventory.items + event.items, actor.inventory.stowed + event.stowed),
            )
            is DndEvent.GearChanged ->
                actor.copy(inventory = Actor.Inventory(actor.inventory.items, event.stowed), attuned = event.attuned)
            is DndEvent.Traded -> actor.copyLeaves(event.item, 0.takeUnless { event.bought })
                .let { if (event.stowed) it.stowedFresh(event.item) else it }
                .copy(inventory = actor.inventory.traded(event)).fuelKeptOnlyCarried()
            is DndEvent.Rested -> actor.rested(event)
            is DndEvent.ItemUsed -> actor.copyLeaves(event.item, event.copy).copy(
                inventory = Actor.Inventory(actor.inventory.items.lessOne(event.item), actor.inventory.stowed),
            ).fuelKeptOnlyCarried()
            is DndEvent.ChargesSpent -> actor.chargesChanged(event.item, event.copy, event.count)
            is DndEvent.ChargesRegained -> actor.chargesChanged(event.item, event.copy, -event.count)
            is DndEvent.FuelKept -> actor.copy(
                fuelKept = event.hours?.let { actor.fuelKept + (event.item to it) } ?: (actor.fuelKept - event.item),
            )
            is DndEvent.CharacterChosen -> {
                if (actor.monster != null) throw Refusal("${actor.id.value} is a monster, not a character to choose")
                actor.copy(
                    build = event.build,
                    pregen = event.pregen,
                    name = event.name,
                    hp = event.hp,
                    inventory = Actor.Inventory(event.inventory, actor.inventory.stowed),
                )
            }
            is DndEvent.CharacterAdvanced -> {
                val build = actor.build ?: throw Refusal("${actor.id.value} has no character to advance")
                if (event.entry.hitDie != null && levelUpHp == LevelUpHp.Average) {
                    throw Refusal("${actor.id.value} rolled its Hit Points in a run that takes the fixed value")
                }
                when (val advanced = build.then(event.entry)) {
                    is CharacterBuild.Result.Built -> actor.copy(build = advanced.build, hp = event.hp)
                    is CharacterBuild.Result.Refused ->
                        throw Refusal("${actor.id.value} can't take ${event.entry}: ${advanced.findings}")
                }
            }
            is DndEvent.SpellsPrepared -> {
                val build = actor.build ?: throw Refusal("${actor.id.value} has no spellbook to prepare from")
                if (!build.prepares(event.spells)) throw Refusal("${actor.id.value} can't prepare ${event.spells}")
                actor.copy(prepared = event.spells)
            }
            is DndEvent.InspirationGranted -> actor.copy(heroicInspiration = true)
            is DndEvent.InspirationSpent -> actor.copy(heroicInspiration = false)
        }
        return actors.values.map { if (it.id == actor.id) changed else it }
    }

    private fun earned(coins: Coins): Coins {
        if (coins.copper > Int.MAX_VALUE - gold.copper) throw Refusal("The party's gold can't go past ${Int.MAX_VALUE} copper")
        return gold + coins
    }

    private fun actorNamedBy(event: DndEvent.ToActor): Actor =
        actors[event.actor] ?: throw Refusal("Unknown actor ${event.actor.value}")

    override fun equals(other: Any?): Boolean = other is DndState && other.actors == actors && other.gold == gold &&
        other.difficulty == difficulty && other.combat == combat && other.shopBought == shopBought &&
        other.sinceLongRest == sinceLongRest && other.surprise == surprise && other.revealed == revealed &&
        other.xp == xp && other.ambient == ambient && other.retreats == retreats && other.pending == pending &&
        other.levelUpHp == levelUpHp && other.foughtSinceSceneStep == foughtSinceSceneStep && other.apart == apart &&
        other.approval == approval && other.held == held

    override fun hashCode(): Int =
        listOf(actors, gold, difficulty, combat, shopBought, sinceLongRest, surprise, revealed, xp, ambient, retreats, pending, levelUpHp, foughtSinceSceneStep, apart, approval, held)
            .hashCode()

    override fun toString(): String =
        "DndState(${actors.values}, gold=${gold.copper}, difficulty=$difficulty, combat=$combat, shopBought=$shopBought, " +
            "sinceLongRest=$sinceLongRest, surprise=$surprise, revealed=$revealed, xp=$xp, ambient=$ambient, retreats=$retreats, " +
            "pending=$pending, levelUpHp=$levelUpHp, foughtSinceSceneStep=$foughtSinceSceneStep, apart=$apart, approval=$approval, held=$held)"
}

// Each effect that lingers for hours has [hours] fewer, and each light burning fuel burns [hours] of it, each ending
// once it has none left: a light goes out as its fuel runs out.
private fun List<ActiveEffect>.lingeredLess(hours: Int): List<ActiveEffect> = mapNotNull { effect ->
    when (val lingers = effect.lingers) {
        null, ActiveEffect.Lingers.UntilCured -> when (val lit = effect.burning) {
            null -> effect
            else -> effect.burnedFor(lit, hours)
        }
        is ActiveEffect.Lingers.Hours ->
            if (lingers.hours > hours) effect.copy(lingers = ActiveEffect.Lingers.Hours(lingers.hours - hours)) else null
        is ActiveEffect.Lingers.Lasting ->
            if (lingers.hours > hours) effect.copy(lingers = ActiveEffect.Lingers.Lasting(lingers.hours - hours)) else null
    }
}

// [this] light burning [lit]'s fuel after it burns for [hours]: null once it has burned it all.
private fun ActiveEffect.burnedFor(lit: Modifier.Lit, hours: Int): ActiveEffect? =
    checkNotNull(lit.fuelLeft).takeIf { it > hours }?.let { copy(what = ActiveEffect.What.Changes(lit.copy(fuelLeft = it - hours))) }

// The effects [caster] kept up with its Concentration end, and it concentrates on nothing.
private fun Actor.concentrationEnded(caster: ActorId): Actor =
    without { it.caster == caster && it.lasts == ActiveEffect.Lasts.WhileConcentrating }
        .copy(concentratingOn = if (id == caster) null else concentratingOn)

// [this] creature without the effects [ended] picks out; the Temporary Hit Points a form among them makes vanish as it
// ends vanish with it.
private fun Actor.without(ended: (ActiveEffect) -> Boolean): Actor {
    val vanish = effects.any { ended(it) && (it.modifier as? Modifier.Form)?.tempHpVanish == true }
    return copy(effects = effects.filterNot(ended), tempHp = if (vanish) 0 else tempHp)
}

// Temporary Hit Points take the damage first, and the Death Saving Throws are what the damage left them; the effects
// any damage ends are the rules' to log after it, never ended here.
private fun Actor.damaged(event: DndEvent.Damaged): Actor {
    val absorbed = minOf(tempHp, event.amount)
    return copy(
        tempHp = tempHp - absorbed,
        hp = maxOf(0, hp - (event.amount - absorbed)),
        deathSaves = event.deathSaves ?: deathSaves,
    )
}

// A Long Rest heals to the maximum and clears Temporary Hit Points and Death Saving Throws, and takes away a level of
// Exhaustion; either rest leaves spent only what it did not give back.
private fun Actor.rested(event: DndEvent.Rested): Actor = when (event.rest) {
    Rest.Short -> copy(spent = event.spent)
    Rest.Long -> copy(
        spent = event.spent,
        hp = if (event.keepHp) hp else event.maxHp,
        tempHp = 0,
        deathSaves = Actor.DeathSaves.None,
        exhaustion = if (event.keepExhaustion) exhaustion else exhaustion + -1,
    )
}

// Bought, it is carried, in the pack when it goes there; sold, one copy goes, from the pack before from what is at
// hand.

/** It, keeping fuel apart only for the lights it still carries: the oil left in the last lamp it sold or used up goes with it. */
private fun Actor.fuelKeptOnlyCarried(): Actor = copy(fuelKept = fuelKept.filterKeys { it in inventory.items })

// The charges spent from each copy of [item] it carries, one for each, none spent where it has no entry.
private fun Actor.spentFrom(item: ContentId): List<Int> = chargesSpent[item] ?: List(inventory.items.count { it == item }) { 0 }

// The [copy] it carries of [item] leaving it, with the charges it has spent; a copy it doesn't carry is refused.
private fun Actor.copyLeaves(item: ContentId, copy: Int?): Actor {
    if (copy == null) return this
    val spent = spentFrom(item)
    if (copy > 0 && copy >= spent.size) throw Refusal("${id.value} carries no copy $copy of $item")
    return if (item in chargesSpent) spending(item, spent.filterIndexed { index, _ -> index != copy }) else this
}

// A fresh copy of [item] going into its pack, its charges placed after those of the copies stowed already: what is
// stowed is the first copies it carries, so the count kept for each copy stays with it.
private fun Actor.stowedFresh(item: ContentId): Actor {
    val spent = chargesSpent[item] ?: return this
    val stowed = inventory.stowed.count { it == item }
    return copy(chargesSpent = chargesSpent + (item to spent.take(stowed) + 0 + spent.drop(stowed)))
}

// It with [spent] the charges spent from each copy of [item], keeping no entry where none has spent any.
private fun Actor.spending(item: ContentId, spent: List<Int>): Actor =
    copy(chargesSpent = if (spent.any { it > 0 }) chargesSpent + (item to spent) else chargesSpent - item)

// [count] more charges spent from the [copy] it carries of [item], or fewer where it is negative: regained.
private fun Actor.chargesChanged(item: ContentId, copy: Int, count: Int): Actor {
    val spent = spentFrom(item)
    if (copy >= spent.size) throw Refusal("${id.value} carries no copy $copy of $item")
    val now = spent[copy] + count
    if (now < 0) throw Refusal("${id.value}'s $item regains more charges than it spent")
    return spending(item, spent.mapIndexed { index, it -> if (index == copy) now else it })
}

/**
 * Its charges spent kept one for each copy it carries: a copy come since has spent none, one gone took the first
 * copy's with it, and an item none of whose copies has spent any keeps no entry.
 */
internal fun Actor.chargesFollowCopies(): Actor {
    val kept = chargesSpent.mapValues { (item, spent) ->
        val carried = inventory.items.count { it == item }
        (spent + List(maxOf(0, carried - spent.size)) { 0 }).takeLast(carried)
    }.filterValues { spent -> spent.any { it > 0 } }
    return if (kept == chargesSpent) this else copy(chargesSpent = kept)
}

private fun Actor.Inventory.traded(event: DndEvent.Traded): Actor.Inventory = if (event.bought) {
    Actor.Inventory(items + event.item, if (event.stowed) stowed + event.item else stowed)
} else {
    Actor.Inventory(items.lessOne(event.item), stowed.lessOne(event.item))
}

// The diseases caught but [disease].
private fun List<Actor.Infection>.without(disease: ContentId): List<Actor.Infection> = filterNot { it.disease == disease }

// The diseases caught with [infection] in its disease's place, or last when it is a new one.
private fun List<Actor.Infection>.with(infection: Actor.Infection): List<Actor.Infection> =
    if (any { it.disease == infection.disease }) map { if (it.disease == infection.disease) infection else it } else this + infection

/** The list with the first copy of [item] taken out, so two daggers become one. */
internal fun List<ContentId>.lessOne(item: ContentId): List<ContentId> {
    val at = indexOf(item)
    return if (at < 0) this else take(at) + drop(at + 1)
}

// Any healing clears the Death Saving Throws, even none at 0 Hit Points.
private fun Actor.healed(amount: Int): Actor {
    if (amount > Int.MAX_VALUE - hp) throw Refusal("Hit Points can't go past ${Int.MAX_VALUE}")
    return copy(hp = hp + amount, deathSaves = Actor.DeathSaves.None)
}

private fun Actor.deathSaveRolled(outcome: DeathSave): Actor = when (outcome) {
    DeathSave.Revived -> copy(hp = 1, deathSaves = Actor.DeathSaves.None)
    DeathSave.Success -> copy(deathSaves = deathSaves.plus(1, 0))
    is DeathSave.Failures -> copy(deathSaves = deathSaves.plus(0, outcome.count))
}

// What it carries with one [item] fewer: the first it came by.
private fun Actor.without(item: ContentId): Actor {
    val items = inventory.items.toMutableList()
    items.remove(item)
    return copy(inventory = Actor.Inventory(items, inventory.stowed))
}
