package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private const val STANDING_RUN_UP = 10

// A critical range starts on a d20 of 2 to 19, and darkvision reaches at least 5 feet.
private const val LOWEST_CRITICAL = 2
private const val HIGHEST_CRITICAL = 19
private const val LEAST_DARKVISION = 5

/**
 * What a feature does all the time, by its `kind`, as the passives the rules play: one written passive may be several,
 * as Advantage on two skills' checks. A passive with any piece the rules do not play, a key or a value, is left out
 * whole, so none plays other than as written; each such piece is told. A kind the content knows of and the rules do not
 * play is told whole.
 */
internal val PASSIVE: Reads<List<Passive>> = kinded(
    mapOf(
        "modifier" to { modifier() },
        "savageAttacker" to { listOf(Passive.SavageAttacker) },
        "restInspiration" to { restInspiration() },
        "criticalRange" to { criticalRange() },
        "seesInDarkness" to { required("feet", Values.whole(least = LEAST_DARKVISION))?.let { listOf(Passive.Darkvision(it)) } },
        "initiativeAdvantage" to { played(Passive.InitiativeAdvantage) { notPlayedWhenTrue("allies") } },
        "checkRescue" to { checkRescue() },
        "extraDamage" to { if (written("when") == TARGET_HURT && !has("diceCount")) woundedFoeDamage() else sneakAttack() },
        "bonusTactics" to { bonusTactics() },
        "jump" to { jump() },
        "moveThrough" to { passage()?.let { listOf(Passive.MovesThrough(it)) } },
        "slotRecovery" to { slotRecovery() },
        "potentCantrip" to { listOf(Passive.PotentCantrip) },
        "cantripRider" to { cantripRider() },
        "martialTraining" to {
            played(Passive.MartialTraining) {
                notPlayedWhenTrue("ranged", "melee")
                notPlayed("without")
            }
        },
        "spellHealing" to { spellHealing() },
        "armorTraining" to { armorTraining() },
        "lightSensitive" to { lightSensitivity()?.let { listOf(Passive.LightSensitive(it)) } },
        "saveAdvantage" to { saveAdvantage() },
        "evasion" to { evasion() },
        "saveProficiency" to { saveProficiency() },
        "restExhaustion" to { listOf(Passive.ShortRestEasesExhaustion) },
        "missRider" to { studiedAttacks() },
        "turnInspiration" to { listOf(Passive.TurnInspiration) },
        "deathSaveAdvantage" to { played(Passive.DeathSaveAdvantage) { notPlayedWhenTrue("worse") } },
        "deathSaveRoll" to { deathSaveRoll() },
        "regeneration" to { bloodiedHealing() },
        "aura" to { aura() },
        "weaponRider" to { martialArts() },
        "toolProficiency" to {
            required("tools", Values.list(Values.contentId, atLeastOne = true))?.let { listOf(Passive.ToolProficiency(it.toSet())) }?.takeIf { allPlayed }
        },
    ),
    KnownKinds.passives,
)

/** Every passive of a list, in the order written, each written passive's own in its order. */
internal val PASSIVES: Reads<List<Passive>> = { value, at, found -> Values.list(PASSIVE)(value, at, found)?.flatten() }

// Proficiency in the saves of the abilities named; in that of the ability a feature increases, or in another where it is
// had already, told, and then no ability need be named.
private fun Keys.saveProficiency(): List<Passive>? {
    notPlayed("increased", "orElse")
    val abilities = if (has("increased") && !has("abilities")) null else required("abilities", Values.list(Values.oneOf(Words.abilities), atLeastOne = true))
    return abilities?.let { listOf(Passive.SaveProficiency(it.toSet())) }?.takeIf { allPlayed }
}

// A Death Saving Throw that counts as a 20 from a face; one counted as at least a floor is told, and then needs no face.
private fun Keys.deathSaveRoll(): List<Passive>? {
    notPlayed("floor")
    val from = if (has("floor") && !has("twentyFrom")) null else required("twentyFrom", Values.whole(least = LOWEST_CRITICAL, most = HIGHEST_CRITICAL))
    return from?.let { listOf(Passive.DeathSaveTwenty(D20Face.of(it))) }?.takeIf { allPlayed }
}

