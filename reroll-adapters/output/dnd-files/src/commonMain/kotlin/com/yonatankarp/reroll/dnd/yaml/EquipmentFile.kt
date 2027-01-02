package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private const val LEAST_RANGE = 5
private const val HIGHEST_SCORE = 30

// What a magic item's charges give, written alike on a weapon, armour and a shield, none of it played yet.
private val CHARGED = arrayOf("resources", "granted", "split", "whileCharged", "casts", "activations", "lastCharge", "lastChargeTwenty")

// What a magic weapon does on a hit, none of it played yet.
private val WEAPON_RIDERS = arrayOf("hitSave", "hitEffects", "natural20", "breaksConcentration", "sworn", "vs", "thrown", "classAbility")

/**
 * An item read from its file, by its `type`: a weapon, armour, a shield, gear, a tool or a magic item. Every item has
 * a name and may have a cost in copper; a weapon's category, damage, properties, mastery and range, armour's type,
 * Armor Class, Dexterity, Strength and Stealth, and a shield's bonus make the gear it is, and a potion's healing is
 * what drinking it gives, a Spell Scroll's spell is what reading it casts, and the rules text of gear, a tool or a magic
 * item is kept to be read. Its weight is kept to be read, and so are gear's sort, a magic item's sort and rarity, the
 * words saying who may attune to it, and a tool's being one of the Artisan's Tools, which change nothing in play yet; a tool's ability is the one a
 * check with it uses. Gear or a tool may be a Spellcasting Focus of a kind (`focus`), and gear a Component Pouch
 * (`componentPouch`), either standing in for a spell's Material components that have no cost. A
 * magic item's attunement, who may attune to it as `attuneBy` names them, and its bonuses to Armor Class and saving
 * throws, play, and a weapon made from a plain one or giving bonuses is a magic weapon; a magic weapon's bonuses to
 * attack and damage rolls and magic armour's or a shield's to Armor Class play where the item needs no attunement and
 * carries no curse, a magic item's charges where they cast one spell ([charged]), and a flask thrown ([thrown]); its
 * other bonuses, curses, charges
 * and activations, and all of these on magic gear, are not played yet.
 */
internal fun readEquipment(item: Yaml): Decoded<EquipmentEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val cost = optional("costCp", Values.whole(least = 0))?.let(Coins::of)
    val weight = optional("weightLb", POUNDS)
    val type = required("type", Values.oneOf(TYPES))
    val healing = if (type == Type.Gear || type == Type.MagicItem) optional("healing", AMOUNT) else null
    val (gear, described) = when (type) {
        Type.Weapon -> GearAndWords(weapon()?.let(EquipmentEntry.Gear::Wielded), Described.NOTHING)
        Type.Armor -> GearAndWords(armor()?.let(EquipmentEntry.Gear::Worn), Described.NOTHING)
        Type.Shield -> GearAndWords(shield()?.let(EquipmentEntry.Gear::Held), Described.NOTHING)
        Type.Gear -> GearAndWords(null, gear())
        Type.Tool -> GearAndWords(null, Described(tool(), null, null))
        Type.MagicItem -> GearAndWords(null, magicItem())
        null -> GearAndWords(null, Described.NOTHING)
    }
    // A magic weapon, armour or shield that needs attunement is attuned to as a magic item is, at rest.
    val attunedGear = (type == Type.Weapon || type == Type.Armor || type == Type.Shield) && attunes() && !bound()
    val magic = if (type == Type.MagicItem) magic() else Magic(attunement = attunedGear, bonuses = emptyList())
    val charged = if (type == Type.MagicItem) charged() else null
    val spell = if (type == Type.MagicItem) charged?.second ?: scrollSpell() else null
    val attunementBy = if (type == Type.MagicItem) optional("attunementBy", Values.words) else null
    val artisan = type == Type.Tool && optional("artisan", Values.trueOrFalse) == true
    val toolAbility = if (type == Type.Tool) optional("ability", Values.oneOf(Words.abilities)) else null
    val shedding = if (type == Type.Gear) optional("sheds", SHEDS) else null
    val kindles = type == Type.Gear && optional("kindles", Values.trueOrFalse) == true
    val focus = if (type == Type.Gear || type == Type.Tool) optional("focus", Values.oneOf(FOCUSES)) else null
    val pouch = type == Type.Gear && optional("componentPouch", Values.trueOrFalse) == true
    val thrown = if (type == Type.Gear) thrown() else null
    if (type == Type.Gear) notPlayed("uses")
    val playsAsGear = type == Type.Weapon || type == Type.Armor || type == Type.Shield
    if (id != null && name != null && type != null && (gear != null || !playsAsGear)) {
        val item = Item(
            name, cost, healing, magic.attunement, magic.bonuses, described.category, described.rarity,
            weight = weight, attunementBy = attunementBy, artisan = artisan, attunedBy = magic.attunedBy,
            toolAbility = toolAbility, sheds = shedding?.glow, fuel = shedding?.fuel, kindles = kindles,
            burnsFor = shedding?.burnsFor, focus = focus, componentPouch = pouch, charges = charged?.first, thrown = thrown,
        )
        EquipmentEntry(id, replaces, library, item, gear, tool = type == Type.Tool, described.text, weight, spell)
    } else {
        null
    }
}

