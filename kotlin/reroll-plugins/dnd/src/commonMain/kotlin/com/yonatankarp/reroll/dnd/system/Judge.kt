package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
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
    private val foes = state.knownFoes(side.side, rulebook)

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
        is TurnChoice.Extend -> extendWorth(actor, choice)
        is TurnChoice.Drink -> drinkWorth(actor, choice)
        is TurnChoice.Cast -> castWorth(actor, choice)
        is TurnChoice.MoveMark -> moveWorth(actor, choice)
        TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash,
        is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.HelpAttack,
        is TurnChoice.HelpCheck, is TurnChoice.Study, is TurnChoice.Stabilise, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.PickUp, is TurnChoice.Grapple,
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
     * A spell attack's every beam goes at the target, and its rider adds what it is worth on a hit ([riderWorth]).
     */
    fun attackWorth(actor: Actor, actionId: KnownAction.Id, target: Actor, slot: Spell.Level? = null): Double {
        val known = actor.knownActions(rulebook).single { it.id == actionId }
        val level = actor.slotFor(actionId, slot)
        val action = level?.let { upcast ->
            KnownAction(actionId, Attack(known.attack.bonus, listOf(actor.spellAttackDamage(actionId, upcast)), known.attack.range), known.cost)
        } ?: known
        val gained = hurtWorth(target, state.likelyDamage(actor, target, action, rulebook) * actor.beamsOf(actionId)) +
            riderWorth(actor, action, target, level)
        if (gained <= 0) return gained
        val masterless = if (actionId == KnownAction.Id.UnarmedStrike && actor.mastersAWeapon()) BARE_HANDED else 1.0
        val thrown = actionId.thrownWeapon?.let { weapon ->
            if (actor.atHand().count { it == weapon } > 1) THROWN_ONE_OF_MORE else THROWN_THE_LAST
        } ?: 0.0
        val slotted = level?.let { slotPrice * it.value } ?: 0.0
        return gained * masterless - (thrown + slotted) * reference(actor)
    }

    /**
     * What [actor]'s spell attack [action]'s rider, cast with a slot of [level] if levelled, is worth on [target], times
     * the chance it hits, for one round of the fight's likely length: the next attack at it having Advantage, three
     * twentieths of the greater of its round and an average foe's; or the damage it takes as its turn ends, three
     * quarters of its average as the target takes it, as a share of its Hit Points; or the condition it gives, as much as
     * the condition hampers it ([hampering]) of the greater of its round and a quarter of an average foe's, for the one
     * round it lasts of the fight's likely rounds, nothing where it has the condition already. Barring its healing or its
     * Opportunity Attacks is worth nothing. Nothing where the actor's same spell already holds it, and nothing for an
     * attack without one.
     */
    private fun riderWorth(actor: Actor, action: KnownAction, target: Actor, level: Spell.Level?): Double {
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
                hurtWorth(target, LINGERING * target.damageResponse(rulebook).takenOnAverage(average, later.type))
            }
            Spell.Resolution.Attack.OnHit.NoHealing, Spell.Resolution.Attack.OnHit.NoOpportunityAttacks -> 0.0
            is Spell.Resolution.Attack.OnHit.Afflicts -> if (target.has(onHit.condition)) {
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
     * [spread] spends them, chosen one by one or at the weakest; less the price of the slot's level, or of a use of the
     * feature that casts it without a slot. Null for choosing targets one by one when the caster would pick no one
     * ([nextPick]).
     */
    private fun castWorth(actor: Actor, cast: TurnChoice.Cast): Double? {
        val spell = checkNotNull(actor.spellOf(KnownAction.Id.Cast(cast.spell))) { "${actor.id.value} knows no spell ${cast.spell}" }
        val level = if (cast.free) null else actor.slotFor(KnownAction.Id.Cast(cast.spell), cast.slot)
        val levels = level?.let(spell::levelsAbove) ?: 0
        val gained = when (val resolves = spell.resolves) {
            is Spell.Resolution.Attack -> error("${cast.spell} strikes with a spell attack")
            is Spell.Resolution.Save -> when (val aim = cast.aim) {
                is TurnChoice.Cast.Aim.At -> {
                    val target = state.actors.getValue(aim.target)
                    when (val failed = resolves.onFail) {
                        is Spell.Resolution.Save.OnFail.Damages -> {
                            val saved = target.saveChance(resolves.ability, actor.spellSaveDc(spell.id, rulebook), rulebook)
                            hurtWorth(
                                target,
                                likelySaveDamage(actor, target, resolves.ability, actor.saveDamageOf(failed, levels), actor.savedDamageOf(spell), rulebook, spell = spell.id),
                            ) + (1 - saved) * saveRiderWorth(actor, target, spell.id, failed.rider)
                        }
                        is Spell.Resolution.Save.OnFail.Afflicts -> {
                            val saved = target.saveChance(resolves.ability, actor.spellSaveDc(spell.id, rulebook), rulebook)
                            (1 - saved) * afflictedWorth(target, failed, saved)
                        }
                        is Spell.Resolution.Save.OnFail.Commanded -> {
                            val saved = target.saveChance(resolves.ability, actor.spellSaveDc(spell.id, rulebook), rulebook)
                            (1 - saved) * commandWorth(actor, target, spell.id, failed.commands.first())
                        }
                    }
                }
                TurnChoice.Cast.Aim.Area -> areaWorth(actor, cast.spell, levels)
                is TurnChoice.Cast.Aim.Choose, TurnChoice.Cast.Aim.LowestHitPoints -> error("${cast.spell} strikes one foe")
            }
            is Spell.Resolution.Automatic -> {
                val targets = resolves.targetsAbove(levels)
                val reached = state.inReachOf(actor, spell, resolves.side, rulebook)
                when (val aim = cast.aim) {
                    is TurnChoice.Cast.Aim.At ->
                        worthOn(actor, state.actors.getValue(aim.target), cast.spell, resolves, targets.count, levels)
                    is TurnChoice.Cast.Aim.Choose -> {
                        state.nextPick(actor, cast.spell, cast.slot, emptyList(), rulebook) ?: return null
                        spread(actor, cast.spell, resolves, reached, targets.count)
                    }
                    TurnChoice.Cast.Aim.LowestHitPoints -> spread(actor, cast.spell, resolves, reached, targets.count)
                    TurnChoice.Cast.Aim.Area -> error("${cast.spell} is aimed at creatures")
                }
            }
        }
        if (gained <= 0) return gained
        val use = if (cast.free) A_USE else 0.0
        return gained - ((level?.let { slotPrice * it.value } ?: 0.0) + use) * reference(actor)
    }

    /** What moving [actor]'s mark as [move] says is worth: what the mark is worth on its new bearer ([worthOn]), as it spends no slot. */
    private fun moveWorth(actor: Actor, move: TurnChoice.MoveMark): Double {
        val spell = checkNotNull(actor.spellOf(KnownAction.Id.Cast(move.spell))) { "${actor.id.value} knows no spell ${move.spell}" }
        val automatic = spell.resolves as? Spell.Resolution.Automatic ?: error("${move.spell} leaves no mark")
        return worthOn(actor, state.actors.getValue(move.target), move.spell, automatic, 1, 0)
    }

    /**
     * What [rider], left by [actor]'s [spell] on a [foe] that fails its save, is worth for the one round it lasts of the
     * fight's likely rounds: its next attack roll's Disadvantage, [HAMPERED] of its round. Nothing where the actor's same
     * spell already holds it, nothing for a push, and nothing for a spell without one.
     */
    private fun saveRiderWorth(actor: Actor, foe: Actor, spell: Spell.Id, rider: Spell.Resolution.Save.OnFail.Damages.Rider?): Double {
        val source = ActiveEffect.Source.ofSpell(spell)
        if (foe.effects.any { it.source == source && it.caster == actor.id }) return 0.0
        return when (rider) {
            Spell.Resolution.Save.OnFail.Damages.Rider.DisadvantageOnItsNextAttack -> HAMPERED * threat(foe) * (minOf(1.0, horizon) / horizon)
            is Spell.Resolution.Save.OnFail.Damages.Rider.PushedAway, null -> 0.0
        }
    }

    /**
     * What [actor]'s [spell], aimed at an area and cast [levelsAbove] its own level, is worth aimed where the actor would
     * aim it ([aimsFor]): for each creature caught, the chance its save fails times what being afflicted takes from a
     * foe (nothing from a friend), with a cube of rough ground also its slowing ([ROUGHED] of the foe's round), or the
     * damage it likely takes ([likelySaveDamage]), as hurting a foe is worth and catching a friend costs.
     */
    private fun areaWorth(actor: Actor, spell: Spell.Id, levelsAbove: Int): Double {
        val area = actor.areaSpell(spell)
        val caught = state.aimsFor(actor, area.spell, area.area, rulebook).firstOrNull()?.caught.orEmpty()
        val dc = actor.spellSaveDc(spell, rulebook)
        val roughens = when (area.area) {
            is Spell.Resolution.Save.RoughCube -> true
            is Spell.Resolution.Save.Sphere, is Spell.Resolution.Save.Cube -> false
        }
        return caught.sumOf { creature ->
            when (val failed = area.onFail) {
                is Spell.Resolution.Save.OnFail.Afflicts -> if (creature.side == actor.side) {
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
                is Spell.Resolution.Save.OnFail.Commanded -> error("$spell commands one foe")
            }
        }
    }

    /**
     * What [afflicts] takes from [foe], which saves against it with the chance [saved]: for each of its conditions the
     * foe does not have yet, the share of a round it hampers ([hampering]) of its round or a quarter of an average foe's,
     * for as long as it likely lasts of the fight's likely rounds: a round when damage ends it, the whole fight when the
     * foe must break free of it, else as many rounds as its saves likely take, at most four and at most the fight.
     */
    private fun afflictedWorth(foe: Actor, afflicts: Spell.Resolution.Save.OnFail.Afflicts, saved: Double): Double {
        val rounds = when {
            afflicts.endsOnDamage -> 1.0
            afflicts.breaksFree != null -> horizon
            else -> minOf(horizon, 1 / maxOf(QUARTER, saved))
        }
        return afflicts.conditions.filterNot(foe::has).sumOf { condition ->
            hampering(condition) * maxOf(threat(foe), QUARTER * meanFoeThreat) * (minOf(rounds, horizon) / horizon)
        }
    }

    /**
     * What [command], from [actor]'s [spell], takes from [foe]: halting, most of its round ([HALTED]) for the one turn
     * it lasts of the fight's likely rounds, nothing where the actor's same spell already holds it; grovelling, that and
     * Prone's share ([PRONE]) of its round or a quarter of an average foe's for half a round, nothing on a foe already
     * Prone.
     */
    private fun commandWorth(actor: Actor, foe: Actor, spell: Spell.Id, command: Spell.Resolution.Save.OnFail.Commanded.Command): Double {
        val source = ActiveEffect.Source.ofSpell(spell)
        val held = foe.effects.any { it.source == source && it.caster == actor.id }
        val halted = if (held) 0.0 else HALTED * threat(foe) * (minOf(1.0, horizon) / horizon)
        return when (command) {
            Spell.Resolution.Save.OnFail.Commanded.Command.Halt -> halted
            Spell.Resolution.Save.OnFail.Commanded.Command.Grovel -> {
                val prone = if (foe.has(Condition.Prone)) 0.0 else PRONE * maxOf(threat(foe), QUARTER * meanFoeThreat) * (minOf(HALF, horizon) / horizon)
                prone + halted
            }
        }
    }

    /**
     * [count] creatures or darts, spent as the caster would pick them: the creatures worth most, each once; or darts at
     * the creature worth most until it would drop, then the next.
     */
    private fun spread(
        actor: Actor,
        spell: Spell.Id,
        automatic: Spell.Resolution.Automatic,
        candidates: List<Actor>,
        count: Int,
    ): Double {
        val ranked = candidates.sortedByDescending { worthOn(actor, it, spell, automatic, 1, 0) }
        return when (automatic) {
            is Spell.Resolution.Automatic.Gives ->
                ranked.take(count).sumOf { maxOf(0.0, worthOn(actor, it, spell, automatic, 1, 0)) }
            is Spell.Resolution.Automatic.Darts -> {
                var left = count
                var total = 0.0
                for (target in ranked) {
                    if (left <= 0) break
                    val each = dartDamage(actor, target, automatic)
                    val needed = maxOf(1, ceil((target.hp + target.tempHp) / maxOf(1.0, each)).toInt())
                    val aimed = minOf(left, needed)
                    total += worthOn(actor, target, spell, automatic, aimed, 0)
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
    private fun worthOn(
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
                    (if (held) 0.0 else ARMOURED * meanFoeThreat) + healWorth(target, gift.points.toDouble())
                is Spell.Resolution.Automatic.Cure ->
                    gift.worstOf(target::has)?.let { hampering(it) * maxOf(threat(target), HALF * meanFoeThreat) } ?: 0.0
                is Spell.Resolution.Automatic.Mark -> if (already) {
                    0.0
                } else {
                    val hindered = if (gift.hinders.isEmpty()) 0.0 else HINDERED * threat(target)
                    hurtWorth(target, target.damageResponse(rulebook).takenOnAverage(gift.dice.average, gift.type) * MARKED * horizon) + hindered
                }
                is Spell.Resolution.Automatic.Favor -> if (already) 0.0 else HARDER_HITTING * threat(target)
            }
        }
    }

    /** How much [condition] hampers a creature, as a share of its round. */
    private fun hampering(condition: Condition): Double = when (condition) {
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

    /** A dart of [darts]' damage on average as [target] takes it. */
    private fun dartDamage(actor: Actor, target: Actor, darts: Spell.Resolution.Automatic.Darts): Double {
        val damage = darts.damage
        return target.damageResponse(rulebook).takenOnAverage(damage.amount.doubledAverage(actor.numbers(rulebook)) / 2.0, damage.type)
    }

    /**
     * A feature's worth: what it does to the creature it reaches, less a little for the use it spends. Healing is worked
     * out from the one using it; healing shared among creatures chosen one by one is weighed as if each of those it
     * would heal most got all of it; one more action (offered only once the actor's own is spent) is worth a round of
     * what it deals.
     */
    private fun featureWorth(actor: Actor, use: TurnChoice.UseFeature): Double {
        val (_, activation) = actor.activationOf(use)
        val target = when (val aim = use.aim) {
            TurnChoice.UseFeature.Aim.Itself, is TurnChoice.UseFeature.Aim.Choose -> actor
            is TurnChoice.UseFeature.Aim.At -> state.actors.getValue(aim.id)
        }
        val gained = when (val effect = activation.effect) {
            is Feature.Activation.Effect.Heal ->
                healWorth(target, effect.amount.doubledAverage(actor.numbers(rulebook)) / 2.0)
            is Feature.Activation.Effect.SharedHeal -> sharedHealWorth(actor, effect, activation.reaches)
            is Feature.Activation.Effect.SaveDamage ->
                hurtWorth(target, likelySaveDamage(actor, target, effect.ability, effect.damage, SavedDamage.Half, rulebook))
            Feature.Activation.Effect.ExtraAction -> rate * threat(actor)
            Feature.Activation.Effect.SteadyAim -> steadyAimWorth(actor)
            is Feature.Activation.Effect.Lasting -> lastingWorth(actor, target, use, effect)
        }
        if (gained <= 0) return gained
        val used = if (activation.spends == null) 0.0 else A_USE
        return gained - used * reference(actor)
    }

    /**
     * What [actor]'s [heal], shared among creatures it [reaches] chosen one by one, is worth: for the most it may choose of
     * those it would heal most, what all of the heal on average is worth to each ([healWorth]).
     */
    private fun sharedHealWorth(actor: Actor, heal: Feature.Activation.Effect.SharedHeal, reaches: Feature.Activation.Reach): Double {
        val bloodied = when (reaches) {
            is Feature.Activation.Reach.BloodiedAllies -> reaches
            Feature.Activation.Reach.Itself, is Feature.Activation.Reach.Ally, is Feature.Activation.Reach.Foe ->
                error("A shared heal works on creatures chosen one by one")
        }
        val each = heal.amount.doubledAverage(actor.numbers(rulebook)) / 2.0
        return state.bloodiedReached(actor, bloodied, rulebook).map { healWorth(it, each) }
            .sortedDescending().take(bloodied.count).sumOf { maxOf(0.0, it) }
    }

    /**
     * What [effect], from [actor]'s [use], is worth on [target] while the fight is likely to last, nothing where the same
     * use already holds the target or on a foe; on one of the actor's side, the sum of its changes: each Resistance
     * [RESISTING] of an average foe's round, a bonus to damage [HARDER_HITTING] of the target's own round, Advantage on
     * checks or saves [FAVOURED] of it, Advantage on its spell attacks [SURER] of it, a higher spell save DC nothing, and
     * being barred from spells costs [BARRED] of it.
     */
    private fun lastingWorth(actor: Actor, target: Actor, use: TurnChoice.UseFeature, effect: Feature.Activation.Effect.Lasting): Double {
        val held = target.effects.any { it.source == use.source && it.caster == actor.id }
        if (held || target.side != actor.side) return 0.0
        return changesWorth(target, effect)
    }

    /**
     * What [actor] extending what its feature left on it is worth: as much as its changes ([changesWorth]) when it has no
     * attack to make this turn, and nothing while it has one, since the attack roll extends it as well.
     */
    private fun extendWorth(actor: Actor, extending: TurnChoice.Extend): Double {
        if (actor.attacks(state, rulebook).isNotEmpty()) return 0.0
        val (_, activation) = actor.activationOf(extending.feature, extending.activation)
        return when (val effect = activation.effect) {
            is Feature.Activation.Effect.Lasting -> changesWorth(actor, effect)
            is Feature.Activation.Effect.Heal, is Feature.Activation.Effect.SharedHeal, is Feature.Activation.Effect.SaveDamage,
            Feature.Activation.Effect.ExtraAction, Feature.Activation.Effect.SteadyAim,
            -> 0.0
        }
    }

    /** What [effect]'s changes are worth on [target], as [lastingWorth] weighs them. */
    private fun changesWorth(target: Actor, effect: Feature.Activation.Effect.Lasting): Double {
        val own = threat(target)
        return effect.changes.sumOf { change ->
            when (change) {
                is Feature.Activation.Effect.Lasting.Change.Resistance -> RESISTING * meanFoeThreat
                is Feature.Activation.Effect.Lasting.Change.DamageBonus -> HARDER_HITTING * own
                is Feature.Activation.Effect.Lasting.Change.AdvantageOnChecks,
                is Feature.Activation.Effect.Lasting.Change.AdvantageOnSaves,
                -> FAVOURED * own
                Feature.Activation.Effect.Lasting.Change.NoSpells -> -BARRED * own
                Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks -> SURER * own
                is Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus -> 0.0
            }
        }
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
     * What catching [friend] in [dealt] damage costs: more than the same blow on a foe gains, half again its share of Hit
     * Points taken times the greater of its round and an average foe's. Nothing on one already down. (A caster never
     * stands in its own area.)
     */
    private fun friendHurtWorth(friend: Actor, dealt: Double): Double {
        if (friend.isDown || dealt <= 0) return 0.0
        val share = minOf(1.0, dealt / maxOf(1, friend.hp + friend.tempHp))
        return -FRIENDLY_FIRE * share * maxOf(threat(friend), meanFoeThreat)
    }

    /** Healing [target] by [amount], worked out for the target itself, on average ([healWorth]). */
    private fun healWorth(target: Actor, amount: Amount): Double =
        healWorth(target, amount.doubledAverage(target.numbers(rulebook)) / 2.0)

    /**
     * Healing [target] by [healed] Hit Points: nothing on one that can't regain Hit Points; bringing one down back up is
     * worth the greater of its round and half an average foe's, twice that for the player; on one standing, only what
     * it keeps it standing through.
     */
    private fun healWorth(target: Actor, healed: Double): Double {
        if (target.cannotHeal) return 0.0
        if (target.isDown) return maxOf(threat(target), HALF * meanFoeThreat) * playerWeight(target)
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

    private fun threat(actor: Actor) = state.threat(actor, rulebook)


    /** Whether this creature has mastered a weapon among its actions. */
    private fun Actor.mastersAWeapon() = knownActions(rulebook).any { masteryOf(it.id, rulebook) != null }

    private companion object {
        const val DODGED = 0.4
        const val BLESSED = 0.12
        const val MARKED = 0.6
        const val HINDERED = 0.1
        const val INCAPACITATED = 0.9
        const val HALTED = 0.9
        const val PARALYZED = 1.2
        const val RESTRAINED = 0.45
        const val BLINDED = 0.4
        const val CHARMED = 0.35
        const val POISONED = 0.25
        const val PRONE = 0.15
        const val SLIGHTLY = 0.1
        const val OPENED = 0.15
        const val HAMPERED = 0.35
        const val LINGERING = 0.75
        const val ARMOURED = 0.05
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
        const val RESISTING = 0.08
        const val HARDER_HITTING = 0.2
        const val FAVOURED = 0.05
        const val SURER = 0.25
        const val BARRED = 0.3
        const val FRIENDLY_FIRE = 1.5
        const val ROUGHED = 0.05
    }
}
