package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * [attacker]'s hit with its [action] on [target], its damage rolled ([hitRolled]) then dealt ([hitDealt]): every damage
 * die rolled twice over on a Critical Hit. A stat
 * block's attack that prints more damage against a Bloodied target or with Advantage deals it then ([occasionalDamage]).
 * A stat block's dice for a roll with Advantage, or a rogue's Sneak Attack dice, are rolled first and added to the first
 * damage, and so is what the attacker's effects add to a weapon attack's ([damageBonus]), as Rage Damage, never doubled.
 * Once a turn, Savage Attacker rolls a weapon's first damage twice and keeps the higher. An attack
 * [withoutModifier] deals none of the weapon's ability modifier above 0 with its first damage. The damage of each type,
 * at least 0, is then dealt type by type in the order the attack lists them, as [dealt] does. A levelled spell deals
 * the damage of the [slot] it was cast with. Each favor on the attacker its weapon hit carries ([favorsOn]), then each
 * mark the attacker left on the target ([marksBy]), rolls its dice, twice over on a Critical Hit, after the attack's own
 * and deals them after it, in that order. Each feature [riding] the hit rolls its damage after them, in the order picked
 * and twice over on a Critical Hit; once the rest has dealt the target damage, it spends its use, deals its own and
 * leaves the rest of what it does once all is dealt ([ridersLeft]), and otherwise does nothing.
 * A target with a stat block's damage cut, as Deflect Missile, rolls it after
 * them all and takes it off them before any is dealt ([cut]). A stat block action printed to grapple then grapples the
 * target, as [grappledOnAHit] says, a stat block action leaves the other effects its hit prints, as [leftOnAHit] says,
 * and the spell leaves its rider on it, as [riderOf] says. A spell
 * attack whose caster picks its type deals the [type] picked as it was cast; with none picked, and a stat block's damage
 * printed with `types`, it deals the one the target takes the most from ([typedAgainst]); a spell attack that leaps
 * [Struck.leaps] when two or more of its first damage's dice show the same number.
 */
internal fun DndState.hitRolled(frame: DndFrame.ApplyHit, rulebook: Rulebook, dice: Dice): RolledHit {
    val attacker = frame.attacker
    val action = frame.action
    val target = frame.target
    val critical = frame.critical
    val edge = frame.edge
    val withoutModifier = frame.withoutModifier
    val slot = frame.slot
    val type = frame.type
    val riding = frame.riding
    val hitting = actors.getValue(attacker)
    val attack = hitting.knownActions(rulebook).single { it.id == action }.attack
    // A stat block's attack that prints more damage for a Bloodied target, or with Advantage, deals it then.
    val known = hitting.occasionalDamage(action, actors.getValue(target), edge, rulebook)
        ?: attack.damage
    // A levelled spell deals the damage of the slot it was cast with.
    val damages = hitting.typedAgainst(action, actors.getValue(target), slot?.let { listOf(hitting.spellAttackDamage(action, it)) } ?: known, rulebook, type)
    val leaping = hitting.spellAttackOf(action)?.leap != null
    val faces = mutableListOf<Int>()
    val numbers = hitting.numbers(rulebook)
    val times = if (critical) CRITICAL else 1
    val advantageDamage = hitting.playedStatBlock(rulebook)?.advantageDamage
    val sneak = sneakAttack(hitting, action, actors.getValue(target), edge, rulebook)
    val wounding = woundedFoeDamage(hitting, action, actors.getValue(target), rulebook)
    val extra = (advantageDamage?.takeIf { edge == Edge.Advantage }?.roll(dice, times) ?: 0) +
        (sneak?.dice?.roll(numbers, dice, times) ?: 0) +
        (wounding?.roll(dice, times) ?: 0)
    val savage = SavageDamage.strikes(hitting, action)
    val events = mutableListOf<Occurrence<DndEvent>>()
    if (sneak != null) events += Occurrence.Own(DndEvent.OncePerTurnUsed(attacker, SNEAK_ATTACK))
    if (wounding != null) events += Occurrence.Own(DndEvent.OncePerTurnUsed(attacker, WOUNDED_FOE))
    if (savage) events += Occurrence.Own(DndEvent.OncePerTurnUsed(attacker, SavageDamage.used))
    // An attack without its modifier deals none of the weapon's ability modifier above 0.
    val unmodified = if (withoutModifier) maxOf(0, hitting.weaponModifier(action, rulebook)) else 0
    val bonus = hitting.damageBonus(action, rulebook)
    val byType = linkedMapOf<DamageType, Int>()
    damages.forEachIndexed { index, damage ->
        // A leaping attack's first damage notes each face its dice show.
        val rolling = if (leaping && index == 0) Noting(dice, faces) else dice
        val roll = { damage.amount.roll(numbers, rolling, times) }
        val first = if (index == 0) extra + bonus - unmodified else 0
        val rolled = (if (savage && index == 0) SavageDamage.exact(roll) else roll()) + first
        byType[damage.type] = (byType[damage.type] ?: 0) + maxOf(0, rolled)
    }
    // The favors on the attacker, then the marks it left on the target, each rolled after the attack's own damage and
    // dealt after it.
    val favors = hitting.favorsOn(action).map { mapOf(it.type to it.dice.roll(dice, times)) }
    val marks = actors.getValue(target).marksBy(hitting).map { mapOf(it.type to it.dice.roll(dice, times)) }
    // The features riding the hit add their damage after the rest, rolled twice over on a Critical Hit as its own is.
    val ridden = ridersDamage(hitting, riding, times, dice)
    // A stat block's Reaction may cut the damage once it is all rolled, before any of it is dealt.
    val cut = cut(listOf(byType) + favors + marks + ridden, attack, actors.getValue(target), rulebook, dice)
    val parts = cut?.parts ?: (listOf(byType) + favors + marks + ridden)
    events += cut?.spent.orEmpty().map { Occurrence.Own(it) }
    return RolledHit(events, parts, ridden.size, faces.distinct().size < faces.size)
}

