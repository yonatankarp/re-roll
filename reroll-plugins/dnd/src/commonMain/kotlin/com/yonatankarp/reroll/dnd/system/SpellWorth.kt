package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Judge.Companion.AN_ITEM
import com.yonatankarp.reroll.dnd.system.Judge.Companion.A_USE
import com.yonatankarp.reroll.dnd.system.Judge.Companion.HALF
import com.yonatankarp.reroll.dnd.system.Judge.Companion.HARDER_HITTING
import com.yonatankarp.reroll.dnd.system.Judge.Companion.MOST_ROUNDS
import com.yonatankarp.reroll.dnd.system.Judge.Companion.QUARTER
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.math.ceil

// What a spell is worth to the party as [Judge] weighs it: a spell attack's rider, a save's damage and what a failure
// leaves, an area, darts, and what a spell gives or marks.

/**
 * What [actor]'s spell attack [action]'s rider, cast with a slot of [level] if levelled, is worth on [target], times
 * the chance it hits, for one round of the fight's likely length: the next attack at it having Advantage, three
 * twentieths of the greater of its round and an average foe's; or the damage it takes as its turn ends, three
 * quarters of its average as the target takes it, as a share of its Hit Points; or the condition it gives, as much as
 * the condition hampers it ([hampering]) of the greater of its round and a quarter of an average foe's, for the one
 * round it lasts of the fight's likely rounds, nothing where it has the condition already or is immune to it. Barring its healing or its
 * Opportunity Attacks is worth nothing. Nothing where the actor's same spell already holds it, and nothing for an
 * attack without one.
 */
internal fun Judge.riderWorth(actor: Actor, action: KnownAction, target: Actor, level: Spell.Level?): Double {
    val spell = actor.spellOf(action.id) ?: return 0.0
    val attack = when (val resolves = spell.resolves) {
        is Spell.Resolution.Attack -> resolves
        is Spell.Resolution.Save, is Spell.Resolution.Automatic -> null
    } ?: return 0.0
    val onHit = attack.onHit ?: return 0.0
    val source = ActiveEffect.Source.ofSpell(spell.id)
    if (target.effects.any { it.source == source && it.caster == actor.id }) return 0.0
    val worth = when (onHit) {
        Spell.Resolution.Attack.OnHit.OpenToTheNextAttack -> OPENED * maxOf(threat(target), meanFoeThreat) / horizon
        is Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd -> {
            val later = checkNotNull(attack.laterDamageWith(spell.levelsAbove(checkNotNull(level) { "${action.id} is cast with a slot" })))
            val average = later.dice.count * (later.dice.die.sides + 1) / 2.0
            hurtWorth(target, LINGERING * state.damageResponseOf(target, rulebook).takenOnAverage(average, later.type))
        }
        Spell.Resolution.Attack.OnHit.NoHealing, Spell.Resolution.Attack.OnHit.NoOpportunityAttacks -> 0.0
        is Spell.Resolution.Attack.OnHit.Afflicts -> if (target.has(onHit.condition) || target.immuneTo(onHit.condition, rulebook)) {
            0.0
        } else {
            hampering(onHit.condition) * maxOf(threat(target), QUARTER * meanFoeThreat) * (minOf(1.0, horizon) / horizon)
        }
    }
    return state.hitChance(actor, target, action, rulebook) * worth
}

/**
 * What casting [cast], a spell cast without an attack roll, is worth: a save's damage and what a failure leaves
 * besides ([saveRiderWorth]), all its darts at one creature, or spread as
 * [spread] spends them, chosen one by one or at the weakest; less the price of the slots' levels ([slotsPrice]), or of
 * a use of the feature that casts it without a slot. Null for choosing targets one by one when the caster would pick no one
 * ([nextPick]), and for a spell attack's beams spread.
 */
