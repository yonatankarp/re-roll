package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * What a party member's choices in a fight are worth to [side]'s party, as a sensible player weighs them. Everything is
 * in one unit, the damage a round one side takes off the other: hurting a foe is worth the share of its Hit Points taken
 * times what it deals a round, so the dangerous and the nearly dead go first; healing is worth the hits it keeps a
 * friend standing through. Averages only, never the game's dice, so weighing a choice changes nothing in the game.
 */
internal class Judge(internal val state: DndState, side: Actor, internal val rulebook: Rulebook) {
    private val standing = state.combat?.order.orEmpty().map(state.actors::getValue).filter { !it.isDown }
    private val party = standing.filter { it.side == side.side }
    private val foes = state.knownFoes(side.side, rulebook)

    /** What an average foe deals a round. */
    internal val meanFoeThreat =
        if (foes.isEmpty()) 1.0 else maxOf(1.0, foes.fold(0.0) { sum, foe -> sum + threat(foe) }) / foes.size

    /** The most one foe could deal in a round if every attack hit. */
    private val worstFoe = foes.fold(1.0) { most, foe -> maxOf(most, state.threat(foe, rulebook, Reckoning.Sure)) }

    /** What a point of damage on an average foe is worth. */
    internal val rate = meanFoeThreat / maxOf(1.0, foes.fold(0.0) { sum, foe -> sum + foe.hp } / maxOf(1, foes.size))

    /** The rounds the fight is likely to last, 1 to 4: the foes' Hit Points over what the party deals a round. */
    internal val horizon = (
        foes.fold(0.0) { sum, foe -> sum + foe.hp } / maxOf(1.0, party.fold(0.0) { sum, friend -> sum + threat(friend) })
        ).coerceIn(1.0, MOST_ROUNDS)

    /**
     * How dear a spell slot's level is, as a share of the caster's round: half while the fight is easily won, near
     * nothing while the party is losing.
     */
    internal val slotPrice = (SLOT_PRICE - SLOT_PRICE * state.pressure(rulebook)).coerceIn(CHEAPEST_SLOT, DEAREST_SLOT)

    /**
     * The price of the slots [actor] spends casting [spell] with a slot of [level]: [slotPrice] for each level of that
     * slot and of the second one it spends besides ([secondSlotOn]); nothing with no slot. A spell attack spends no second
     * slot, so [attackWorth] prices its one.
     */
    internal fun slotsPrice(actor: Actor, spell: Spell, level: Spell.Level?): Double =
        level?.let { slotPrice * (it.value + (actor.secondSlotOn(spell, it)?.value ?: 0)) } ?: 0.0