/**
 * A hit's damage rolled: what rolling it did ([events], as a once-a-turn use, a damage cut's Reaction), the [parts] of
 * damage to deal in order, the last [riders] of them the features' riding the hit, and whether its attack [leaps].
 */
internal class RolledHit(events: List<Occurrence<DndEvent>>, parts: List<Map<DamageType, Int>>, val riders: Int, val leaps: Boolean) {
    val events: List<Occurrence<DndEvent>> = events.toList()
    val parts: List<Map<DamageType, Int>> = parts.toList()
}

/** [frame]'s hit dealt with the damage [rolled] for it, as [hitRolled] says. */
internal fun DndState.hitDealt(frame: DndFrame.ApplyHit, rolled: RolledHit, rulebook: Rulebook, dice: Dice): Struck {
    val attacker = frame.attacker
    val action = frame.action
    val target = frame.target
    val critical = frame.critical
    val riding = frame.riding
    val hitting = actors.getValue(attacker)
    val events = rolled.events
    val parts = rolled.parts
    val rider = riderOf(hitting, action, target, frame.slot, rulebook).map { Occurrence.Own(it) }
    // Favors and marks are a spell's, so only the attack's own damage can be a nonmagical attack's.
    val nonmagical = hitting.attacksNonmagically(action, rulebook)
    val own = parts.size - rolled.riders
    // Every part of the hit's damage is one instance of it, each part judged on the target as the parts before it left
    // it, with the instance weighed as the hit found it and what the parts before that one left over.
    val found = afterOwn(events)
    fun List<Occurrence<DndEvent>>.dealing(index: Int, hits: Map<DamageType, Int>) = this + afterOwn(this).dealt(
        target, hits, critical, rulebook, dice, laughs = false, nonmagicalAttack = nonmagical && index == 0, whole = false,
        found = found.actors.getValue(target), over = found.leftOver(drop(events.size), target),
    )
    val struckOwn = parts.take(own).foldIndexed(events.toList()) { index, so, hits -> so.dealing(index, hits) }
    // The features riding the hit are used only once the rest of it has dealt the target damage: each spends its use
    // and deals its own after it.
    val ownHurt = struckOwn.drop(events.size).takenBy(target) > 0
    val parted = if (ownHurt) {
        parts.drop(own).foldIndexed(struckOwn + ridersSpent(hitting, riding)) { index, so, hits -> so.dealing(own + index, hits) }
    } else {
        struckOwn
    }
    // The hit's damage, all its parts, is one instance of damage: Undead Fortitude weighs it once, and then, once it
    // hurt the target, the saves damage gives it again are made once. It hurt the target however little of it Undead
    // Fortitude left told.
    val hurt = parted.drop(events.size).takenBy(target) > 0
    val fortified = events + afterOwn(events).fortified(target, parted.droppedLast(events.size, target).drop(events.size), critical, rulebook, dice)
    val struck = if (hurt) {
        val after = afterOwn(fortified)
        fortified + after.savedOnDamage(after.actors.getValue(target), rulebook, dice).map { Occurrence.Own(it) }
    } else {
        fortified
    }
    // One hit sets off one fit of laughter at most, however many parts its damage is dealt in.
    val laughed = if (hurt) {
        afterOwn(struck).laughed(target, parts.flatMap { hits -> hits.filterValues { it > 0 }.keys }.toSet(), rulebook, dice)
    } else {
        emptyList()
    }
    val dealt = struck + laughed
    val grappled = grappledOnAHit(hitting, action, target, dealt, rulebook)
    val left = leftOnAHit(hitting, action, target, dealt, rulebook)
    val rode = afterOwn(dealt + grappled + left + rider).ridersLeft(hitting, riding, target, ownHurt, rulebook)
    return Struck(dealt + stabilized(hitting, action, target, dealt, rulebook) + grappled + left + rider + rode, rolled.leaps)
}

