package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Figures
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Odds
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.attackBonus
import com.yonatankarp.reroll.dnd.system.attacksOf
import com.yonatankarp.reroll.dnd.system.damageBonus
import com.yonatankarp.reroll.dnd.system.dcOf
import com.yonatankarp.reroll.dnd.system.knownActions
import com.yonatankarp.reroll.dnd.system.numbers
import com.yonatankarp.reroll.dnd.system.offHandLeftOut
import com.yonatankarp.reroll.dnd.system.saveDamageOf
import com.yonatankarp.reroll.dnd.system.slotHealing
import com.yonatankarp.reroll.dnd.system.slotToSpend
import com.yonatankarp.reroll.dnd.system.spellModifier
import com.yonatankarp.reroll.dnd.system.spellSaveDc
import com.yonatankarp.reroll.dnd.system.spells
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.brief
import com.yonatankarp.reroll.dnd.view.words.short
import com.yonatankarp.reroll.dnd.view.words.words

/**
 * The numbers of [actor]'s fight actions, worked out from the rules' data alone: the columns of a turn's row (its name,
 * reach, odds and effect), and the line the sheet gives each action. A foe's odds are hidden, as its to-hit and save DC
 * are the DM's.
 */
internal class FightFigures(
    private val rulebook: Rulebook,
    private val actor: Actor,
    private val names: Names,
    private val state: DndState,
) {
    private val numbers: Numbers = actor.numbers(rulebook)
    private val actions: List<KnownAction> = actor.knownActions(rulebook)
    private val spells: List<Spell> = actor.spells(rulebook)
    private val hidden: Boolean = actor.side != Actor.Side.Party

    /** The columns of [choice]'s row; null for a choice that is no attack, spell or feature of its own, drawn as words only. */
    fun of(choice: TurnChoice): Figures? = when (choice) {
        is TurnChoice.Use -> use(choice)
        is TurnChoice.OffHand -> actions.find { it.id == choice.action }?.let { known ->
            attack("Off-hand ${names.actionOf(actor.id, choice.action, state)}", known, known.attack, actor.offHandLeftOut(choice.action, rulebook))
        }
        is TurnChoice.Cast -> spells.find { it.id == choice.spell }?.let { spell ->
            val slot = if (choice.free) null else slotOf(spell, choice.slot)
            spell(atSlot(names.nameOf(spell.id.content) + if (choice.free) " (free)" else "", spell, slot), spell, slot)
        }
        is TurnChoice.Read -> rulebook.item(choice.scroll)?.spell?.let { spell(it, "Read ${names.nameOf(choice.scroll)}") }
        is TurnChoice.UseItem -> rulebook.item(choice.item)?.thrown?.let { thrown ->
            val dc = Odds.Save(thrown.dcOf(actor, rulebook).value, thrown.save.brief).takeUnless { hidden }
            Figures("Use ${names.nameOf(choice.item)}", feet(thrown.feet), dc, damage(listOf(thrown.damage), numbers))
        }
        is TurnChoice.UseFeature -> feature(choice)
        is TurnChoice.MoveMark, is TurnChoice.Smash, is TurnChoice.Drink, is TurnChoice.Extend, TurnChoice.Pass, TurnChoice.DeathSave,
        is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide,
        TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.Study, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck,
        is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.Stabilise, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Grapple,
        is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.Flee,
        -> null
    }

    /**
     * The attacks one choice of [use] makes, by its name with their count, "Scimitar ×2", or a Multiattack of
     * different attacks by its count, "Multiattack ×4", each with the chosen attack's numbers; a spell by its name and slot.
     */
    private fun use(use: TurnChoice.Use): Figures? {
        val known = actions.find { it.id == use.action } ?: return null
        val spell = (use.action as? KnownAction.Id.Cast)?.let { cast -> spells.find { it.id == cast.spell } }
        val slot = spell?.let { slotOf(it, use.slot) }
        val routine = actor.attacksOf(use.action, rulebook, slot)
        val named = names.actionOf(actor.id, use.action, state).let { if (spell == null) it else atSlot(it, spell, slot) }
        val name = when {
            routine.size <= 1 -> named
            routine.all { it == use.action } -> "$named ×${routine.size}"
            else -> "Multiattack ×${routine.size}"
        }
        val damage = if (spell != null && slot != null) spellAttackDamage(spell, slot) ?: known.attack.damage else known.attack.damage
        return attack(name, known, known.attack.dealing(damage), 0, spell)
    }

    /** [name], with the level of the [slot] [spell] is cast with when that is above the spell's own: "Magic Missile, level 2". */
    private fun atSlot(name: String, spell: Spell, slot: Spell.Level?): String =
        slot?.takeIf { it > spell.level }?.let { "$name, level ${it.value}" } ?: name

    /**
     * The attacks a Multiattack of different ones makes when [use] is chosen, in its order, "Multiattack: Bite, Claw,
     * Claw and Claw."; null for one that makes only the attack chosen.
     */
    fun routine(use: TurnChoice.Use): String? = actor.attacksOf(use.action, rulebook).takeIf { routine -> routine.any { it != use.action } }
        ?.map { names.actionOf(actor.id, it, state) }
        ?.let { "Multiattack: ${(it.dropLast(1).joinToString(", ") + " and " + it.last())}." }

    // The damage a hit of [spell]'s attack deals with [slot], the dice each level above its own adds among it.
    private fun spellAttackDamage(spell: Spell, slot: Spell.Level): List<Damage>? =
        (spell.resolves as? Spell.Resolution.Attack)?.let { listOf(it.damageWith(spell.levelsAbove(slot))) }

    // The bonus and damage play rolls: Exhaustion's penalty to hit, and what effects such as Rage add to a weapon's damage.
    private fun attack(name: String, known: KnownAction, attack: Attack, leftOut: Int, spell: Spell? = null) = Figures(
        name,
        spell?.let(::reach) ?: reach(attack.range),
        odds(attack),
        damage(attack.damage, numbers, actor.damageBonus(known.id, rulebook) - leftOut),
    )

    /** The bonus [attack]'s roll adds, as play rolls it ([attackBonus]); hidden for a foe. */
    private fun odds(attack: Attack): Odds? = Odds.Bonus(actor.attackBonus(attack)).takeUnless { hidden }

    /** The slot casting [spell] spends: the one [chosen], or the lowest left that will do; none for a cantrip. */
    private fun slotOf(spell: Spell, chosen: Spell.Level?): Spell.Level? =
        if (spell.isCantrip) null else chosen ?: actor.slotToSpend(spell)

    private fun spell(name: String, spell: Spell, slot: Spell.Level?): Figures {
        val above = slot?.let(spell::levelsAbove) ?: 0
        return when (val resolves = spell.resolves) {
            is Spell.Resolution.Attack -> actions.find { it.id == KnownAction.Id.Cast(spell.id) }?.attack.let { known ->
                Figures(
                    name, reach(spell), known?.let(::odds),
                    (slot?.let { spellAttackDamage(spell, it) } ?: known?.damage)?.let { damage(it, numbers) },
                )
            }
            is Spell.Resolution.Save -> Figures(name, reach(spell), save(spell.id, resolves.ability), failed(resolves.onFail, above))
            is Spell.Resolution.Automatic.Darts ->
                Figures(name, reach(spell), null, "${resolves.targetsAbove(above).count} × ${damage(listOf(resolves.damage), numbers)}")
            is Spell.Resolution.Automatic.Gives -> Figures(name, reach(spell), null, gift(resolves.gift, above, slot))
        }
    }

    // A Spell Scroll's spell, read at its own level with no slot.
    private fun spell(spell: Spell, name: String) = spell(name, spell, null)

    /** The save against [spell] (a feature's for none), at the DC play sets it ([spellSaveDc]); hidden for a foe. */
    private fun save(spell: Spell.Id?, ability: Ability): Odds? = Odds.Save(actor.spellSaveDc(spell, rulebook), ability.brief).takeUnless { hidden }

    /** What a failed save against a spell cast [above] its level does: its damage, halved or not on a success, or its worst condition. */
    private fun failed(onFail: Spell.Resolution.Save.OnFail, above: Int): String? = when (onFail) {
        is Spell.Resolution.Save.OnFail.Damages ->
            damage(listOf(actor.saveDamageOf(onFail, above)), numbers) + if (onFail.halved) ", half on a save" else ""
        is Spell.Resolution.Save.OnFail.Afflicts -> (Condition.worstFirst.firstOrNull { it in onFail.conditions } ?: onFail.conditions.first()).name
        is Spell.Resolution.Save.OnFail.Commanded, is Spell.Resolution.Save.OnFail.Modifies, is Spell.Resolution.Save.OnFail.Picked,
        is Spell.Resolution.Save.OnFail.Polymorphs,
        -> null
    }

    /** What a spell that needs no roll gives: healing at the [slot] spent, [above] its level; nothing to count for any other gift. */
    private fun gift(gift: Spell.Resolution.Automatic.Gift, above: Int, slot: Spell.Level?): String? = when (gift) {
        is Spell.Resolution.Automatic.Healing ->
            "${amount(gift.diceAbove(above), actor.spellModifier(rulebook) + actor.slotHealing(slot, rulebook))} healing"
        is Spell.Resolution.Automatic.Bonuses, is Spell.Resolution.Automatic.Ward, is Spell.Resolution.Automatic.Toughness,
        is Spell.Resolution.Automatic.Cure, is Spell.Resolution.Automatic.Mark, is Spell.Resolution.Automatic.Favor,
        is Spell.Resolution.Automatic.Revival, is Spell.Resolution.Automatic.Glows, Spell.Resolution.Automatic.Stabilize,
        -> null
    }

    private fun feature(use: TurnChoice.UseFeature): Figures? {
        val activation = actor.build?.features?.find { it.id == use.feature }?.activations?.getOrNull(use.activation) ?: return null
        val reach = when (val reaches = activation.reaches) {
            Feature.Activation.Reach.Itself -> SELF
            is Feature.Activation.Reach.Ally -> feet(reaches.feet)
            is Feature.Activation.Reach.Foe -> feet(reaches.feet)
            is Feature.Activation.Reach.BloodiedAllies -> feet(reaches.feet)
        }
        return when (val effect = activation.effect) {
            is Feature.Activation.Effect.Heal -> Figures(use.name, reach, null, "${amount(effect.amount)} healing")
            is Feature.Activation.Effect.TempHp -> Figures(use.name, reach, null, "${amount(effect.amount)} temporary HP")
            is Feature.Activation.Effect.SharedHeal -> Figures(use.name, reach, null, "${amount(effect.amount)} healing")
            is Feature.Activation.Effect.SaveDamage ->
                Figures(use.name, reach, save(null, effect.ability), "${damage(listOf(effect.damage), numbers)}, half on a save")
            Feature.Activation.Effect.UnarmedStrike -> actions.find { it.id == KnownAction.Id.UnarmedStrike }
                ?.let { known -> attack(use.name, known, known.attack, 0).copy(reach = reach) } ?: Figures(use.name, reach)
            Feature.Activation.Effect.ExtraAction, Feature.Activation.Effect.SteadyAim, is Feature.Activation.Effect.Lasting,
            is Feature.Activation.Effect.PoolHeal, is Feature.Activation.Effect.EndConditions, is Feature.Activation.Effect.Tactics,
            is Feature.Activation.Effect.Regain,
            -> Figures(use.name, reach)
        }
    }

    /**
     * How far [spell] reaches: by touch, or so many feet, a spell attack's as far as its attack reaches (with what riders
     * such as Potent Spellcasting add), any other's at the caster's tier; and the area it fills there.
     */
    private fun reach(spell: Spell): String {
        val far = actions.find { it.id == KnownAction.Id.Cast(spell.id) }?.attack?.range?.feet
            ?: actor.build?.let { spell.rangeAt(CantripTier.at(it.level)) } ?: spell.range
        val range = if (spell.range == TOUCH) "Touch" else feet(far)
        return when (val area = (spell.resolves as? Spell.Resolution.Save)?.area) {
            is Spell.Resolution.Save.Sphere -> "$range, ${area.radius}-ft sphere"
            is Spell.Resolution.Save.RoughCube -> "$range, ${area.side}-ft cube"
            is Spell.Resolution.Save.Cube -> "$SELF, ${area.side}-ft cube"
            null -> range
        }
    }

    /** How far an attack reaches: "5 ft", or with a long range "80/320 ft". */
    private fun reach(range: Attack.Range): String = range.normal?.let { "$it/${range.feet} ft" } ?: feet(range.feet)

    private fun feet(feet: Int) = "$feet ft"

    private fun amount(amount: Amount): String = amount(amount.diceFor(numbers), amount.bonusFor(numbers))

    /** What the action [id] the creature knows does in a line: an attack's bonus and damage, "+4, 1d4+2 piercing". */
    fun summary(id: KnownAction.Id): String {
        val known = actions.find { it.id == id } ?: return ""
        return when (id) {
            is KnownAction.Id.Cast -> spells.find { it.id == id.spell }?.let(::summary).orEmpty()
            is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike ->
                "${signed(known.attack.bonus)}, ${damage(known.attack.damage, numbers)}"
        }
    }

    /** What [spell] does in a line, at its own level: an attack's bonus and damage, a save's DC and ability, or its damage. */
    fun summary(spell: Spell): String = when (val resolves = spell.resolves) {
        is Spell.Resolution.Attack -> actions.find { it.id == KnownAction.Id.Cast(spell.id) }?.attack
            ?.let { "${signed(it.bonus)}, ${damage(it.damage, numbers)}" }.orEmpty()
        is Spell.Resolution.Save -> "DC ${actor.spellSaveDc(spell.id, rulebook)} ${resolves.ability.short}"
        is Spell.Resolution.Automatic.Darts -> damage(listOf(resolves.damage), numbers)
        is Spell.Resolution.Automatic.Gives -> ""
    }

    /** What a feature's way of being used does in a line: a save's DC and ability, an Unarmed Strike's bonus and damage, or nothing. */
    fun summary(effect: Feature.Activation.Effect): String = when (effect) {
        is Feature.Activation.Effect.SaveDamage -> "DC ${numbers.spellSaveDc} ${effect.ability.short}"
        Feature.Activation.Effect.UnarmedStrike -> summary(KnownAction.Id.UnarmedStrike)
        is Feature.Activation.Effect.Heal, is Feature.Activation.Effect.TempHp, is Feature.Activation.Effect.SharedHeal,
        Feature.Activation.Effect.ExtraAction, Feature.Activation.Effect.SteadyAim, is Feature.Activation.Effect.Lasting,
        is Feature.Activation.Effect.PoolHeal, is Feature.Activation.Effect.EndConditions, is Feature.Activation.Effect.Tactics,
        is Feature.Activation.Effect.Regain,
        -> ""
    }

    private companion object {
        const val SELF = "Self"
        const val TOUCH = 5
    }
}

/**
 * Each part of [damage], its dice and bonus for the creature whose [numbers] they are and its type, "1d6+2 piercing plus
 * 1d4 fire", the first part with [added] on its bonus: what Rage adds, less the modifier an off-hand attack leaves out.
 */
internal fun damage(damage: List<Damage>, numbers: Numbers, added: Int = 0): String = damage.withIndex().joinToString(" plus ") { (index, part) ->
    "${amount(part.amount.diceFor(numbers), part.amount.bonusFor(numbers) + if (index == 0) added else 0)} ${part.type.words}"
}

/** Dice and a bonus, "1d6+2", or the dice alone with no bonus, "1d6", or the bonus alone with no dice, "4". */
internal fun amount(dice: DiceExpression?, bonus: Int): String = when {
    dice == null -> "$bonus"
    bonus == 0 -> dice(dice)
    else -> "${dice(dice)}${signed(bonus)}"
}

/** A number with its sign, "+3" or "-1". */
internal fun signed(number: Int) = if (number < 0) "$number" else "+$number"

internal fun dice(dice: DiceExpression) = "${dice.count}d${dice.die.sides}"
