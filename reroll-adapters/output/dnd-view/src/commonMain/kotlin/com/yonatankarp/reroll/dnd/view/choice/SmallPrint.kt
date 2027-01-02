package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.burningItself
import com.yonatankarp.reroll.dnd.system.knownActions
import com.yonatankarp.reroll.dnd.system.numbers
import com.yonatankarp.reroll.dnd.system.saveDamageOf
import com.yonatankarp.reroll.dnd.system.spellSaveDc
import com.yonatankarp.reroll.dnd.system.spells
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.short
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * What an option of [actor]'s turn says under its words: what a higher slot adds and the content's own text, each a
 * paragraph, the action's numbers being its [FightFigures]; or what one of the actions anyone can take does. Null for
 * an option that says nothing more. The sheet's rows read an action's numbers worked out for the creature here too.
 */
internal class SmallPrint(
    private val rulebook: Rulebook,
    private val words: ContentWords,
    private val actor: Actor,
    private val combat: Combat? = null,
) {
    private val numbers: Numbers = actor.numbers(rulebook)
    private val actions: List<KnownAction> = actor.knownActions(rulebook)
    private val spells: List<Spell> = actor.spells(rulebook)

    fun of(choice: TurnChoice): String? = when (choice) {
        is TurnChoice.Use -> behind(choice.action)
        is TurnChoice.Smash -> paragraphs(thing(choice.thing), action(choice.action))
        is TurnChoice.Cast -> spells.find { it.id == choice.spell }?.let(::behind)
        is TurnChoice.MoveMark -> spells.find { it.id == choice.spell }?.let(::spell)
        is TurnChoice.UseFeature -> actor.build?.features?.find { it.id == choice.feature }?.let { words.text(it.id.content) }
        is TurnChoice.Extend -> EXTEND
        is TurnChoice.Drink -> drink(choice.potion)
        is TurnChoice.Read -> rulebook.item(choice.scroll)?.spell?.let { words.text(choice.scroll) }
        is TurnChoice.UseItem -> words.text(choice.item)
        is TurnChoice.Dash -> choice.spending.only(DASH)
        is TurnChoice.Disengage -> choice.spending.only(DISENGAGE)
        is TurnChoice.Dodge -> choice.spending.only(DODGE)
        is TurnChoice.Hide -> choice.spending.only(HIDE)
        TurnChoice.Search -> SEARCH
        is TurnChoice.LightUp -> rulebook.item(choice.item)?.let { item ->
            item.fuel?.let { fuel -> actor.fuelKept[choice.item]?.let(::burnsOn) ?: fuelled(fuel.hours) } ?: item.burnsFor?.let(::burnsItself)
        }
        TurnChoice.Douse -> actor.burningItself(rulebook)?.let { rulebook.item(it)?.name }?.let { "$DOUSE Your $it is used up." } ?: DOUSE
        is TurnChoice.Study -> STUDY
        is TurnChoice.HelpAttack -> HELP_ATTACK
        is TurnChoice.Stabilise -> STABILISE
        is TurnChoice.Grapple -> GRAPPLE
        is TurnChoice.Shove -> SHOVE
        is TurnChoice.StandUp -> STAND
        is TurnChoice.OffHand -> OFF_HAND
        // shortcut: no words for Help on a check, not offered until it names a skill (#308 R9c); A1's check sentence then.
        is TurnChoice.HelpCheck,
        TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.PickUp, is TurnChoice.Door,
        is TurnChoice.Escape, is TurnChoice.Flee,
        -> null
    }

    /** What the player sees of an object on the map: how broken it looks, "Hurt"; its Armor Class stays the DM's. */
    private fun thing(id: MapObject.Id): String? = combat?.thing(id)?.let { thing ->
        broken(Wounds.of(thing.hp, thing.of.maxHp))
    }

    /** How broken an object looks, in the words a DM gives an object's damage, never a creature's blood. */
    private fun broken(wounds: Wounds): String = when (wounds) {
        Wounds.Unhurt -> "Unhurt"
        Wounds.Wounded -> "Hurt"
        Wounds.Bloodied -> "Badly hurt"
        Wounds.Down -> "Destroyed"
    }

    /** An attack the creature knows: its numbers, and for a spell what a higher slot adds and the spell's text. */
    fun action(id: KnownAction.Id): String? {
        val known = actions.find { it.id == id } ?: return null
        return when (id) {
            is KnownAction.Id.Cast -> spells.find { it.id == id.spell }?.let(::spell)
            is KnownAction.Id.Wielded -> paragraphs(attack(known.attack), words.text(id.weapon))
            is KnownAction.Id.Thrown -> paragraphs(attack(known.attack), words.text(id.weapon))
            is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike -> attack(known.attack)
        }
    }

    fun spell(spell: Spell): String = paragraphs(resolution(spell), upcast(spell), words.text(spell.id.content))

    /** What sits behind a turn's row of the action [id]: a weapon's or a spell's text, and what a spell's higher slot adds. */
    private fun behind(id: KnownAction.Id): String? = when (id) {
        is KnownAction.Id.Cast -> spells.find { it.id == id.spell }?.let(::behind)
        is KnownAction.Id.Wielded -> words.text(id.weapon)
        is KnownAction.Id.Thrown -> words.text(id.weapon)
        is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike -> null
    }

    private fun behind(spell: Spell): String? = paragraphs(upcast(spell), words.text(spell.id.content)).ifEmpty { null }

    /** How [spell] lands, at its own level: an attack's numbers, a save's DC and damage, or nothing to roll. */
    private fun resolution(spell: Spell): String? = when (val resolves = spell.resolves) {
        is Spell.Resolution.Attack -> actions.find { it.id == KnownAction.Id.Cast(spell.id) }?.attack?.let(::attack)
        is Spell.Resolution.Save -> when (val failed = resolves.onFail) {
            is Spell.Resolution.Save.OnFail.Damages ->
                "${save(spell, resolves)}, ${damage(listOf(actor.saveDamageOf(failed)), numbers)} damage on a failure."
            is Spell.Resolution.Save.OnFail.Afflicts, is Spell.Resolution.Save.OnFail.Commanded, is Spell.Resolution.Save.OnFail.Modifies,
            is Spell.Resolution.Save.OnFail.Picked,
            is Spell.Resolution.Save.OnFail.Polymorphs,
            -> "${save(spell, resolves)}."
        }
        is Spell.Resolution.Automatic.Darts -> "${damage(listOf(resolves.damage), numbers)} damage, no roll."
        is Spell.Resolution.Automatic.Gives -> NO_ROLL
    }

    private fun save(spell: Spell, resolves: Spell.Resolution.Save) = "DC ${actor.spellSaveDc(spell.id, rulebook)} ${resolves.ability.short} save"

    /**
     * What each slot level above [spell]'s own adds: more dice of damage, more targets, or more healing. A spell whose
     * higher slots the rules don't play says nothing.
     */
    private fun upcast(spell: Spell): String? {
        val above = "Each slot level above ${spell.level.value} adds"
        return when (val resolves = spell.resolves) {
            is Spell.Resolution.Attack -> resolves.upcast?.let { "$above ${dice(it)} damage." }
            is Spell.Resolution.Save -> resolves.moreTargets.takeIf { it > 0 }?.let { "$above ${targets(it)}." }
            is Spell.Resolution.Automatic -> if (resolves.moreTargets > 0) {
                "$above ${targets(resolves.moreTargets)}."
            } else {
                when (resolves) {
                    is Spell.Resolution.Automatic.Darts -> null
                    is Spell.Resolution.Automatic.Gives -> when (val gift = resolves.gift) {
                        is Spell.Resolution.Automatic.Healing -> "$above ${dice(gift.upcast)} healing."
                        is Spell.Resolution.Automatic.Bonuses, is Spell.Resolution.Automatic.Ward,
                        is Spell.Resolution.Automatic.Toughness, is Spell.Resolution.Automatic.Cure, is Spell.Resolution.Automatic.Mark,
                        is Spell.Resolution.Automatic.Favor, is Spell.Resolution.Automatic.Revival, is Spell.Resolution.Automatic.Glows,
                        Spell.Resolution.Automatic.Stabilize,
                        -> null
                    }
                }
            }
        }
    }

    private fun targets(count: Int) = "$count target${if (count > 1) "s" else ""}"

    /** What a feature's way of being used rolls: a save's DC and damage, an Unarmed Strike's attack, or nothing to roll. */
    fun numbers(effect: Feature.Activation.Effect): String {
        val numbers = when (effect) {
            is Feature.Activation.Effect.SaveDamage ->
                "DC ${this.numbers.spellSaveDc} ${effect.ability.short} save, " +
                    "${damage(listOf(effect.damage), numbers)} damage on a failure, half on a success."
            Feature.Activation.Effect.UnarmedStrike -> action(KnownAction.Id.UnarmedStrike).orEmpty()
            is Feature.Activation.Effect.Heal, is Feature.Activation.Effect.TempHp, is Feature.Activation.Effect.SharedHeal,
            Feature.Activation.Effect.ExtraAction, Feature.Activation.Effect.SteadyAim, is Feature.Activation.Effect.Lasting,
            is Feature.Activation.Effect.PoolHeal, is Feature.Activation.Effect.EndConditions, is Feature.Activation.Effect.Tactics,
            is Feature.Activation.Effect.Regain,
            -> NO_ROLL
        }
        return numbers
    }

    /** Drinking [potion]: nothing to roll, then the potion's text. */
    fun drink(potion: ContentId): String = paragraphs(NO_ROLL, words.text(potion))

    /** A spell learned for the story only, which the rules don't cast: nothing to roll, then its text. */
    fun story(spell: ContentId): String = paragraphs(NO_ROLL, words.text(spell))

    private fun attack(attack: Attack): String = "${signed(attack.bonus)} to hit, ${damage(attack.damage, numbers)} damage on a hit."

    /** A tactic's text when taken with the action; with a Bonus Action it says nothing more. */
    private fun TurnChoice.Spending.only(text: String): String? = when (this) {
        TurnChoice.Spending.Action -> text
        TurnChoice.Spending.BonusAction -> null
    }

    // What lighting a light that burns fuel does: a flask fills it for its [hours].
    private fun fuelled(hours: Int) =
        "You fill it from a flask of its fuel. It burns in your hand, shedding its light round you, for ${hours(hours)} or until you put it out."

    // What lighting a light that burns fuel does when it kept [hours] of it from when it was put out: no flask is poured.
    private fun burnsOn(hours: Int) = "It burns in your hand, shedding its light round you, for ${hours(hours)} or until you put it out."

    // What lighting a light that burns itself, as a torch, does: it burns its [hours] and is used up.
    private fun burnsItself(hours: Int) =
        "It burns in your hand, shedding its light round you, for ${hours(hours)} or until you put it out, and then it's used up."

    private fun hours(hours: Int) = if (hours == 1) "1 hour" else "$hours hours"

    private fun paragraphs(vararg parts: String?): String = parts.filterNotNull().joinToString("\n\n")

    private companion object {
        const val NO_ROLL = "No roll needed."
        const val EXTEND = "Spend your Bonus Action to keep it up until the end of your next turn."
        const val DASH = "Gain extra movement equal to your Speed for the rest of this turn."
        const val DISENGAGE = "Your movement doesn't provoke Opportunity Attacks for the rest of this turn."
        const val DODGE =
            "Until your next turn, attacks against you have Disadvantage and you have Advantage on Dexterity saving throws."
        const val HIDE =
            "A Stealth check. On a success you're Invisible until you attack, cast a spell or a foe finds you."
        const val SEARCH = "A Perception check. Each hidden foe whose Stealth total it matches is found."
        const val DOUSE = "The light you hold goes out."
        const val STUDY =
            "A check to recall what you know about a creature. On a success you learn its AC and what damage it resists."
        const val HELP_ATTACK = "On a foe beside you, the next attack an ally makes against it before your next turn has Advantage."
        const val STABILISE = "On a dying ally beside you, a Wisdom (Medicine) check makes them Stable."
        const val GRAPPLE = "An Unarmed Strike. The target makes a Strength or Dexterity saving throw, and on a failure " +
            "it's Grappled, with Speed 0, until it escapes."
        const val SHOVE = "An Unarmed Strike. The target makes a Strength or Dexterity saving throw, and on a failure " +
            "it's pushed 5 feet away or knocked Prone."
        const val STAND = "Standing up from Prone costs half your Speed."
        const val OFF_HAND = "The extra attack of a second Light weapon, as a Bonus Action. It doesn't add your ability " +
            "modifier to the damage."
    }
}