internal fun Judge.castWorth(actor: Actor, cast: TurnChoice.Cast): Double? {
    val spell = actor.knownSpell(cast.spell)
    val level = if (cast.free) null else actor.slotFor(KnownAction.Id.Cast(cast.spell), cast.slot)
    val levels = level?.let(spell::levelsAbove) ?: 0
    val gained = when (val resolves = spell.resolves) {
        // Its beams go all at one foe, as an attack at that foe is weighed; spread one by one they are left to the player.
        is Spell.Resolution.Attack -> return null
        is Spell.Resolution.Save -> when (val aim = cast.aim) {
            is TurnChoice.Cast.Aim.At -> saveWorthOn(actor, state.actors.getValue(aim.target), spell, resolves, levels)
            TurnChoice.Cast.Aim.Area -> areaWorth(actor, cast.spell, levels)
            is TurnChoice.Cast.Aim.Choose -> {
                state.nextPick(actor, cast.spell, cast.slot, emptyList(), rulebook) ?: return null
                if (resolves.together != null) {
                    // Foes kept together are worth those the caster would pick, as it picks them.
                    state.picksOf(actor, cast.spell, cast.slot, rulebook)
                        .sumOf { maxOf(0.0, saveWorthOn(actor, state.actors.getValue(it), spell, resolves, levels)) }
                } else {
                    state.inReachOf(actor, spell, Spell.Side.Foes, rulebook)
                        .map { saveWorthOn(actor, it, spell, resolves, levels) }
                        .sortedDescending().take(resolves.targetsAbove(levels).count).sumOf { maxOf(0.0, it) }
                }
            }
            TurnChoice.Cast.Aim.LowestHitPoints -> error("${cast.spell} strikes creatures chosen, not the weakest")
        }
        is Spell.Resolution.Automatic -> {
            val targets = resolves.targetsAbove(levels)
            val reached = state.inReachOf(actor, spell, resolves.side, rulebook)
            when (val aim = cast.aim) {
                is TurnChoice.Cast.Aim.At ->
                    worthOn(actor, state.actors.getValue(aim.target), cast.spell, resolves, targets.count, levels)
                is TurnChoice.Cast.Aim.Choose -> {
                    state.nextPick(actor, cast.spell, cast.slot, emptyList(), rulebook) ?: return null
                    spread(actor, cast.spell, resolves, reached, targets.count, levels)
                }
                TurnChoice.Cast.Aim.LowestHitPoints -> spread(actor, cast.spell, resolves, reached, targets.count, levels)
                TurnChoice.Cast.Aim.Area -> error("${cast.spell} is aimed at creatures")
            }
        }
    }
    if (gained <= 0) return gained
    val use = if (cast.free) A_USE else 0.0
    return gained - (slotsPrice(actor, spell, level) + use) * reference(actor)
}

/**
 * What [target] failing or making its save against [actor]'s [spell], which [resolves] so, cast [levels] above its own
 * level, is worth: the damage it likely takes and what a failure leaves besides ([saveRiderWorth]), or the chance it
 * fails times what being afflicted takes from it (nothing where the affliction spares it, [sparedBy]), the command
 * it would follow first, the dice taken off its rolls ([modifiedWorth]), or the chance it fails times its threat for
 * a form.
 */
private fun Judge.saveWorthOn(actor: Actor, target: Actor, spell: Spell, resolves: Spell.Resolution.Save, levels: Int): Double {
    val saved = target.saveChance(resolves.ability, actor.spellSaveDc(spell.id, rulebook), rulebook)
    return when (val failed = resolves.onFail) {
        is Spell.Resolution.Save.OnFail.Damages -> hurtWorth(
            target,
            likelySaveDamage(actor, target, resolves.ability, actor.saveDamageOf(failed, levels), actor.savedDamageOf(spell), rulebook, spell = spell.id),
        ) + (1 - saved) * saveRiderWorth(actor, target, spell.id, failed.rider)
        is Spell.Resolution.Save.OnFail.Afflicts -> if (target.sparedBy(failed, rulebook)) 0.0 else (1 - saved) * afflictedWorth(target, failed, saved)
        is Spell.Resolution.Save.OnFail.Commanded -> (1 - saved) * commandWorth(actor, target, spell.id, failed.commands.first())
        is Spell.Resolution.Save.OnFail.Modifies -> (1 - saved) * modifiedWorth(target, spell.id, failed)
        is Spell.Resolution.Save.OnFail.Picked -> (1 - saved) * failed.options.maxOf { afflictedWorth(target, it, saved) }
        is Spell.Resolution.Save.OnFail.Outlines -> error("${spell.id} outlines the creatures in an area")
        // A foe in a weaker form is as good as out of the fight.
        is Spell.Resolution.Save.OnFail.Polymorphs -> (1 - saved) * threat(target)
    }
}

/**
 * The condition the policy has [choice]'s caster give its target: the one whose affliction takes the most from it
 * ([afflictedWorth]), as Blinded over Deafened, the first offered of equals.
 */
