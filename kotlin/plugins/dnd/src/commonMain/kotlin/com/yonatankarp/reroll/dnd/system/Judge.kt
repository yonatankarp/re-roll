package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.math.ceil

/**
 * What a party member's choices in a fight are worth to [side]'s party, as a sensible player weighs them. Everything is
 * in one unit, the damage a round one side takes off the other: hurting a foe is worth the share of its Hit Points taken
 * times what it deals a round, so the dangerous and the nearly dead go first; healing is worth the hits it keeps a
 * friend standing through. Averages only, never the game's dice, so weighing a choice changes nothing in the game.
 */
internal class Judge(private val state: DndState, side: Actor, private val rulebook: Rulebook) {
    private val standing = state.combat?.order.orEmpty().map(state.actors::getValue).filter { !it.isDown }
    private val party = standing.filter { it.side == side.side }
    private val foes = standing.filter { it.side != side.side }.filter(state.knownBy(side.side, rulebook))

    /** What an average foe deals a round. */
    private val meanFoeThreat =
        if (foes.isEmpty()) 1.0 else maxOf(1.0, foes.fold(0.0) { sum, foe -> sum + threat(foe) }) / foes.size

    /** The most one foe could deal in a round if every attack hit. */
    private val worstFoe = foes.fold(1.0) { most, foe -> maxOf(most, state.threat(foe, rulebook, Reckoning.Sure)) }

    /** What a point of damage on an average foe is worth. */
    private val rate = meanFoeThreat / maxOf(1.0, foes.fold(0.0) { sum, foe -> sum + foe.hp } / maxOf(1, foes.size))

    /** The rounds the fight is likely to last, 1 to 4: the foes' Hit Points over what the party deals a round. */
    private val horizon = (
        foes.fold(0.0) { sum, foe -> sum + foe.hp } / maxOf(1.0, party.fold(0.0) { sum, friend -> sum + threat(friend) })
        ).coerceIn(1.0, MOST_ROUNDS)

    /**
     * How dear a spell slot's level is, as a share of the caster's round: half while the fight is easily won, near
     * nothing while the party is losing.
     */
    private val slotPrice = (SLOT_PRICE - SLOT_PRICE * state.pressure(rulebook)).coerceIn(CHEAPEST_SLOT, DEAREST_SLOT)

    /**
     * What [choice] on [actor]'s turn is worth: what it does, less what it spends of what the actor can run out of. Null
     * for a choice that is not one of the actor's own actions, potions or features, which is weighed otherwise or not
     * at all.
     */
    fun worth(actor: Actor, choice: TurnChoice): Double? = when (choice) {
        is TurnChoice.Use -> attackWorth(actor, choice.action, state.actors.getValue(choice.target), choice.slot)
        is TurnChoice.UseFeature -> featureWorth(actor, choice)
        is TurnChoice.Drink -> drinkWorth(actor, choice)
        is TurnChoice.Cast -> castWorth(actor, choice)
        TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash,
        is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.HelpAttack,
        is TurnChoice.HelpCheck, is TurnChoice.Stabilise, is TurnChoice.PickUp, is TurnChoice.Grapple,
        is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.OffHand, is TurnChoice.Flee,
        -> null
    }

    /**
     * Taking the Dodge action: it spares [actor] about two hits in five from each foe that could attack it on its next
     * turn, worth something only while the actor has its action and is the party's lowest on Hit Points, as the foes go
     * for that one.
     */
    fun dodgeWorth(actor: Actor): Double {
        val lowest = party.minOf { it.hp }
        if (!actor.budget.action || actor.hp > lowest) return 0.0
        val coming = foes.filter { canReach(it, actor) }
        return keepUpWorth(actor, DODGED * coming.fold(0.0) { sum, foe -> sum + threat(foe) })
    }

    /**
     * What [actor]'s attack with [actionId] at [target] is worth: the damage it likely deals, as a share of the foe's Hit
     * Points, times what the foe deals a round. A bare Unarmed Strike gives up the mastery a mastered weapon would put on
     * the hit; a thrown weapon is out of hand until picked up, the last one most of all. A levelled spell deals its
     * damage at the level of the slot it spends ([slot], or the lowest that will do), whose price is paid for each level.
     */
    fun attackWorth(actor: Actor, actionId: KnownAction.Id, target: Actor, slot: Spell.Level? = null): Double {
        val known = actor.knownActions(rulebook).single { it.id == actionId }
        val level = actor.slotFor(actionId, slot)
        val action = level?.let { upcast ->
            val spell = checkNotNull(actor.spellOf(actionId))
            KnownAction(actionId, Attack(known.attack.bonus, listOf(spell.damageWith(upcast)), known.attack.range), known.cost)
        } ?: known
        val gained = hurtWorth(target, state.likelyDamage(actor, target, action, rulebook))
        if (gained <= 0) return gained
        val masterless = if (actionId == KnownAction.Id.UnarmedStrike && actor.mastersAWeapon()) BARE_HANDED else 1.0
        val thrown = actionId.thrownWeapon?.let { weapon ->
            if (actor.atHand().count { it == weapon } > 1) THROWN_ONE_OF_MORE else THROWN_THE_LAST
        } ?: 0.0
        val slotted = level?.let { slotPrice * it.value } ?: 0.0
        return gained * masterless - (thrown + slotted) * reference(actor)
    }