/**
 * These events of one instance of damage, from [from] on, with [target] told downed or defeated right after the last of
 * its damage to it and the effects that damage ends: an instance is one however many parts it is dealt in, so a part
 * that drops the target is not told before the rest, and a target the instance kills outright is told defeated alone,
 * never downed first. Only what is told moves or goes, so the creatures stand as the instance left them either way.
 */
private fun List<Occurrence<DndEvent>>.droppedLast(from: Int, target: ActorId): List<Occurrence<DndEvent>> {
    val killed = drop(from).any { (it as? Occurrence.Told)?.event.let { event -> event is NarrativeEvent.ActorDefeated && event.actor == target } }
    val told = if (killed) filterIndexed { index, occurrence -> index < from || !occurrence.downs(target) } else this
    val last = told.indexOfLast { (it as? Occurrence.Own)?.event.let { event -> event is DndEvent.Damaged && event.actor == target } }
    val early = (from until maxOf(from, last)).filter { told[it].drops(target) }.toSet()
    if (early.isEmpty()) return told
    return (0..last).filter { it !in early }.map(told::get) + early.map(told::get) + told.drop(last + 1)
}

/** Whether this tells of [target] downed. */
private fun Occurrence<DndEvent>.downs(target: ActorId): Boolean = (this as? Occurrence.Told)?.event.let { it is NarrativeEvent.ActorDowned && it.actor == target }

/** Whether this tells of [target] downed or defeated. */
private fun Occurrence<DndEvent>.drops(target: ActorId): Boolean = when (this) {
    is Occurrence.Own -> false
    is Occurrence.Told -> event.let { (it as? NarrativeEvent.ActorDefeated)?.actor == target || (it as? NarrativeEvent.ActorDowned)?.actor == target }
}

/**
 * A stat block's hit that prints it leaves a creature its damage ([dealt]) drops to 0 Hit Points Stable, unless the hit
 * killed it; one already at 0 is left as the hit left it.
 */
private fun DndState.stabilized(
    hitting: Actor,
    action: KnownAction.Id,
    target: ActorId,
    dealt: List<Occurrence<DndEvent>>,
    rulebook: Rulebook,
): List<Occurrence<DndEvent>> {
    val printed = (action as? KnownAction.Id.Printed)?.let { place -> hitting.playedStatBlock(rulebook)?.action(place.index) }
    val after = afterOwn(dealt).actors.getValue(target)
    val drops = actors.getValue(target).hp > 0 && after.isDown && !after.isDead
    return if (printed?.stabilizes == true && drops) listOf(Occurrence.Own(DndEvent.Stabilized(target))) else emptyList()
}

