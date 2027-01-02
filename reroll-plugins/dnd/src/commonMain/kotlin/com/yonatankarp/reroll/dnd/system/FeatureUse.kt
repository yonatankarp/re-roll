package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Using a feature on a turn, as Second Wind, Action Surge, Steady Aim or Divine Spark.

/**
 * The features this creature can use now, in the order it has them, each in its ways of being used in their order:
 * while it has a use left of the pool one spends, its action or Bonus Action left for one that takes it, for one more
 * action only once its own is spent and not already this turn, for one that takes the Magic action not with the action
 * Action Surge gave ([onSurgedAction]), for one that lasts until its next turn starts, as Reckless Attack, only before its
 * first attack roll of the turn ([hasItsFirstAttackRollAhead]) and once a turn, for a steady aim only before it has moved this turn, for a Rage only out
 * of Heavy armour, and for an Unarmed Strike only with the Bonus Action, while it wears no armour, holds no Shield and
 * wields only Monk weapons (one taking the action is the Unarmed Strike every creature makes with it). One used on itself is offered once; one that reaches a creature of its side, or a foe, at each in
 * reach, and for one of creatures it must see, at each in reach it sees itself, whatever its allies see.
 */
internal fun Actor.featureUses(state: DndState, rulebook: Rulebook): List<TurnChoice.UseFeature> =
    build?.features.orEmpty().flatMap { feature ->
        feature.activations.withIndex().filter { (_, activation) -> canUse(activation, state, rulebook) }
            .filterNot { (index, _) -> TurnChoice.UseFeature(id, feature.id, index, feature.name).untilNextTurnMark in usedThisTurn }
            .flatMap { (index, activation) ->
                val name = activation.label?.let { "${feature.name} ($it)" } ?: feature.name
                val reached = when (val reaches = activation.reaches) {
                    Feature.Activation.Reach.Itself ->
                        return@flatMap listOf(TurnChoice.UseFeature(id, feature.id, index, name)).filter { activation.effect.worksOn(this) }
                    is Feature.Activation.Reach.Ally ->
                        state.alliesReached(this, reaches.feet, reaches.notSelf).filter(state.seenBy(this, reaches.seen, rulebook))
                            .filter { activation.effect.worksOn(it) }
                    is Feature.Activation.Reach.Foe ->
                        state.inReach(this, reaches.feet, Spell.Side.Foes, rulebook).filter(state.seenBy(this, reaches.seen, rulebook))
                            .filter { activation.effect.worksOn(it) }
                    is Feature.Activation.Reach.BloodiedAllies -> {
                        val bloodied = state.bloodiedReached(this, reaches, rulebook)
                        val choose = TurnChoice.UseFeature(id, feature.id, index, name, TurnChoice.UseFeature.Aim.Choose(reaches.count))
                        return@flatMap if (bloodied.isEmpty()) emptyList() else listOf(choose)
                    }
                }
                reached.map { TurnChoice.UseFeature(id, feature.id, index, name, TurnChoice.UseFeature.Aim.At(it.id, it.looks(rulebook))) }
            }
    }

/** The feature [this] creature uses in [use], and the way of using it [use] takes. */
internal fun Actor.activationOf(use: TurnChoice.UseFeature): Pair<Feature, Feature.Activation> =
    activationOf(use.feature, use.activation)

/** [this] creature's feature [id], and its way of being used at [index]. */
internal fun Actor.activationOf(id: Feature.Id, index: Int): Pair<Feature, Feature.Activation> {
    val feature = checkNotNull(build?.features?.find { it.id == id }) { "${this.id.value} has no $id" }
    val activation = checkNotNull(feature.activations.getOrNull(index)) { "$id has no way of being used at $index" }
    return feature to activation
}

/**
 * [use] taken: one use of the pool it spends, the user's hiding given away, then what it does to the creature it
 * reaches (what it takes of the turn is its choice's cost). Damage on a save is rolled before the save is made. An
 * Unarmed Strike is then rolled at the foe, unless the user's armour, Shield or weapons now bar it.
 */