// The one passive, once the keys [rest] reads tell nothing.
private fun Keys.played(passive: Passive, rest: Keys.() -> Unit): List<Passive>? {
    rest()
    return listOf(passive).takeIf { allPlayed }
}

private fun Keys.modifier(): List<Passive>? {
    // Any other armour a bonus to Speed is lost in is told as any modifier's is.
    if (writtenText("armor") in LOST_IN && written("modifier").isBonusToSpeed()) return unburdenedSpeed()
    val passives = required("modifier", PASSIVE_MODIFIER)
    notPlayedWhenTrue(*KnownKeys.passiveModifierWhenTrue)
    notPlayed(*KnownKeys.passiveModifier)
    return passives.takeIf { allPlayed }
}

private fun Yaml?.isBonusToSpeed(): Boolean =
    this is Yaml.Mapping && this["kind"] == Yaml.Text("bonus") && this["to"] == Yaml.Text("speed")

private val LOST_IN = mapOf(
    "noHeavy" to Passive.UnburdenedSpeed.LostIn.HeavyArmour,
    "none" to Passive.UnburdenedSpeed.LostIn.ArmourOrShield,
)

// A bonus to Speed out of some armour, as Fast Movement's out of Heavy armour and Unarmored Movement's out of any.
private fun Keys.unburdenedSpeed(): List<Passive>? {
    val bonus = required("modifier", UNBURDENED_BONUS)
    val lostIn = required("armor", Values.oneOf(LOST_IN))
    notPlayedWhenTrue(*KnownKeys.passiveModifierWhenTrue)
    notPlayed(*KnownKeys.passiveModifier.without("armor"))
    if (bonus == null || lostIn == null || !allPlayed) return null
    return listOf(Passive.UnburdenedSpeed(bonus, lostIn))
}

// What such a bonus adds: a number that rolls no dice. Any other key it writes is told.
private val UNBURDENED_BONUS: Reads<Formula> = Keys.map {
    required("kind", ANYTHING)
    required("to", ANYTHING)
    val bonus = required("amount", CHECK_AMOUNT)
    notPlayedWhenTrue(*KnownKeys.bonusModifierWhenTrue)
    notPlayed(*KnownKeys.bonusModifier)
    bonus
}

// Martial Arts' rider, with Monk weapons and the Unarmed Strike, out of armour and a Shield: Dexterity, and at least the
// die of a scaling number. Any other rider on weapons is told whole, left unread.
private fun Keys.martialArts(): List<Passive>? {
    val keys = (written("with") to written("ability")) to written("armor")
    if (keys != ((Yaml.Text("monkWeapon") to Yaml.Text("dex")) to Yaml.Text("none")) || !has("dieAtLeast")) {
        leaveTheRest()
        return tellWhole("weaponRider")
    }
    required("with", ANYTHING)
    required("ability", ANYTHING)
    required("armor", ANYTHING)
    val die = required("dieAtLeast", SCALING_KEY)
    notPlayed("oneHanded", "attack", "damage", "types", "reach", "while", "ownTurn", "attackMod")
    return die?.let { listOf(Passive.MartialArts(it)) }?.takeIf { allPlayed }
}

private val RESTS = mapOf("short" to Rest.Short, "long" to Rest.Long)

// What a miss leaves as Studied Attacks writes it: Advantage once for the attacker alone on attacks against the creature
// missed, until its next turn ends. Any other rider on a miss is told whole, left unread.
private fun Keys.studiedAttacks(): List<Passive>? {
    if (written("effects").isStudied()) {
        required("effects", ANYTHING)
        return listOf(Passive.StudiedAttacks)
    }
    leaveTheRest()
    return tellWhole("missRider")
}

private fun Yaml?.isStudied(): Boolean {
    val effect = (this as? Yaml.Sequence)?.items?.singleOrNull() as? Yaml.Mapping ?: return false
    val opened = effect["modifier"] as? Yaml.Mapping
    val lasts = effect["duration"] as? Yaml.Mapping
    return effect.entries.map { it.first }.toSet() == setOf("kind", "modifier", "duration") &&
        effect["kind"] == Yaml.Text("modifier") &&
        opened?.entries?.toSet() == STUDIED_OPENING &&
        lasts?.entries == listOf("until" to Yaml.Text("yourNextTurnEnd"))
}