/** What a hit did ([events]), and whether it [leaps] on to another creature. */
internal class Struck(val events: List<Occurrence<DndEvent>>, val leaps: Boolean)

/** [dice] noting each face they roll in [faces]. */
private class Noting(private val dice: Dice, private val faces: MutableList<Int>) : Dice {
    override fun below(count: Int): Int = dice.below(count)

    override fun roll(sides: Int): Int = dice.roll(sides).also { faces += it }
}

/**
 * [hits] of damage by type dealt to [target] one after another, each on the creature as the last left it: what its
 * defences make of each, from a [nonmagicalAttack] or not, a party member's share of what hurts it, and what that does,
 * all of it one instance of damage with any dealt before it to the creature as the instance [found] it, which left
 * [over] past its Hit Points, so
 * told downed or defeated after the last of it; then, once they hurt it, the saves damage gives it again
 * ([savedOnDamage]), and, unless it is a fit of laughter's own, the laughter it sets off ([laughed]). The damage is one
 * instance for Undead Fortitude ([fortified]) and those saves, unless it is a part of a hit ([whole] false), which is
 * dealt alone here and leaves the telling, both and the laughter to the hit, weighing all its parts together.
 */
internal fun DndState.dealt(
    target: ActorId,
    hits: Map<DamageType, Int>,
    critical: Boolean,
    rulebook: Rulebook,
    dice: Dice,
    laughs: Boolean = true,
    nonmagicalAttack: Boolean = false,
    whole: Boolean = true,
    found: Actor = actors.getValue(target),
    over: Int = 0,
): List<Occurrence<DndEvent>> {
    var state = this
    val loop = mutableListOf<Occurrence<DndEvent>>()
    for ((type, amount) in hits) {
        val now = state.actors.getValue(target)
        val dealt = when (val taken = state.damageResponseOf(now, rulebook).taken(amount, type, nonmagicalAttack)) {
            is DamageTaken.Healed -> healedBy(now, taken.amount, rulebook)
            is DamageTaken.Hurt -> hurtBy(now, state.partyShare(now, taken.amount), type, critical, rulebook, state.markerOf(now), found, over + leftOver(loop, target))
        }
        loop += dealt
        state = state.afterOwn(dealt)
    }
    if (!whole) return loop
    val events = fortified(target, loop.droppedLast(0, target), critical, rulebook, dice)
    state = afterOwn(events)
    // It was hurt however little of the damage Undead Fortitude left told.
    if (loop.takenBy(target) <= 0) return events
    val saved = events + state.savedOnDamage(state.actors.getValue(target), rulebook, dice).map { Occurrence.Own(it) }
    return if (laughs) saved + state.laughed(target, hits.filterValues { it > 0 }.keys, rulebook, dice) else saved
}

/** Damage absorbed heals instead, up to the maximum, and not at all while the creature can't heal. */
private fun healedBy(target: Actor, amount: Int, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val healed = if (target.cannotHeal) 0 else minOf(amount, target.maxHp(rulebook) - target.hp)
    return if (healed > 0) listOf(Occurrence.Own(DndEvent.Healed(target.id, healed))) else emptyList()
}

/** The creature whose turn it is, when [target] bears its mark; null otherwise. */
private fun DndState.markerOf(target: Actor): ActorId? =
    combat?.current?.takeIf { current -> target.effects.any { it.caster == current && it.modifier is Modifier.Marked } }

