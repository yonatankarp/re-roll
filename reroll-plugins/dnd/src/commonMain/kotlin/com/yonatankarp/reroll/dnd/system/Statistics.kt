package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Character
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.MartialArtsBar
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.health.bloodiedAt
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.Refusal

// A creature's numbers in play: a character's from its build and the gear at hand, a monster's from its stat block.

/** What this creature has at hand: what it carries, less one copy for each item stowed. */
fun Actor.atHand(): List<ContentId> {
    val atHand = inventory.items.toMutableList()
    inventory.stowed.forEach { atHand.remove(it) }
    return atHand
}

/** The armour this creature wears: the armour among what it has at hand. */
internal fun Actor.armourWorn(rulebook: Rulebook): List<Armor> = atHand().mapNotNull(rulebook::armor)

/**
 * The character it plays, with the weapons, armour and shields it has at hand, the spells it has prepared and a hand
 * taken by a light it holds burning; null for a creature with no build.
 */
private fun Actor.character(rulebook: Rulebook): Character? = build?.let { build ->
    Character(
        build,
        atHand().mapNotNull { item ->
            rulebook.weapon(item)?.let { Character.Equipped.Wielded(item, if (unattunedTo(item, rulebook)) it.unattuned() else it) }
                ?: rulebook.armor(item)?.let { Character.Equipped.Worn(if (unattunedTo(item, rulebook)) it.unattuned() else it) }
                ?: rulebook.shield(item)?.let { Character.Equipped.Held(if (unattunedTo(item, rulebook)) it.unattuned() else it) }
        },
        prepared,
        aHandHeld = holdsALight,
    )
}

// Whether [item] needs attunement that [this] creature has not made, so its magic gives it nothing.
internal fun Actor.unattunedTo(item: ContentId, rulebook: Rulebook): Boolean = rulebook.item(item)?.attunement == true && item !in attuned

/**
 * Whether [this] creature is a character in no armour, with no Shield, wielding only Monk weapons or none, as Martial
 * Arts' strikes need; never a monster.
 */
internal fun Actor.unarmoredWithMonkWeapons(rulebook: Rulebook): Boolean = character(rulebook)?.unarmoredWithMonkWeapons == true

/** What keeps [this] character from Martial Arts' benefits now ([Character.martialArtsBar]); null when nothing does or for a monster. */
fun Actor.martialArtsBar(rulebook: Rulebook): MartialArtsBar? = character(rulebook)?.martialArtsBar

/** The ability [this] character makes its attack with [action] with ([Character.attackAbility]); null for a monster. */
internal fun Actor.attackAbility(action: KnownAction.Id, rulebook: Rulebook): Ability? = character(rulebook)?.attackAbility(action)

/** The ability [this] character's Grapple and Shove use ([Character.unarmedAbility]); null for a monster. */
internal fun Actor.unarmedAbility(rulebook: Rulebook): Ability? = character(rulebook)?.unarmedAbility

/**
 * Its stat block: it has no character, so it is a monster, in the form it has taken, if any, or else in the shape of its
 * own it is in. A form the content holds no stat block for, or a shape its stat block doesn't print, is refused.
 */
internal fun Actor.statBlock(rulebook: Rulebook): Monster {
    form?.let { form -> return rulebook.monster(form.monster) ?: throw Refusal("No stat block for ${id.value}'s form ${form.monster}") }
    val own = ownStatBlock(rulebook)
    val shape = shape ?: return own
    return own.inShape(shape.name) ?: throw Refusal("${id.value}'s stat block prints no shape ${shape.name}")
}

/** The stat block [this] creature plays by, as [statBlock] gives it; null for a character in no form. */
fun Actor.playedStatBlock(rulebook: Rulebook): Monster? = if (monster == null && form == null) null else statBlock(rulebook)

/** Whether [this] creature is a character in no form, so its character's numbers play: in a form, the form's do. */
internal val Actor.playsItsCharacter: Boolean get() = build != null && form == null

/**
 * What [this] creature's features do all the time: a character's; in a form, those of its class features and feats
 * where the form keeps its features, never its species' traits' (none where it keeps none); none for a monster.
 */
internal val Actor.passives: List<Passive>
    get() {
        val build = build ?: return emptyList()
        val form = form ?: return build.passives
        return if (Kept.Features in form.keeps) build.classAndFeatPassives else emptyList()
    }

/**
 * The features [this] creature can use now, as [passives] reads them: a character's; in a form, its class features
 * and feats where the form keeps its features, never its species' traits (none where it keeps none); none for a monster.
 */
internal val Actor.features: List<Feature>
    get() {
        val build = build ?: return emptyList()
        val form = form ?: return build.features
        return if (Kept.Features in form.keeps) build.classAndFeatFeatures else emptyList()
    }