internal fun DndState.conditionPolicy(choice: ChooseCondition, rulebook: Rulebook): Option.Id {
    val caster = actors.getValue(choice.caster)
    val target = actors.getValue(choice.target)
    val known = caster.pickedSpell(choice.spell, rulebook)
    val judge = Judge(this, caster, rulebook)
    val saved = target.saveChance(known.ability, caster.spellSaveDc(choice.spell, rulebook), rulebook)
    val best = choice.conditions.maxBy { condition -> known.picked.of(condition)?.let { judge.afflictedWorth(target, it, saved) } ?: 0.0 }
    return Option.Id(best.name)
}

/**
 * What [modifies], from [spell], takes from [foe] that fails its save: for each kind of roll it modifies, as much as a
 * bonus gives a friend ([BLESSED]) of the foe's round. Nothing where anyone's same spell already holds it, as its dice
 * count once however many cast it.
 */
private fun Judge.modifiedWorth(foe: Actor, spell: Spell.Id, modifies: Spell.Resolution.Save.OnFail.Modifies): Double {
    val sources = setOf(ActiveEffect.Source.ofSpell(spell), ActiveEffect.Source.ofSpell(spell, free = true))
    if (foe.effects.any { it.source in sources }) return 0.0
    return BLESSED * threat(foe) * modifies.bonuses.size
}

/**
 * What reading [read] is worth: its spell's darts all at one creature, or spread as [spread] spends them, chosen one by
 * one or at the weakest; less the price of an item used up. Null for choosing targets one by one when the reader would
 * pick no one ([nextTarget]).
 */
internal fun Judge.readWorth(actor: Actor, read: TurnChoice.Read): Double? {
    val spell = rulebook.spellOfScroll(read.scroll)
    val darts = spell.resolves as? Spell.Resolution.Automatic.Darts ?: error("${read.scroll} holds a spell that makes no darts")
    val targets = darts.targetsAbove(0)
    val reached = state.inReachOf(actor, spell, darts.side, rulebook)
    val gained = when (val aim = read.aim) {
        is TurnChoice.Cast.Aim.At -> worthOn(actor, state.actors.getValue(aim.target), spell.id, darts, targets.count, 0)
        is TurnChoice.Cast.Aim.Choose -> {
            state.nextTarget(actor, spell, targets, emptyList(), rulebook) ?: return null
            spread(actor, spell.id, darts, reached, targets.count, 0)
        }
        TurnChoice.Cast.Aim.LowestHitPoints -> spread(actor, spell.id, darts, reached, targets.count, 0)
        TurnChoice.Cast.Aim.Area -> error("A scroll's darts are aimed at creatures, not an area")
    }
    if (gained <= 0) return gained
    return gained - AN_ITEM * reference(actor)
}

/** What moving [actor]'s mark as [move] says is worth: what the mark is worth on its new bearer ([worthOn]), as it spends no slot. */
internal fun Judge.moveWorth(actor: Actor, move: TurnChoice.MoveMark): Double {
    val spell = actor.knownSpell(move.spell)
    val automatic = spell.resolves as? Spell.Resolution.Automatic ?: error("${move.spell} leaves no mark")
    return worthOn(actor, state.actors.getValue(move.target), move.spell, automatic, 1, 0)
}

/**
 * What [rider], left by [actor]'s [spell] on a [foe] that fails its save, is worth for the one round it lasts of the
 * fight's likely rounds: its next attack roll's Disadvantage, [HAMPERED] of its round. Nothing where the actor's same
 * spell already holds it, nothing for a push or a flight, and nothing for a spell without one.
 */
private fun Judge.saveRiderWorth(actor: Actor, foe: Actor, spell: Spell.Id, rider: Spell.Resolution.Save.OnFail.Damages.Rider?): Double {
    val source = ActiveEffect.Source.ofSpell(spell)
    if (foe.effects.any { it.source == source && it.caster == actor.id }) return 0.0
    return when (rider) {
        Spell.Resolution.Save.OnFail.Damages.Rider.DisadvantageOnItsNextAttack -> HAMPERED * threat(foe) * (minOf(1.0, horizon) / horizon)
        is Spell.Resolution.Save.OnFail.Damages.Rider.PushedAway, Spell.Resolution.Save.OnFail.Damages.Rider.FleesWithItsReaction, null -> 0.0
        // shortcut: what these leave is worth nothing to the tactics, as an area's riders are, upgrade when an area weighs
        // what its failures leave.
        is Spell.Resolution.Save.OnFail.Damages.Rider.DamageAtItsTurnEnd, is Spell.Resolution.Save.OnFail.Damages.Rider.Gives,
        Spell.Resolution.Save.OnFail.Damages.Rider.LowersItsMaxHp,
        -> 0.0
    }
}