private val STUDIED_OPENING = setOf(
    "kind" to Yaml.Text("advantage"), "on" to Yaml.Text("attacksAgainst"),
    "once" to Yaml.TrueOrFalse(true), "casterOnly" to Yaml.TrueOrFalse(true),
)

// Hit Points regained each turn while Bloodied, as Heroic Rally's; those regained whatever its Hit Points are told whole,
// and a number of them written bare, as a stat block's Regeneration, or regained as a turn ends or while an effect lasts,
// at what says so.
private fun Keys.bloodiedHealing(): List<Passive>? {
    val hp = if (has("hp") && written("hp") !is Yaml.Mapping) null.also { notPlayed("hp") } else required("hp", CHECK_AMOUNT)
    notPlayed("stoppedBy", "turnEnd", "whileEffect")
    notPlayedWhenTrue("cures")
    if (optional("bloodied", Values.trueOrFalse) != true) tellWhole("regeneration")
    return hp?.takeIf { allPlayed }?.let { listOf(Passive.BloodiedHealing(it)) }
}

private fun Keys.restInspiration(): List<Passive>? {
    val rests = required("rests", Values.list(Values.oneOf(RESTS), atLeastOne = true))
    notPlayedWhenTrue("allies")
    notPlayed("count")
    return rests?.map(Passive::InspirationAfterRest)?.takeIf { allPlayed }
}

private fun Keys.criticalRange(): List<Passive>? {
    val from = required("from", Values.whole(least = LOWEST_CRITICAL, most = HIGHEST_CRITICAL))?.let(D20Face::of)
    notPlayed("against", "while")
    return from?.let { listOf(Passive.CriticalRange(it)) }?.takeIf { allPlayed }
}

private fun Keys.checkRescue(): List<Passive>? {
    val dice = required("bonusDice", DICE)
    val pool = required("resource", POOL)
    notPlayed("dieSize", "skills")
    // The rules keep the use when the check still fails; a rescue that spends it anyway is not played.
    val keeps = optional("keep", Values.trueOrFalse) == true
    if (!keeps) tellWhole("checkRescue")
    return if (dice != null && pool != null && allPlayed) listOf(Passive.RescuedCheck(dice, pool)) else null
}

private val SNEAK_ATTACK_WHEN = mapOf("advantageOrAlly" to Unit)

private fun Keys.sneakAttack(): List<Passive>? {
    val dice = optional("dice", DICE)
    val count = optional("diceCount", SCALING_KEY)
    if (!has("dice") || !has("diceCount")) tellWhole("extraDamage")
    required("when", Values.oneOf(SNEAK_ATTACK_WHEN, setOf("advantage", "targetHurt", "always", "natural20")))
    notPlayed(*KnownKeys.extraDamageRolled.without("diceCount"), *KnownKeys.extraDamage)
    // Extra damage on every hit, rather than once a turn, is not played.
    if (optional("oncePerTurn", Values.trueOrFalse) != true) tellWhole("extraDamage")
    return if (dice != null && count != null && allPlayed) listOf(Passive.SneakAttack(Amount.Rolled(dice, count))) else null
}

private val TARGET_HURT = Yaml.Text("targetHurt")

// Extra dice once a turn on a weapon's hit at a creature missing Hit Points, as Colossus Slayer's; said of anything else
// it is dealt with, to, when or as, it is told.
private fun Keys.woundedFoeDamage(): List<Passive>? {
    required("when", Values.oneOf(mapOf("targetHurt" to Unit)))
    val dice = required("dice", DICE)
    notPlayed(*KnownKeys.extraDamageRolled, *KnownKeys.extraDamage.without("with"))
    if (writtenText("with") == "weapon") required("with", Values.words) else notPlayed("with")
    if (!has("with")) tellWhole("extraDamage")
    if (optional("oncePerTurn", Values.trueOrFalse) != true) tellWhole("extraDamage")
    return dice?.takeIf { allPlayed }?.let { listOf(Passive.WoundedFoeDamage(it)) }
}

