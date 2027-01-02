package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.fog.fogged
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.frightenedInSight
import com.yonatankarp.reroll.dnd.sight.sees
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Attacking the objects on a fight's map, as Breaking Objects has it.

// shortcut: only the party attacks objects, with a weapon it wields or an Unarmed Strike, one attack a choice; thrown
// weapons, spells and features come per slice.
/**
 * The objects [this] creature, a party member with its action left, can attack on its turn: with each weapon it wields
 * and its Unarmed Strike, in the order known, each object not yet destroyed, that the party has seen, and that the
 * attack reaches from where it stands (within its reach or range of the object's nearest square, not behind Total
 * Cover), object by object in the order the map lists them. A companion attacks only the objects a foe still in the
 * fight gives up over ([objectives]); the player, any.
 */
internal fun Actor.smashes(state: DndState, rulebook: Rulebook): List<TurnChoice.Smash> {
    val combat = state.combat
    if (side != Actor.Side.Party || !budget.action || combat == null) return emptyList()
    val aims = if (id == ActorId.PLAYER) combat.objects else state.objectives()
    val standing = aims.filter { !it.destroyed && state.partyHasSeen(it) }
    return knownActions(rulebook)
        .filter { it.id is KnownAction.Id.Wielded || it.id == KnownAction.Id.UnarmedStrike }
        .filter { canAfford(it, rulebook) }
        .flatMap { action ->
            standing.filter { state.aimAt(this, action, it) != null }.map { TurnChoice.Smash(action.id, it.of.id) }
        }
}

/**
 * [attacker]'s attack at an object with its action, and what came of it. The d20 has Advantage and Disadvantage from
 * the attacker's own state alone; the total is the d20, the attack's bonus, what effects add to its attack rolls and 2
 * less for each level of Exhaustion, against the object's Armor Class with its cover added. A natural 1 misses, and a
 * d20 the attacker lands Critical Hits on hits as one, every damage die rolled twice. The damage, with what effects add
 * to a weapon's first damage, is taken type by type through the object's defences; all of it is lost when it comes to
 * less than the object's damage threshold. At 0 Hit Points the object is destroyed, the squares it filled open, and
 * its burst goes off where everyone then stands ([burstOf]).
 * Making the roll is an attack roll of the turn as any other ([firstAttackRollMark]), and spends each effect on the attacker's next attack and gives it away if it hid.
 */
// shortcut: an attack on an object sets off none of the attacker's riders (Heroic Inspiration, reactions, masteries,
// leaps, Rampage, Savage Attacker, Sneak Attack, weapon favors from `favorsOn`, the Light off-hand follow-up), all weaker;
// upgrade per rider when a book needs one.
internal fun DndState.smashed(attacker: ActorId, choice: TurnChoice.Smash, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val attacking = actors.getValue(attacker)
    val known = checkNotNull(attacking.knownActions(rulebook).find { it.id == choice.action }) {
        "${attacker.value} has no action ${choice.action}"
    }
    val thing = checkNotNull(combat?.thing(choice.thing)) { "The fight has no object ${choice.thing}" }
    val aim = aimAt(attacking, known, thing) ?: return emptyList()
    val attack = known.attack
    val edge = edgeAt(attacking, known, aim, rulebook)
    val made = attacking.rollD20Test(edge, attacking.attackBonus(attack), RollBonus.Roll.AttackRolls, dice)
    val (natural, total) = made
    val armorClass = thing.of.ac + aim.cover.acBonus
    val critical = attack.canCrit && natural >= attacking.criticalFrom
    val outcome = if (critical || (natural != D20Face.ONE && total >= armorClass)) AttackOutcome.Hit(critical) else AttackOutcome.Miss
    val against = DndEvent.RollReported.Against.Object(thing.of.id, armorClass, outcome, choice.action)
    val rolled = DndEvent.RollReported(attacker, natural, total, against, made.setAside)
    val spent = attacking.nextAttackSpent() + attacking.givenAway() + attacking.endedByItsDeeds(Deed.AttackRoll)
    val struck = when (outcome) {
        AttackOutcome.Miss -> emptyList()
        is AttackOutcome.Hit -> {
            val amount = damageTo(thing, attacking, known, critical, rulebook, dice)
            listOf(DndEvent.ObjectDamaged(thing.of.id, attacker, amount)) +
                listOfNotNull(
                    DndEvent.ObjectDestroyed(thing.of.id, if (thing.of.fills) thing.of.at else emptySet())
                        .takeIf { amount >= thing.hp },
                )
        }
    }
    val done = (listOfNotNull(attacking.firstAttackRollMark(this), rolled) + spent + struck).map { Occurrence.Own(it) }
    val destroyed = struck.any { it is DndEvent.ObjectDestroyed }
    return if (destroyed) done + afterOwn(done).burstOf(thing.of, rulebook, dice) else done
}

/**
 * The objects on the fight's map that some foe of the party still in the fight and standing flees or surrenders once destroyed, in
 * the order the map lists them.
 */