/**
 * What [actor]'s [spell], aimed at an area and cast [levelsAbove] its own level, is worth aimed where the actor would
 * aim it ([aimsFor]): for each creature caught, the chance its save fails times what being afflicted takes from a
 * foe it does not spare ([sparedBy]; nothing from a friend), with a cube of rough ground also its slowing ([ROUGHED] of the foe's round), or the
 * damage it likely takes ([likelySaveDamage]), as hurting a foe is worth and catching a friend costs, or what outlining
 * it is worth ([outlinedWorth]), a friend's as much against.
 */
private fun Judge.areaWorth(actor: Actor, spell: Spell.Id, levelsAbove: Int): Double {
    val area = actor.areaSpell(spell)
    val caught = state.aimsFor(actor, area.spell, area.area, rulebook).firstOrNull()?.caught.orEmpty()
    val dc = actor.spellSaveDc(spell, rulebook)
    val roughens = when (area.area) {
        is Spell.Resolution.Save.RoughCube -> true
        is Spell.Resolution.Save.Sphere, is Spell.Resolution.Save.Cube, is Spell.Resolution.Save.PlacedCube -> false
    }
    return caught.sumOf { creature ->
        when (val failed = area.onFail) {
            is Spell.Resolution.Save.OnFail.Afflicts -> if (creature.side == actor.side || creature.sparedBy(failed, rulebook)) {
                0.0
            } else {
                val saved = creature.saveChance(area.ability, dc, rulebook)
                val slowed = if (roughens) ROUGHED * threat(creature) else 0.0
                (1 - saved) * afflictedWorth(creature, failed, saved) + (1 - saved) * slowed
            }
            is Spell.Resolution.Save.OnFail.Damages -> {
                val damage = actor.saveDamageOf(failed, levelsAbove)
                val likely = likelySaveDamage(actor, creature, area.ability, damage, actor.savedDamageOf(area.spell), rulebook, spell = spell)
                if (creature.side == actor.side) friendHurtWorth(creature, likely) else hurtWorth(creature, likely)
            }
            is Spell.Resolution.Save.OnFail.Outlines -> {
                val failing = 1 - creature.saveChance(area.ability, dc, rulebook)
                if (creature.side == actor.side) -failing * OUTLINED * threat(creature) else failing * outlinedWorth(creature)
            }
            is Spell.Resolution.Save.OnFail.Commanded -> error("$spell commands one foe")
            is Spell.Resolution.Save.OnFail.Modifies -> error("$spell modifies the rolls of foes chosen")
            is Spell.Resolution.Save.OnFail.Picked -> error("$spell gives a condition picked to foes chosen")
            is Spell.Resolution.Save.OnFail.Polymorphs -> error("$spell gives one foe a form")
        }
    }
}

/**
 * What outlining [foe] is worth: as attacks against it have Advantage while the fight lasts, a share ([OUTLINED]) of its
 * round or a quarter of an average foe's; nothing where it is outlined already.
 */
private fun Judge.outlinedWorth(foe: Actor): Double =
    if (foe.isOutlined) 0.0 else OUTLINED * maxOf(threat(foe), QUARTER * meanFoeThreat)

/**
 * What [afflicts] takes from [foe], which saves against it with the chance [saved]: for each of its conditions the
 * foe is given ([givenOf]) and does not have yet, the share of a round it hampers ([hampering]) of its round or a quarter of an average foe's,
 * for as long as it likely lasts of the fight's likely rounds: a round when damage ends it, the whole fight when the
 * foe must break free of it, else as many rounds as its saves likely take, at most four and at most the fight.
 */
private fun Judge.afflictedWorth(foe: Actor, afflicts: Spell.Resolution.Save.OnFail.Afflicts, saved: Double): Double {
    val rounds = when {
        afflicts.endsOnDamage || afflicts.endsOnCasterSideDamage -> 1.0
        afflicts.breaksFree != null -> horizon
        else -> minOf(horizon, 1 / maxOf(QUARTER, saved))
    }
    return foe.givenOf(afflicts, rulebook).filterNot { foe.has(it) }.sumOf { condition ->
        hampering(condition) * maxOf(threat(foe), QUARTER * meanFoeThreat) * (minOf(rounds, horizon) / horizon)
    }
}