/** The tactics the rules let a creature take with its Bonus Action, by the content's word for each. */
internal val TACTICS = mapOf(
    "dash" to Tactic.Dash,
    "disengage" to Tactic.Disengage,
    "hide" to Tactic.Hide,
    "dodge" to Tactic.Dodge,
)

private fun Keys.bonusTactics(): List<Passive>? = tactics()?.let { listOf(Passive.BonusTactics(it)) }

/** The tactics a `bonusTactics` passive lets a creature take with its Bonus Action, as far as the rules play it. */
internal fun Keys.tactics(): Set<Tactic>? {
    val tactics = required("tactics", Values.list(Values.oneOf(TACTICS, setOf("search", "study", "help")), atLeastOne = true))
    notPlayedWhenTrue("half", "safe")
    notPlayed("resource", "whileCondition")
    return tactics?.toSet()?.takeIf { allPlayed }
}

private fun Keys.jump(): List<Passive>? {
    // A jump by Dexterity after the usual 10-foot run-up is played; a longer or shorter one, or more feet, is not.
    val runUp = optional("runUp", Values.whole())
    if (runUp != null && runUp != STANDING_RUN_UP) tellWhole("runUp")
    val byDexterity = optional("ability", Values.oneOf(mapOf("dex" to Unit))) != null
    if (!byDexterity) tellWhole("jump")
    notPlayed("feet", "times")
    return listOf(Passive.JumpsByDexterity).takeIf { allPlayed }
}

private fun Keys.slotRecovery(): List<Passive>? {
    val budget = required("levels", FORMULA)
    val pool = required("resource", POOL)
    return if (budget != null && pool != null && allPlayed) listOf(Passive.SlotRecovery(budget, pool)) else null
}

private fun Keys.spellHealing(): List<Passive>? {
    val bonus = optional("bonus", FORMULA)
    notPlayed("dice", "list")
    // The rules add the bonus and the slot's level to a spell cast with a slot; any other healing bonus is not played.
    val perSlot = optional("perSlot", Values.trueOrFalse) == true
    val slot = optional("slot", Values.trueOrFalse) == true
    if (bonus == null || !perSlot || !slot) tellWhole("spellHealing")
    return bonus?.let { listOf(Passive.SlotHealing(it)) }?.takeIf { allPlayed }
}

/**
 * What a cantrip rider adds to one cantrip of the class its `list` names: a bonus to its damage, and feet of range for
 * each level of a class. Only a cantrip making a spell attack is ridden, so `attackOnly` changes nothing; a flat range,
 * a rider on a hit and effects on the caster are told, and so is a rider adding none of the two, or one kept to no
 * class's cantrips, which would ride a cantrip from any source.
 */
private fun Keys.cantripRider(): List<Passive>? {
    val list = optional("list", Values.contentId)
    val damage = optional("damage", FORMULA)
    val range = optional("rangePerLevel", RANGE_PER_LEVEL)
    optional("attackOnly", Values.trueOrFalse)
    notPlayed("range", "onHit", "selfEffects")
    if (damage == null && range == null && !has("damage") && !has("rangePerLevel")) tellWhole("cantripRider")
    if (!has("list") && (damage != null || range != null)) tellWhole("cantripRider")
    return if (list != null && (damage != null || range != null) && allPlayed) listOf(Passive.CantripRider(list, damage, range)) else null
}

// Feet for each level of a class, as a formula of the class's levels.
private val RANGE_PER_LEVEL: Reads<Formula> = Keys.map {
    val characterClass = required("class", Values.contentId)
    val feet = required("feet", Values.whole(least = 1))
    if (characterClass != null && feet != null) {
        Formula(0, listOf(Formula.Term.ClassLevel(characterClass, Formula.Term.ClassLevel.Portion.Whole, feet)), null)
    } else {
        null
    }
}

private fun Keys.armorTraining(): List<Passive>? {
    val types = required("armor", Values.list(Values.oneOf(Words.armorTypes, setOf("shield")), atLeastOne = true))
    return types?.let { listOf(Passive.ArmorTraining(it.toSet())) }?.takeIf { allPlayed }
}