    /**
     * What casting [cast], a spell that strikes without a roll, is worth: all its darts at one creature, or spread as
     * [spread] spends them, chosen one by one or at the weakest; less the price of the slot's level. Null for choosing
     * targets one by one when the caster would pick no one ([nextPick]).
     */
    private fun castWorth(actor: Actor, cast: TurnChoice.Cast): Double? {
        val (spell, automatic) = actor.automatic(cast.spell)
        val level = actor.slotFor(KnownAction.Id.Cast(cast.spell), cast.slot)
        val targets = automatic.targetsAbove(level?.let(spell::levelsAbove) ?: 0)
        val reached = state.inReachOf(actor, spell, automatic.side, rulebook)
        val gained = when (val aim = cast.aim) {
            is TurnChoice.Cast.Aim.At -> worthOn(actor, state.actors.getValue(aim.target), cast.spell, automatic, targets.count)
            is TurnChoice.Cast.Aim.Choose -> {
                state.nextPick(actor, cast.spell, cast.slot, emptyList(), rulebook) ?: return null
                spread(actor, cast.spell, automatic, reached, targets)
            }
            TurnChoice.Cast.Aim.LowestHitPoints -> spread(actor, cast.spell, automatic, reached, targets)
        }
        if (gained <= 0) return gained
        return gained - (level?.let { slotPrice * it.value } ?: 0.0) * reference(actor)
    }

    /**
     * Several creatures or darts, spent as the caster would pick them: the creatures worth most, each once; or darts at
     * the creature worth most until it would drop, then the next.
     */
    private fun spread(
        actor: Actor,
        spell: Spell.Id,
        automatic: Spell.Resolution.Automatic,
        candidates: List<Actor>,
        targets: Spell.Resolution.Automatic.Targets,
    ): Double {
        val ranked = candidates.sortedByDescending { worthOn(actor, it, spell, automatic, 1) }
        return when (targets) {
            is Spell.Resolution.Automatic.Targets.Creatures ->
                ranked.take(targets.count).sumOf { maxOf(0.0, worthOn(actor, it, spell, automatic, 1)) }
            is Spell.Resolution.Automatic.Targets.Darts -> {
                var left = targets.count
                var total = 0.0
                for (target in ranked) {
                    if (left <= 0) break
                    val each = dartDamage(actor, target, automatic)
                    val needed = maxOf(1, ceil((target.hp + target.tempHp) / maxOf(1.0, each)).toInt())
                    val aimed = minOf(left, needed)
                    total += worthOn(actor, target, spell, automatic, aimed)
                    left -= aimed
                }
                total
            }
        }
    }

    /**
     * What [target] struck by [actor]'s [spell] is worth: [darts] darts' damage on average, or the bonuses it gives,
     * each a twelfth or so of the round of the one given it (at least half an average foe's) while the fight lasts,
     * and nothing where the caster's same spell already gives it.
     */
    private fun worthOn(actor: Actor, target: Actor, spell: Spell.Id, automatic: Spell.Resolution.Automatic, darts: Int): Double {
        val hurt = hurtWorth(target, dartDamage(actor, target, automatic) * darts)
        val source = ActiveEffect.Source.of(KnownAction.Id.Cast(spell).key)
        val already = target.effects.any { it.source == source && it.caster == actor.id }
        val each = if (already) 0.0 else BLESSED * maxOf(threat(target), HALF * meanFoeThreat)
        return hurt + each * automatic.bonuses.size
    }

    /** A dart's damage on average as [target] takes it; none for a spell without darts. */
    private fun dartDamage(actor: Actor, target: Actor, automatic: Spell.Resolution.Automatic): Double {
        val damage = automatic.damage ?: return 0.0
        return target.damageResponse(rulebook).takenOnAverage(damage.amount.doubledAverage(actor.numbers(rulebook)) / 2.0, damage.type)
    }

    /**
     * A feature's worth: what it does, less a little for the use it spends. One more action (offered only once the
     * actor's own is spent) is worth a round of what it deals.
     */
    private fun featureWorth(actor: Actor, use: TurnChoice.UseFeature): Double {
        val feature = checkNotNull(actor.build?.features?.find { it.id == use.feature })
        val gained = when (val effect = checkNotNull(feature.activation).effect) {
            is Feature.Activation.Effect.Heal -> healWorth(actor, effect.amount)
            Feature.Activation.Effect.ExtraAction -> rate * threat(actor)
            Feature.Activation.Effect.SteadyAim -> steadyAimWorth(actor)
        }
        if (gained <= 0) return gained
        val used = if (feature.uses == null) 0.0 else A_USE
        return gained - used * reference(actor)
    }