private enum class Type { Weapon, Armor, Shield, Gear, Tool, MagicItem }

/** The kinds of Spellcasting Focus an item's or a class's file may name. */
internal val FOCUSES: Map<String, Item.Focus> = Item.Focus.entries.associateBy { it.name.replaceFirstChar(Char::lowercaseChar) }

// What an item is when worn or wielded, and what is written of it: armour, a shield and a weapon have no words, the rest no gear.
private data class GearAndWords(val gear: EquipmentEntry.Gear?, val described: Described)

// An item's rules text, and the sort and rarity its file gives it, each null where none is written.
private data class Described(val text: String?, val category: Item.Category?, val rarity: Item.Rarity?) {
    companion object {
        val NOTHING = Described(null, null, null)
    }
}

// The sorts of gear, and of magic item, an item's file may name.
private val GEAR_CATEGORIES = categories(
    Item.Category.Adventuring, Item.Category.Ammunition, Item.Category.Explosive, Item.Category.Focus,
    Item.Category.Mount, Item.Category.Pack, Item.Category.Tack, Item.Category.Treasure, Item.Category.Vehicle,
)

private val MAGIC_CATEGORIES = categories(
    Item.Category.Armor, Item.Category.Potion, Item.Category.Ring, Item.Category.Rod, Item.Category.Scroll,
    Item.Category.Staff, Item.Category.Wand, Item.Category.Weapon, Item.Category.WondrousItem,
)

private fun categories(vararg categories: Item.Category) = categories.associateBy { it.name.replaceFirstChar(Char::lowercaseChar) }

private val RARITIES = Item.Rarity.entries.associateBy { it.name.replaceFirstChar(Char::lowercaseChar) }

private val TYPES = Type.entries.associateBy { it.name.replaceFirstChar(Char::lowercaseChar) }

private fun Keys.weapon(): Weapon? {
    val category = required("category", Values.oneOf(Words.weaponCategories))
    val damage = required("damage", DAMAGE)
    val properties = optional("properties", Values.list(Values.oneOf(Words.weaponProperties, Words.unplayedWeaponProperties)))
        .orEmpty().toSet()
    val mastery = required("mastery", Values.oneOf(Words.masteries))
    val range = optional("range", RANGE)
    // A magic weapon is made from a plain one (`baseWeapon`), or gives bonuses; its attacks are magical. One that needs
    // attunement is magical only to a wielder attuned to it. shortcut: one only some may attune to (`attuneBy`), or
    // cursed, is attuned to by no one yet, so it is played as a plain weapon; upgrade when either plays.
    val magical = (optional("baseWeapon", Values.contentId) != null || has("bonuses")) && !(attunes() && bound())
    val plus = if (bound()) Weapon.Plus.NONE.also { notPlayed("bonuses") } else optional("bonuses", WEAPON_PLUS) ?: Weapon.Plus.NONE
    notPlayed("curse", "attuneBy", "returning", "forms", "altTypes", "passives")
    notPlayed("hitDamage", "abilities", *CHARGED, *WEAPON_RIDERS)
    val reachesFar = Weapon.Property.Ammunition in properties || Weapon.Property.Thrown in properties
    val unprinted = !has("range") && Weapon.Property.Ammunition in properties && Weapon.Property.Thrown !in properties
    if (has("range") != reachesFar && !unprinted) return refuse("range", Problem.InvalidInput)
    val reach = range ?: UNPRINTED_RANGE.takeIf { unprinted }
    return if (category != null && damage != null && mastery != null && (reach != null || !reachesFar)) {
        Weapon(category, damage, properties, reach, mastery, magical, plus)
    } else {
        null
    }
}