/**
 * [amount] damage of [type] taken, and right after it each effect on [target] that any damage ends runs out, once, and
 * its Regeneration is stopped where [type] stops it ([regenerationStoppedBy]).
 * The part is one of an instance of damage, which found the creature as [found] and whose parts before this one left
 * [over] past its Temporary Hit Points and Hit Points as each found them. What the whole instance leaves over kills a
 * party member outright when it is at least the maximum, once; otherwise one dropping to 0 is downed, and an enemy
 * dropping to 0 is defeated. Only an instance that found a party member at 0 fails its Death Saving Throws, and only
 * with its first part that gets past its Temporary Hit Points. A creature dropping while it bears the mark of the
 * creature whose turn it is ([marker]) marks that turn ([Actor.TurnMark.MARK_DROPPED]), so a mark that moves only on a
 * later turn waits for one.
 */
private fun hurtBy(
    target: Actor,
    amount: Int,
    type: DamageType,
    critical: Boolean,
    rulebook: Rulebook,
    marker: ActorId?,
    found: Actor,
    over: Int,
): List<Occurrence<DndEvent>> {
    if (amount <= 0) return emptyList()
    val remaining = amount - target.tempHp - target.hp
    val party = target.side == Actor.Side.Party
    val massive = party && !target.isDead && remaining >= 0 && over + remaining >= target.maxHp(rulebook)
    val failing = found.hp == 0 && over == 0
    val damaged = Occurrence.Own(DndEvent.Damaged(target.id, amount, critical, massive, type, target.deathSavesHurt(if (failing) amount else 0, critical, massive)))
    val dropped = target.hp > 0 && remaining >= 0
    val told = when {
        !party && dropped -> NarrativeEvent.ActorDefeated(target.id)
        massive -> NarrativeEvent.ActorDefeated(target.id)
        dropped -> NarrativeEvent.ActorDowned(target.id)
        else -> null
    }
    val markDropped = marker?.takeIf { dropped }?.let { Occurrence.Own(DndEvent.OncePerTurnUsed(it, Actor.TurnMark.MARK_DROPPED)) }
    val woken = target.effects.filter { it.endsOnDamage }.distinct().map { Occurrence.Own(DndEvent.EffectRanOut(target.id, it)) }
    val stopped = target.regenerationStoppedBy(type, rulebook)?.let { Occurrence.Own(it) }
    return listOf(damaged) + woken + listOfNotNull(told?.let { Occurrence.Told(it) }, markDropped, stopped)
}

/**
 * What the damage to [target] in [events], dealt one after another on this state, left over past its Temporary Hit
 * Points and Hit Points as each part found them: healing between the parts counts, as the creature really stood. The
 * events are the parts as dealt, before Undead Fortitude weighs the instance, so none holds any damage off.
 */
private fun DndState.leftOver(events: List<Occurrence<DndEvent>>, target: ActorId): Int {
    var state = this
    var over = 0
    for (occurrence in events) {
        val hurt = ((occurrence as? Occurrence.Own)?.event as? DndEvent.Damaged)?.takeIf { it.actor == target }
        if (hurt != null) {
            val now = state.actors.getValue(target)
            over += maxOf(0, hurt.amount - now.tempHp - now.hp)
        }
        state = state.afterOwn(listOf(occurrence))
    }
    return over
}

/** A party member's share of [amount] damage: the fight's, or the difficulty's. Anyone else takes it all. */
internal fun DndState.partyShare(target: Actor, amount: Int): Int =
    if (target.side == Actor.Side.Party) (combat?.partyShare ?: difficulty.share).of(amount) else amount

/**
 * The damage taken by [target] in these events, all told: the damage told and what Undead Fortitude held off.
 * Every rule that weighs the damage a creature took reads it here.
 */
internal fun List<Occurrence<DndEvent>>.takenBy(target: ActorId): Int = sumOf { occurrence ->
    ((occurrence as? Occurrence.Own)?.event as? DndEvent.Damaged)?.takeIf { it.actor == target }?.let { it.amount + it.held } ?: 0
}

/** The damage these events tell [target] took, after Undead Fortitude's cut, all told. */
internal fun List<Occurrence<DndEvent>>.damageTo(target: ActorId): Int = sumOf { occurrence ->
    when (occurrence) {
        is Occurrence.Own -> occurrence.event.damageTo(target)
        is Occurrence.Told -> 0
    }
}