internal fun featureUsed(
    use: TurnChoice.UseFeature,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
): SystemResult<DndEvent, DndFrame, DndResume> {
    val user = state.actors.getValue(use.user)
    val (_, activation) = user.activationOf(use)
    val paid = user.paidFor(activation)
    val target = when (val aim = use.aim) {
        TurnChoice.UseFeature.Aim.Itself -> user
        is TurnChoice.UseFeature.Aim.At -> state.actors.getValue(aim.id)
        is TurnChoice.UseFeature.Aim.Choose -> error("${use.feature} works on creatures chosen one by one")
    }
    val done = when (val effect = activation.effect) {
        // Nothing is rolled while something stops it regaining Hit Points.
        is Feature.Activation.Effect.Heal -> if (target.cannotHeal) {
            emptyList()
        } else {
            listOf(Occurrence.Own(DndEvent.Healed(target.id, user.healed(target, effect, rulebook, dice))))
        }
        // shortcut: used only on a turn of a fight, as every feature that costs an action, weaker than Tireless' text, which
        // asks for no fight. Upgrade when such a feature can be used between fights.
        is Feature.Activation.Effect.TempHp ->
            listOf(Occurrence.Own(DndEvent.TempHpGained(target.id, maxOf(0, effect.amount.roll(user.numbers(rulebook), dice, 1)))))
        is Feature.Activation.Effect.SaveDamage -> {
            val rolled = mapOf(effect.damage.type to effect.damage.amount.roll(user.numbers(rulebook), dice, 1))
            // shortcut: what runs next of the save (the target's save to keep Concentration) is dropped, so a
            // concentrating target keeps it, weaker than printed; upgrade when a feature's use returns what runs next.
            state.savedAgainst(user, effect.ability, rolled, SavedDamage.Half, target.id, rulebook, dice).events
        }
        is Feature.Activation.Effect.PoolHeal -> user.poolHealed(target, effect.pool, rulebook)
        is Feature.Activation.Effect.EndConditions ->
            effect.conditions.filter(target::has).map { Occurrence.Own(DndEvent.ConditionRemoved(target.id, it)) }
        is Feature.Activation.Effect.Tactics ->
            Tactic.entries.filter { it in effect.tactics }.flatMap { took(user.id, it, TurnChoice.Spending.BonusAction) }
        is Feature.Activation.Effect.Regain ->
            listOf(Occurrence.Own(DndEvent.ResourceRestored(user.id, effect.regained.resource, DndEvent.ResourceRestored.Restoring.Uses(1))))
        is Feature.Activation.Effect.SharedHeal -> error("${use.feature} is shared among creatures chosen one by one")
        Feature.Activation.Effect.ExtraAction ->
            listOf(DndEvent.ActionRegained(user.id), DndEvent.OncePerTurnUsed(user.id, SURGED)).map { Occurrence.Own(it) }
        Feature.Activation.Effect.SteadyAim -> {
            val source = use.source
            listOf(Modifier.AdvantageOnItsNextAttack, Modifier.CannotMove).map { modifier ->
                Occurrence.Own(
                    DndEvent.EffectAdded(
                        user.id,
                        ActiveEffect(source, user.id, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilCastersTurnEnds),
                    ),
                )
            }
        }
        is Feature.Activation.Effect.Lasting -> state.lastingFrom(user, target, use, effect, rulebook)
        Feature.Activation.Effect.UnarmedStrike -> {
            // shortcut: the Bonus Unarmed Strike only deals damage, never Grapple or Shove (weaker);
            // upgrade when a feature can offer those choices.
            if (!user.unarmoredWithMonkWeapons(rulebook)) return SystemResult()
            // the attack roll gives a hidden monk away, after its Advantage from hiding; a strike spends no use
            return SystemResult(next = listOf(Next.Run(DndFrame.AttackRoll(user.id, KnownAction.Id.UnarmedStrike, target.id))))
        }
    }
    return SystemResult(paid + done)
}

/**
 * What [effect], from [user]'s [use], leaves on [target]: each change in its order, until the effect is ended or, in a
 * fight, until [user]'s turn comes round ten rounds on for each of its minutes; one the user extends turn by turn lasts
 * until the end of the user's next turn. Then the end of the user's Concentration when the effect ends it and the user
 * holds one. A bonus to damage or to a save DC is worked out from the user now; a change to the spells of the class that
 * grants the feature is left out for a feature no class grants. One used instead of another feature's pool leaves that
 * feature's effects. One that lasts until the user's next turn starts leaves its mark alone ([untilNextTurnMark]).
 */