// A weapon that fires ammunition and prints no range fires out to 80 feet, with no long range beyond it. A thrown one
// that prints none is refused, as it would be thrown as far.
private val UNPRINTED_RANGE = Weapon.Range(80, 80)

// A weapon's damage: either dice or a flat number, of one type.
private val DAMAGE: Reads<Weapon.BaseDamage> = Keys.map {
    val dice = optional("dice", DICE)
    val flat = optional("flat", Values.whole(least = 1))
    val type = required("type", Values.oneOf(Words.damageTypes))
    when {
        has("dice") == has("flat") -> refuseWhole(Problem.InvalidInput)
        type == null -> null
        dice != null -> Weapon.BaseDamage.Rolled(dice, type)
        flat != null -> Weapon.BaseDamage.Flat(flat, type)
        else -> null
    }
}

// The light gear sheds while it burns in hand, and the fuel it burns, where it burns one, or else the hours it burns
// itself for.
private data class Shedding(val glow: Glow.Shining, val fuel: Item.Fuel?, val burnsFor: Int?)

// The light gear sheds while it burns in hand, Bright Light for its bright feet and Dim Light its dim feet past them,
// and the `hours` it burns: those a flask of the `fuel` it burns lasts it, as a lamp burns Oil, or, with none, those it
// burns itself for before it is used up, as a torch.
// shortcut: a light cast in a cone, as a bullseye lantern's, is told whole, since a light all round would play stronger.
private val SHEDS: Reads<Shedding> = Keys.map {
    val bright = required("bright", Values.whole(least = 0))
    val dim = required("dim", Values.whole(least = 0))
    val fuel = optional("fuel", Values.contentId)
    val hours = required("hours", Values.whole(least = 1))
    when {
        optional("cone", Values.trueOrFalse) == true -> null.also { tellAt("cone", "cone") }
        bright == null || dim == null || hours == null -> null
        bright + dim == 0 -> refuse("dim", Problem.TooSmall(1))
        else -> Shedding(Glow.Shining(bright, dim), fuel?.let { Item.Fuel(it, hours) }, hours.takeIf { fuel == null })
    }
}

// How far a fired or thrown weapon reaches, the long range no shorter than the normal one.

private val RANGE: Reads<Weapon.Range> = Keys.map {
    val normal = required("normal", Values.whole(least = LEAST_RANGE))
    val long = required("long", Values.whole(least = LEAST_RANGE))
    when {
        normal == null || long == null -> null
        long < normal -> refuse("long", Problem.TooSmall(normal))
        else -> Weapon.Range(normal, long)
    }
}

private fun Keys.armor(): Armor? {
    val type = required("armorType", Values.oneOf(Words.armorTypes))
    val base = required("base", Values.whole(least = 1))
    val addDex = required("addDex", Values.trueOrFalse)
    val maxDex = optional("maxDex", Values.whole(least = 0))
    val strength = optional("strength", Values.whole(least = 1, most = HIGHEST_SCORE))?.let(Ability.Score::of)
    val stealth = optional("stealthDisadvantage", Values.trueOrFalse) ?: false
    val plus = armorPlus()
    notPlayed("anyTraining", "passives", "curse", "attuneBy", *CHARGED)
    val dexterity = when (addDex) {
        null -> null
        false -> Armor.Dexterity.Ignored
        true -> maxDex?.let(Armor.Dexterity::AddedUpTo) ?: Armor.Dexterity.Added
    }
    val wrongStrength = has("strength") && strength == null
    return if (type != null && base != null && dexterity != null && !wrongStrength) Armor(type, base + plus, dexterity, stealth, strength, plus) else null
}