    /**
     * What [choice] on [actor]'s turn is worth: what it does, less what it spends of what the actor can run out of. Null
     * for a choice that is not one of the actor's own actions, potions, scrolls or features, which is weighed otherwise
     * or not at all.
     */
    fun worth(actor: Actor, choice: TurnChoice): Double? = when (choice) {
        is TurnChoice.Use -> attackWorth(actor, choice.action, state.actors.getValue(choice.target), choice.slot)
        is TurnChoice.UseFeature -> featureWorth(actor, choice)
        is TurnChoice.Extend -> extendWorth(actor, choice)
        is TurnChoice.Drink -> drinkWorth(actor, choice)
        is TurnChoice.Cast -> castWorth(actor, choice)
        is TurnChoice.Read -> readWorth(actor, choice)
        is TurnChoice.UseItem -> throwWorth(actor, choice)
        is TurnChoice.MoveMark -> moveWorth(actor, choice)
        TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash,
        is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.HelpAttack,
        is TurnChoice.HelpCheck, is TurnChoice.Study, is TurnChoice.Stabilise, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash, is TurnChoice.Grapple,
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
     * Attacking recklessly, as [use] decides: what it adds to the best attack [actor] can make now, less what it opens
     * the actor to: a quarter more damage from each foe that could attack it on its next turn, the party taken to share
     * those attacks evenly.
     */
    fun recklessWorth(actor: Actor, use: TurnChoice.UseFeature): Double {
        val decided = Judge(state.apply(DndEvent.OncePerTurnUsed(actor.id, use.untilNextTurnMark)), actor, rulebook)
        val attacks = actor.attacks(state, rulebook)
        val best = { judge: Judge ->
            attacks.maxOfOrNull { judge.attackWorth(judge.state.actors.getValue(actor.id), it.action, judge.state.actors.getValue(it.target), it.slot) } ?: 0.0
        }
        val coming = foes.filter { canReach(it, actor) }.fold(0.0) { sum, foe -> sum + threat(foe) }
        return best(decided) - best(this) - keepUpWorth(actor, EXPOSED * coming / party.size)
    }

    /**
     * What [actor]'s attack with [actionId] at [target] is worth: the damage it likely deals, as a share of the foe's Hit
     * Points, times what the foe deals a round. A bare Unarmed Strike gives up the mastery a mastered weapon would put on
     * the hit; a thrown weapon is out of hand until picked up, the last one most of all. A levelled spell deals its
     * damage at the level of the slot it spends ([slot], or the lowest that will do), whose price is paid for each level.
     * A spell attack's every beam goes at the target, and its rider adds what it is worth on a hit ([riderWorth]).
     */
    fun attackWorth(actor: Actor, actionId: KnownAction.Id, target: Actor, slot: Spell.Level? = null): Double {
        val known = actor.knownActions(rulebook).single { it.id == actionId }
        val level = actor.slotFor(actionId, slot)
        val action = level?.let { upcast ->
            KnownAction(actionId, Attack(known.attack.bonus, listOf(actor.spellAttackDamage(actionId, upcast)), known.attack.range), known.cost)
        } ?: known
        val gained = hurtWorth(target, state.likelyDamage(actor, target, action, rulebook) * actor.beamsOf(actionId, level)) +
            riderWorth(actor, action, target, level)
        if (gained <= 0) return gained
        val masterless = if (actionId == KnownAction.Id.UnarmedStrike && actor.mastersAWeapon()) BARE_HANDED else 1.0
        val thrown = actionId.thrownWeapon?.let { weapon ->
            if (actor.atHand().count { it == weapon } > 1) THROWN_ONE_OF_MORE else THROWN_THE_LAST
        } ?: 0.0
        val slotted = level?.let { slotPrice * it.value } ?: 0.0
        return gained * masterless - (thrown + slotted) * reference(actor)
    }

    /** A potion's worth: the Hit Points it gives back, less the potion. */
    private fun drinkWorth(actor: Actor, drink: TurnChoice.Drink): Double {
        val gained = healWorth(actor, checkNotNull(rulebook.item(drink.potion)?.healing))
        return if (gained <= 0) gained else gained - AN_ITEM * reference(actor)
    }

    /** What [actor]'s round is worth, as the measure of what spending something costs it. */
    internal fun reference(actor: Actor) =
        rate * maxOf(1.0, state.threat(actor, rulebook, Reckoning.Free), HALF * threat(actor))

    /** A foe's share of Hit Points taken by [dealt] damage, times what it deals a round; a harmless foe still has to go. */
    internal fun hurtWorth(target: Actor, dealt: Double): Double {
        if (target.isDown || dealt <= 0) return 0.0
        val share = minOf(1.0, dealt / maxOf(1, target.hp + target.tempHp))
        return share * maxOf(threat(target), QUARTER * meanFoeThreat)
    }

    /**
     * What catching [friend] in [dealt] damage costs: more than the same blow on a foe gains, half again its share of Hit
     * Points taken times the greater of its round and an average foe's. Nothing on one already down. (A caster never
     * stands in its own area.)
     */
    internal fun friendHurtWorth(friend: Actor, dealt: Double): Double {
        if (friend.isDown || dealt <= 0) return 0.0
        val share = minOf(1.0, dealt / maxOf(1, friend.hp + friend.tempHp))
        return -FRIENDLY_FIRE * share * maxOf(threat(friend), meanFoeThreat)
    }

    /** Healing [target] by [amount], worked out for the target itself, on average ([healWorth]). */
    internal fun healWorth(target: Actor, amount: Amount): Double =
        healWorth(target, amount.doubledAverage(target.numbers(rulebook)) / 2.0)

    /**
     * Healing [target] by [healed] Hit Points: nothing on one that can't regain Hit Points; bringing one down back up is
     * worth the greater of its round and half an average foe's, twice that for the player; on one standing, only what
     * it keeps it standing through.
     */
    internal fun healWorth(target: Actor, healed: Double): Double {
        if (target.cannotHeal) return 0.0
        if (target.isDown) return maxOf(threat(target), HALF * meanFoeThreat) * playerWeight(target)
        return keepUpWorth(target, minOf(healed, (target.maxHp(rulebook) - target.hp).toDouble()))
    }

    /**
     * Hit Points [kept] on a standing creature, by healing it or sparing it hits: worth most while the hardest hitter
     * could drop it before it acts again, and twice as much for the player, whose fall ends the run.
     */
    internal fun keepUpWorth(target: Actor, kept: Double): Double {
        if (kept <= 0 || target.isDown) return 0.0
        val value = maxOf(threat(target), HALF * meanFoeThreat)
        val risk = (RISKIEST - target.hp / worstFoe).coerceIn(0.0, 1.0)
        return (risk * value * playerWeight(target) + KEPT_ANYWAY * value) * (kept / target.maxHp(rulebook))
    }

    /** The player counts twice, as its fall ends the run. */
    private fun playerWeight(target: Actor) = if (target.id == ActorId.PLAYER) PLAYER_WEIGHT else 1.0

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

    internal fun threat(actor: Actor) = state.threat(actor, rulebook)

    /** Whether this creature has mastered a weapon among its actions. */
    private fun Actor.mastersAWeapon() = knownActions(rulebook).any { masteryOf(it.id, rulebook) != null }

    internal companion object {
        const val DODGED = 0.4
        const val EXPOSED = 0.25
        const val BARE_HANDED = 0.75
        const val THROWN_ONE_OF_MORE = 0.1
        const val THROWN_THE_LAST = 0.5
        const val A_USE = 0.15
        const val AN_ITEM = 0.3
        const val HALF = 0.5
        const val QUARTER = 0.25
        const val RISKIEST = 1.25
        const val PLAYER_WEIGHT = 2.0
        const val KEPT_ANYWAY = 0.05
        const val MOST_ROUNDS = 4.0
        const val SLOT_PRICE = 0.6
        const val CHEAPEST_SLOT = 0.03
        const val DEAREST_SLOT = 0.5
        const val HARDER_HITTING = 0.2
        const val FRIENDLY_FIRE = 1.5
    }
}