private fun DndState.lastingFrom(
    user: Actor,
    target: Actor,
    use: TurnChoice.UseFeature,
    effect: Feature.Activation.Effect.Lasting,
    rulebook: Rulebook,
): List<Occurrence<DndEvent>> {
    val (leaving, source) = user.leaverOf(use)
    // Until the user's next turn starts, the use is marked and its changes read from the feature ([attacksRecklessly]).
    val minutes = effect.minutes ?: return listOf(Occurrence.Own(DndEvent.OncePerTurnUsed(user.id, use.untilNextTurnMark)))
    val runsOut = combat?.let { ActiveEffect.RunsOut(user.id, it.round + ROUNDS_A_MINUTE * minutes) }
    val numbers = user.numbers(rulebook)
    val lasts = if (effect.extended) ActiveEffect.Lasts.UntilCastersNextTurnEnds else ActiveEffect.Lasts.UntilEnded
    val granting = user.build?.classGranting(leaving)
    val added = effect.changes.mapNotNull { change ->
        val modifier = when (change) {
            is Feature.Activation.Effect.Lasting.Change.Resistance -> Modifier.Resists(change.type)
            is Feature.Activation.Effect.Lasting.Change.DamageBonus -> Modifier.DamageBonus(change.ability, change.bonus.evaluate(numbers))
            is Feature.Activation.Effect.Lasting.Change.AdvantageOnChecks -> Modifier.AdvantageOnChecksWith(change.ability)
            is Feature.Activation.Effect.Lasting.Change.AdvantageOnSaves -> Modifier.AdvantageOnSavesWith(change.ability)
            Feature.Activation.Effect.Lasting.Change.NoSpells -> Modifier.NoSpells
            Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks ->
                granting?.let(Modifier::AdvantageOnSpellAttacksOf) ?: return@mapNotNull null
            is Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus ->
                granting?.let { Modifier.SpellSaveDcBonusFor(it, change.bonus.evaluate(numbers)) } ?: return@mapNotNull null
            is Feature.Activation.Effect.Lasting.Change.UntilNextTurn -> return@mapNotNull null
        }
        DndEvent.EffectAdded(
            target.id,
            ActiveEffect(source, user.id, ActiveEffect.What.Changes(modifier), lasts, runsOut, extendable = effect.extended),
        )
    }
    val unconcentrated = DndEvent.ConcentrationEnded(user.id).takeIf { effect.endsConcentration && user.concentratingOn != null }
    return (added + listOfNotNull(unconcentrated)).map { Occurrence.Own(it) }
}

/**
 * The feature whose lasting effects [use] leaves, and what they came from: its own feature's way of being used, or for
 * one used instead of another feature's pool, that feature's way of spending it, so the two are one feature's and
 * never stack.
 */
private fun Actor.leaverOf(use: TurnChoice.UseFeature): Pair<Feature.Id, ActiveEffect.Source> {
    val (_, activation) = activationOf(use)
    val (feature, index) = activation.insteadOf?.let(::spenderOf) ?: return use.feature to use.source
    return feature.id to featureSource(feature.id, index)
}

/** The feature of [this] creature's that counts [pool], and the index of its way of being used that spends it. */
private fun Actor.spenderOf(pool: Pool): Pair<Feature, Int>? {
    val owner = build?.features?.firstOrNull { it.uses?.pool == pool } ?: return null
    return owner.activations.indexOfFirst { activation -> activation.spends.any { it.pool == pool } }.takeIf { it >= 0 }?.let { owner to it }
}

/**
 * Whether [this] creature can pay for [activation] besides the part of its turn: as many uses left of the pool it
 * spends as it spends, and for one used instead of another feature's pool, that feature's, with none of it left.
 */
internal fun Actor.canPayFor(activation: Feature.Activation, rulebook: Rulebook): Boolean {
    if (activation.spends.any { usesLeft(it.pool, rulebook) < it.count }) return false
    val instead = activation.insteadOf ?: return true
    return spenderOf(instead) != null && !hasUseLeft(instead, rulebook)
}

/** What the effects a use of a feature leaves came from: the feature's way of being used. */
internal val TurnChoice.UseFeature.source: ActiveEffect.Source
    get() = featureSource(feature, activation)

/** What the effects [feature] leaves when used in its way at [activation] came from. */
internal fun featureSource(feature: Feature.Id, activation: Int): ActiveEffect.Source =
    ActiveEffect.Source.ofFeature(feature, activation)

/**
 * What [this] creature pays to use a feature in its way of being used [activation] besides the part of its turn, which
 * is its choice's cost ([Feature.Activation.Cost.turnCost]): a use, and its hiding, unless it only decides how to attack.
 */
private fun Actor.paidFor(activation: Feature.Activation): List<Occurrence<DndEvent>> {
    val spent = activation.spends.map { DndEvent.ResourceSpent(id, Actor.Resource.of(it.pool.name), it.count) }
    // Deciding to attack recklessly gives nobody away: the attack roll does.
    val decided = (activation.effect as? Feature.Activation.Effect.Lasting)?.untilNextTurn == true
    return (spent + if (decided) emptyList() else givenAway()).map { Occurrence.Own(it) }
}