private fun Keys.shield(): Shield? {
    val bonus = required("bonus", PLUS_N)
    val plus = armorPlus()
    notPlayed("curse", "attuneBy", "passives", *CHARGED)
    return bonus?.let { Shield(it + plus, plus) }
}

// Magic armour's or a magic shield's bonus to Armor Class, as +1 Armor's, is part of the Armor Class it gives; one that
// needs attunement gives it only to a wearer attuned to it. Where it carries a curse, or only some may attune to it
// (`attuneBy`), neither of which plays yet, the bonus is told and left off, so it is never worn stronger than printed.
private fun Keys.armorPlus(): Int =
    if (bound()) 0.also { notPlayed("bonuses") } else optional("bonuses", Values.list(AC_BONUS, atLeastOne = true)).orEmpty().sum()

// Whether magic gear is bound to its bearer by a curse, or by attunement only some may make, neither of which plays yet.
private fun Keys.bound(): Boolean = has("curse") || has("attuneBy")

// Whether an item says it needs attunement.
private fun Keys.attunes(): Boolean = optional("attunement", Values.trueOrFalse) == true

// A magic weapon's bonuses: to its attack rolls and to its damage rolls play, added up; one to anything else is told.
private val WEAPON_PLUS: Reads<Weapon.Plus> = Values.list(
    Keys.map {
        val to = required("to", Values.oneOf(WEAPON_BONUS_TO, UNPLAYED_WEAPON_BONUS_TO))
        val amount = required("amount", PLUS_N)
        notPlayed("unarmored", "class", "weapons")
        if (to != null && amount != null && allPlayed) to(amount) else null
    },
    atLeastOne = true,
).let { bonuses ->
    { value, at, found -> bonuses(value, at, found)?.fold(Weapon.Plus.NONE) { sum, it -> Weapon.Plus(sum.attack + it.attack, sum.damage + it.damage) } }
}

private val WEAPON_BONUS_TO: Map<String, (Int) -> Weapon.Plus> =
    mapOf("attack" to { Weapon.Plus(it, 0) }, "damage" to { Weapon.Plus(0, it) })

private val UNPLAYED_WEAPON_BONUS_TO = setOf("ac", "savingThrows", "spellAttack", "spellDc", "checks", "proficiency")

// Armour's bonus: to Armor Class plays; one to anything else is told.
private val AC_BONUS: Reads<Int> = Keys.map {
    val to = required("to", Values.oneOf(mapOf("ac" to Unit), UNPLAYED_AC_BONUS_TO))
    val amount = required("amount", PLUS_N)
    notPlayed("unarmored", "class", "weapons")
    amount.takeIf { to != null && allPlayed }
}

private val UNPLAYED_AC_BONUS_TO = setOf("attack", "damage", "savingThrows", "spellAttack", "spellDc", "checks", "proficiency")

// Gear's text, if it has any (an empty one says nothing), and its sort, if written.
private fun Keys.gear(): Described {
    val text = optional("text", Values.text)?.takeIf(String::isNotEmpty)
    val category = optional("category", Values.oneOf(GEAR_CATEGORIES))
    return Described(text, category, null)
}

private fun Keys.tool(): String? {
    val text = required("text", Values.words)
    notPlayed("handles")
    return text
}

private fun Keys.magicItem(): Described {
    val text = required("text", Values.words)
    optional("automation", Values.text)
    val category = required("category", Values.oneOf(MAGIC_CATEGORIES))
    val rarity = required("rarity", Values.oneOf(RARITIES))
    notPlayed(
        "table", "properties", "curse", "attuneSave",
        "abilities", "passives", "study", "chooseSkill", "weaponTraining", "anyTraining", "noStrength",
        "ammunition", "forms", "altTypes", "returning", "hitDamage", "damageType", "addProperties", "activation", "verb",
        "untilLongRest", "unknownSpell", "coats", "storesSpells", "boundSpell", "evolving", "variants",
        *WEAPON_RIDERS,
    )
    return Described(text, category, rarity)
}

/**
 * A charged magic item's charges and the spell they cast, as a Wand of Magic Missiles': one pool (`resources`) of a
 * whole number of charges, regained at `dawn` by a whole number and dice (`amount`, `roll`); one spell cast for one
 * charge (`casts`), its `level` and `upTo` read; and its last charge destroying it on a d20's 1 (`lastCharge:
 * destroyed`), or doing nothing where none is written. Anything else charged, or charges on a potion that heals, is
 * told, and the item plays with no charges.
 */