/**
 * What [command], from [actor]'s [spell], takes from [foe]: halting, most of its round ([HALTED]) for the one turn
 * it lasts of the fight's likely rounds, nothing where the actor's same spell already holds it; grovelling, that and
 * Prone's share ([PRONE]) of its round or a quarter of an average foe's for half a round, nothing on a foe already
 * Prone or immune to it.
 */
private fun Judge.commandWorth(actor: Actor, foe: Actor, spell: Spell.Id, command: Spell.Resolution.Save.OnFail.Commanded.Command): Double {
    val source = ActiveEffect.Source.ofSpell(spell)
    val held = foe.effects.any { it.source == source && it.caster == actor.id }
    val halted = if (held) 0.0 else HALTED * threat(foe) * (minOf(1.0, horizon) / horizon)
    return when (command) {
        Spell.Resolution.Save.OnFail.Commanded.Command.Halt -> halted
        Spell.Resolution.Save.OnFail.Commanded.Command.Grovel -> {
            val prone = if (foe.has(Condition.Prone) || foe.immuneTo(Condition.Prone, rulebook)) 0.0 else PRONE * maxOf(threat(foe), QUARTER * meanFoeThreat) * (minOf(HALF, horizon) / horizon)
            prone + halted
        }
    }
}

/**
 * [count] creatures or darts, spent as the caster would pick them, cast [levels] above the spell's own level: the
 * creatures worth most, each once; or darts at the creature worth most until it would drop, then the next.
 */
private fun Judge.spread(
    actor: Actor,
    spell: Spell.Id,
    automatic: Spell.Resolution.Automatic,
    candidates: List<Actor>,
    count: Int,
    levels: Int,
): Double {
    val ranked = candidates.sortedByDescending { worthOn(actor, it, spell, automatic, 1, levels) }
    return when (automatic) {
        is Spell.Resolution.Automatic.Gives ->
            ranked.take(count).sumOf { maxOf(0.0, worthOn(actor, it, spell, automatic, 1, levels)) }
        is Spell.Resolution.Automatic.Darts -> {
            var left = count
            var total = 0.0
            for (target in ranked) {
                if (left <= 0) break
                val each = dartDamage(actor, target, automatic)
                val needed = maxOf(1, ceil((target.hp + target.tempHp) / maxOf(1.0, each)).toInt())
                val aimed = minOf(left, needed)
                total += worthOn(actor, target, spell, automatic, aimed, levels)
                left -= aimed
            }
            total
        }
    }
}

/**
 * What [target] struck by [actor]'s [spell] is worth: [darts] darts' damage on average, the bonuses it gives or the
 * Armor Class its ward holds up with Concentration, each a twelfth or so of the round of the one given it (at least
 * half an average foe's) while the fight lasts, or its ward's base Armor Class, a twentieth of an average foe's
 * round while the fight lasts, each nothing where anyone's same spell already gives it, as they count once; its
 * healing on average cast [levels] above its own level ([healWorth]); its toughness, a twentieth of an average
 * foe's round for the raised maximum (nothing where anyone's same spell already raises it) and what healing its
 * points is worth; or ending the worst condition its cure ends on the target, as much as the condition hampers it
 * ([hampering]) of the greater of its round and half an average foe's; or its mark, three fifths of the mark's
 * average as the target takes it on one hit a round while the fight lasts, as a share of its Hit Points, and where
 * it hinders an ability, a tenth of the target's round for the one picked, the first offered (nothing where the
 * caster's same spell already marks it, cast with a slot or without one); or its favor, a fifth of the target's own
 * round (nothing where the caster's same spell already favors it).
 */
