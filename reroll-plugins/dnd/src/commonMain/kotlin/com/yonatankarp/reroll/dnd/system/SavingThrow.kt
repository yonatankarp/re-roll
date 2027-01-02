package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * A saving throw made: whether it [saved], its roll as the log keeps it (null for one failed without a roll), and the
 * use of Legendary Resistance that turned its failure into a success ([spent]), where one did.
 */
internal class SavingThrow(val saved: Boolean, val rolled: DndEvent.RollReported?, val spent: DndEvent.ResourceSpent? = null) {
    /** What the log keeps of it: the roll that failed or succeeded, then the use spent to succeed instead. */
    val events: List<DndEvent> get() = listOfNotNull(rolled, spent)
}

/**
 * [this] creature's saving throw of [ability] against [dc]: one d20 plus the ability's modifier, the proficiency bonus
 * with a save its character is proficient in or its stat block prints, 2 less for each level of Exhaustion, and what effects on it add to its
 * saves, rolled after the d20. A Strength or Dexterity save
 * fails without a roll while it is Paralyzed, Petrified, Stunned or Unconscious. A Dexterity save has Advantage while it
 * is Dodging and Disadvantage while it is Restrained, and adds what its [cover] adds to Armor Class. A save of an ability
 * an effect favours, as Rage does Strength, or a passive of its own, as Danger Sense does Dexterity while it is not
 * Incapacitated, has Advantage, and so does one made with [advantage]. One made in the light that harms it in [state] has
 * Disadvantage, where its sensitivity says so. A save [againstSpell] has Advantage where its stat block has Magic
 * Resistance ([resistsMagic]). It adds the best aura of saves it stands in ([auraBonus]). A monster with
 * Legendary Resistance that fails, with or without a roll, succeeds instead where what is at [stakes] is worth a use of
 * it ([resisting]); the roll reported stays the one that failed.
 */
internal fun Actor.rollSave(
    ability: Ability,
    dc: Dc,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
    cover: Cover = Cover.None,
    advantage: Boolean = false,
    stakes: Stakes = Stakes.Lasting,
    againstSpell: Boolean = false,
): SavingThrow {
    if (failsUnrolled(ability)) return failed(rolled = null, stakes, rulebook, state)
    val dexterity = ability == Ability.Dexterity
    val disadvantage = dexterity && has(Condition.Restrained) || state.hamperedByLight(this, LightSensitivity.Roll.Saves, rulebook)
    val resisted = againstSpell && resistsMagic(rulebook)
    val edge = Edge.of(advantage = savesWithAdvantage(ability, rulebook) || advantage || resisted, disadvantage = disadvantage)
    val covered = if (dexterity) cover.acBonus else 0
    val made = rollD20Test(edge, saveBonus(ability, rulebook) + covered + state.auraBonus(this, rulebook), RollBonus.Roll.SavingThrows, dice)
    val rolled = DndEvent.RollReported(id, made.natural, made.total, DndEvent.RollReported.Against.Save(ability, dc), made.setAside)
    return if (rolled.success) SavingThrow(saved = true, rolled) else failed(rolled, stakes, rulebook, state)
}

// A failed save of [this] creature, [rolled] or not: a success instead where it spends a use of Legendary Resistance.
private fun Actor.failed(rolled: DndEvent.RollReported?, stakes: Stakes, rulebook: Rulebook, state: DndState): SavingThrow {
    val spent = resisting(stakes, rulebook, state.combat)
    return SavingThrow(saved = spent != null, rolled, spent)
}

/**
 * Whether [this] creature's stat block has Magic Resistance; a character has none. shortcut: it gives Advantage on saves
 * against spells only, not on those against other magical effects (a feature's or a magic item's that is no spell),
 * weaker than printed; upgrade when a save knows it is against a magical effect.
 */
private fun Actor.resistsMagic(rulebook: Rulebook): Boolean = build == null && statBlock(rulebook).magicResistance

/** Whether [this] creature fails a save of [ability] without a roll: a Strength or Dexterity one while it is helpless. */
internal fun Actor.failsUnrolled(ability: Ability): Boolean {
    val physical = ability == Ability.Strength || ability == Ability.Dexterity
    return physical && (has(Condition.Paralyzed) || has(Condition.Petrified) || has(Condition.Stunned) || isUnconscious)
}