private fun Keys.charged(): Pair<Item.Charges, ContentId>? {
    if (CHARGED.none(::has)) return null
    val other = has("healing") || has("spell") || has("boundSpell") || has("activation")
    if (other || !has("resources") || !has("casts")) return null.also { notPlayed(*CHARGED) }
    val pool = required("resources", Values.list(CHARGE_POOL, atLeastOne = true))
    val cast = required("casts", Values.list(CHARGE_CAST, atLeastOne = true))
    // One that becomes another item with its last charge (`{ becomes }`) is told, as is one that vanishes.
    val last = if (written("lastCharge") is Yaml.Mapping) {
        null.also { notPlayed("lastCharge") }
    } else {
        optional("lastCharge", Values.oneOf(mapOf("destroyed" to Item.Charges.LastCharge.Destroys), setOf("vanishes")))
    }
    notPlayed("granted", "split", "whileCharged", "activations", "lastChargeTwenty")
    if ((pool?.size ?: 1) > 1) notPlayed("resources")
    if ((cast?.size ?: 1) > 1) notPlayed("casts")
    val (most, regained) = pool?.singleOrNull() ?: return null
    val spell = cast?.singleOrNull() ?: return null
    if (!allPlayed) return null
    // Its spell is told as a scroll's is: the rules cast only one that makes darts, and only in a fight.
    tellAt("casts.0.spell", "spell")
    return Item.Charges(most, regained, last ?: Item.Charges.LastCharge.Nothing) to spell
}

// A pool of charges: `max` a whole number and one `recharge` at dawn, its `amount` and the dice it rolls, added up; a
// `max` or an `amount` worked out, or "all", is told.
private val CHARGE_POOL: Reads<Pair<Int, Amount>> = Keys.map {
    required("id", Values.words)
    val most = if (written("max") is Yaml.Number) required("max", Values.whole(least = 1)) else null.also { notPlayed("max") }
    // An empty recharge regains nothing the rules can read yet, so it is told rather than refused.
    val recharge = required("recharge", Values.list(DAWN_RECHARGE))
    if ((written("recharge") as? Yaml.Sequence)?.items?.isEmpty() == true) tellAt("recharge", "recharge")
    notPlayed("rolled", "startsWith")
    if ((recharge?.size ?: 1) > 1) notPlayed("recharge")
    val regained = recharge?.singleOrNull()
    if (most != null && regained != null && allPlayed) most to regained else null
}

// shortcut: dawn is read as the end of a Long Rest, once a day; upgrade when the hours of the day are kept.
private val DAWN_RECHARGE: Reads<Amount> = Keys.map {
    required("on", Values.oneOf(mapOf("dawn" to Unit), setOf("turnStart", "shortRest", "longRest", "initiative")))
    val amount = if (written("amount") is Yaml.Number) required("amount", Values.whole(least = 0)) else null.also { notPlayed("amount") }
    // A roll written in words rather than dice is told; one of another type is refused.
    val rollInWords = writtenText("roll")?.let { DiceExpression.parse(it) == null } == true
    val roll = if (rollInWords) null.also { notPlayed("roll") } else optional("roll", DICE)
    notPlayed("rollAtLeast", "upTo", "uses", "heal", "every", "everyDie")
    when {
        amount == null || !allPlayed -> null
        amount == 0 && roll == null -> tellWhole("amount")
        else -> Amount(roll?.let { Amount.Rolled(it, null) }, Formula(amount, emptyList(), null).takeIf { amount > 0 })
    }
}

// The keys of a cast read, and those told as not played.
private val CAST_READ = setOf("spell", "charges", "level", "upTo")
private val CAST_UNPLAYED =
    arrayOf("resource", "dc", "attack", "gold", "self", "radius", "creatureTypes", "swimmers", "userEffects", "bonusAction")