/** The damage this event deals [target]: a hurt's amount, and nothing for any other event. */
private fun DndEvent.damageTo(target: ActorId): Int = when (this) {
    is DndEvent.Damaged -> if (actor == target) amount else 0
    is DndEvent.RollReported, is DndEvent.Healed, is DndEvent.DeathSaveRolled, DndEvent.TurnAdvanced, is DndEvent.InitiativeSwapped,
    DndEvent.CombatEnded, is DndEvent.Retreated, is DndEvent.LeftFight, is DndEvent.MonstersArrived, is DndEvent.TreasureFound, is DndEvent.BudgetSpent, is DndEvent.OncePerTurnUsed,
    is DndEvent.DamageShareLowered, is DndEvent.TempHpGained, is DndEvent.Stabilized, is DndEvent.EffectAdded,
    is DndEvent.EffectEnded, is DndEvent.HaltEnded, is DndEvent.EffectExtended, is DndEvent.ConditionRemoved, is DndEvent.ExhaustionChanged,
    is DndEvent.ExhaustedToDeath, is DndEvent.OrdealChanged, is DndEvent.Revived, is DndEvent.HitPointsLowered, is DndEvent.EffectRanOut, is DndEvent.EffectNarrowed,
    is DndEvent.ActionRegained, is DndEvent.ReactionRegained, is DndEvent.ResourceSpent, is DndEvent.ResourceRestored,
    is DndEvent.GearChanged, is DndEvent.GoldSpent, is DndEvent.CharacterChosen, is DndEvent.InspirationGranted, is DndEvent.SpellsPrepared,
    is DndEvent.InspirationSpent, is DndEvent.CombatStarted, is DndEvent.Moved, is DndEvent.SquaresSeen,
    is DndEvent.WeaponThrown, is DndEvent.AttackLost, is DndEvent.DieRolled, is DndEvent.SearchedBlind, is DndEvent.Warded, is DndEvent.ItemPickedUp, is DndEvent.ObjectDamaged, is DndEvent.ObjectDestroyed, is DndEvent.DoorChanged, is DndEvent.Traded, is DndEvent.ItemUsed, is DndEvent.ChargesSpent, is DndEvent.ChargesRegained, is DndEvent.FuelKept, is DndEvent.Rested,
    is DndEvent.RestFinished, is DndEvent.TimePassed, is DndEvent.SurpriseSet, is DndEvent.ConditionPending, is DndEvent.ApartChanged, is DndEvent.ConcentrationStarted,
    is DndEvent.ConcentrationEnded, is DndEvent.CharacterAdvanced, is DndEvent.XpAwarded, is DndEvent.Approved, is DndEvent.EnvironmentEntered,
    is DndEvent.OptionGranted, is DndEvent.ToolMissing, is DndEvent.DiseaseCaught, is DndEvent.DiseaseChanged, is DndEvent.DiseaseCured,
    -> 0
}

/** The state after the rules' own [events]. */
internal fun DndState.afterOwn(events: List<Occurrence<DndEvent>>): DndState = events.fold(this) { state, occurrence ->
    when (occurrence) {
        is Occurrence.Own -> state.apply(occurrence.event)
        is Occurrence.Told -> state
    }
}

private const val CRITICAL = 2

/**
 * The Death Saving Throws [amount] damage leaves this creature with, when it changes them; null when it leaves them as
 * they were. Temporary Hit Points take the damage first; what gets past them to a dying party member fails a save, two
 * on a [critical] hit, and one that was Stable counts again from nothing; [massive] damage is three failures.
 */
internal fun Actor.deathSavesHurt(amount: Int, critical: Boolean, massive: Boolean): Actor.DeathSaves? {
    val past = amount - minOf(tempHp, amount)
    val failed = if (hp == 0 && past > 0 && side == Actor.Side.Party) (if (critical) 2 else 1) else 0
    val counted = if (failed > 0 && isStable) Actor.DeathSaves.None else deathSaves
    val left = if (massive) counted.copy(failures = Actor.DeathSaves.MOST) else counted.plus(0, failed)
    return left.takeUnless { it == deathSaves }
}