/**
 * Whether [this] creature's save of [ability] has Advantage of its own: Dodging on a Dexterity one, an effect favouring
 * it, or a passive of its own ([passivelyFavours]).
 */
internal fun Actor.savesWithAdvantage(ability: Ability, rulebook: Rulebook): Boolean =
    ability == Ability.Dexterity && dodging(rulebook) || effects.any { it.modifier == Modifier.AdvantageOnSavesWith(ability) } ||
        passivelyFavours(ability)

/**
 * What [this] creature adds to a saving throw of [ability]: the ability's modifier, the proficiency bonus with a save
 * its character is proficient in, by its class or a feature, or its stat block prints, 2 less for each level of Exhaustion, and what its magic items add to saves.
 * A character in a form takes the higher of the form's and its own: the modifier of the score it has now, with its own
 * proficiency bonus where it is proficient in the save and the form keeps its proficiencies.
 */
fun Actor.saveBonus(ability: Ability, rulebook: Rulebook): Int {
    val build = build
    val form = form
    val bonus = if (build != null) {
        val proficient = build.isProficientInSavesOf(ability) && (form == null || Kept.Proficiencies in form.keeps)
        val own = numbers(rulebook).abilities[ability].modifier + if (proficient) build.proficiency else 0
        if (form == null) own else maxOf(own, statBlock(rulebook).saveModifier(ability))
    } else {
        statBlock(rulebook).saveModifier(ability)
    }
    return bonus - d20Penalty + itemBonus(Item.Bonus.To.SavingThrows, rulebook)
}

// Whether a passive of [this] creature's own gives Advantage on a save of [ability], as Danger Sense does Dexterity.
private fun Actor.passivelyFavours(ability: Ability): Boolean = passives.filterIsInstance<Passive.SaveAdvantage>()
    .any { ability in it.abilities && !(it.unlessIncapacitated && incapacitated) }

/**
 * What the auras of saves [saving] stands in add to its saving throws: the best of those of its side's creatures, its
 * own included, that are not Incapacitated and stand within their aura's feet of it, not behind Total Cover from it.
 * Only its own counts where either has no square, as outside a fight. shortcut: outside a fight only the owner gets its
 * aura, weaker than printed, upgrade when scenes place the party.
 */
internal fun DndState.auraBonus(saving: Actor, rulebook: Rulebook): Int = actors.values
    .filter { it.side == saving.side && !it.incapacitated }
    .flatMap { owner -> owner.passives.filterIsInstance<Passive.SaveAura>().map { owner to it } }
    .filter { (owner, aura) ->
        owner.id == saving.id || withinFeet(owner, saving, aura.feetOf(owner)) && coverAgainst(owner, saving) != Cover.Total
    }
    .maxOfOrNull { (owner, aura) -> aura.bonus.evaluate(owner.numbers(rulebook)) } ?: 0

// Whether [one] and [other] both have squares, [feet] or fewer apart.
private fun DndState.withinFeet(one: Actor, other: Actor, feet: Int): Boolean {
    val positions = combat?.placement?.positions.orEmpty()
    val from = positions[one.id] ?: return false
    val to = positions[other.id] ?: return false
    return from.feetTo(to) <= feet
}

// The feet [this] aura reaches from [owner]: wider from the level of the class that widens it.
private fun Passive.SaveAura.feetOf(owner: Actor): Int {
    val wider = wider ?: return feet
    val level = owner.build?.classLevels.orEmpty().entries.firstOrNull { it.key.name == wider.characterClass }?.value?.value ?: 0
    return if (level >= wider.level) wider.feet else feet
}

/**
 * What [this] creature takes of [rolled] damage on a Dexterity save it [saved] that halves it on a success, with
 * Evasion and not Incapacitated: none on a success and half, rounded down, on a failure. Null where Evasion does not
 * apply, so the damage is taken as the save leaves it.
 */
internal fun Actor.evaded(ability: Ability, halved: Boolean, saved: Boolean, rolled: Int): Int? =
    if (ability == Ability.Dexterity && halved && !incapacitated && Passive.Evasion in passives) {
        if (saved) 0 else rolled / 2
    } else {
        null
    }

// Incapacitated by a condition, or down at 0 Hit Points and so Unconscious.
private val Actor.incapacitated: Boolean get() = isIncapacitated || isDown