/**
 * What [this] creature's healing from its [pool] gives [target]: as many Hit Points as the target has room for (a dying
 * one's from 0), up to what the pool has left, each spent from it. Nothing is spent on a creature that can't regain Hit
 * Points or has no room.
 */
private fun Actor.poolHealed(target: Actor, pool: Pool, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val room = maxOf(0, target.maxHp(rulebook) - maxOf(target.hp, 0))
    val healed = minOf(usesLeft(pool, rulebook), room)
    if (target.cannotHeal || healed <= 0) return emptyList()
    return listOf(DndEvent.ResourceSpent(id, Actor.Resource.of(pool.name), healed), DndEvent.Healed(target.id, healed))
        .map { Occurrence.Own(it) }
}

/** What a [Feature.Activation.Effect.Regain] gives back: the spell slot of its level, or a use of its pool. */
internal val Feature.Activation.Effect.Regain.Regained.resource: Actor.Resource
    get() = when (this) {
        is Feature.Activation.Effect.Regain.Regained.Slot -> Actor.Resource.SpellSlot(level)
        is Feature.Activation.Effect.Regain.Regained.Use -> Actor.Resource.of(pool.name)
    }

/**
 * Whether this effect does anything to [target] now: an end of conditions only on one with one of them; tactics only
 * while one is left to take this turn (a Dash always adds movement); getting back a slot or a use only once one of it
 * is spent. shortcut: a slot comes back only when one of its level is spent; upgrade when a lower slot can be bought
 * back with a higher one's effect. Any other works on anyone it reaches.
 */
private fun Feature.Activation.Effect.worksOn(target: Actor): Boolean = when (this) {
    is Feature.Activation.Effect.EndConditions -> conditions.any(target::has)
    is Feature.Activation.Effect.Tactics -> tactics.any { it == Tactic.Dash || target.took(it) == 0 }
    is Feature.Activation.Effect.Regain -> target.spent[regained.resource] > 0
    is Feature.Activation.Effect.Heal, is Feature.Activation.Effect.TempHp, is Feature.Activation.Effect.SharedHeal, is Feature.Activation.Effect.PoolHeal,
    is Feature.Activation.Effect.SaveDamage, Feature.Activation.Effect.UnarmedStrike, Feature.Activation.Effect.ExtraAction,
    Feature.Activation.Effect.SteadyAim, is Feature.Activation.Effect.Lasting,
    -> true
}

/**
 * [frame]'s user uses its feature on the creatures it picked: it pays as for any feature, then rolls the healing once and
 * shares it out, the one with the most room first (the first picked of equals), each up to half its Hit Point maximum
 * (a dying one's from 0); each picked, in the order picked, regains its share, if any and if it can regain Hit Points.
 */
internal fun featureUsedOn(
    frame: DndFrame.UseFeatureOn,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val user = state.actors.getValue(frame.actor)
    val feature = checkNotNull(user.build?.features?.find { it.id == frame.feature }) { "${user.id.value} has no ${frame.feature}" }
    val activation = checkNotNull(feature.activations.getOrNull(frame.activation)) {
        "${frame.feature} has no way of being used at ${frame.activation}"
    }
    val heal = when (val effect = activation.effect) {
        is Feature.Activation.Effect.SharedHeal -> effect
        is Feature.Activation.Effect.Heal, is Feature.Activation.Effect.TempHp, is Feature.Activation.Effect.SaveDamage, Feature.Activation.Effect.ExtraAction,
        Feature.Activation.Effect.SteadyAim, is Feature.Activation.Effect.Lasting, Feature.Activation.Effect.UnarmedStrike,
        is Feature.Activation.Effect.PoolHeal, is Feature.Activation.Effect.EndConditions, is Feature.Activation.Effect.Tactics,
        is Feature.Activation.Effect.Regain,
        -> error("${frame.feature} works on one creature")
    }
    val paid = user.paidFor(activation)
    val picked = frame.picked.map(state.actors::getValue)
    val room = { target: Actor -> maxOf(0, target.maxHp(rulebook) / 2 - maxOf(target.hp, 0)) }
    var left = heal.amount.roll(user.numbers(rulebook), dice, 1)
    val shares = picked.sortedByDescending(room).associate { target ->
        val share = minOf(left, room(target))
        left -= share
        target.id to share
    }
    val healed = picked.mapNotNull { target ->
        val share = shares.getValue(target.id)
        if (share > 0 && !target.cannotHeal) Occurrence.Own(DndEvent.Healed(target.id, share)) else null
    }
    return paid + healed
}

