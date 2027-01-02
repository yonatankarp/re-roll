package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.check.FeatureCheck
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.environment.Environment
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.SensesOf
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The run's content as the D&D rules read it: the [pregens] the player may choose from, in the order the content lists
 * them, the armour among its items, the weapons and shields among them, its monsters, every item as a merchant and a
 * pack see it, and the [classes], [species] and [backgrounds] a companion is made from, each in the content's order,
 * as the items are, with every class, species and background the content holds, offered or not, which a build may
 * name by id, the check each dungeon feature asks, and what each environmental effect does. An item the content does
 * not list, found only by the id that names it, is never offered as gear. Built only by [Rulebook.of].
 */
class Rulebook private constructor(
    pregens: List<Pregen>,
    armour: Map<ContentId, Armor>,
    weapons: Map<ContentId, Weapon>,
    shields: Map<ContentId, Shield>,
    monsters: Map<Monster.Id, Monster>,
    items: Map<ContentId, Item>,
    classes: List<CharacterClass>,
    species: List<Species>,
    backgrounds: List<Background>,
    everyClass: List<CharacterClass>,
    everySpecies: List<Species>,
    everyBackground: List<Background>,
    featureChecks: Map<ContentId, FeatureCheck>,
    unlisted: Set<ContentId>,
    environments: Map<ContentId, Environment>,
    diseases: Map<ContentId, Disease>,
) : SensesOf {
    val pregens: List<Pregen> = pregens.toList()

    internal val armour: Map<ContentId, Armor> = armour.toMap()

    internal val weapons: Map<ContentId, Weapon> = weapons.toMap()

    internal val shields: Map<ContentId, Shield> = shields.toMap()

    /** The classes a hero or a companion can be made of. */
    val classes: List<CharacterClass> = classes.toList()

    /** The species a hero or a companion can be made of. */
    val species: List<Species> = species.toList()

    /** The backgrounds a hero or a companion can be made of. */
    val backgrounds: List<Background> = backgrounds.toList()

    /** Every class the content holds, those not offered too, as one a book of higher precedence prints again. */
    val everyClass: List<CharacterClass> = everyClass.toList()

    /** Every species the content holds, those not offered too. */
    val everySpecies: List<Species> = everySpecies.toList()

    /** Every background the content holds, those not offered too. */
    val everyBackground: List<Background> = everyBackground.toList()

    /** Whether the content has what a hero is made from on the sheet. */
    internal val makesHeroes: Boolean = makesHeroes(classes, species, backgrounds)

    private val monsters: Map<Monster.Id, Monster> = monsters.toMap()

    private val items: Map<ContentId, Item> = items.toMap()

    private val featureChecks: Map<ContentId, FeatureCheck> = featureChecks.toMap()

    private val unlisted: Set<ContentId> = unlisted.toSet()

    /** Whether [item] is one the content lists, not one found only by the id that names it, as a +2 Longsword. */
    internal fun listed(item: ContentId): Boolean = item !in unlisted

    private val environments: Map<ContentId, Environment> = environments.toMap()

    private val diseases: Map<ContentId, Disease> = diseases.toMap()

    /** Whether [item] is gear a character wears or wields: armour, a weapon or a shield. */
    fun isGear(item: ContentId): Boolean = item in armour || item in weapons || item in shields

    /** The armour [item] is, or null when it is no armour. */
    fun armor(item: ContentId): Armor? = armour[item]

    /** The weapon [item] is, or null when it is no weapon. */
    fun weapon(item: ContentId): Weapon? = weapons[item]

    /** The shield [item] is, or null when it is no shield. */
    fun shield(item: ContentId): Shield? = shields[item]

    /** The stat block of [monster], or null when the content has none under that id. */
    fun monster(monster: Monster.Id): Monster? = monsters[monster]

    /** Every stat block the content holds, by its id. */
    val statBlocks: Map<Monster.Id, Monster> get() = monsters

    /** What [item] is as a merchant and a pack see it, or null when the content has no item under that id. */
    fun item(item: ContentId): Item? = items[item]

    /**
     * The first item the content lists that is a Spellcasting Focus of [kind], the kind's own entry, as a class names it
     * (a Holy Symbol), before the forms its table lists (an Amulet, of the `focus` category); null when it lists none.
     */
    internal fun firstFocus(kind: Item.Focus): ContentId? {
        val foci = items.entries.filter { (id, item) -> item.focus == kind && listed(id) }
        return (foci.firstOrNull { it.value.category != Item.Category.Focus } ?: foci.firstOrNull())?.key
    }

    /** The spell [spell] as a Spell Scroll of the content holds it, or null when none does. */
    internal fun scrollSpell(spell: Spell.Id): Spell? = items.values.firstNotNullOfOrNull { item -> item.spell?.takeIf { it.id == spell } }

    /** The class under [id], offered or not, or null when the content has none. */
    fun characterClass(id: CharacterClass.Id): CharacterClass? = everyClass.find { it.id == id }

    /** Everything a character can pick or hold in the content's classes, species and backgrounds. */
    val heroOptions: HeroOptions by lazy { HeroOptions(this) }

    /** The feature under [id] a character can hold, offered or not, or null when the content has none. */
    fun feature(id: Feature.Id): Feature? = heroOptions.feature(id)

    /** The species under [id], offered or not, or null when the content has none. */
    fun species(id: ContentId): Species? = everySpecies.find { it.id == id }

    /** The background under [id], offered or not, or null when the content has none. */
    fun background(id: ContentId): Background? = everyBackground.find { it.id == id }

    /**
     * The roll [check] asks for: itself where it says so, and for a check against a dungeon feature, the check the
     * feature asks against the check's DC. It throws for a feature the content holds no check for.
     */
    internal fun rolled(check: DndCheck): DndCheck.Rolled = when (check) {
        is DndCheck.Rolled -> check
        // shortcut: a feature the content holds that asks no check (or replaced by one) still throws here in play;
        // upgrade to a typed refusal at assembly when this is next touched.
        is DndCheck.AgainstFeature ->
            checkNotNull(featureChecks[check.feature]) { "No dungeon feature ${check.feature} with a check in the content" }
                .against(check.dc)
    }

    /** The tool [check] is made with: a dungeon feature's, as Thieves' Tools on a lock, and none for any other check. */
    internal fun toolFor(check: DndCheck): ContentId? = when (check) {
        is DndCheck.Rolled -> null
        is DndCheck.AgainstFeature -> featureChecks[check.feature]?.tool
    }

    /** What the environmental effect [id] does: the content names every effect a story puts the party in. */
    internal fun environment(id: ContentId): Environment =
        checkNotNull(environments[id]) { "No environmental effect $id in the content" }

    /** The disease [id] names: null when the content holds none by it. */
    fun disease(id: ContentId): Disease? = diseases[id]

    /** How far [actor] sees without light: its stat block's printed senses, or the Darkvision its features give. */
    override fun sensesOf(actor: Actor): Senses = actor.senses(this)

    /** Something in the run's content that keeps the rules from playing it. */
    sealed interface Finding {
        /** No pregen to choose and no hero to make: the player could never have a character. */
        data object NoPregen : Finding

        /** Two pregens share [pregen]'s id, so a choice between them can't tell them apart. */
        data class PregenTwice(val pregen: Pregen.Id) : Finding
    }

    sealed interface Result {
        class Built internal constructor(val rulebook: Rulebook) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    companion object {
        /**
         * The rulebook, or everything wrong with the content: no pregen and nothing to make a hero from, then each
         * pregen id given again, once. The [classes], [species] and [backgrounds] are those offered; [everyClass],
         * [everySpecies] and [everyBackground] all the content holds, the offered ones unless told otherwise; and
         * [featureChecks] the check each dungeon feature asks, [environments] what each environmental effect does and
         * [diseases] each disease, each by its id; [unlisted] the items among them found only by the id that names them.
         */
        fun of(
            pregens: List<Pregen>,
            armour: Map<ContentId, Armor>,
            weapons: Map<ContentId, Weapon>,
            shields: Map<ContentId, Shield>,
            monsters: Map<Monster.Id, Monster>,
            items: Map<ContentId, Item>,
            classes: List<CharacterClass> = emptyList(),
            species: List<Species> = emptyList(),
            backgrounds: List<Background> = emptyList(),
            everyClass: List<CharacterClass> = classes,
            everySpecies: List<Species> = species,
            everyBackground: List<Background> = backgrounds,
            featureChecks: Map<ContentId, FeatureCheck> = emptyMap(),
            unlisted: Set<ContentId> = emptySet(),
            environments: Map<ContentId, Environment> = emptyMap(),
            diseases: Map<ContentId, Disease> = emptyMap(),
        ): Result {
            val findings = buildList {
                if (pregens.isEmpty() && !makesHeroes(classes, species, backgrounds)) add(Finding.NoPregen)
                pregens.groupBy { it.id }.filterValues { it.size > 1 }.keys.forEach { add(Finding.PregenTwice(it)) }
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            return Result.Built(
                Rulebook(
                    pregens, armour, weapons, shields, monsters, items, classes, species, backgrounds,
                    everyClass, everySpecies, everyBackground, featureChecks, unlisted, environments, diseases,
                ),
            )
        }
    }
}

/**
 * Whether a hero can be made from [classes], [species] and [backgrounds]: a class, a species and a background that gives
 * a feat or asks for one.
 */
private fun makesHeroes(classes: List<CharacterClass>, species: List<Species>, backgrounds: List<Background>): Boolean =
    classes.isNotEmpty() && species.isNotEmpty() && backgrounds.any { it.givesAFeat }

/** What [item] is: the content names every item a run's rules read. */
internal fun Rulebook.itemNamed(item: ContentId): Item = checkNotNull(item(item)) { "No item $item in the content" }