private fun Judge.worthOn(
    actor: Actor,
    target: Actor,
    spell: Spell.Id,
    automatic: Spell.Resolution.Automatic,
    darts: Int,
    levels: Int,
): Double {
    val sources = setOf(ActiveEffect.Source.ofSpell(spell), ActiveEffect.Source.ofSpell(spell, free = true))
    val holding = target.effects.filter { it.source in sources }
    val already = holding.any { it.caster == actor.id }
    // A spell's bonuses, Armor Class and raised maximum count once however many cast it, so anyone's leaves nothing
    // to add.
    val held = holding.isNotEmpty()
    val each = if (held) 0.0 else BLESSED * maxOf(threat(target), HALF * meanFoeThreat)
    return when (automatic) {
        is Spell.Resolution.Automatic.Darts -> hurtWorth(target, dartDamage(actor, target, automatic) * darts)
        is Spell.Resolution.Automatic.Gives -> when (val gift = automatic.gift) {
            is Spell.Resolution.Automatic.Bonuses -> each * gift.bonuses.size
            is Spell.Resolution.Automatic.Healing -> {
                val dice = gift.diceAbove(levels)
                healWorth(target, dice.count * (dice.die.sides + 1) / 2.0 + actor.spellModifier(rulebook))
            }
            is Spell.Resolution.Automatic.Ward.BaseArmorClass -> if (held) 0.0 else ARMOURED * meanFoeThreat
            is Spell.Resolution.Automatic.Ward.HeldArmorClass -> each
            is Spell.Resolution.Automatic.Ward.RaisedArmorClass -> error("$spell is cast with the Reaction, never on a turn")
            is Spell.Resolution.Automatic.Toughness ->
                (if (held) 0.0 else ARMOURED * meanFoeThreat) + healWorth(target, gift.pointsAbove(levels).toDouble())
            is Spell.Resolution.Automatic.Cure ->
                gift.worstOf(target::has)?.let { hampering(it) * maxOf(threat(target), HALF * meanFoeThreat) } ?: 0.0
            is Spell.Resolution.Automatic.Mark -> if (already) {
                0.0
            } else {
                val hindered = if (gift.hinders.isEmpty()) 0.0 else HINDERED * threat(target)
                hurtWorth(target, state.damageResponseOf(target, rulebook).takenOnAverage(gift.dice.average, gift.type) * MARKED * horizon) + hindered
            }
            is Spell.Resolution.Automatic.Favor -> if (already) 0.0 else HARDER_HITTING * threat(target)
            // A death undone is undone for good, and the chance closes with the fight the death is kept for: worth the
            // ally's round (an average foe's at least) twice over in a long fight, up to five times as it may end now.
            is Spell.Resolution.Automatic.Revival -> if (target.cannotHeal) {
                0.0
            } else {
                maxOf(threat(target), meanFoeThreat) * (1 + MOST_ROUNDS / horizon)
            }
            // shortcut: a light or a darkness is worth nothing to the tactics, which never weigh sight; upgrade when they do.
            is Spell.Resolution.Automatic.Glows -> 0.0
            // shortcut: making the dying Stable is worth nothing to the tactics, as Help's is; the turn's finish takes
            // it for a dying ally before anything else (finishedTurn); upgrade when the tactics weigh a death save.
            Spell.Resolution.Automatic.Stabilize -> 0.0
        }
    }
}

/** A dart of [darts]' damage on average as [target] takes it. */
private fun Judge.dartDamage(actor: Actor, target: Actor, darts: Spell.Resolution.Automatic.Darts): Double {
    val damage = darts.damage
    return state.damageResponseOf(target, rulebook).takenOnAverage(damage.amount.doubledAverage(actor.numbers(rulebook)) / 2.0, damage.type)
}

/** How much [condition] hampers a creature, as a share of its round. */
internal fun hampering(condition: Condition): Double = when (condition) {
    Condition.Paralyzed -> PARALYZED
    Condition.Petrified, Condition.Stunned, Condition.Unconscious -> 1.0
    Condition.Incapacitated -> INCAPACITATED
    Condition.Restrained -> RESTRAINED
    Condition.Blinded -> BLINDED
    Condition.Charmed, Condition.Frightened -> CHARMED
    Condition.Poisoned -> POISONED
    Condition.Prone -> PRONE
    Condition.Grappled, Condition.Deafened, Condition.Invisible -> SLIGHTLY
}

private const val BLESSED = 0.12
private const val MARKED = 0.6
private const val HINDERED = 0.1
private const val INCAPACITATED = 0.9
private const val HALTED = 0.9
private const val PARALYZED = 1.2
private const val RESTRAINED = 0.45
private const val BLINDED = 0.4
private const val CHARMED = 0.35
private const val POISONED = 0.25
private const val PRONE = 0.15
private const val SLIGHTLY = 0.1
private const val OPENED = 0.15
private const val HAMPERED = 0.35
private const val LINGERING = 0.75
private const val ARMOURED = 0.05
private const val ROUGHED = 0.05
private const val OUTLINED = 0.2