/**
 * What [this] creature's [heal] gives back to [target], worked out from this creature: no more than the Hit Points the
 * target has room for (a dying one's from 0), and never less than 0.
 */
private fun Actor.healed(target: Actor, heal: Feature.Activation.Effect.Heal, rulebook: Rulebook, dice: Dice): Int {
    val room = maxOf(0, target.maxHp(rulebook) - maxOf(target.hp, 0))
    return minOf(maxOf(0, heal.amount.roll(numbers(rulebook), dice, 1)), room)
}

/**
 * The creatures of [user]'s side a feature reaching [feet] can work on, in the Initiative order: itself and the dying
 * included, but not the dead, and none behind Total Cover. With [notSelf], [user] itself is left out.
 */
internal fun DndState.alliesReached(user: Actor, feet: Int, notSelf: Boolean = false): List<Actor> = combat?.order.orEmpty().map(actors::getValue)
    .filter { it.side == user.side && !it.isDead && (!notSelf || it.id != user.id) }
    .filter { feetBetween(user, it) <= feet && coverAgainst(user, it) != Cover.Total }

/**
 * The creatures of [user]'s side that a feature reaching as [reaches] says can work on: those in reach ([alliesReached])
 * that are Bloodied, at half their Hit Point maximum or less, the dying included; for one of creatures it must see, only
 * those it sees.
 */
internal fun DndState.bloodiedReached(user: Actor, reaches: Feature.Activation.Reach.BloodiedAllies, rulebook: Rulebook): List<Actor> =
    alliesReached(user, reaches.feet, reaches.notSelf).filter { it.isBloodied(rulebook) }
        .filter(seenBy(user, reaches.seen, rulebook))

/** Whether [user] may pick a creature for a feature: any, or for one of creatures it must see, itself or one it sees. */
private fun DndState.seenBy(user: Actor, seen: Boolean, rulebook: Rulebook): (Actor) -> Boolean =
    { !seen || it.id == user.id || seesCreature(user, it, rulebook) }

/** Whether this creature has a use left of the feature it counts in [pool]; none when no feature of its counts it. */
internal fun Actor.hasUseLeft(pool: Pool, rulebook: Rulebook): Boolean = usesLeft(pool, rulebook) > 0

/** How many uses of [pool] [this] creature has left: none where no feature of its fills it. */
internal fun Actor.usesLeft(pool: Pool, rulebook: Rulebook): Int {
    val uses = build?.features.orEmpty().firstNotNullOfOrNull { feature -> feature.uses?.takeIf { it.pool == pool } } ?: return 0
    return uses.most(numbers(rulebook)) - spent[Actor.Resource.of(pool.name)]
}

private fun Actor.canUse(activation: Feature.Activation, state: DndState, rulebook: Rulebook): Boolean {
    if (!canPayFor(activation, rulebook)) return false
    val turnAllows = when (activation.cost) {
        Feature.Activation.Cost.Action -> budget.action && !(activation.magic && onSurgedAction)
        Feature.Activation.Cost.BonusAction -> budget.bonusAction
        Feature.Activation.Cost.Free -> true
    }
    val effectAllows = when (activation.effect) {
        is Feature.Activation.Effect.Heal, is Feature.Activation.Effect.TempHp, is Feature.Activation.Effect.SaveDamage, is Feature.Activation.Effect.SharedHeal,
        is Feature.Activation.Effect.EndConditions, is Feature.Activation.Effect.Tactics, is Feature.Activation.Effect.Regain,
        -> true
        is Feature.Activation.Effect.PoolHeal -> hasUseLeft(activation.effect.pool, rulebook)
        is Feature.Activation.Effect.Lasting ->
            if (activation.effect.untilNextTurn) hasItsFirstAttackRollAhead else !activation.effect.extended || !wearsHeavyArmour(rulebook)
        Feature.Activation.Effect.ExtraAction -> !budget.action && SURGED !in usedThisTurn
        Feature.Activation.Effect.SteadyAim -> state.combat?.moved(id) == 0
        Feature.Activation.Effect.UnarmedStrike ->
            activation.cost == Feature.Activation.Cost.BonusAction && unarmoredWithMonkWeapons(rulebook)
    }
    return turnAllows && effectAllows
}

/** The mark of the one more action Action Surge gives, taken once a turn. */
private val SURGED = Actor.TurnMark.of("surged")

/**
 * Whether the action [this] creature has left is the one more Action Surge gave, which can't be the Magic action: it
 * surges only with its own action spent, and nothing else gives an action back.
 */
internal val Actor.onSurgedAction: Boolean get() = budget.action && SURGED in usedThisTurn