// A spell cast for one charge, as a Wand of Magic Missiles' level 1 Magic Missile; more charges for a higher level
// (`upTo`) are read and cast at level 1. Numbers of the item's own (`dc`, `attack`) and limits on the cast are told.
private val CHARGE_CAST: Reads<ContentId> = Keys.map {
    // A spell named in words rather than by its id is told; one of another type is refused.
    val spellInWords = writtenText("spell")?.let { ContentId.parse(it) == null } == true
    val spell = if (spellInWords) null.also { notPlayed("spell") } else required("spell", Values.contentId)
    val charges = optional("charges", Values.whole(least = 0)) ?: 1
    val level = optional("level", Values.whole(least = 0, most = 9))
    optional("upTo", Values.whole(least = 2))
    notPlayed(*CAST_UNPLAYED)
    // A key of the cast's own beside those is told at itself.
    notPlayed(*writtenKeys.filterNot { it in CAST_READ || it in CAST_UNPLAYED }.toTypedArray())
    if (charges != 1) tellWhole("charges")
    if (level != null && level != 1) tellWhole("level")
    spell?.takeIf { allPlayed }
}

/**
 * The spell a Spell Scroll holds: a magic item's `spell` when nothing else of it casts the spell, neither its bound spell,
 * its own activation nor a potion's healing; otherwise its `spell` is told as not played. A scroll's spell is told too,
 * as read: the rules read only a spell that makes darts, and only in a fight, which this file cannot see.
 */
private fun Keys.scrollSpell(): ContentId? {
    if (has("boundSpell") || has("activation") || has("healing")) {
        notPlayed("spell")
        return null
    }
    return optional("spell", Values.contentId)?.also { tellAt("spell", "spell") }
}

// An item's weight in pounds, any number from 0.
private val POUNDS: Reads<Double> = { value, at, found ->
    when {
        value !is Yaml.Number || value.shape != Shape.Number -> null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Number, value?.shape ?: Shape.Absent)) }
        value.value < 0 -> null.also { found.flaws += Flaw(at, Problem.TooSmall(0)) }
        else -> value.value
    }
}

/** An item's +N, as a shield's +2 to Armor Class or a magic item's +1: a whole number, at least 1. */
private val PLUS_N: Reads<Int> = Values.whole(least = 1)

// What a magic item's magic does that plays: whether it needs attunement, who may attune, and its bonuses.
private data class Magic(val attunement: Boolean, val bonuses: List<Item.Bonus>, val attunedBy: Item.AttunedBy? = null)

// Who may attune is read from `attuneBy`; an item whose `attunementBy` words have no `attuneBy` beside them asks what
// the rules cannot check, so no one may.
private fun Keys.magic(): Magic = Magic(
    attunement = optional("attunement", Values.trueOrFalse) ?: false,
    bonuses = optional("bonuses", Values.list(BONUS, atLeastOne = true)).orEmpty(),
    attunedBy = optional("attuneBy", ATTUNED_BY) ?: Item.AttunedBy.NoOne.takeIf { has("attunementBy") },
)

// Who may attune: by class, by species, or by being attuned to another item; a creature type is told as not played,
// and so met by no one.
private val ATTUNED_BY: Reads<Item.AttunedBy> = Keys.map {
    val classes = optional("classes", Values.list(Values.words, atLeastOne = true)).orEmpty()
    val species = optional("species", Values.list(Values.words, atLeastOne = true)).orEmpty()
    val attunedTo = optional("attunedTo", Values.list(Values.contentId, atLeastOne = true)).orEmpty()
    notPlayed("creatureTypes")
    Item.AttunedBy(classes.toSet(), species.toSet(), attunedTo.toSet())
}

// A magic item's bonus: to Armor Class or saving throws plays; one to anything else is told as not played and left out.
private val BONUS: Reads<Item.Bonus> = Keys.map {
    val to = required("to", Values.oneOf(BONUS_TO, UNPLAYED_BONUS_TO))
    val amount = required("amount", PLUS_N)
    notPlayed("unarmored", "class", "weapons")
    if (to != null && amount != null && allPlayed) Item.Bonus(to, amount) else null
}

private val BONUS_TO = mapOf("ac" to Item.Bonus.To.ArmorClass, "savingThrows" to Item.Bonus.To.SavingThrows)

private val UNPLAYED_BONUS_TO = setOf("attack", "damage", "spellAttack", "spellDc", "checks", "proficiency")