internal fun DndState.objectives(): List<Combat.Thing> {
    val combat = combat ?: return emptyList()
    val named = standingFoes(Actor.Side.Party)
        .mapNotNull { combat.plan.breaks[it.id] }
        .flatMap { listOfNotNull(it.flees, it.surrenders) }
        .filterIsInstance<Break.Destroyed>()
        .flatMap { it.objects }.toSet()
    return combat.objects.filter { it.of.id in named }
}

/** The square of [thing] an attack aims at, and the cover the object has there. */
private class ObjectAim(val square: Square, val feet: Int, val cover: Cover)

/**
 * Where [attacker]'s [action] aims at [thing] from where it stands: the square of it within reach or range with the
 * least cover, the nearest of equals; null when none is, or every one is behind Total Cover. The object's own squares
 * stand in the way of none of its squares, and each living creature between gives half cover.
 */
private fun DndState.aimAt(attacker: Actor, action: KnownAction, thing: Combat.Thing): ObjectAim? {
    val combat = combat ?: return null
    val positions = combat.placement.positions
    val from = positions[attacker.id] ?: return null
    val ground = if (thing.of.fills) combat.terrain.cleared(thing.of.at) else combat.terrain
    val between = actors.values.filter { it.id != attacker.id && !it.isDead }.mapNotNull { positions[it.id] }.toSet()
    return thing.of.at
        .filter { from.feetTo(it) <= action.attack.range.feet }
        .map { ObjectAim(it, from.feetTo(it), ground.cover(from, it, between)) }
        .filter { it.cover != Cover.Total }
        .minWithOrNull(compareBy<ObjectAim> { it.cover }.thenBy { it.feet })
}

/**
 * The edge [attacker]'s attack with [action] at an object has from the attacker's own state: Advantage from an effect on
 * its next attack or from attacking recklessly; Disadvantage from an effect on its next attack, a ranged attack with a standing foe beside it, the
 * object past the attack's normal range or on a square it can't see by the light, a Heavy weapon it is too weak for,
 * being Blinded, Grappled, Frightened of something it can see, or under a condition that hampers its attacks.
 */
// shortcut: Blindsight is not asked of a Blinded attacker (weaker); upgrade with objects among what senses reach.
private fun DndState.edgeAt(attacker: Actor, action: KnownAction, aim: ObjectAim, rulebook: Rulebook): Edge {
    val range = action.attack.range
    val crowded = !range.isMelee && standingFoes(attacker.side).any { !it.isIncapacitated && feetBetween(it, attacker) <= BESIDE }
    val weapon = (action.id as? KnownAction.Id.Wielded)?.let { rulebook.weapon(it.weapon) }
    val tooHeavy = attacker.build?.abilities?.let { weapon?.tooHeavyFor(it) } == true
    val grappled = attacker.effects.any { it.what == ActiveEffect.What.Has(Condition.Grappled) }
    return Edge.of(
        advantage = attacker.nextAttackHas(Modifier.AdvantageOnItsNextAttack) || attacker.attacksRecklessly(action.id, this, rulebook),
        disadvantage = attacker.nextAttackHas(Modifier.DisadvantageOnItsNextAttack) || crowded ||
            range.normal?.let { aim.feet > it } == true || !sees(attacker, aim.square, rulebook) || tooHeavy ||
            attacker.has(Condition.Blinded) || grappled || attacker.frightenedInSight(this) || attacker.isHamperedInAttacks,
    )
}

/**
 * The damage [attacking]'s hit with [known] deals [thing]: each damage rolled, twice over on a Critical Hit, the first
 * with what effects add to the weapon's damage, at least 0, then through the object's defences, and nothing at all when
 * the whole is less than its damage threshold.
 */
private fun DndState.damageTo(
    thing: Combat.Thing,
    attacking: Actor,
    known: KnownAction,
    critical: Boolean,
    rulebook: Rulebook,
    dice: Dice,
): Int {
    val numbers = attacking.numbers(rulebook)
    val times = if (critical) 2 else 1
    val bonus = attacking.damageBonus(known.id, rulebook)
    val dealt = known.attack.damage.withIndex().sumOf { (index, damage) ->
        val rolled = maxOf(0, damage.amount.roll(numbers, dice, times) + if (index == 0) bonus else 0)
        when (val taken = thing.of.defences.taken(rolled, damage.type)) {
            is DamageTaken.Hurt -> taken.amount
            is DamageTaken.Healed -> 0
        }
    }
    return if (thing.of.threshold?.let { dealt < it } == true) 0 else dealt
}

/** Whether the party has seen a square of [thing]: always, in a fight with no fog. */
private fun DndState.partyHasSeen(thing: Combat.Thing): Boolean {
    val picture = combat?.picture
    if (!fogged || picture == null) return true
    val seen = revealed[picture.id].orEmpty()
    return thing.of.at.any { Square(it.x + picture.corner.x, it.y + picture.corner.y) in seen }
}

private const val BESIDE = 5