/** Its own stat block, whatever form it has taken: it has no character, so it is a monster. */
internal fun Actor.ownStatBlock(rulebook: Rulebook): Monster {
    val statBlock = checkNotNull(monster) { "${id.value} is neither a character nor a monster" }
    return checkNotNull(rulebook.monster(statBlock)) { "No stat block for $statBlock" }
}

/**
 * The actions it knows: its character's with its gear at hand, or its stat block's (a character's form's) at its Hit
 * Points now, Bloodied by its own maximum.
 */
fun Actor.knownActions(rulebook: Rulebook): List<KnownAction> =
    character(rulebook)?.takeIf { playsItsCharacter }?.actions ?: statBlock(rulebook).actionsAt(hp, maxHp(rulebook))

/** Whether it is Bloodied: at half its Hit Point maximum or fewer. */
internal fun Actor.isBloodied(rulebook: Rulebook): Boolean = bloodiedAt(hp, maxHp(rulebook))

/**
 * Its Armor Class: its character's in its gear at hand, or its stat block's, a character's form's with no armour,
 * shield or base of its own; for a character wearing no armour, the better of that and each base its effects give it,
 * as Mage Armor's. Then what its effects raise it by, once for each source however many such effects that source
 * leaves, as two clerics' Shield of Faith raise it by 2 between them.
 */
fun Actor.armorClass(rulebook: Rulebook): Int {
    val character = character(rulebook)?.takeIf { playsItsCharacter }
    val own = character?.armorClass ?: statBlock(rulebook).stats().armorClass
    val modifiers = effects.mapNotNull { it.modifier }
    val bases = modifiers.mapNotNull { it.summary.armorClassBase }.mapNotNull { character?.armorClassUnarmored(it) }
    val raised = effects.filter { it.modifier?.summary?.armorClassBonus != null }.distinctBy { it.source }
        .sumOf { it.modifier?.summary?.armorClassBonus ?: 0 }
    return (bases + own).max() + raised + itemBonus(Item.Bonus.To.ArmorClass, rulebook)
}

/**
 * What the magic items this creature has at hand add [to] its numbers: each item once, however many it carries, and
 * one that needs attunement only while it is attuned to it and meets who the item lets attune; nothing in a form, as
 * its gear gives nothing there.
 */
internal fun Actor.itemBonus(to: Item.Bonus.To, rulebook: Rulebook): Int =
    if (form != null) 0 else atHand().distinct().sumOf { id ->
        val item = rulebook.item(id) ?: return@sumOf 0
        if (!item.attunement || (id in attuned && mayAttuneTo(item))) item.bonusTo(to) else 0
    }

/**
 * Whether this creature may attune to [item]: anyone may, unless the item names who: a member of one of its classes,
 * one of its species, or a creature attuned to one of the items it names, or to a version of one.
 */
// shortcut: a creature type, an alignment or being a spellcaster is never met, as the rules don't check them; check them when characters carry them.
internal fun Actor.mayAttuneTo(item: Item): Boolean {
    val by = item.attunedBy ?: return true
    return build?.levels.orEmpty().any { it.characterClass.id.name in by.classes } ||
        build?.species?.id?.name in by.species ||
        attuned.any { id -> by.attunedTo.any { id == it || id.toString().startsWith("$it--") } }
}

/** The lowest d20 its attack rolls land as Critical Hits on: a 20, or less with a feature such as Improved Critical. */
internal val Actor.criticalFrom: D20Face
    get() = passives.mapNotNull { it.summary.criticalFrom }
        .fold(D20Face.TWENTY) { lowest, from -> minOf(lowest, from) }

/** [this] creature's spellcasting ability modifier: 0 for one without a character, or with no spellcasting ability. */
fun Actor.spellModifier(rulebook: Rulebook): Int = character(rulebook)?.spellModifier ?: 0

/** Whether [this] creature is a character in armour it is trained with, as one casting a spell must be. */
internal fun Actor.trainedInItsArmour(rulebook: Rulebook): Boolean = character(rulebook)?.untrainedArmor == false

/** [this] creature's spellcasting ability: null for one without a character, or with no spells to cast. */
fun Actor.spellAbility(rulebook: Rulebook): Ability? = character(rulebook)?.spellAbility

/**
 * Its maximum Hit Points: its character's, or its own stat block's whatever form it has taken, raised by what its
 * effects add, once for each source however many such effects that source leaves.
 */
fun Actor.maxHp(rulebook: Rulebook): Int {
    val own = build?.maxHp ?: ownStatBlock(rulebook).stats().maxHp
    val raised = effects.filter { it.modifier?.summary?.maxHpBonus != null }.distinctBy { it.source }
        .sumOf { it.modifier?.summary?.maxHpBonus ?: 0 }
    return own + raised
}

/**
 * How it takes damage: a stat block's printed defences, or the Resistances a character's features give, as a dwarf's
 * to Poison (in a form, the form's defences with those its class features and feats give it), with the Resistances its
 * effects give, as Rage's, and Resistance to everything while Petrified.
 */