    /**
     * Steady Aim's worth for the rest of the turn: a quarter of [actor]'s round for its next attack's Advantage, while it
     * has the action to attack with, less three tenths for standing still, each for one round of the fight's likely
     * length. (It is offered only before it is used, so it never already holds the rogue.)
     */
    private fun steadyAimWorth(actor: Actor): Double {
        val round = 1.0 / horizon
        val aimed = if (actor.budget.action) AIMED * threat(actor) * round else 0.0
        return aimed + -ROOTED * threat(actor) * round
    }

    /** A potion's worth: the Hit Points it gives back, less the potion. */
    private fun drinkWorth(actor: Actor, drink: TurnChoice.Drink): Double {
        val gained = healWorth(actor, checkNotNull(rulebook.item(drink.potion)?.healing))
        return if (gained <= 0) gained else gained - A_POTION * reference(actor)
    }

    /** What [actor]'s round is worth, as the measure of what spending something costs it. */
    private fun reference(actor: Actor) =
        rate * maxOf(1.0, state.threat(actor, rulebook, Reckoning.Free), HALF * threat(actor))

    /** A foe's share of Hit Points taken by [dealt] damage, times what it deals a round; a harmless foe still has to go. */
    private fun hurtWorth(target: Actor, dealt: Double): Double {
        if (target.isDown || dealt <= 0) return 0.0
        val share = minOf(1.0, dealt / maxOf(1, target.hp + target.tempHp))
        return share * maxOf(threat(target), QUARTER * meanFoeThreat)
    }

    /**
     * Healing [target] by [amount] on average: nothing on one that can't regain Hit Points, and only what it keeps it
     * standing through.
     */
    private fun healWorth(target: Actor, amount: Amount): Double {
        if (target.cannotHeal) return 0.0
        val healed = amount.doubledAverage(target.numbers(rulebook)) / 2.0
        return keepUpWorth(target, minOf(healed, (target.maxHp(rulebook) - target.hp).toDouble()))
    }

    /**
     * Hit Points [kept] on a standing creature, by healing it or sparing it hits: worth most while the hardest hitter
     * could drop it before it acts again, and twice as much for the player, whose fall ends the run.
     */
    private fun keepUpWorth(target: Actor, kept: Double): Double {
        if (kept <= 0 || target.isDown) return 0.0
        val value = maxOf(threat(target), HALF * meanFoeThreat)
        val risk = (RISKIEST - target.hp / worstFoe).coerceIn(0.0, 1.0)
        val weight = if (target.id == ActorId.PLAYER) PLAYER_WEIGHT else 1.0
        return (risk * value * weight + KEPT_ANYWAY * value) * (kept / target.maxHp(rulebook))
    }

    /**
     * Whether [foe] could attack [target] on its next turn: not Incapacitated, and with an attack that reaches it from
     * where the foe stands or from a square it can move to. Either without a square, it could.
     */
    private fun canReach(foe: Actor, target: Actor): Boolean {
        if (foe.isIncapacitated) return false
        val positions = state.combat?.placement?.positions.orEmpty()
        val here = positions[foe.id] ?: return true
        if (positions[target.id] == null) return true
        val squares = listOf(here) + foe.squaresToMove(state, rulebook).map { it.reach.square }
        return squares.any { square ->
            val moved = state.apply(DndEvent.Moved(foe.id, square, 0))
            val there = moved.actors.getValue(foe.id)
            there.knownActions(rulebook).any { action -> there.foesInReach(action, moved, rulebook).any { it.id == target.id } }
        }
    }

    private fun threat(actor: Actor) = state.threat(actor, rulebook)

    /** Whether this creature has mastered a weapon among its actions. */
    private fun Actor.mastersAWeapon() = knownActions(rulebook).any { masteryOf(it.id, rulebook) != null }

    private companion object {
        const val DODGED = 0.4
        const val BLESSED = 0.12
        const val BARE_HANDED = 0.75
        const val THROWN_ONE_OF_MORE = 0.1
        const val THROWN_THE_LAST = 0.5
        const val A_USE = 0.15
        const val A_POTION = 0.3
        const val HALF = 0.5
        const val QUARTER = 0.25
        const val RISKIEST = 1.25
        const val PLAYER_WEIGHT = 2.0
        const val KEPT_ANYWAY = 0.05
        const val MOST_ROUNDS = 4.0
        const val SLOT_PRICE = 0.6
        const val CHEAPEST_SLOT = 0.03
        const val DEAREST_SLOT = 0.5
        const val AIMED = 0.25
        const val ROOTED = 0.3
    }
}