internal fun Actor.damageResponse(rulebook: Rulebook): DamageResponse {
    val printed = if (playsItsCharacter) DamageResponse.None else statBlock(rulebook).damageResponse
    val own = printed.resisting(passives.mapNotNull { it.summary.resists }.toSet())
    val affected = own.resisting(effects.mapNotNull { it.modifier?.summary?.resists }.toSet())
    return if (has(Condition.Petrified)) affected.resistingAll() else affected
}

/** How [actor] takes damage in [this] state: as it always does, and with Resistance to Fire in a fight underwater. */
internal fun DndState.damageResponseOf(actor: Actor, rulebook: Rulebook): DamageResponse {
    val own = actor.damageResponse(rulebook)
    return if (combat?.underwater == true) own.resisting(setOf(DamageType.Fire)) else own
}

/**
 * What its damage formulas read: its stat block's numbers, or its character's; in a form, its character's with the
 * form's Strength, Dexterity and Constitution, and the form's mind too unless the form keeps its own ([FormNumbers]).
 */
fun Actor.numbers(rulebook: Rulebook): Numbers {
    val character = character(rulebook) ?: return statBlock(rulebook).stats()
    val form = form ?: return character
    return FormNumbers(character, statBlock(rulebook).stats().abilities, Kept.Mind in form.keeps)
}

/** [this] creature's own spell save DC for [spell], a lineage's spell's with the ability chosen for it; for none, its [numbers]'. */
internal fun Actor.ownSpellSaveDc(spell: Spell.Id?, rulebook: Rulebook): Int =
    spell?.let { character(rulebook)?.spellSaveDcFor(it) } ?: numbers(rulebook).spellSaveDc

/**
 * The attacks one choice of [action] makes: a stat block's action of limited use once, else its Multiattack routine
 * for it, or its Multiattack's count of it, a spell attack's once, as a Multiattack repeats a spell only where it names
 * it so, an action made alone with each of its projectiles, each spell attack left out while the creature is barred from spells and not made up ([barredFrom]); a character's one attack (Extra Attack is not played yet), or a spell attack's every beam at its tier, all at the
 * one target, those a higher [slot] adds among them.
 */
internal fun Actor.routineOf(action: KnownAction.Id, rulebook: Rulebook, slot: Spell.Level? = null): List<KnownAction.Id> {
    if (playsItsCharacter) return List(beamsOf(action, slot)) { action }
    limitedRoutineOf(action, rulebook)?.let { return made(it, action, rulebook) }
    val stats = statBlock(rulebook).stats()
    val routine = stats.routines?.get(action) ?: List(if (castsAPrintedSpell(action, rulebook)) 1 else stats.multiattack) { action }
    return made(routine, action, rulebook).filterNot { barredFrom(it, rulebook) }
}

/** The attacks one choice of [action] makes, with a [slot] where one is spent, for what the player is shown of it. */
fun Actor.attacksOf(action: KnownAction.Id, rulebook: Rulebook, slot: Spell.Level? = null): List<KnownAction.Id> =
    routineOf(action, rulebook, slot)

// shortcut: a stat block's spell attack that throws projectiles throws them all only when it is made alone, each at the
// one target; as one step of a Multiattack beside others it throws one, weaker than printed; upgrade when a routine's
// step makes a whole action.
// shortcut: Scorching Ray is never offered as a cast on its own, without the Rends, weaker than printed; upgrade when
// monster spellcasting offers single casts.
// A [routine] of [action] alone makes each of its projectiles, every one its own attack roll.
private fun Actor.made(routine: List<KnownAction.Id>, action: KnownAction.Id, rulebook: Rulebook): List<KnownAction.Id> =
    if (routine == listOf(action)) List(projectilesOf(action, rulebook)) { action } else routine

/**
 * How many beams a character's [action] makes: a spell attack's at the character's tier, and those a [slot] above the
 * spell's own level adds, else one.
 */
internal fun Actor.beamsOf(action: KnownAction.Id, slot: Spell.Level? = null): Int = build?.let { built ->
    spellOf(action)?.let { spell -> spell.beamsAt(CantripTier.at(built.level), slot?.let(spell::levelsAbove) ?: 0) }
} ?: 1

/** How many projectiles a stat block's [action] throws, each its own attack roll: its printed count, else one. */
private fun Actor.projectilesOf(action: KnownAction.Id, rulebook: Rulebook): Int =
    (action as? KnownAction.Id.Printed)?.let { statBlock(rulebook).action(it.index)?.projectiles } ?: 1

/** The spells it can cast, in the order its character knows them: none for a stat block. */
fun Actor.spells(rulebook: Rulebook): List<Spell> = character(rulebook)?.spells.orEmpty()

/** The spells it can cast in a fight, as [spells] lists them: all but those cast only between fights. */
internal fun Actor.spellsInAFight(rulebook: Rulebook): List<Spell> = spells(rulebook).filterNot { it.onlyBetweenFights }
